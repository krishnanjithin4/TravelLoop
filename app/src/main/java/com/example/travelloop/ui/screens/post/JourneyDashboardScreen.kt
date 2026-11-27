package com.example.travelloop.ui.screens.post

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.travelloop.domain.model.JourneyStatus
import com.example.travelloop.domain.model.Post
import com.example.travelloop.domain.model.RequestStatus
import com.example.travelloop.domain.model.UserProfile
import com.example.travelloop.ui.theme.*
import kotlinx.coroutines.launch

private val IOSBg = Color(0xFFF5F7FA)
private val IOSCardBg = Color(0xFFFFFFFF)
private val IOSNavy = Color(0xFF0B2D66)
private val IOSBlue = Color(0xFF007AFF)
private val IOSPrimaryText = Color(0xFF172B4D)
private val IOSSecondaryText = Color(0xFF667085)
private val IOSGreen = Color(0xFF22C55E)
private val IOSRed = Color(0xFFFF3B30)
private val IOSBorder = Color(0xFFE2E8F0)
private val IOSPaleBlue = Color(0xFFE5F1FF)
private val IOSPaleGreen = Color(0xE8E7F8ED)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JourneyDashboardScreen(
    journeyId: String,
    onNavigateBack: () -> Unit,
    viewModel: JourneyDashboardViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var selectedPassengerProfile by remember { mutableStateOf<UserProfile?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(journeyId) {
        viewModel.fetchJourney(journeyId)
    }

    if (selectedPassengerProfile != null) {
        ModalBottomSheet(
            onDismissRequest = { selectedPassengerProfile = null },
            containerColor = IOSBg,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            com.example.travelloop.ui.screens.profile.PublicProfileScreen(
                profile = selectedPassengerProfile!!,
                onNavigateBack = { selectedPassengerProfile = null }
            )
        }
    }

    Scaffold(
        topBar = {
            Surface(color = IOSCardBg, shadowElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = IOSBlue)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Manage Journey", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = IOSNavy)
                        Text("Journey Control Center", style = Typography.labelSmall, color = IOSSecondaryText)
                    }
                }
            }
        },
        containerColor = IOSBg
    ) { padding ->
        when (val s = state) {
            is JourneyDashboardState.Loading -> {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = IOSBlue)
                }
            }
            is JourneyDashboardState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = s.message, color = IOSRed, style = Typography.bodyMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { viewModel.fetchJourney(journeyId) }, colors = ButtonDefaults.buttonColors(containerColor = IOSBlue)) {
                            Text("Retry", color = Color.White)
                        }
                    }
                }
            }
            is JourneyDashboardState.Success -> {
                val journey = s.journey
                val post = s.post
                val requests = s.requests

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Section 1: Journey Summary Card
                    item {
                        IOSDashboardSummaryCard(post = post, journeyStatus = journey.status)
                    }

                    // Section 3 & 4: Active Journey Controls
                    item {
                        IOSJourneyControlsCard(
                            post = post,
                            journeyStatus = journey.status,
                            onStartJourney = { viewModel.updateStatus(journeyId, JourneyStatus.STARTED) },
                            onCompleteJourney = { viewModel.updateStatus(journeyId, JourneyStatus.COMPLETED) }
                        )
                    }

                    // Section 5: Passenger & Join Requests Management
                    item {
                        Text(text = "Passengers & Requests", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = IOSNavy)
                    }

                    if (requests.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = IOSCardBg),
                                border = androidx.compose.foundation.BorderStroke(1.dp, IOSBorder)
                            ) {
                                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                    Text(text = "No passenger requests yet for this ride.", color = IOSSecondaryText, style = Typography.bodyMedium)
                                }
                            }
                        }
                    } else {
                        items(requests) { req ->
                            IOSPassengerRequestCard(
                                request = req,
                                onApprove = { viewModel.updateRequestStatus(req.requestId, RequestStatus.ACCEPTED, journeyId) },
                                onDecline = { viewModel.updateRequestStatus(req.requestId, RequestStatus.DECLINED, journeyId) },
                                onPassengerClick = { senderId ->
                                    scope.launch {
                                        try {
                                            val entryPoint = dagger.hilt.android.EntryPointAccessors.fromApplication(
                                                context.applicationContext,
                                                com.example.travelloop.di.SupabaseEntryPoint::class.java
                                            )
                                            val postgrest = entryPoint.postgrest()
                                            val prof = postgrest.from("profiles").select {
                                                filter { eq("id", senderId) }
                                            }.decodeSingleOrNull<UserProfile>()
                                            if (prof != null) {
                                                selectedPassengerProfile = prof
                                            }
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// Section 1: Journey Summary Card
@Composable
fun IOSDashboardSummaryCard(post: Post, journeyStatus: JourneyStatus) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = IOSCardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, IOSBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = when (journeyStatus) {
                        JourneyStatus.STARTED -> IOSPaleGreen
                        JourneyStatus.COMPLETED -> IOSPaleBlue
                        JourneyStatus.CANCELLED -> Color(0xFFFFE5E5)
                        else -> IOSPaleBlue
                    },
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text(
                        text = when (journeyStatus) {
                            JourneyStatus.STARTED -> "In Progress"
                            JourneyStatus.COMPLETED -> "Completed"
                            JourneyStatus.CANCELLED -> "Cancelled"
                            else -> "Scheduled"
                        },
                        style = Typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when (journeyStatus) {
                            JourneyStatus.STARTED -> IOSGreen
                            JourneyStatus.COMPLETED -> IOSBlue
                            JourneyStatus.CANCELLED -> IOSRed
                            else -> IOSBlue
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = IOSSecondaryText, modifier = Modifier.size(14.dp))
                    Text(text = post.scheduledTime ?: "Today", style = Typography.bodySmall, color = IOSSecondaryText, fontWeight = FontWeight.Medium)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Route Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = post.origin?.split(",")?.firstOrNull()?.trim() ?: "Origin",
                    style = Typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = IOSPrimaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = IOSBlue, modifier = Modifier.padding(horizontal = 8.dp).size(18.dp))
                Text(
                    text = post.destination?.split(",")?.firstOrNull()?.trim() ?: "Destination",
                    style = Typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = IOSPrimaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = IOSBorder)
            Spacer(modifier = Modifier.height(14.dp))

            // Stats Badges Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.EventSeat, contentDescription = null, tint = IOSGreen, modifier = Modifier.size(16.dp))
                    Text(text = "${post.seatsAvailable ?: 0} seats left", style = Typography.bodySmall, color = IOSSecondaryText, fontWeight = FontWeight.Medium)
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = IOSNavy, modifier = Modifier.size(16.dp))
                    Text(text = post.vehicleModel ?: "Car", style = Typography.bodySmall, color = IOSSecondaryText, fontWeight = FontWeight.Medium)
                }

                Text(
                    text = if (post.contributionAmount != null) "OMR ${post.contributionAmount}" else "OMR 0.0",
                    style = Typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = IOSNavy
                )
            }
        }
    }
}

// Section 3 & 4: Active Journey Controls Card
@Composable
fun IOSJourneyControlsCard(
    post: Post,
    journeyStatus: JourneyStatus,
    onStartJourney: () -> Unit,
    onCompleteJourney: () -> Unit
) {
    val context = LocalContext.current
    var showStartConfirm by remember { mutableStateOf(false) }
    var showCompleteConfirm by remember { mutableStateOf(false) }

    if (showStartConfirm) {
        AlertDialog(
            onDismissRequest = { showStartConfirm = false },
            title = { Text("Start Journey?") },
            text = { Text("Are you ready to start this ride now? Active tracking and navigation controls will be enabled.") },
            confirmButton = {
                Button(
                    onClick = {
                        showStartConfirm = false
                        onStartJourney()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IOSBlue)
                ) {
                    Text("Start Ride", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showCompleteConfirm) {
        AlertDialog(
            onDismissRequest = { showCompleteConfirm = false },
            title = { Text("Complete Journey?") },
            text = { Text("Has this ride arrived at its destination?") },
            confirmButton = {
                Button(
                    onClick = {
                        showCompleteConfirm = false
                        onCompleteJourney()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IOSGreen)
                ) {
                    Text("Complete Ride", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCompleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = IOSCardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, IOSBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "Ride Actions", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = IOSNavy)
            Spacer(modifier = Modifier.height(12.dp))

            when (journeyStatus) {
                JourneyStatus.SCHEDULED -> {
                    Button(
                        onClick = { showStartConfirm = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IOSBlue)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Start Journey", color = Color.White, fontWeight = FontWeight.Bold, style = Typography.bodyMedium)
                    }
                }
                JourneyStatus.COMPLETED -> {
                    Surface(color = IOSPaleGreen, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = IOSGreen, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("This journey has been completed successfully.", color = IOSGreen, fontWeight = FontWeight.Bold, style = Typography.bodyMedium)
                        }
                    }
                }
                JourneyStatus.CANCELLED -> {
                    Surface(color = Color(0xFFFFE5E5), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Cancel, contentDescription = null, tint = IOSRed, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("This journey has been cancelled.", color = IOSRed, fontWeight = FontWeight.Bold, style = Typography.bodyMedium)
                        }
                    }
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Navigation Button
                            OutlinedButton(
                                onClick = {
                                    val startLat = post.travelDetails?.originLat
                                    val startLng = post.travelDetails?.originLng
                                    val destLat = post.travelDetails?.destLat
                                    val destLng = post.travelDetails?.destLng

                                    val originParam = if (startLat != null && startLng != null) "$startLat,$startLng" else Uri.encode(post.origin ?: "")
                                    val destParam = if (destLat != null && destLng != null) "$destLat,$destLng" else Uri.encode(post.destination ?: "")
                                    
                                    val mapsUrl = "https://www.google.com/maps/dir/?api=1&origin=$originParam&destination=$destParam"
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(mapsUrl)).apply {
                                        setPackage("com.google.android.apps.maps")
                                    }
                                    try {
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(mapsUrl))
                                        context.startActivity(browserIntent)
                                    }
                                },
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, IOSBlue),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Icon(Icons.Default.Navigation, contentDescription = null, tint = IOSBlue, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Navigation", color = IOSBlue, fontWeight = FontWeight.Bold, style = Typography.bodyMedium)
                            }

                            // Share Button
                            OutlinedButton(
                                onClick = {
                                    val shareText = "I am currently on my way! Trip: ${post.origin ?: "Origin"} → ${post.destination ?: "Destination"} on TravelLoop."
                                    val sendIntent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                        type = "text/plain"
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Ride Updates"))
                                },
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, IOSNavy),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = IOSNavy, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share", color = IOSNavy, fontWeight = FontWeight.Bold, style = Typography.bodyMedium)
                            }
                        }

                        // Complete Button
                        Button(
                            onClick = { showCompleteConfirm = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IOSGreen)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Complete Journey", color = Color.White, fontWeight = FontWeight.Bold, style = Typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

// Section 5: Passenger & Join Request Item Card
@Composable
fun IOSPassengerRequestCard(
    request: PassengerRequestInfo,
    onApprove: () -> Unit,
    onDecline: () -> Unit,
    onPassengerClick: (String) -> Unit = {}
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPassengerClick(request.senderId) },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = IOSCardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, IOSBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = CircleShape,
                    color = IOSPaleBlue
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = request.passengerName.take(1), style = Typography.titleMedium, color = IOSBlue, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(text = request.passengerName, style = Typography.bodyLarge, fontWeight = FontWeight.Bold, color = IOSPrimaryText)
                    Text(text = "${request.seatsRequested} seat(s) requested", style = Typography.bodySmall, color = IOSSecondaryText)
                }

                Surface(
                    color = when (request.status) {
                        RequestStatus.ACCEPTED -> IOSPaleGreen
                        RequestStatus.DECLINED -> Color(0xFFFFE5E5)
                        else -> IOSPaleBlue
                    },
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text(
                        text = request.status.name,
                        style = Typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when (request.status) {
                            RequestStatus.ACCEPTED -> IOSGreen
                            RequestStatus.DECLINED -> IOSRed
                            else -> IOSBlue
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (!request.message.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(color = IOSBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(text = "\"${request.message}\"", style = Typography.bodySmall, color = IOSSecondaryText, modifier = Modifier.padding(10.dp))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (request.status == RequestStatus.PENDING) {
                    // Approve Button
                    Button(
                        onClick = onApprove,
                        modifier = Modifier.weight(1f).height(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IOSGreen),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Approve", color = Color.White, fontWeight = FontWeight.Bold, style = Typography.bodySmall)
                    }

                    // Decline Button
                    OutlinedButton(
                        onClick = onDecline,
                        modifier = Modifier.weight(1f).height(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, IOSRed),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = IOSRed, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Decline", color = IOSRed, fontWeight = FontWeight.Bold, style = Typography.bodySmall)
                    }
                }

                // Call Button
                OutlinedButton(
                    onClick = {
                        val phone = request.passengerPhone ?: "99887766"
                        val intent = Intent(Intent.ACTION_DIAL).apply {
                            data = Uri.parse("tel:$phone")
                        }
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f).height(38.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, IOSBlue),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    Icon(Icons.Default.Phone, contentDescription = null, tint = IOSBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Call", color = IOSBlue, fontWeight = FontWeight.Bold, style = Typography.bodySmall)
                }

                // WhatsApp Button
                Button(
                    onClick = {
                        val rawPhone = request.passengerPhone ?: "96899887766"
                        val cleanPhone = rawPhone.replace("[^0-9]".toRegex(), "")
                        val message = "Hello ${request.passengerName}! Regarding your request for my journey on TravelLoop."
                        val encodedMessage = Uri.encode(message)
                        val whatsappUrl = if (cleanPhone.isNotBlank()) {
                            "https://api.whatsapp.com/send?phone=$cleanPhone&text=$encodedMessage"
                        } else {
                            "https://api.whatsapp.com/send?text=$encodedMessage"
                        }
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(whatsappUrl))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f).height(38.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IOSGreen),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    Text("WhatsApp", color = Color.White, fontWeight = FontWeight.Bold, style = Typography.bodySmall)
                }
            }
        }
    }
}
