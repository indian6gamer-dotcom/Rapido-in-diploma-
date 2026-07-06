package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Booking
import com.example.data.Walker
import com.example.ui.MainViewModel
import com.example.ui.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val walkers by viewModel.walkers.collectAsState()
    val activeBooking by viewModel.activeBooking.collectAsState()
    val pickup by viewModel.pickupLocation.collectAsState()
    val destination by viewModel.destinationLocation.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "R",
                                fontWeight = FontWeight.Black,
                                fontSize = 20.sp,
                                color = Color.Black
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "RAPIDO IN DIPLOMA",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 1.5.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                            )
                            Text(
                                text = "Walk Buddy",
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.offset(y = (-2).dp)
                            )
                        }
                    }
                },
                actions = {
                    // History Button
                    IconButton(
                        onClick = { viewModel.navigateTo(Screen.History) },
                        modifier = Modifier.testTag("nav_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = "Walk logs",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    // Profile Setup Button
                    IconButton(
                        onClick = { viewModel.navigateTo(Screen.Profile) },
                        modifier = Modifier.testTag("nav_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = "Profile",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            RapidoNavigationBar(
                currentScreen = Screen.Home,
                viewModel = viewModel
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Double Sided active notification banner
            if (userProfile?.isWalker == true) {
                item {
                    CompanionInboundRequestsBanner(viewModel)
                }
            }

            // 2. Active walk restoration banner
            activeBooking?.let { booking ->
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.navigateTo(Screen.ActiveWalk(booking.id)) }
                            .testTag("active_walk_banner"),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DirectionsRun,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Active Walk: ${booking.walkerName}",
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "Status: ${booking.status} • Tap to view tracker",
                                        fontSize = 12.sp,
                                        color = Color.Black.copy(alpha = 0.7f)
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.ArrowForward,
                                contentDescription = null,
                                tint = Color.Black
                            )
                        }
                    }
                }
            }

            // 3. Meetup Booking Form
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(2.dp, if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primary else Color.Black)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "WHERE DO YOU WANT TO WALK?",
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primary else Color.Black,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        // Pickup location input row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSystemInDarkTheme()) Color(0xFF1E1E22) else Color(0xFFF8FAFC),
                                    RoundedCornerShape(16.dp)
                                )
                                .border(
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF30D158))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedTextField(
                                value = pickup,
                                onValueChange = { viewModel.pickupLocation.value = it },
                                placeholder = { Text("Meetup Spot", fontSize = 14.sp) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pickup_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                    disabledBorderColor = Color.Transparent,
                                    errorBorderColor = Color.Transparent
                                ),
                                singleLine = true
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Destination/Route input row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    MaterialTheme.colorScheme.surface,
                                    RoundedCornerShape(16.dp)
                                )
                                .border(
                                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF453A))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedTextField(
                                value = destination,
                                onValueChange = { viewModel.destinationLocation.value = it },
                                placeholder = { Text("Where do you want to walk?", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("destination_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                    disabledBorderColor = Color.Transparent,
                                    errorBorderColor = Color.Transparent
                                ),
                                singleLine = true
                            )
                        }
                    }
                }
            }

            // 4. Custom Vector Campus Map (Aesthetic + Working simulation)
            item {
                Text(
                    text = "Nearby Companions (Campus Map)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                ) {
                    CampusVectorMap(walkers = walkers)
                }
            }

            // 5. Walking Companions List Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Available Companions Nearby",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${walkers.filter { it.isAvailable }.size} online",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // 6. Available Buddies List
            items(walkers.filter { it.isAvailable }) { companion ->
                WalkerRowItem(
                    walker = companion,
                    onSelect = {
                        viewModel.selectWalker(companion)
                        viewModel.navigateTo(Screen.WalkerDetail(companion.id))
                    }
                )
            }

            if (walkers.filter { it.isAvailable }.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "Seeding and searching companions...",
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// Campus Map drawn completely inside Jetpack Compose using Canvas
@Composable
fun CampusVectorMap(walkers: List<Walker>) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAnimation by infiniteTransition.animateFloat(
        initialValue = 4f,
        targetValue = 15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseRadius"
    )

    val isDark = isSystemInDarkTheme()
    val canvasColor = if (isDark) Color(0xFF161618) else Color(0xFFE5E7EB)
    val gridColor = if (isDark) Color(0xFF2C2C2E) else Color(0xFFD1D5DB)
    val userColor = MaterialTheme.colorScheme.primary

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasColor)
    ) {
        val w = size.width
        val h = size.height

        // Draw dot grid pattern from Design HTML
        val dotRadius = 1.5.dp.toPx()
        val spacing = 20.dp.toPx()
        val cols = (w / spacing).toInt() + 1
        val rows = (h / spacing).toInt() + 1
        for (col in 0..cols) {
            for (row in 0..rows) {
                drawCircle(
                    color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.15f),
                    radius = dotRadius,
                    center = Offset(col * spacing, row * spacing)
                )
            }
        }

        // Draw street grids (High-contrast grid lines)
        // Horizontal Streets
        drawLine(gridColor, Offset(0f, h * 0.25f), Offset(w, h * 0.25f), strokeWidth = 8f)
        drawLine(gridColor, Offset(0f, h * 0.55f), Offset(w, h * 0.55f), strokeWidth = 14f)
        drawLine(gridColor, Offset(0f, h * 0.85f), Offset(w, h * 0.85f), strokeWidth = 6f)

        // Vertical Streets
        drawLine(gridColor, Offset(w * 0.2f, 0f), Offset(w * 0.2f, h), strokeWidth = 10f)
        drawLine(gridColor, Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), strokeWidth = 16f)
        drawLine(gridColor, Offset(w * 0.8f, 0f), Offset(w * 0.8f, h), strokeWidth = 8f)

        // Draw a central Roundabout / Park area
        drawCircle(
            color = gridColor.copy(alpha = 0.3f),
            radius = 35.dp.toPx(),
            center = Offset(w * 0.5f, h * 0.55f)
        )
        drawCircle(
            color = gridColor,
            radius = 35.dp.toPx(),
            center = Offset(w * 0.5f, h * 0.55f),
            style = Stroke(width = 3f)
        )

        // Pulsing radar for User Location (Center point)
        val userCenter = Offset(w * 0.5f, h * 0.55f)
        drawCircle(
            color = userColor.copy(alpha = (1.0f - (pulseAnimation / 15f)).coerceIn(0f, 0.5f)),
            radius = pulseAnimation.dp.toPx(),
            center = userCenter
        )
        drawCircle(
            color = userColor,
            radius = 6.dp.toPx(),
            center = userCenter
        )
        drawCircle(
            color = Color.Black,
            radius = 2.dp.toPx(),
            center = userCenter
        )

        // Draw Walker Pins
        walkers.forEach { walker ->
            if (walker.isAvailable) {
                // Calculate walker placement based on lat/lng offsets in entity
                val x = w * 0.5f + (walker.currentLng * w).toFloat()
                val y = h * 0.55f + (walker.currentLat * h).toFloat()
                val pinLoc = Offset(x, y)

                // Draw connecting dashed line path to user for high visual interaction!
                drawLine(
                    color = Color(android.graphics.Color.parseColor(walker.avatarColorHex)).copy(alpha = 0.5f),
                    start = userCenter,
                    end = pinLoc,
                    strokeWidth = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                )

                // Outer Ring
                drawCircle(
                    color = Color.Black,
                    radius = 9.dp.toPx(),
                    center = pinLoc
                )

                // Walker Pin Color
                drawCircle(
                    color = Color(android.graphics.Color.parseColor(walker.avatarColorHex)),
                    radius = 7.dp.toPx(),
                    center = pinLoc
                )

                // Inner Dot representing walker direction
                drawCircle(
                    color = Color.Black,
                    radius = 2.5.dp.toPx(),
                    center = pinLoc
                )
            }
        }
    }
}

@Composable
fun WalkerRowItem(
    walker: Walker,
    onSelect: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
            .testTag("walker_card_${walker.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // High-contrast avatar
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color(android.graphics.Color.parseColor(walker.avatarColorHex))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = walker.name.split(" ").map { it.first() }.joinToString(""),
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = walker.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "₹${walker.expectedRate.toInt()}/hr",
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Rating",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${walker.rating}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "•  ${walker.trips} walks done",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Short preview tags
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    walker.getTagList().take(2).forEach { tag ->
                        Box(
                            modifier = Modifier
                                .background(
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = tag,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    }
}

// Double Sided Companion Request alert card banner
@Composable
fun CompanionInboundRequestsBanner(viewModel: MainViewModel) {
    val requests by viewModel.companionRequests.collectAsState()
    val activeJob by viewModel.activeUserCompanionJob.collectAsState()
    val seconds by viewModel.userCompanionSeconds.collectAsState()
    val distance by viewModel.userCompanionDistance.collectAsState()

    if (activeJob != null) {
        // Render ongoing walk simulation where the user is the companion!
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.DirectionsWalk,
                            contentDescription = null,
                            tint = Color.Black
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ONGOING JOB: Walking ${activeJob?.requesterName}",
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            fontSize = 14.sp
                        )
                    }
                    val minutesElapsed = seconds / 60
                    val secondsRemainder = seconds % 60
                    Text(
                        text = String.format("%02d:%02d", minutesElapsed, secondsRemainder),
                        fontWeight = FontWeight.Black,
                        color = Color.Black,
                        fontSize = 14.sp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Meetup: ${activeJob?.meetupPoint}",
                        fontSize = 12.sp,
                        color = Color.Black.copy(alpha = 0.8f)
                    )
                    Text(
                        text = "${distance} km • ₹${activeJob?.offeredPrice?.toInt()}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.Black
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.completeCompanionWalk() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Black),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .testTag("complete_job_button")
                ) {
                    Text("Complete & Collect Fee", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    } else if (requests.isNotEmpty()) {
        val currentReq = requests.first()
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color.Black
            ),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🚶‍♂️ NEW WALK REQUEST RECEIVED!",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "₹${currentReq.offeredPrice.toInt()}/hr",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${currentReq.requesterName} wants to walk for ${currentReq.durationMinutes} mins starting at ${currentReq.meetupPoint}.",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.declineCompanionRequest(currentReq.id) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .testTag("decline_job_button"),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                    ) {
                        Text("Decline", fontSize = 12.sp)
                    }
                    Button(
                        onClick = { viewModel.acceptCompanionRequest(currentReq) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1.5f)
                            .height(36.dp)
                            .testTag("accept_job_button")
                    ) {
                        Text("Accept Job", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
