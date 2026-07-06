package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.Booking
import com.example.data.UserProfile
import com.example.data.WalkRepository
import com.example.data.Walker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed class Screen {
    object Home : Screen()
    data class WalkerDetail(val walkerId: Int) : Screen()
    data class Bidding(val walkerId: Int) : Screen()
    data class Matching(val bookingId: Int) : Screen()
    data class ActiveWalk(val bookingId: Int) : Screen()
    data class WalkCompleted(val bookingId: Int) : Screen()
    object History : Screen()
    object Profile : Screen()
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: String, // "USER" or "WALKER" or "SYSTEM"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

// Double-sided simulation: Walk requests sent TO the user when they toggle "Become a Companion"
data class CompanionRequest(
    val id: String = UUID.randomUUID().toString(),
    val requesterName: String,
    val meetupPoint: String,
    val durationMinutes: Int,
    val offeredPrice: Double,
    val distance: Float,
    val timestamp: Long = System.currentTimeMillis()
)

class MainViewModel(private val repository: WalkRepository) : ViewModel() {

    // Navigation State
    private val _currentScreen = MutableStateFlow<Screen>(Screen.Home)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    // Screen stack for simple back navigation
    private val screenHistory = mutableListOf<Screen>()

    // Observables from Database
    val walkers: StateFlow<List<Walker>> = repository.allWalkers.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val bookings: StateFlow<List<Booking>> = repository.allBookings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val activeBooking: StateFlow<Booking?> = repository.activeBooking.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val userProfile: StateFlow<UserProfile?> = repository.userProfile.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    // Form inputs
    val pickupLocation = MutableStateFlow("Lobby, Block A, Diploma Campus")
    val destinationLocation = MutableStateFlow("Central Park Walkway")
    val customBidAmount = MutableStateFlow(150.0)

    // Selected walker for booking/details
    private val _selectedWalker = MutableStateFlow<Walker?>(null)
    val selectedWalker: StateFlow<Walker?> = _selectedWalker.asStateFlow()

    // Simulation States (seconds, distance, walker's map offsets)
    private val _simSeconds = MutableStateFlow(0)
    val simSeconds = _simSeconds.asStateFlow()

    private val _simDistance = MutableStateFlow(0.0) // in km
    val simDistance = _simDistance.asStateFlow()

    // Offset coordinates for map canvas simulation
    private val _walkerOffsetLat = MutableStateFlow(0.04)
    val walkerOffsetLat = _walkerOffsetLat.asStateFlow()

    private val _walkerOffsetLng = MutableStateFlow(-0.03)
    val walkerOffsetLng = _walkerOffsetLng.asStateFlow()

    // Chat Messages State
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages = _chatMessages.asStateFlow()

    // SOS Emergency State
    private val _sosActive = MutableStateFlow(false)
    val sosActive = _sosActive.asStateFlow()

    // Double sided Companion simulation state
    private val _companionRequests = MutableStateFlow<List<CompanionRequest>>(emptyList())
    val companionRequests = _companionRequests.asStateFlow()

    private val _activeUserCompanionJob = MutableStateFlow<CompanionRequest?>(null)
    val activeUserCompanionJob = _activeUserCompanionJob.asStateFlow()

    // Companion Walk Simulation States
    private val _userCompanionSeconds = MutableStateFlow(0)
    val userCompanionSeconds = _userCompanionSeconds.asStateFlow()

    private val _userCompanionDistance = MutableStateFlow(0.0)
    val userCompanionDistance = _userCompanionDistance.asStateFlow()

    private var simulationJob: Job? = null
    private var companionSimulationJob: Job? = null
    private var inboundRequestJob: Job? = null

    init {
        // Start monitoring active bookings to restore matching/walk simulations on restart
        viewModelScope.launch {
            activeBooking.collect { booking ->
                if (booking != null) {
                    when (booking.status) {
                        "PENDING" -> {
                            navigateTo(Screen.Matching(booking.id))
                            startMatchingSimulation(booking)
                        }
                        "ACCEPTED" -> {
                            navigateTo(Screen.ActiveWalk(booking.id))
                            startWalkSimulation(booking, isAccepted = true)
                        }
                        "ONGOING" -> {
                            navigateTo(Screen.ActiveWalk(booking.id))
                            startWalkSimulation(booking, isAccepted = false)
                        }
                    }
                }
            }
        }

        // Start double-sided companion simulator if the profile is registered as walker
        viewModelScope.launch {
            userProfile.collect { profile ->
                if (profile != null && profile.isWalker) {
                    startCompanionInboundSimulator()
                } else {
                    stopCompanionInboundSimulator()
                }
            }
        }
    }

    // Navigation helper
    fun navigateTo(screen: Screen) {
        if (_currentScreen.value != screen) {
            screenHistory.add(_currentScreen.value)
            _currentScreen.value = screen
        }
    }

    fun navigateBack() {
        if (screenHistory.isNotEmpty()) {
            val prev = screenHistory.removeAt(screenHistory.size - 1)
            _currentScreen.value = prev
        } else {
            _currentScreen.value = Screen.Home
        }
    }

    fun selectWalker(walker: Walker) {
        _selectedWalker.value = walker
        customBidAmount.value = walker.expectedRate
    }

    // Likelihood level based on custom price compared to companion expectation
    fun getBiddingMatchLevel(expectedRate: Double, offeredRate: Double): String {
        val diffRatio = offeredRate / expectedRate
        return when {
            diffRatio >= 1.2 -> "High Match: Instant Acceptance"
            diffRatio >= 0.95 -> "Excellent Match: Likely Accepted"
            diffRatio >= 0.75 -> "Fair Match: Negotiation Needed"
            else -> "Low Match: High Risk of Decline"
        }
    }

    // Booking actions
    fun initiateBooking(walkerId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val walkerList = walkers.value
            val targetWalker = walkerList.find { it.id == walkerId } ?: return@launch
            
            // Create a new booking
            val booking = Booking(
                walkerId = targetWalker.id,
                walkerName = targetWalker.name,
                meetupPoint = pickupLocation.value,
                destination = destinationLocation.value,
                status = "PENDING",
                userPrice = customBidAmount.value,
                durationMinutes = 30 // standard stroll
            )
            val id = repository.createBooking(booking)
            
            // Set Selected Walker
            _selectedWalker.value = targetWalker

            // Clear chat
            _chatMessages.value = listOf(
                ChatMessage(sender = "SYSTEM", text = "Bid of ₹${booking.userPrice.toInt()} offered to ${booking.walkerName}")
            )

            // Navigate to matching
            viewModelScope.launch(Dispatchers.Main) {
                navigateTo(Screen.Matching(id.toInt()))
            }
        }
    }

    // Match screen simulation: matching and transitioning to accepted
    private fun startMatchingSimulation(booking: Booking) {
        simulationJob?.cancel()
        simulationJob = viewModelScope.launch(Dispatchers.IO) {
            // Simulate negotiation delays
            delay(1500)
            _chatMessages.value = _chatMessages.value + ChatMessage(sender = "SYSTEM", text = "${booking.walkerName} is reviewing your walking bid...")
            
            delay(2500)
            // Decide outcome based on bid matching (higher bid = faster acceptance)
            val walkerObj = walkers.value.find { it.id == booking.walkerId }
            val expected = walkerObj?.expectedRate ?: 150.0
            val bid = booking.userPrice
            
            val isSuccess = (bid / expected) >= 0.75 || (Math.random() < 0.6) // 60% chance anyway for fun gameplay!
            
            if (isSuccess) {
                repository.updateBookingStatus(booking.id, "ACCEPTED")
                _chatMessages.value = _chatMessages.value + ChatMessage(sender = "SYSTEM", text = "${booking.walkerName} ACCEPTED your walking offer!")
                
                // Add initial friendly conversation
                delay(1000)
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    sender = "WALKER", 
                    text = "Hey! I'm super excited to walk with you. I see you are at ${booking.meetupPoint}. On my way now! 🚶‍♂️"
                )
            } else {
                // Negotiate/Counter offer
                val counterRate = (expected * 0.95).toInt()
                _chatMessages.value = _chatMessages.value + ChatMessage(sender = "SYSTEM", text = "${booking.walkerName} declined ₹${bid.toInt()} but counter-offered ₹$counterRate.")
                // To keep user loop clean, let's auto-agree or let them re-bid.
                // In this simulated environment, let's say the counter-offer was accepted automatically in 3 seconds for seamless demo!
                delay(3000)
                _chatMessages.value = _chatMessages.value + ChatMessage(sender = "SYSTEM", text = "Adjusted bid to counter-offer ₹$counterRate. Booking ACCEPTED!")
                repository.updateBookingStatus(booking.id, "ACCEPTED")
                
                delay(1000)
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    sender = "WALKER", 
                    text = "Deal! Thanks for adjusting. Walking toward ${booking.meetupPoint} now. See you in a bit!"
                )
            }
        }
    }

    // Active walk simulation:
    // When ACCEPTED: Companion walks towards user (coordinates decrease to 0)
    // When ONGOING: Both walk together (distance increases, coordinates wiggle, seconds count)
    fun startWalkSimulation(booking: Booking, isAccepted: Boolean) {
        simulationJob?.cancel()
        _sosActive.value = false
        
        if (isAccepted) {
            // Initialize companion at starting offset
            _walkerOffsetLat.value = 0.05
            _walkerOffsetLng.value = -0.04
            _simSeconds.value = 0
            _simDistance.value = 0.0
        }

        simulationJob = viewModelScope.launch(Dispatchers.IO) {
            var secs = _simSeconds.value
            var dist = _simDistance.value
            var currentStatus = if (isAccepted) "ACCEPTED" else "ONGOING"

            while (true) {
                delay(1000)
                secs++
                _simSeconds.value = secs

                if (currentStatus == "ACCEPTED") {
                    // Reduce offset coordinates to simulate walking towards the user (0.0, 0.0)
                    val latOffset = _walkerOffsetLat.value
                    val lngOffset = _walkerOffsetLng.value
                    
                    _walkerOffsetLat.value = (latOffset - 0.005).coerceAtLeast(0.0)
                    _walkerOffsetLng.value = if (lngOffset < 0) (lngOffset + 0.005).coerceAtMost(0.0) else (lngOffset - 0.005).coerceAtLeast(0.0)

                    // If arrived, alert user
                    if (_walkerOffsetLat.value == 0.0 && _walkerOffsetLng.value == 0.0) {
                        currentStatus = "ARRIVED"
                        _chatMessages.value = _chatMessages.value + ChatMessage(
                            sender = "WALKER",
                            text = "I've arrived at your pickup spot! I'm standing nearby wearing a bright yellow badge. Let me know when you're ready to walk."
                        )
                        _chatMessages.value = _chatMessages.value + ChatMessage(
                            sender = "SYSTEM",
                            text = "${booking.walkerName} is waiting for you at ${booking.meetupPoint}."
                        )
                    }
                } else if (currentStatus == "ONGOING") {
                    // Simulate moving along a route together
                    dist += 0.008 + (Math.random() * 0.004) // walk progress
                    _simDistance.value = String.format("%.3f", dist).toDouble()

                    // Wiggle coordinates a bit to look alive on custom canvas
                    _walkerOffsetLat.value = Math.sin(secs.toDouble() / 5) * 0.02
                    _walkerOffsetLng.value = Math.cos(secs.toDouble() / 5) * 0.02

                    // Every 30 seconds, walking buddy strikes some conversation
                    if (secs % 25 == 0) {
                        triggerSimulatedCompanionConversation(booking.walkerName)
                    }
                }
            }
        }
    }

    // Start walking together (user manual button)
    fun startOngoingWalk(bookingId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateBookingStatus(bookingId, "ONGOING")
            _chatMessages.value = _chatMessages.value + ChatMessage(sender = "SYSTEM", text = "Walk started! Stay safe and enjoy.")
            _chatMessages.value = _chatMessages.value + ChatMessage(sender = "WALKER", text = "Let's start! Central Park is wonderful this time of day.")
            
            // Re-trigger simulation with status "ONGOING"
            val booking = activeBooking.value ?: return@launch
            startWalkSimulation(booking, isAccepted = false)
        }
    }

    // User chats in active walk
    fun sendMessage(text: String, walkerName: String) {
        if (text.isBlank()) return
        val userMsg = ChatMessage(sender = "USER", text = text)
        _chatMessages.value = _chatMessages.value + userMsg

        // Trigger smart automatic response from companion walk partner in 1.5 seconds!
        viewModelScope.launch {
            delay(1500)
            val response = generateCompanionResponse(text, walkerName)
            _chatMessages.value = _chatMessages.value + ChatMessage(sender = "WALKER", text = response)
        }
    }

    private fun generateCompanionResponse(userText: String, walkerName: String): String {
        val clean = userText.lowercase()
        return when {
            clean.contains("hello") || clean.contains("hi ") || clean.contains("hey") -> {
                "Hey! How's your day going? Perfect weather for our stroll!"
            }
            clean.contains("fast") || clean.contains("slow") || clean.contains("speed") || clean.contains("pace") -> {
                "Got it! Adjusting my pace now. I want this to be completely comfortable for you."
            }
            clean.contains("where") || clean.contains("park") || clean.contains("route") -> {
                "I know a really scenic tree-lined path just up ahead. Let's follow that!"
            }
            clean.contains("hobby") || clean.contains("free time") || clean.contains("study") || clean.contains("interest") -> {
                "I love exploring quiet corners of the city, reading non-fiction, and drinking strong chai. What about you?"
            }
            clean.contains("tired") || clean.contains("stop") || clean.contains("rest") -> {
                "Sure thing! Let's find a nice bench to sit and catch our breath. No rush at all."
            }
            clean.contains("thank") || clean.contains("nice") || clean.contains("cool") -> {
                "Absolutely! Honestly, walking alone gets so monotonous. I'm really glad we booked this walk."
            }
            else -> {
                val genericResponses = listOf(
                    "That's super interesting! Tell me more about it.",
                    "Ah, totally makes sense. Walking really clears up the mind for conversations like this.",
                    "Wow! I never thought about it that way. That's why walking in Diploma is awesome.",
                    "That reminds me of a scenic route I completed last week! Let's keep walking.",
                    "Haha, exactly! So, what do you usually do on weekends?"
                )
                genericResponses.random()
            }
        }
    }

    private fun triggerSimulatedCompanionConversation(walkerName: String) {
        val walkerTalks = listOf(
            "By the way, look at that majestic oak tree! Highly photogenic. Want me to snap a picture of you?",
            "How is the walking pace for you? Too fast, or just right?",
            "Did you know walking at this rate burns about 250 calories an hour? Good for fitness!",
            "I'm really enjoying this. It's so much better than sitting alone staring at a laptop screen.",
            "Ah, look over there! There's a small local book market on the corner. Should we walk by?"
        )
        _chatMessages.value = _chatMessages.value + ChatMessage(sender = "WALKER", text = walkerTalks.random())
    }

    // SOS Emergency Button Trigger
    fun triggerSOS() {
        _sosActive.value = true
        _chatMessages.value = _chatMessages.value + ChatMessage(
            sender = "SYSTEM",
            text = "⚠️ SOS ALERT ACTIVATED. Safety dispatch notified. Location coordinates streaming live to campus emergency services."
        )
    }

    fun dismissSOS() {
        _sosActive.value = false
        _chatMessages.value = _chatMessages.value + ChatMessage(
            sender = "SYSTEM",
            text = "SOS alert deactivated. Safety dispatch stood down."
        )
    }

    // End active walk and move to feedback screen
    fun endWalk(bookingId: Int) {
        simulationJob?.cancel()
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateBookingStatus(bookingId, "COMPLETED")
            viewModelScope.launch(Dispatchers.Main) {
                navigateTo(Screen.WalkCompleted(bookingId))
            }
        }
    }

    // Submit rating & reviews
    fun submitWalkFeedback(bookingId: Int, rating: Int, review: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.completeBooking(bookingId, rating, review)
            viewModelScope.launch(Dispatchers.Main) {
                navigateTo(Screen.Home)
                // Clear active states
                _simSeconds.value = 0
                _simDistance.value = 0.0
                _chatMessages.value = emptyList()
            }
        }
    }

    fun cancelActiveBooking(bookingId: Int) {
        simulationJob?.cancel()
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateBookingStatus(bookingId, "CANCELLED")
            viewModelScope.launch(Dispatchers.Main) {
                navigateTo(Screen.Home)
                _simSeconds.value = 0
                _simDistance.value = 0.0
                _chatMessages.value = emptyList()
            }
        }
    }

    // Profile updates
    fun updateProfile(name: String, phone: String, isWalker: Boolean, rate: Double, bio: String, tags: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = UserProfile(
                id = 1,
                name = name,
                phoneNumber = phone,
                isWalker = isWalker,
                walkerRate = rate,
                walkerBio = bio,
                walkerTags = tags
            )
            repository.saveUserProfile(updated)
        }
    }

    // ==========================================
    // DOUBLE-SIDED PLATFORM: BECOME A COMPANION
    // ==========================================

    private fun startCompanionInboundSimulator() {
        stopCompanionInboundSimulator()
        inboundRequestJob = viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                // Every 30-40 seconds, a random student "books" us for a walk!
                delay((20000 + Math.random() * 20000).toLong())
                
                // Only trigger if we aren't currently on a simulated walk
                if (_activeUserCompanionJob.value == null && _companionRequests.value.size < 3) {
                    val names = listOf("Rohan Verma", "Sneha Rao", "Aditya Dixit", "Meera Joshi", "Vikram Rathore")
                    val locations = listOf("Academic Block 3 Cafe", "Central Library Lawn", "Diploma Girls Hostel Gate", "Stadium Running Track")
                    val durations = listOf(20, 30, 45, 60)
                    val rates = listOf(100.0, 150.0, 180.0, 200.0)

                    val req = CompanionRequest(
                        requesterName = names.random(),
                        meetupPoint = locations.random(),
                        durationMinutes = durations.random(),
                        offeredPrice = rates.random(),
                        distance = String.format("%.1f", 0.3f + Math.random() * 0.8f).toFloat()
                    )

                    _companionRequests.value = _companionRequests.value + req
                }
            }
        }
    }

    private fun stopCompanionInboundSimulator() {
        inboundRequestJob?.cancel()
        companionSimulationJob?.cancel()
        _companionRequests.value = emptyList()
        _activeUserCompanionJob.value = null
    }

    fun acceptCompanionRequest(request: CompanionRequest) {
        // Clear matching list, accept this specific walk
        _companionRequests.value = emptyList()
        _activeUserCompanionJob.value = request
        _userCompanionSeconds.value = 0
        _userCompanionDistance.value = 0.0

        // Start local walk tracker
        companionSimulationJob?.cancel()
        companionSimulationJob = viewModelScope.launch(Dispatchers.IO) {
            var secs = 0
            var dist = 0.0
            while (true) {
                delay(1000)
                secs++
                _userCompanionSeconds.value = secs
                dist += 0.009 + (Math.random() * 0.003)
                _userCompanionDistance.value = String.format("%.3f", dist).toDouble()
            }
        }
    }

    fun declineCompanionRequest(requestId: String) {
        _companionRequests.value = _companionRequests.value.filter { it.id != requestId }
    }

    fun completeCompanionWalk() {
        companionSimulationJob?.cancel()
        val activeJob = _activeUserCompanionJob.value
        if (activeJob != null) {
            // Save walk to Booking history as companion
            viewModelScope.launch(Dispatchers.IO) {
                val booking = Booking(
                    walkerId = 999, // User themselves
                    walkerName = activeJob.requesterName + " (You walked them)",
                    meetupPoint = activeJob.meetupPoint,
                    destination = "Walk Circuit Completed",
                    status = "COMPLETED",
                    userPrice = activeJob.offeredPrice,
                    durationMinutes = activeJob.durationMinutes,
                    rating = (4..5).random(),
                    review = "Had an awesome time walking! Thanks for being an incredible companion."
                )
                repository.createBooking(booking)
            }
        }
        _activeUserCompanionJob.value = null
        _userCompanionSeconds.value = 0
        _userCompanionDistance.value = 0.0
    }
}

class ViewModelFactory(private val repository: WalkRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
