package com.example.travelloop.ui.screens.profile

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.travelloop.domain.model.UserProfile
import com.example.travelloop.ui.components.base.*
import com.example.travelloop.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ProfileScreen(
    onHomeClick: () -> Unit,
    onExploreClick: () -> Unit,
    onCreatePost: () -> Unit,
    onActivityClick: () -> Unit,
    onNavigateBack: () -> Unit,
    onLogout: () -> Unit,
    onEditProfile: () -> Unit,
    onFavoritePlaces: () -> Unit,
    onMyPosts: () -> Unit,
    onMyJourneys: () -> Unit,
    onLanguageRegion: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val profile by viewModel.profile.collectAsState()
    val savedPlaces by viewModel.savedPlaces.collectAsState()
    val stats by viewModel.stats.collectAsState()

    var showFavoritePlaces by remember { mutableStateOf(false) }
    var showPublicProfile by remember { mutableStateOf(false) }
    var showJourneyDetails by remember { mutableStateOf(false) }
    var showReputationSheet by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TLMist)
    ) {
        if (showFavoritePlaces) {
            FavoritePlacesModal(
                places = savedPlaces,
                onDismiss = { showFavoritePlaces = false },
                onSaveCurrent = { nick, addr -> 
                    viewModel.saveCurrentLocation(nick, addr, 23.5859, 58.4059) 
                }
            )
        }

        if (showJourneyDetails || showReputationSheet) {
            JourneyDetailsModal(
                stats = stats,
                onDismiss = {
                    showJourneyDetails = false
                    showReputationSheet = false
                }
            )
        }

        if (showPublicProfile && profile != null) {
            PublicProfileScreen(
                profile = profile!!,
                driverRating = stats.driverRating,
                driverReviewCount = stats.driverReviewCount,
                driverCompletedJourneys = stats.driverCompletedJourneys,
                driverCancellations = stats.driverCancellations,
                passengerRating = stats.passengerRating,
                passengerReviewCount = stats.passengerReviewCount,
                passengerCompletedTrips = stats.passengerCompletedTrips,
                passengerCancellations = stats.passengerCancellations,
                onNavigateBack = { showPublicProfile = false }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // PART 1: Profile Header
                item {
                    ProfileHeader(
                        profile = profile,
                        onLogout = { viewModel.logout(onLogout) },
                        onEditProfile = onEditProfile
                    )
                }

                // PART 3: Dual Reputation Cards (Driver & Passenger)
                item {
                    ProfileReputationCards(
                        stats = stats,
                        onClick = { showReputationSheet = true }
                    )
                }

                // PART 7: Your Activity Summary Card
                item {
                    ProfileActivityCard(
                        stats = stats,
                        onActivePostsClick = onMyPosts,
                        onConnectionsClick = onActivityClick,
                        onSavedAlertsClick = onFavoritePlaces
                    )
                }

                // PART 8: Journey History Section
                item {
                    ProfileJourneyHistorySection(
                        stats = stats,
                        onViewDetails = { showJourneyDetails = true }
                    )
                }

                // PART 9: My Account Section
                item {
                    ProfileMyAccountSection(
                        savedPlacesCount = savedPlaces.size,
                        onFavoritePlaces = onFavoritePlaces,
                        onMyPosts = onMyPosts,
                        onMyJourneys = onMyJourneys,
                        onLanguageRegion = onLanguageRegion
                    )
                }

                // PART 10: Settings Section
                item {
                    ProfileSettings(
                        onViewPublicProfile = { showPublicProfile = true },
                        onDeleteAccount = { viewModel.deleteAccount(onLogout) }
                    )
                }

                // Logout Action
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clickable { viewModel.logout(onLogout) },
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFFFE5E5)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Logout, contentDescription = null, tint = TLError)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(com.example.travelloop.ui.util.LanguageManager.getString("logout"), fontWeight = FontWeight.Bold, color = TLError)
                        }
                    }
                }
            }
        }
    }
}

// PART 1: Compact Redesigned Profile Header
@Composable
fun ProfileHeader(profile: UserProfile?, onLogout: () -> Unit, onEditProfile: () -> Unit) {
    val signupDate = remember(profile?.created_at) {
        if (profile?.created_at != null) {
            try {
                val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
                val outputFormat = SimpleDateFormat("yyyy", Locale.getDefault())
                val date = inputFormat.parse(profile.created_at)
                outputFormat.format(date!!)
            } catch (e: Exception) { "2024" }
        } else "2024"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TLWordmark(showP = true, fontSize = 16)
            
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = TLPaleBlue,
                onClick = onLogout
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Logout,
                        contentDescription = "Logout",
                        tint = TLError,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(20.dp))
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 80dp Circular Avatar with Camera Badge
            Box {
                Surface(
                    modifier = Modifier.size(80.dp),
                    shape = CircleShape,
                    color = TLPaleBlue,
                    border = androidx.compose.foundation.BorderStroke(2.dp, TLBlue)
                ) {
                    if (!profile?.avatar_url.isNullOrBlank()) {
                        AsyncImage(
                            model = profile?.avatar_url,
                            contentDescription = "Avatar",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = profile?.full_name?.take(1)?.uppercase(Locale.getDefault()) ?: profile?.username?.take(1)?.uppercase(Locale.getDefault()) ?: "?", 
                                style = Typography.displayLarge, 
                                color = TLBlue
                            )
                        }
                    }
                }
                
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable { onEditProfile() },
                    color = TLBlue
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "Edit photo", tint = Color.White, modifier = Modifier.padding(5.dp))
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column {
                Text(
                    text = profile?.full_name ?: profile?.username ?: "Loading...",
                    style = Typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TLNavy
                )
                Spacer(modifier = Modifier.height(2.dp))
                Surface(
                    color = TLPaleTeal,
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text(
                        text = com.example.travelloop.ui.util.LanguageManager.getString("community_member"),
                        style = Typography.labelSmall,
                        color = TLTeal,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = "Oman · ${profile?.languages ?: "Malayalam, English, Tamil"}", style = Typography.bodySmall, color = TLPrimaryText)
                Text(text = "${com.example.travelloop.ui.util.LanguageManager.getString("member_since")} $signupDate", style = Typography.bodySmall, color = TLMutedText)
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Button(
            onClick = onEditProfile,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TLWhite),
            border = androidx.compose.foundation.BorderStroke(1.dp, TLBlue)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Edit, contentDescription = null, tint = TLBlue, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = com.example.travelloop.ui.util.LanguageManager.getString("edit_profile"), style = Typography.bodyMedium, color = TLBlue, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// PART 3: Dual Reputation Cards (AS DRIVER & AS PASSENGER)
@Composable
fun ProfileReputationCards(
    stats: ProfileStatsData,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // AS DRIVER CARD
        Card(
            modifier = Modifier
                .weight(1f)
                .clickable { onClick() },
            shape = RoundedCornerShape(20.dp),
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
                    text = if (stats.driverRating != null) "⭐ ${String.format(Locale.getDefault(), "%.1f", stats.driverRating)} / 5" else "Not rated yet",
                    style = Typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TLNavy
                )

                Text(text = "${stats.driverReviewCount} reviews", style = Typography.bodySmall, color = TLMutedText)
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = "${stats.driverCompletedJourneys} Completed", style = Typography.bodySmall, fontWeight = FontWeight.Bold, color = TLGreen)
                Text(text = "${stats.driverCancellations} Cancellations", style = Typography.bodySmall, color = TLError)
            }
        }

        // AS PASSENGER CARD
        Card(
            modifier = Modifier
                .weight(1f)
                .clickable { onClick() },
            shape = RoundedCornerShape(20.dp),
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
                    text = if (stats.passengerRating != null) "⭐ ${String.format(Locale.getDefault(), "%.1f", stats.passengerRating)} / 5" else "Not rated yet",
                    style = Typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TLNavy
                )

                Text(text = "${stats.passengerReviewCount} reviews", style = Typography.bodySmall, color = TLMutedText)
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = "${stats.passengerCompletedTrips} Completed", style = Typography.bodySmall, fontWeight = FontWeight.Bold, color = TLGreen)
                Text(text = "${stats.passengerCancellations} Cancellations", style = Typography.bodySmall, color = TLError)
            }
        }
    }
}

// PART 7: Your Activity Horizontal Card
@Composable
fun ProfileActivityCard(
    stats: ProfileStatsData,
    onActivePostsClick: () -> Unit,
    onConnectionsClick: () -> Unit,
    onSavedAlertsClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = TLNavy)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onActivePostsClick() },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "${stats.activePostsCount}", style = Typography.displayLarge, color = TLWhite)
                Text(text = com.example.travelloop.ui.util.LanguageManager.getString("active_posts"), style = Typography.labelSmall, color = TLProfileStatLabel)
            }

            Box(modifier = Modifier.width(1.dp).height(36.dp).background(TLProfileStatDivider))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onConnectionsClick() },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "${stats.connectionsCount}", style = Typography.displayLarge, color = TLWhite)
                Text(text = com.example.travelloop.ui.util.LanguageManager.getString("connections"), style = Typography.labelSmall, color = TLProfileStatLabel)
            }

            Box(modifier = Modifier.width(1.dp).height(36.dp).background(TLProfileStatDivider))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSavedAlertsClick() },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "${stats.savedAlertsCount}", style = Typography.displayLarge, color = TLWhite)
                Text(text = com.example.travelloop.ui.util.LanguageManager.getString("saved_alerts"), style = Typography.labelSmall, color = TLProfileStatLabel)
            }
        }
    }
}

// PART 8: Journey History Summary Section
@Composable
fun ProfileJourneyHistorySection(
    stats: ProfileStatsData,
    onViewDetails: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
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
                Text(text = "Journey History", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                Text(
                    text = "View Details →",
                    style = Typography.bodySmall,
                    color = TLBlue,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onViewDetails() }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HistoryRow(label = "Completed as Driver", value = "${stats.driverCompletedJourneys}", color = TLGreen)
                HistoryRow(label = "Completed as Passenger", value = "${stats.passengerCompletedTrips}", color = TLGreen)
                HistoryRow(label = "Driver Cancellations", value = "${stats.driverCancellations}", color = TLError)
                HistoryRow(label = "Passenger Cancellations", value = "${stats.passengerCancellations}", color = TLError)
            }
        }
    }
}

@Composable
fun HistoryRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = Typography.bodyMedium, color = TLPrimaryText)
        Text(text = value, style = Typography.bodyMedium, fontWeight = FontWeight.Bold, color = color)
    }
}

// PART 9: My Account Section
@Composable
fun ProfileMyAccountSection(
    savedPlacesCount: Int,
    onFavoritePlaces: () -> Unit,
    onMyPosts: () -> Unit,
    onMyJourneys: () -> Unit,
    onLanguageRegion: () -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Text(text = "My Account", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)
        Spacer(modifier = Modifier.height(12.dp))
        
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ProfileMenuItem(
                title = com.example.travelloop.ui.util.LanguageManager.getString("favorite_places"), 
                subtitle = "$savedPlacesCount saved locations", 
                icon = Icons.Outlined.FavoriteBorder,
                onClick = onFavoritePlaces
            )
            ProfileMenuItem(
                title = com.example.travelloop.ui.util.LanguageManager.getString("my_posts"), 
                subtitle = "View and manage your posts", 
                icon = Icons.Outlined.Article,
                onClick = onMyPosts
            )
            ProfileMenuItem(
                title = com.example.travelloop.ui.util.LanguageManager.getString("journeys"), 
                subtitle = "Your shared travel history", 
                icon = Icons.Outlined.Route,
                onClick = onMyJourneys
            )
            ProfileMenuItem(
                title = com.example.travelloop.ui.util.LanguageManager.getString("language_region"), 
                subtitle = "Language, currency, country & date format", 
                icon = Icons.Outlined.Language,
                onClick = onLanguageRegion
            )
        }
    }
}

@Composable
fun ProfileMenuItem(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit = {}) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = TLWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = TLPaleBlue
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = TLNavy, modifier = Modifier.size(20.dp))
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                Text(text = subtitle, style = Typography.bodySmall, color = TLMutedText)
            }
            
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TLBlue)
        }
    }
}

// PART 10: Settings Section (Preferences, Security & Account Management)
@Composable
fun ProfileSettings(
    onViewPublicProfile: () -> Unit = {},
    onDeleteAccount: () -> Unit = {}
) {
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var isBiometricsEnabled by remember { mutableStateOf(false) }

    var currentPinInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account?", fontWeight = FontWeight.Bold, color = TLError) },
            text = { Text("Are you sure you want to permanently delete your Travel Loop account and profile data? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TLError)
                ) {
                    Text("Delete Account", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showChangePinDialog) {
        AlertDialog(
            onDismissRequest = { showChangePinDialog = false },
            title = { Text("Change App PIN", fontWeight = FontWeight.Bold, color = TLNavy) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = currentPinInput,
                        onValueChange = { if (it.length <= 4) currentPinInput = it },
                        label = { Text("Current 4-digit PIN") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = { if (it.length <= 4) newPinInput = it },
                        label = { Text("New 4-digit PIN") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = { if (it.length <= 4) confirmPinInput = it },
                        label = { Text("Confirm New PIN") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPinInput.length == 4 && newPinInput == confirmPinInput) {
                            showChangePinDialog = false
                            val prefs = context.getSharedPreferences("travelloop_prefs", android.content.Context.MODE_PRIVATE)
                            prefs.edit().putString("app_pin", newPinInput).apply()
                            Toast.makeText(context, "App PIN updated successfully!", Toast.LENGTH_SHORT).show()
                            currentPinInput = ""; newPinInput = ""; confirmPinInput = ""
                        } else {
                            Toast.makeText(context, "PINs must match and be 4 digits", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TLBlue)
                ) {
                    Text("Save PIN", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePinDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Security & Preferences", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)

        // View Public Profile Card
        Card(
            modifier = Modifier.fillMaxWidth().clickable { onViewPublicProfile() },
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = TLWhite),
            border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Visibility, contentDescription = null, tint = TLBlue, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("View My Public Profile", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                    Text("See how other community members view your profile", style = Typography.bodySmall, color = TLMutedText)
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TLBlue)
            }
        }

        // Change App PIN Card
        Card(
            modifier = Modifier.fillMaxWidth().clickable { showChangePinDialog = true },
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = TLWhite),
            border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = TLBlue, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Change App PIN", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                    Text("Set or update your 4-digit security PIN", style = Typography.bodySmall, color = TLMutedText)
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TLBlue)
            }
        }

        // Blocked Members Card
        var showBlockedMembersModal by remember { mutableStateOf(false) }

        if (showBlockedMembersModal) {
            BlockedMembersModal(onDismiss = { showBlockedMembersModal = false })
        }

        Card(
            modifier = Modifier.fillMaxWidth().clickable { showBlockedMembersModal = true },
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = TLWhite),
            border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Block, contentDescription = null, tint = TLError, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Blocked Members", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                    Text("Manage blocked members and privacy controls", style = Typography.bodySmall, color = TLMutedText)
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TLBlue)
            }
        }

        // Biometrics Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = TLWhite),
            border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Fingerprint, contentDescription = null, tint = TLGreen, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Unlock with Biometrics", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                    Text("Use fingerprint or face unlock", style = Typography.bodySmall, color = TLMutedText)
                }
                Switch(
                    checked = isBiometricsEnabled,
                    onCheckedChange = { isBiometricsEnabled = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = TLGreen, checkedTrackColor = TLPaleGreen)
                )
            }
        }

        // Download My Data
        Card(
            modifier = Modifier.fillMaxWidth().clickable {
                val shareText = "TravelLoop Account Export Data"
                val sendIntent = Intent().apply {
                    action = Intent.ACTION_SEND
                    putExtra(Intent.EXTRA_TEXT, shareText)
                    type = "text/plain"
                }
                context.startActivity(Intent.createChooser(sendIntent, "Export Account Data"))
            },
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = TLWhite),
            border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Download, contentDescription = null, tint = TLNavy, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Download My Data", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                    Text("Export your profile, activity, and post history", style = Typography.bodySmall, color = TLMutedText)
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TLBlue)
            }
        }

        // Delete Account Button
        Surface(
            modifier = Modifier.fillMaxWidth().clickable { showDeleteConfirm = true },
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFFFFE5E5),
            border = androidx.compose.foundation.BorderStroke(1.dp, TLError.copy(alpha = 0.3f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null, tint = TLError, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("Delete Account", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLError)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritePlacesModal(
    places: List<com.example.travelloop.domain.model.SavedPlace>,
    onDismiss: () -> Unit,
    onSaveCurrent: (String, String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var newNickname by remember { mutableStateOf("") }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Save Current Location") },
            text = {
                OutlinedTextField(
                    value = newNickname,
                    onValueChange = { newNickname = it },
                    label = { Text("Nickname (e.g. Home, Office)") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showAddDialog = false
                    if (newNickname.isNotBlank()) {
                        onSaveCurrent(newNickname, "Current Location")
                    }
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = TLWhite) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Favorite Places", style = Typography.headlineMedium, color = TLNavy)
                IconButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Place", tint = TLBlue)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (places.isEmpty()) {
                Text("No saved places yet.", style = Typography.bodyMedium, color = TLMutedText)
            } else {
                places.forEach { place ->
                    ListItem(
                        headlineContent = { Text(place.nickname, fontWeight = FontWeight.Bold) },
                        supportingContent = { Text(place.address) },
                        leadingContent = { Icon(Icons.Default.Place, contentDescription = null, tint = TLBlue) }
                    )
                    HorizontalDivider(color = TLDivider)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JourneyDetailsModal(
    stats: ProfileStatsData,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = TLWhite,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth()
        ) {
            Text("Detailed Journey Statistics", style = Typography.titleLarge, fontWeight = FontWeight.Bold, color = TLNavy)
            Text("Complete breakdown of your driver and passenger trip history.", style = Typography.bodySmall, color = TLMutedText)
            Spacer(modifier = Modifier.height(20.dp))

            // DRIVER SECTION
            Text("DRIVING PERFORMANCE", style = Typography.labelSmall, fontWeight = FontWeight.Bold, color = TLBlue)
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF3FF)),
                border = androidx.compose.foundation.BorderStroke(1.dp, TLBlue.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HistoryRow("Total Driver Journeys Offered", "${stats.driverCompletedJourneys + stats.driverCancellations}", TLNavy)
                    HistoryRow("Completed Driver Journeys", "${stats.driverCompletedJourneys}", TLGreen)
                    HistoryRow("Driver Cancellations", "${stats.driverCancellations}", TLError)
                    HistoryRow("Driver Review Count", "${stats.driverReviewCount} reviews", TLBlue)
                    HistoryRow("Overall Driver Rating", if (stats.driverRating != null) "⭐ ${String.format(Locale.getDefault(), "%.1f", stats.driverRating)} / 5" else "Not rated yet", TLNavy)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // PASSENGER SECTION
            Text("PASSENGER PERFORMANCE", style = Typography.labelSmall, fontWeight = FontWeight.Bold, color = TLGreen)
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F8F1)),
                border = androidx.compose.foundation.BorderStroke(1.dp, TLGreen.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HistoryRow("Total Passenger Trips Requested", "${stats.passengerCompletedTrips + stats.passengerCancellations}", TLNavy)
                    HistoryRow("Completed Passenger Trips", "${stats.passengerCompletedTrips}", TLGreen)
                    HistoryRow("Passenger Cancellations", "${stats.passengerCancellations}", TLError)
                    HistoryRow("Passenger Review Count", "${stats.passengerReviewCount} reviews", TLGreen)
                    HistoryRow("Overall Passenger Rating", if (stats.passengerRating != null) "⭐ ${String.format(Locale.getDefault(), "%.1f", stats.passengerRating)} / 5" else "Not rated yet", TLNavy)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockedMembersModal(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var blockedList by remember { mutableStateOf(listOf("test_user_01")) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = TLWhite) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth()
        ) {
            Text("Blocked Members", style = Typography.headlineMedium, color = TLNavy)
            Text("Blocked members cannot send requests or message you.", style = Typography.bodySmall, color = TLMutedText)
            Spacer(modifier = Modifier.height(16.dp))

            if (blockedList.isEmpty()) {
                Text("You haven't blocked any members yet.", style = Typography.bodyMedium, color = TLMutedText)
            } else {
                blockedList.forEach { user ->
                    ListItem(
                        headlineContent = { Text(user, fontWeight = FontWeight.Bold) },
                        supportingContent = { Text("Blocked") },
                        leadingContent = { Icon(Icons.Default.PersonOff, contentDescription = null, tint = TLError) },
                        trailingContent = {
                            TextButton(onClick = {
                                blockedList = blockedList - user
                                Toast.makeText(context, "$user unblocked", Toast.LENGTH_SHORT).show()
                            }) {
                                Text("Unblock", color = TLBlue, fontWeight = FontWeight.Bold)
                            }
                        }
                    )
                    HorizontalDivider(color = TLDivider)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
