package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Booking
import com.example.data.Walker
import com.example.ui.ChatMessage
import com.example.ui.MainViewModel
import kotlinx.coroutines.launch

@Composable
fun ActiveWalkScreen(
    bookingId: Int,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val bookings by viewModel.bookings.collectAsState()
    val booking = bookings.find { it.id == bookingId }
    val walkers by viewModel.walkers.collectAsState()
    val sosActive by viewModel.sosActive.collectAsState()

    if (booking == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Booking session not found.")
        }
        return
    }

    // Identify companion walker
    val walker = walkers.find { it.id == booking.walkerId }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when (booking.status) {
            "PENDING" -> {
                MatchingLayout(booking = booking, viewModel = viewModel)
            }
            "ACCEPTED", "ONGOING" -> {
                LiveSessionLayout(
                    booking = booking,
                    walker = walker,
                    viewModel = viewModel
                )
            }
            else -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Walk status: ${booking.status}")
                        Button(onClick = { viewModel.navigateTo(com.example.ui.Screen.Home) }) {
                            Text("Go Home")
                        }
                    }
                }
            }
        }

        // SOS Overlay Modal
        AnimatedVisibility(
            visible = sosActive,
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut() + slideOutVertically()
        ) {
            SOSAlertOverlay(onDismiss = { viewModel.dismissSOS() })
        }
    }
}

// 1. PENDING MATCHING SCREEN
@Composable
fun MatchingLayout(
    booking: Booking,
    viewModel: MainViewModel
) {
    val infiniteTransition = rememberInfiniteTransition(label = "matching_radar")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 2.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_scale"
    )
    val opacity by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_opacity"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Negotiating Walking Deal...",
            fontWeight = FontWeight.Black,
            fontSize = 22.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Offering ₹${booking.userPrice.toInt()}/hr to ${booking.walkerName}",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 4.dp, bottom = 48.dp)
        )

        // Pulsing Radar Core
        Box(
            modifier = Modifier
                .size(200.dp)
                .testTag("radar_pulse_box"),
            contentAlignment = Alignment.Center
        ) {
            // Echo Rings
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = opacity))
                    .align(Alignment.Center)
            )
            // Hard Core
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DirectionsWalk,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(42.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(48.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Meetup Location",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
                Text(
                    text = booking.meetupPoint,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Expected walker response time is under 1 minute.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }

        Spacer(modifier = Modifier.height(36.dp))

        OutlinedButton(
            onClick = { viewModel.cancelActiveBooking(booking.id) },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("cancel_booking_button")
        ) {
            Text("CANCEL OFFER", fontWeight = FontWeight.Bold)
        }
    }
}

// 2. LIVE ACTIVE WALK HUD LAYOUT
@Composable
fun LiveSessionLayout(
    booking: Booking,
    walker: Walker?,
    viewModel: MainViewModel
) {
    val seconds by viewModel.simSeconds.collectAsState()
    val distance by viewModel.simDistance.collectAsState()
    val walkerLat by viewModel.walkerOffsetLat.collectAsState()
    val walkerLng by viewModel.walkerOffsetLng.collectAsState()
    val messages by viewModel.chatMessages.collectAsState()

    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var chatText by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current

    // Calculate billing dynamically based on elapsed time ratio of hourly fee
    val earned = (booking.userPrice * (seconds.toDouble() / 3600.0)).coerceAtLeast(10.0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Map HUD Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.2f)
                .background(Color.DarkGray)
        ) {
            LiveSessionMap(
                walkerLat = walkerLat,
                walkerLng = walkerLng,
                status = booking.status,
                walkerColorHex = walker?.avatarColorHex ?: "#FFFFD100"
            )

            // Live status HUD chip floating on Map
            Card(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.85f)),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (booking.status == "ONGOING") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (booking.status == "ACCEPTED") "Buddy arriving at meetup point..." else "Walk in session...",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Floating SOS trigger
            IconButton(
                onClick = { viewModel.triggerSOS() },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
                    .testTag("sos_trigger_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "SOS EMERGENCY",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Live stats counter drawer (Middle Section)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "TIME ELAPSED",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        fontWeight = FontWeight.Bold
                    )
                    val minutes = seconds / 60
                    val remainingSecs = seconds % 60
                    Text(
                        text = String.format("%02d:%02d", minutes, remainingSecs),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Divider(
                    modifier = Modifier
                        .height(30.dp)
                        .width(1.dp),
                    color = MaterialTheme.colorScheme.outline
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "DISTANCE WALKED",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${distance} km",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Divider(
                    modifier = Modifier
                        .height(30.dp)
                        .width(1.dp),
                    color = MaterialTheme.colorScheme.outline
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "CURRENT COST",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "₹${earned.toInt()}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Action Buttons: Either "Start Walking" (if accepted but not ongoing) OR "End Walk"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (booking.status == "ACCEPTED") {
                Button(
                    onClick = { viewModel.startOngoingWalk(booking.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.Black),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1.5f)
                        .height(44.dp)
                        .testTag("start_ongoing_walk_button")
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("WE HAVE MET: START WALK", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            } else {
                Button(
                    onClick = { viewModel.endWalk(booking.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(44.dp)
                        .testTag("end_walk_session_button")
                ) {
                    Icon(imageVector = Icons.Default.Stop, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("END WALK & PAY", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            // Cancel button allows cancellation only before walk is in session
            if (booking.status == "ACCEPTED") {
                OutlinedButton(
                    onClick = { viewModel.cancelActiveBooking(booking.id) },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(0.8f)
                        .height(44.dp)
                        .testTag("cancel_accepted_button")
                ) {
                    Text("CANCEL", color = MaterialTheme.colorScheme.onBackground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Live Chat window with walking buddy (Bottom section)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.5f)
                .padding(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Message,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Chat with ${walker?.name ?: "Walking Buddy"}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Scrollable Chat Message List
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages) { message ->
                        ChatBubble(message = message)
                    }
                }

                // Auto-scroll list when new messages arrive
                LaunchedEffect(messages.size) {
                    if (messages.isNotEmpty()) {
                        coroutineScope.launch {
                            listState.animateScrollToItem(messages.size - 1)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Chat Input box
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = chatText,
                        onValueChange = { chatText = it },
                        placeholder = { Text("Ask or tell something...", fontSize = 13.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("chat_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp)
                    )

                    IconButton(
                        onClick = {
                            if (chatText.isNotBlank()) {
                                viewModel.sendMessage(chatText, walker?.name ?: "Walking Buddy")
                                chatText = ""
                                keyboardController?.hide()
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .testTag("send_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Send",
                            tint = Color.Black,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

// Map HUD drawn using custom Canvas coordinate wiggles
@Composable
fun LiveSessionMap(
    walkerLat: Double,
    walkerLng: Double,
    status: String,
    walkerColorHex: String
) {
    val canvasBg = Color(0xFF131315)
    val roadColor = Color(0xFF28282D)
    val userColor = MaterialTheme.colorScheme.primary
    val walkerColor = Color(android.graphics.Color.parseColor(walkerColorHex))

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
    ) {
        val w = size.width
        val h = size.height

        // Draw street circuits
        drawLine(roadColor, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 35f)
        drawLine(roadColor, Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), strokeWidth = 35f)
        drawLine(roadColor, Offset(0f, h * 0.15f), Offset(w, h * 0.85f), strokeWidth = 15f)

        // Center Point representing User (fixed blue/yellow locator)
        val userLoc = Offset(w * 0.5f, h * 0.5f)
        drawCircle(userColor.copy(alpha = 0.25f), radius = 18.dp.toPx(), center = userLoc)
        drawCircle(userColor, radius = 6.dp.toPx(), center = userLoc)
        drawCircle(Color.Black, radius = 2.dp.toPx(), center = userLoc)

        // Companion Walker Point
        val walkerLoc = if (status == "ACCEPTED") {
            // Approaching user location based on coordinates reducing to (0,0)
            Offset(
                (w * 0.5f + (walkerLng * w)).toFloat(),
                (h * 0.5f + (walkerLat * h)).toFloat()
            )
        } else {
            // Walking together wiggles nearby
            Offset(
                (w * 0.51f + (walkerLng * w)).toFloat(),
                (h * 0.49f + (walkerLat * h)).toFloat()
            )
        }

        // Connection line
        drawLine(
            color = if (status == "ACCEPTED") Color.Gray else userColor.copy(alpha = 0.8f),
            start = userLoc,
            end = walkerLoc,
            strokeWidth = 4f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 10f), 0f)
        )

        // Walker Avatar Node
        drawCircle(Color.Black, radius = 10.dp.toPx(), center = walkerLoc)
        drawCircle(walkerColor, radius = 8.dp.toPx(), center = walkerLoc)
    }
}

// Chat bubble style matching who sent the text
@Composable
fun ChatBubble(message: ChatMessage) {
    val isUser = message.sender == "USER"
    val isSystem = message.sender == "SYSTEM"

    if (isSystem) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = message.text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
        ) {
            Card(
                shape = RoundedCornerShape(
                    topStart = 12.dp,
                    topEnd = 12.dp,
                    bottomStart = if (isUser) 12.dp else 2.dp,
                    bottomEnd = if (isUser) 2.dp else 12.dp
                ),
                colors = CardDefaults.cardColors(
                    containerColor = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                ),
                modifier = Modifier.widthIn(max = 240.dp)
            ) {
                Text(
                    text = message.text,
                    modifier = Modifier.padding(10.dp),
                    fontSize = 13.sp,
                    color = if (isUser) Color.Black else MaterialTheme.colorScheme.onSurface,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

// 3. SOS EMERGENCY SCREEN OVERLAY
@Composable
fun SOSAlertOverlay(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.95f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF3526)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(54.dp)
                )
            }

            Text(
                text = "SOS EMERGENCY MODE ACTIVE",
                fontWeight = FontWeight.Black,
                fontSize = 20.sp,
                color = Color.White,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Text(
                text = "Campus safety dispatchers have been alerted and are tracing your exact coordinate path in real-time.",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = 20.sp
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1F)),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "EMERGENCY ACTIONS",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Call Campus Guard Dispatch", color = Color.White, fontSize = 14.sp)
                        Button(
                            onClick = {},
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF3526)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text("CALL NOW", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = { onDismiss() },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("dismiss_sos_button")
            ) {
                Text("DISMISS ALERT (I am Safe)", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }
    }
}
