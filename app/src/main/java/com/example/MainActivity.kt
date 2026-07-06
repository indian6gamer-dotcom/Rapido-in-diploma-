package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.data.AppDatabase
import com.example.data.WalkRepository
import com.example.ui.MainViewModel
import com.example.ui.Screen
import com.example.ui.ViewModelFactory
import com.example.ui.screens.ActiveWalkScreen
import com.example.ui.screens.BuddyDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.WalkCompletedScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ProfileSetupScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Local Persistence: Room DB and Repository
        val database = AppDatabase.getDatabase(applicationContext, lifecycleScope)
        val repository = WalkRepository(database)
        
        // Setup ViewModel with factory Constructor Injection
        val factory = ViewModelFactory(repository)
        val viewModel = ViewModelProvider(this, factory)[MainViewModel::class.java]

        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val currentScreen by viewModel.currentScreen.collectAsState()

                    // Dynamic State-Driven Screen Router (Zero Navigation overhead)
                    when (val screen = currentScreen) {
                        is Screen.Home -> {
                            HomeScreen(viewModel = viewModel)
                        }
                        is Screen.WalkerDetail -> {
                            BuddyDetailScreen(walkerId = screen.walkerId, viewModel = viewModel)
                        }
                        is Screen.Bidding -> {
                            // Detail Screen contains the full bidding negotiator
                            BuddyDetailScreen(walkerId = screen.walkerId, viewModel = viewModel)
                        }
                        is Screen.Matching -> {
                            ActiveWalkScreen(bookingId = screen.bookingId, viewModel = viewModel)
                        }
                        is Screen.ActiveWalk -> {
                            ActiveWalkScreen(bookingId = screen.bookingId, viewModel = viewModel)
                        }
                        is Screen.WalkCompleted -> {
                            WalkCompletedScreen(bookingId = screen.bookingId, viewModel = viewModel)
                        }
                        is Screen.History -> {
                            HistoryScreen(viewModel = viewModel)
                        }
                        is Screen.Profile -> {
                            ProfileSetupScreen(viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
}
