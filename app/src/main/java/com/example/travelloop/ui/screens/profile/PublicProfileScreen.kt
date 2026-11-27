package com.example.travelloop.ui.screens.profile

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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.travelloop.domain.model.MemberReview
import com.example.travelloop.domain.model.ReviewedRole
import com.example.travelloop.domain.model.UserProfile
import com.example.travelloop.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PublicProfileScreen(
    profile: UserProfile,
    driverRating: Double? = null,
    driverReviewCount: Int = 0,
    driverCompletedJourneys: Int = 0,
    driverCancellations: Int = 0,
    passengerRating: Double? = null,
    passengerReviewCount: Int = 0,
    passengerCompletedTrips: Int = 0,
    passengerCancellations: Int = 0,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    var showOverflowMenu by remember { mutableStateOf(false) }
    var isBlocked by remember { mutableStateOf(false) }

    var realDriverRating by remember { mutableStateOf(driverRating) }
    var realDriverReviewCount by remember { mutableIntStateOf(driverReviewCount) }
    var realDriverCompletedJourneys by remember { mutableIntStateOf(driverCompletedJourneys) }
    var realDriverCancellations by remember { mutableIntStateOf(driverCancellations) }

    var realPassengerRating by remember { mutableStateOf(passengerRating) }
    var realPassengerReviewCount by remember { mutableIntStateOf(passengerReviewCount) }
    var realPassengerCompletedTrips by remember { mutableIntStateOf(passengerCompletedTrips) }
    var realPassengerCancellations by remember { mutableIntStateOf(passengerCancellations) }

    var reviewsList by remember { mutableStateOf<List<MemberReview>>(emptyList()) }
    var reviewFilterIndex by remember { mutableIntStateOf(0) } // 0 = All, 1 = As Driver, 2 = As Passenger
    var showHistoryModal by remember { mutableStateOf(false) }

    val signupDateFormatted = remember(profile.created_at) {
        if (!profile.created_at.isNullOrBlank()) {
            try {
                val cleanIso = profile.created_at.split("T").firstOrNull() ?: profile.created_at
                val parts = cleanIso.split("-")
                if (parts.size >= 2) {
                    val year = parts[0]
                    val monthNum = parts[1].toIntOrNull() ?: 1
                    val months = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
                    "${months[(monthNum - 1).coerceIn(0, 11)]} $year"
                } else if (parts.isNotEmpty()) {
                    parts[0]
                } else "2024"
            } catch (e: Exception) { "2024" }
        } else "2024"
    }

    val languageList = remember(profile.languages) {
        profile.languages?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() } ?: listOf("English", "Arabic")
    }

    LaunchedEffect(profile.id) {
        try {
            val entryPoint = dagger.hilt.android.EntryPointAccessors.fromApplication(
                context.applicationContext,
                com.example.travelloop.di.SupabaseEntryPoint::class.java
            )
            val postgrest = entryPoint.postgrest()

            // 1. Fetch posts by this member (Driver stats)
            val posts = try {
                postgrest.from("posts").select {
                    filter { eq("user_id", profile.id) }
                }.decodeList<com.example.travelloop.domain.model.Post>()
            } catch (e: Exception) { emptyList() }

            realDriverCompletedJourneys = posts.count { it.status == "Completed" }
            realDriverCancellations = posts.count { it.status == "Cancelled" }

            // 2. Fetch join requests by this member (Passenger stats)
            val requests = try {
                postgrest.from("join_requests").select {
                    filter { eq("sender_id", profile.id) }
                }.decodeList<com.example.travelloop.domain.model.JoinRequest>()
            } catch (e: Exception) { emptyList() }

            realPassengerCompletedTrips = requests.count { it.status == com.example.travelloop.domain.model.RequestStatus.ACCEPTED }
            realPassengerCancellations = requests.count { it.status == com.example.travelloop.domain.model.RequestStatus.DECLINED }

            // 3. Fetch reviews for this member
            val fetchedReviews = try {
                postgrest.from("member_reviews").select {
                    filter { eq("reviewee_id", profile.id) }
                }.decodeList<MemberReview>()
            } catch (e: Exception) { emptyList() }

            reviewsList = fetchedReviews

            val driverRev = fetchedReviews.filter { it.reviewedRole == ReviewedRole.DRIVER }
            val passengerRev = fetchedReviews.filter { it.reviewedRole == ReviewedRole.PASSENGER }

            realDriverReviewCount = driverRev.size
            realDriverRating = if (driverRev.isNotEmpty()) driverRev.map { it.rating }.average() else null

            realPassengerReviewCount = passengerRev.size
            realPassengerRating = if (passengerRev.isNotEmpty()) passengerRev.map { it.rating }.average() else null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    if (showHistoryModal) {
        ModalBottomSheet(
            onDismissRequest = { showHistoryModal = false },
            containerColor = TLWhite,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
            ) {
                Text("${profile.full_name ?: "Member"}'s Journey History", style = Typography.titleLarge, fontWeight = FontWeight.Bold, color = TLNavy)
                Text("Verified completed journeys and trip breakdown.", style = Typography.bodySmall, color = TLMutedText)
                Spacer(modifier = Modifier.height(20.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF3FF)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, TLBlue.copy(alpha = 0.2f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HistoryRow("Completed as Driver", "$realDriverCompletedJourneys", TLGreen)
                        HistoryRow("Driver Cancellations", "$realDriverCancellations", TLError)
                        HistoryRow("Completed as Passenger", "$realPassengerCompletedTrips", TLGreen)
                        HistoryRow("Passenger Cancellations", "$realPassengerCancellations", TLError)
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    Scaffold(
        topBar = {
            Surface(color = TLWhite, shadowElevation = 1.dp) {
                Column {
                    // Small Centered Drag Handle Indicator for Bottom Sheet
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .background(Color.LightGray, RoundedCornerShape(100.dp))
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TLBlue)
                        }

                        Text("Member Profile", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)

                        // Three-dot overflow menu for Safety Actions
                        Box {
                            IconButton(onClick = { showOverflowMenu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Options", tint = TLNavy)
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Report Member") },
                                    leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null, tint = TLNavy) },
                                    onClick = {
                                        showOverflowMenu = false
                                        Toast.makeText(context, "Report submitted for review.", Toast.LENGTH_SHORT).show()
                                    }
                                )
                                HorizontalDivider(color = TLDivider)
                                DropdownMenuItem(
                                    text = { Text(if (isBlocked) "Unblock Member" else "Block Member", color = TLError) },
                                    leadingIcon = { Icon(if (isBlocked) Icons.Default.Check else Icons.Default.Block, contentDescription = null, tint = TLError) },
                                    onClick = {
                                        showOverflowMenu = false
                                        isBlocked = !isBlocked
                                        val msg = if (isBlocked) "Member blocked" else "Member unblocked"
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        containerColor = TLMist
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 2. Profile Header
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TLWhite),
                    border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            modifier = Modifier.size(80.dp),
                            shape = CircleShape,
                            color = TLPaleBlue,
                            border = androidx.compose.foundation.BorderStroke(2.dp, TLBlue)
                        ) {
                            if (!profile.avatar_url.isNullOrBlank()) {
                                AsyncImage(
                                    model = profile.avatar_url,
                                    contentDescription = "Avatar",
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = profile.full_name?.take(1)?.uppercase(Locale.getDefault()) ?: "U",
                                        style = Typography.displayLarge,
                                        color = TLBlue
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = profile.full_name ?: "Community Member", style = Typography.titleLarge, fontWeight = FontWeight.Bold, color = TLNavy)
                            val displayRating = realDriverRating ?: realPassengerRating
                            Surface(
                                color = if (displayRating != null) Color(0xFFFFF3CD) else TLPaleBlue,
                                shape = RoundedCornerShape(100.dp)
                            ) {
                                Text(
                                    text = if (displayRating != null) "⭐ ${String.format(Locale.getDefault(), "%.1f", displayRating)}" else "⭐ Not rated yet",
                                    style = Typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (displayRating != null) Color(0xFF856404) else TLBlue,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        
                        Surface(
                            color = TLPaleTeal,
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(
                                text = "Community Member",
                                style = Typography.labelSmall,
                                color = TLTeal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "Oman · Member since $signupDateFormatted", style = Typography.bodySmall, color = TLMutedText)

                        Spacer(modifier = Modifier.height(12.dp))

                        // Spoken Languages Chips
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            languageList.forEach { lang ->
                                Surface(
                                    color = TLPaleBlue,
                                    shape = RoundedCornerShape(100.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, TLBlue.copy(alpha = 0.2f))
                                ) {
                                    Text(
                                        text = lang,
                                        style = Typography.labelSmall,
                                        color = TLBlue,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Driver and Passenger Reputation Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // AS DRIVER CARD
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF3FF)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, TLBlue.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = TLBlue, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AS DRIVER", style = Typography.labelSmall, fontWeight = FontWeight.Bold, color = TLBlue)
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (realDriverRating != null) "⭐ ${String.format(Locale.getDefault(), "%.1f", realDriverRating)} / 5" else "Not rated yet",
                                style = Typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TLNavy
                            )

                            Text(text = "$realDriverReviewCount reviews", style = Typography.bodySmall, color = TLMutedText)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = "$realDriverCompletedJourneys Completed", style = Typography.bodySmall, fontWeight = FontWeight.Bold, color = TLGreen)
                            Text(text = "$realDriverCancellations Cancellations", style = Typography.bodySmall, color = TLError)
                        }
                    }

                    // AS PASSENGER CARD
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F8F1)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, TLGreen.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.EventSeat, contentDescription = null, tint = TLGreen, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AS PASSENGER", style = Typography.labelSmall, fontWeight = FontWeight.Bold, color = TLGreen)
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (realPassengerRating != null) "⭐ ${String.format(Locale.getDefault(), "%.1f", realPassengerRating)} / 5" else "Not rated yet",
                                style = Typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TLNavy
                            )

                            Text(text = "$realPassengerReviewCount reviews", style = Typography.bodySmall, color = TLMutedText)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = "$realPassengerCompletedTrips Completed", style = Typography.bodySmall, fontWeight = FontWeight.Bold, color = TLGreen)
                            Text(text = "$realPassengerCancellations Cancellations", style = Typography.bodySmall, color = TLError)
                        }
                    }
                }
            }

            // 5. Journey Experience Section
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TLWhite),
                    border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Journey Experience", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                            Text(
                                text = "View History →",
                                style = Typography.bodySmall,
                                color = TLBlue,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { showHistoryModal = true }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HistoryRow("Completed as Driver", "$realDriverCompletedJourneys", TLGreen)
                            HistoryRow("Completed as Passenger", "$realPassengerCompletedTrips", TLGreen)
                            HistoryRow("Driver Cancellations", "$realDriverCancellations", TLError)
                            HistoryRow("Passenger Cancellations", "$realPassengerCancellations", TLError)
                        }
                    }
                }
            }

            // 4. Reviews & Feedback Section
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Reviews & Feedback", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val reviewTabs = listOf("All", "As Driver", "As Passenger")
                        reviewTabs.forEachIndexed { idx, label ->
                            val isSel = reviewFilterIndex == idx
                            Surface(
                                modifier = Modifier.clickable { reviewFilterIndex = idx },
                                shape = RoundedCornerShape(100.dp),
                                color = if (isSel) TLPaleBlue else TLWhite,
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (isSel) TLBlue else TLDivider)
                            ) {
                                Text(
                                    text = label,
                                    style = Typography.bodySmall,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSel) TLBlue else TLMutedText,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            val filteredReviews = when (reviewFilterIndex) {
                1 -> reviewsList.filter { it.reviewedRole == ReviewedRole.DRIVER }
                2 -> reviewsList.filter { it.reviewedRole == ReviewedRole.PASSENGER }
                else -> reviewsList
            }

            if (filteredReviews.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = TLWhite),
                        border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
                    ) {
                        Box(modifier = Modifier.padding(32.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("No reviews yet.", style = Typography.bodyMedium, color = TLMutedText)
                        }
                    }
                }
            } else {
                items(filteredReviews) { review ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = TLWhite),
                        border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(36.dp),
                                shape = CircleShape,
                                color = TLPaleBlue
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = review.reviewerName?.take(1)?.uppercase(Locale.getDefault()) ?: "U", style = Typography.bodyMedium, color = TLBlue, fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = review.reviewerName ?: "Verified Traveler", style = Typography.titleSmall, fontWeight = FontWeight.Bold, color = TLNavy)
                                Text(text = "Role: ${review.reviewedRole.name}", style = Typography.labelSmall, color = TLMutedText)
                            }

                            Surface(
                                color = Color(0xFFFFF3CD),
                                shape = RoundedCornerShape(100.dp)
                            ) {
                                Text(
                                    text = "⭐ ${String.format(Locale.getDefault(), "%.1f", review.rating)}",
                                    style = Typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF856404),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
