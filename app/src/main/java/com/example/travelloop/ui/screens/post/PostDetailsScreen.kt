package com.example.travelloop.ui.screens.post

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import coil.compose.AsyncImage
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.travelloop.ui.components.legal.LegalDisclaimerModal
import com.example.travelloop.domain.model.*
import com.example.travelloop.ui.components.base.*
import com.example.travelloop.ui.theme.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.*
import java.util.Locale

// iOS Color Palette
private val IOSBg = Color(0xFFF5F5F7)
private val IOSCardBg = Color(0xFFFFFFFF)
private val IOSNavy = Color(0xFF0B2D66)
private val IOSBlue = Color(0xFF007AFF)
private val IOSPrimaryText = Color(0xFF1D1D1F)
private val IOSSecondaryText = Color(0xFF6B7280)
private val IOSGreen = Color(0xFF34C759)
private val IOSRed = Color(0xFFFF3B30)
private val IOSBorder = Color(0xFFE5E7EB)
private val IOSPaleBlue = Color(0xFFE5F1FF)
private val IOSPaleGreen = Color(0xE8E7F8ED)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailsScreen(
    postId: String,
    onNavigateBack: () -> Unit,
    onNavigateToShoppingDashboard: (String) -> Unit = {},
    onNavigateToJourneyDashboard: (String) -> Unit = {},
    onNavigateToManageShoppingRequest: (String) -> Unit = {},
    viewModel: PostDetailsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val actionState by viewModel.actionState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showShoppingRequestForm by remember { mutableStateOf(false) }
    var showNegotiationDialog by remember { mutableStateOf(false) }
    var showPublicProfileModal by remember { mutableStateOf(false) }

    val tabs = if ((state as? PostDetailsState.Success)?.post?.type == PostType.SHOPPING) 
        listOf("Overview", "Shop", "Requests") else listOf("Overview", "Route", "People")

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, postId) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.fetchPost(postId)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val context = LocalContext.current
    LaunchedEffect(actionState) {
        when (val a = actionState) {
            is JoinRequestActionState.Error -> {
                Toast.makeText(context, a.message, Toast.LENGTH_LONG).show()
            }
            else -> {}
        }
    }

    LaunchedEffect(postId) {
        viewModel.fetchPost(postId)
    }

    when (val s = state) {
        is PostDetailsState.Loading -> {
            Box(modifier = Modifier.fillMaxSize().background(IOSBg), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = IOSBlue)
            }
        }
        is PostDetailsState.Error -> {
            Box(modifier = Modifier.fillMaxSize().background(IOSBg), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = s.message, color = IOSRed, style = Typography.bodyMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { viewModel.fetchPost(postId) }, colors = ButtonDefaults.buttonColors(containerColor = IOSBlue)) {
                        Text("Retry", color = Color.White)
                    }
                }
            }
        }
        is PostDetailsState.Success -> {
            val post = s.post
            val owner = s.ownerProfile

            if (showPublicProfileModal && owner != null) {
                ModalBottomSheet(
                    onDismissRequest = { showPublicProfileModal = false },
                    containerColor = IOSBg,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                ) {
                    com.example.travelloop.ui.screens.profile.PublicProfileScreen(
                        profile = owner,
                        onNavigateBack = { showPublicProfileModal = false }
                    )
                }
            }

            if (showNegotiationDialog && s.shoppingRequest != null) {
                com.example.travelloop.ui.screens.shoploop.ShoppingNegotiationDialog(
                    request = s.shoppingRequest,
                    negotiations = emptyList(),
                    currentUserId = s.currentUserId ?: "",
                    onDismiss = { showNegotiationDialog = false },
                    onAcceptAmount = { amount ->
                        viewModel.submitTeaAmountProposal(s.shoppingRequest.id!!, amount, null, "AGREED", post.id!!)
                        showNegotiationDialog = false
                    },
                    onCounterPropose = { amount, note ->
                        viewModel.submitTeaAmountProposal(s.shoppingRequest.id!!, amount, note, "COUNTER_OFFERED", post.id!!)
                        showNegotiationDialog = false
                    },
                    onConfirmAssignment = {
                        viewModel.confirmShoppingAssignment(s.shoppingRequest.id!!, post.id!!)
                        showNegotiationDialog = false
                    },
                    onDecline = {
                        viewModel.updateShoppingRequestStatus(s.shoppingRequest.id!!, ShoppingRequestStatus.DECLINED)
                        showNegotiationDialog = false
                    }
                )
            }

            Scaffold(
                topBar = {
                    IOSNavigationHeader(
                        post = post,
                        onBack = onNavigateBack
                    )
                },
                bottomBar = {
                    if (post.type == PostType.SHOPPING) {
                        StickyShoppingAction(
                            shoppingRequest = s.shoppingRequest,
                            isOwner = s.currentUserId == post.userId,
                            isSending = actionState is JoinRequestActionState.Loading,
                            ownerPhone = owner?.phone,
                            onJoinClick = { showShoppingRequestForm = true },
                            onManageClick = { onNavigateToShoppingDashboard(post.id!!) },
                            onViewMyRequestClick = { reqId -> onNavigateToManageShoppingRequest(reqId) },
                            onWithdrawClick = { s.shoppingRequest?.id?.let { viewModel.withdrawShoppingRequest(it, post.id!!) } },
                            onReviewOfferClick = { showNegotiationDialog = true },
                            onConfirmAssignmentClick = { s.shoppingRequest?.id?.let { viewModel.confirmShoppingAssignment(it, post.id!!) } },
                            onBrowseOtherOffersClick = onNavigateBack
                        )
                    } else {
                        StickyJoinAction(
                            requestStatus = s.requestStatus,
                            isOwner = s.currentUserId == post.userId,
                            onJoinClick = { viewModel.requestToJoin(post.id!!, post.userId) },
                            onManageJourneyClick = { onNavigateToJourneyDashboard(post.id!!) }
                        )
                    }
                },
                containerColor = IOSBg
            ) { padding ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Celebratory Confirmed Journey Banner
                    if (s.requestStatus == RequestStatus.ACCEPTED) {
                        item {
                            CelebratoryConfirmedCard(post = post)
                        }
                    }

                    // Vertical Journey Summary Timeline (Section 3)
                    item {
                        IOSJourneySummaryCard(post = post)
                    }

                    // Route Match Explanation (Section 4)
                    if (post.type != PostType.SHOPPING) {
                        item {
                            IOSRouteMatchCard()
                        }
                    }

                    // Member Contact Card (Section 5)
                    item {
                        IOSMemberContactCard(
                            owner = owner,
                            post = post,
                            onProfileClick = { showPublicProfileModal = true }
                        )
                    }

                    // Owner Management Actions (Section 8)
                    if (s.currentUserId == post.userId) {
                        item {
                            IOSOwnerActionsCard(
                                post = post,
                                onCancelPost = { viewModel.cancelPost(post.id!!) },
                                onDeletePost = { viewModel.deletePost(post.id!!, onNavigateBack) },
                                onUpdatePost = { viewModel.updatePost(it) }
                            )
                        }
                    }

                    // Ride Statistics (Section 6)
                    item {
                        IOSRideStatisticsRow(post = post)
                    }

                    // Segmented Tabs (Section 7)
                    item {
                        IOSSegmentedTabs(
                            tabs = tabs,
                            selectedTab = selectedTab,
                            onTabSelect = { selectedTab = it }
                        )
                    }

                    // Tab Content
                    item {
                        when (selectedTab) {
                            0 -> {
                                if (post.type == PostType.SHOPPING) {
                                    ShoppingOverviewContent(post)
                                } else {
                                    OverviewTabContent(post)
                                }
                            }
                            1 -> {
                                if (post.type == PostType.SHOPPING) {
                                    ShopTabContent(post)
                                } else {
                                    RouteTabContent(post = post, userDistanceToStart = s.userDistanceToStart, directionsService = viewModel.directionsService)
                                }
                            }
                            2 -> {
                                if (post.type == PostType.SHOPPING) {
                                    ShoppingRequestsTabContent(post)
                                } else {
                                    PeopleTabContent(post)
                                }
                            }
                        }
                    }
                }
                
                if (showShoppingRequestForm) {
                    ShoppingRequestForm(
                        postId = post.id!!,
                        onDismiss = { showShoppingRequestForm = false },
                        onSubmit = { request ->
                            viewModel.requestShoppingHelp(request)
                            showShoppingRequestForm = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CelebratoryConfirmedCard(post: Post) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F8F1)),
        border = androidx.compose.foundation.BorderStroke(1.dp, IOSGreen)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = IOSGreen
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("🎉", fontSize = 22.sp)
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Woohoo! Your Journey is Confirmed! 🥳✨",
                    style = Typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = IOSNavy
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "The rider accepted your request! Your trip is planned for ${post.scheduledTime ?: "your departure time"}. Have a wonderful, safe & delightful journey!",
                    style = Typography.bodySmall,
                    color = IOSPrimaryText,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

// Section 2: Compact iOS Navigation Header
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IOSNavigationHeader(
    post: Post,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var isSaved by remember { mutableStateOf(false) }

    Surface(
        color = IOSCardBg,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = IOSBg,
                onClick = onBack
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = IOSBlue, modifier = Modifier.size(18.dp))
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = when (post.type) {
                        PostType.SHOPPING -> com.example.travelloop.ui.util.LanguageManager.getString("shopping_help_details")
                        PostType.PARCEL -> com.example.travelloop.ui.util.LanguageManager.getString("parcel_delivery")
                        PostType.TRAVEL -> com.example.travelloop.ui.util.LanguageManager.getString("ride_details")
                        PostType.OTHER -> com.example.travelloop.ui.util.LanguageManager.getString("community_announcement")
                    },
                    style = Typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = IOSPrimaryText
                )
                Text(
                    text = when (post.type) {
                        PostType.TRAVEL -> com.example.travelloop.ui.util.LanguageManager.getString("shared_ride")
                        PostType.PARCEL -> com.example.travelloop.ui.util.LanguageManager.getString("parcel_delivery")
                        PostType.SHOPPING -> com.example.travelloop.ui.util.LanguageManager.getString("shopping_help")
                        PostType.OTHER -> com.example.travelloop.ui.util.LanguageManager.getString("community_announcement")
                    },
                    style = Typography.labelSmall,
                    color = IOSSecondaryText
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = CircleShape,
                    color = if (isSaved) IOSBlue else IOSBg,
                    onClick = {
                        isSaved = !isSaved
                        val msg = if (isSaved) "Saved to bookmarks!" else "Removed from bookmarks"
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = if (isSaved) Color.White else IOSBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = CircleShape,
                    color = IOSBg,
                    onClick = {
                        val shareText = "Check out this ride on TravelLoop: ${post.origin ?: "Origin"} → ${post.destination ?: "Destination"} (${post.scheduledTime ?: "Today"})"
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, shareText)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Ride"))
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Share, contentDescription = "Share", tint = IOSBlue, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

// Section 3: Clean Vertical Journey Summary Timeline Card
@Composable
fun IOSJourneySummaryCard(post: Post) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = IOSCardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, IOSBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Status & Date Tag
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = when (post.status) {
                        "Cancelled" -> Color(0xFFFFE5E5)
                        "Completed" -> IOSPaleGreen
                        else -> IOSPaleBlue
                    },
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text(
                        text = post.status,
                        style = Typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when (post.status) {
                            "Cancelled" -> IOSRed
                            "Completed" -> IOSGreen
                            else -> IOSBlue
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = IOSSecondaryText, modifier = Modifier.size(14.dp))
                    Text(
                        text = post.scheduledTime ?: "Today",
                        style = Typography.bodySmall,
                        color = IOSSecondaryText,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Vertical Timeline Route (From -> To)
            val originAddr = when (post.type) {
                PostType.SHOPPING -> post.shoppingDetails?.locationName ?: post.origin
                PostType.OTHER -> post.announcementDetails?.locationName ?: post.origin
                else -> post.origin
            } ?: "Pickup Location"

            val destAddr = when (post.type) {
                PostType.SHOPPING -> post.shoppingDetails?.deliveryArea ?: post.destination
                else -> post.destination
            } ?: "Destination"

            // From Pickup Row
            Row(verticalAlignment = Alignment.Top) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        modifier = Modifier.size(24.dp),
                        shape = CircleShape,
                        color = IOSPaleGreen
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(modifier = Modifier.size(10.dp).background(IOSGreen, CircleShape))
                        }
                    }
                    if (post.type != PostType.OTHER) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(36.dp)
                                .background(IOSBorder)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(text = com.example.travelloop.ui.util.LanguageManager.getString("from"), style = Typography.labelSmall, color = IOSSecondaryText, fontSize = 10.sp)
                    Text(
                        text = originAddr,
                        style = Typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = IOSPrimaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // To Destination Row (If not Announcement)
            if (post.type != PostType.OTHER) {
                Row(verticalAlignment = Alignment.Top) {
                    Surface(
                        modifier = Modifier.size(24.dp),
                        shape = CircleShape,
                        color = Color(0xFFFFE5E5)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(modifier = Modifier.size(10.dp).background(IOSRed, CircleShape))
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = com.example.travelloop.ui.util.LanguageManager.getString("to"), style = Typography.labelSmall, color = IOSSecondaryText, fontSize = 10.sp)
                        Text(
                            text = destAddr,
                            style = Typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = IOSPrimaryText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// Section 4: Route Match Card
@Composable
fun IOSRouteMatchCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = IOSPaleBlue),
        border = androidx.compose.foundation.BorderStroke(1.dp, IOSBlue.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(38.dp),
                shape = RoundedCornerShape(10.dp),
                color = IOSCardBg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = IOSBlue, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(text = "94% " + com.example.travelloop.ui.util.LanguageManager.getString("matched"), style = Typography.titleSmall, fontWeight = FontWeight.Bold, color = IOSNavy)
                Text(
                    text = com.example.travelloop.ui.util.LanguageManager.getString("route_match_desc"),
                    style = Typography.bodySmall,
                    color = IOSSecondaryText
                )
            }
        }
    }
}

// Section 5: Member Information Card with Call & WhatsApp Buttons
@Composable
fun IOSMemberContactCard(
    owner: UserProfile?,
    post: Post,
    onProfileClick: () -> Unit = {}
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onProfileClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = IOSCardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, IOSBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onProfileClick() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                    color = IOSPaleBlue,
                    border = androidx.compose.foundation.BorderStroke(1.dp, IOSBlue.copy(alpha = 0.3f))
                ) {
                    if (!owner?.avatar_url.isNullOrBlank()) {
                        AsyncImage(
                            model = owner.avatar_url,
                            contentDescription = "Avatar",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = owner?.full_name?.take(1)?.uppercase(Locale.getDefault()) ?: "U", style = Typography.titleMedium, color = IOSBlue, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(text = owner?.full_name ?: com.example.travelloop.ui.util.LanguageManager.getString("community_member"), style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = IOSPrimaryText)
                    val detailText = when (post.type) {
                        PostType.TRAVEL -> post.vehicleModel ?: com.example.travelloop.ui.util.LanguageManager.getString("shared_ride")
                        PostType.PARCEL -> com.example.travelloop.ui.util.LanguageManager.getString("parcel_delivery")
                        PostType.SHOPPING -> com.example.travelloop.ui.util.LanguageManager.getString("shopping_help")
                        PostType.OTHER -> com.example.travelloop.ui.util.LanguageManager.getString("community_member")
                    }
                    Text(text = com.example.travelloop.ui.util.LanguageManager.getString("community_member") + " · $detailText", style = Typography.bodySmall, color = IOSSecondaryText)
                }

                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = IOSPaleBlue
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Profile", style = Typography.labelSmall, color = IOSBlue, fontWeight = FontWeight.Bold)
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = IOSBlue, modifier = Modifier.size(14.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Outlined Call Button
                OutlinedButton(
                    onClick = {
                        val phone = owner?.phone ?: "99887766"
                        val intent = Intent(Intent.ACTION_DIAL).apply {
                            data = Uri.parse("tel:$phone")
                        }
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, IOSBlue),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Phone, contentDescription = null, tint = IOSBlue, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = com.example.travelloop.ui.util.LanguageManager.getString("call"), style = Typography.bodyMedium, color = IOSBlue, fontWeight = FontWeight.Bold)
                    }
                }

                // Green WhatsApp Button
                Button(
                    onClick = {
                        val rawPhone = owner?.phone ?: "96899887766"
                        val cleanPhone = rawPhone.replace("[^0-9]".toRegex(), "")
                        val message = "Hello! I saw your post on TravelLoop (${post.origin ?: "Origin"} → ${post.destination ?: "Destination"}) and I'd like to join your journey."
                        val encodedMessage = Uri.encode(message)
                        val whatsappUrl = if (cleanPhone.isNotBlank()) {
                            "https://api.whatsapp.com/send?phone=$cleanPhone&text=$encodedMessage"
                        } else {
                            "https://api.whatsapp.com/send?text=$encodedMessage"
                        }
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(whatsappUrl))
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            Toast.makeText(context, "WhatsApp is not installed on this device", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1.2f).height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IOSGreen),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "WhatsApp", style = Typography.bodyMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// Section 8: Owner Ride / Trip Management Actions (Edit / Cancel / Delete)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IOSOwnerActionsCard(
    post: Post,
    onCancelPost: () -> Unit,
    onDeletePost: () -> Unit,
    onUpdatePost: (Post) -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showCancelConfirm by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }

    var editTime by remember(post) { mutableStateOf(post.scheduledTime ?: "") }
    var editContribution by remember(post) {
        val initialContrib = when (post.type) {
            PostType.SHOPPING -> post.shoppingDetails?.helperContribution ?: post.rawContributionAmount
            PostType.PARCEL -> post.parcelDetails?.deliveryFee ?: post.rawContributionAmount
            else -> post.travelDetails?.contributionAmount ?: post.rawContributionAmount
        }
        mutableStateOf(if (initialContrib != null) "$initialContrib" else "0.0")
    }
    var editSeats by remember(post) { mutableIntStateOf(post.travelDetails?.seatsCount ?: post.seatsAvailable ?: 1) }
    var editVehicle by remember(post) { mutableStateOf(post.travelDetails?.vehicleModel ?: post.rawVehicleModel ?: "") }
    var editMaxRequests by remember(post) { mutableIntStateOf(post.shoppingDetails?.maxRequests ?: 3) }
    var editHelperNotes by remember(post) { mutableStateOf(post.shoppingDetails?.helperNotes ?: "") }

    var showEditDatePicker by remember { mutableStateOf(false) }
    var showEditTimePicker by remember { mutableStateOf(false) }
    var selectedCal by remember { mutableStateOf(java.util.Calendar.getInstance()) }

    val editDatePickerState = rememberDatePickerState(
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val cal = java.util.Calendar.getInstance()
                cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                cal.set(java.util.Calendar.MINUTE, 0)
                cal.set(java.util.Calendar.SECOND, 0)
                cal.set(java.util.Calendar.MILLISECOND, 0)
                return utcTimeMillis >= cal.timeInMillis
            }
        }
    )

    if (showEditDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showEditDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = Color.White),
            shape = RoundedCornerShape(24.dp),
            confirmButton = {
                Button(
                    onClick = {
                        showEditDatePicker = false
                        editDatePickerState.selectedDateMillis?.let { millis ->
                            val cal = java.util.Calendar.getInstance()
                            cal.timeInMillis = millis
                            selectedCal.set(java.util.Calendar.YEAR, cal.get(java.util.Calendar.YEAR))
                            selectedCal.set(java.util.Calendar.MONTH, cal.get(java.util.Calendar.MONTH))
                            selectedCal.set(java.util.Calendar.DAY_OF_MONTH, cal.get(java.util.Calendar.DAY_OF_MONTH))
                            showEditTimePicker = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TLBlue),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Next", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showEditDatePicker = false },
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1))
                ) {
                    Text("Cancel", color = Color(0xFF475569), fontWeight = FontWeight.Bold)
                }
            }
        ) {
            DatePicker(state = editDatePickerState)
        }
    }

    if (showEditTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = selectedCal.get(java.util.Calendar.HOUR_OF_DAY),
            initialMinute = selectedCal.get(java.util.Calendar.MINUTE),
            is24Hour = false
        )

        AlertDialog(
            onDismissRequest = { showEditTimePicker = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Select Departure Time", fontWeight = FontWeight.Bold, color = IOSNavy) },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEditTimePicker = false
                        selectedCal.set(java.util.Calendar.HOUR_OF_DAY, timePickerState.hour)
                        selectedCal.set(java.util.Calendar.MINUTE, timePickerState.minute)
                        val sdf = java.text.SimpleDateFormat("MMM dd, yyyy · hh:mm a", Locale.getDefault())
                        editTime = sdf.format(selectedCal.time)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TLBlue),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Confirm", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showEditTimePicker = false },
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1))
                ) {
                    Text("Cancel", color = Color(0xFF475569), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Delete Post?", fontWeight = FontWeight.Bold, color = Color(0xFFFF3B30)) },
            text = { Text("Are you sure you want to permanently delete this post? This action cannot be undone.", color = TLMutedText) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeletePost()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF3B30)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDeleteConfirm = false },
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1))
                ) {
                    Text("Cancel", color = Color(0xFF475569), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showCancelConfirm) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    if (post.type == PostType.SHOPPING) "Cancel Shopping Trip?" else "Cancel Ride?",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFF3B30)
                )
            },
            text = {
                Text(
                    if (post.type == PostType.SHOPPING) "Are you sure you want to cancel this shopping help offer?" else "Are you sure you want to cancel this ride?",
                    color = TLMutedText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelConfirm = false
                        onCancelPost()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF3B30)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (post.type == PostType.SHOPPING) "Cancel Trip" else "Cancel Ride", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showCancelConfirm = false },
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1))
                ) {
                    Text("Keep Active", color = Color(0xFF475569), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(26.dp),
            tonalElevation = 6.dp,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(42.dp),
                            shape = CircleShape,
                            color = when (post.type) {
                                PostType.SHOPPING -> Color(0xFFE0F2FE)
                                PostType.PARCEL -> Color(0xFFFEF3C7)
                                else -> TLPaleBlue
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = when (post.type) {
                                        PostType.SHOPPING -> Icons.Default.ShoppingBag
                                        PostType.PARCEL -> Icons.Default.LocalShipping
                                        else -> Icons.Default.DirectionsCar
                                    },
                                    contentDescription = null,
                                    tint = when (post.type) {
                                        PostType.SHOPPING -> Color(0xFF0284C7)
                                        PostType.PARCEL -> Color(0xFFD97706)
                                        else -> TLBlue
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = when (post.type) {
                                    PostType.SHOPPING -> "Edit Shopping Trip"
                                    PostType.PARCEL -> "Edit Delivery Details"
                                    else -> "Edit Journey Details"
                                },
                                style = Typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = IOSNavy
                            )
                            Text(
                                text = "Update schedule, fee & capacity",
                                style = Typography.bodySmall,
                                color = TLMutedText,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.size(32.dp),
                        shape = CircleShape,
                        color = Color(0xFFF1F5F9),
                        onClick = { showEditDialog = false }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = TLMutedText, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)

                    // Scheduled Departure Time Card
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showEditDatePicker = true },
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF8FAFC),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(36.dp),
                                shape = CircleShape,
                                color = TLPaleBlue
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = TLBlue, modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SCHEDULED DEPARTURE TIME",
                                    style = Typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TLMutedText,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (editTime.isBlank()) "Tap to select departure date & time" else editTime,
                                    style = Typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (editTime.isBlank()) TLMutedText else IOSNavy
                                )
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TLMutedText, modifier = Modifier.size(18.dp))
                        }
                    }

                    // Contribution / Fee Input
                    OutlinedTextField(
                        value = editContribution,
                        onValueChange = { editContribution = it },
                        label = {
                            Text(
                                if (post.type == PostType.SHOPPING) "Helper Fee / Contribution (OMR)"
                                else if (post.type == PostType.PARCEL) "Delivery Fee (OMR)"
                                else "Passenger Contribution (OMR)"
                            )
                        },
                        leadingIcon = {
                            Surface(
                                modifier = Modifier.padding(start = 8.dp).size(32.dp),
                                shape = CircleShape,
                                color = TLPaleBlue
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Payments, contentDescription = null, tint = TLBlue, modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TLBlue,
                            unfocusedBorderColor = Color(0xFFE2E8F0),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color(0xFFF8FAFC),
                            focusedLabelColor = TLBlue,
                            unfocusedLabelColor = TLMutedText
                        )
                    )

                    // Post-type specific inputs
                    when (post.type) {
                        PostType.SHOPPING -> {
                            // Max Requests Capacity Stepper
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFF8FAFC),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            modifier = Modifier.size(36.dp),
                                            shape = CircleShape,
                                            color = Color(0xFFE0F2FE)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = Color(0xFF0284C7), modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "REQUESTS LIMIT",
                                                style = Typography.labelSmall,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TLMutedText,
                                                letterSpacing = 0.5.sp
                                            )
                                            Text(
                                                text = "$editMaxRequests requests max",
                                                style = Typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = IOSNavy
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = Color.White,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1))
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                        ) {
                                            IconButton(
                                                onClick = { if (editMaxRequests > 1) editMaxRequests-- },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = Color(0xFFDC2626), modifier = Modifier.size(14.dp))
                                            }
                                            Text(
                                                text = "$editMaxRequests",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = IOSNavy,
                                                modifier = Modifier.padding(horizontal = 6.dp)
                                            )
                                            IconButton(
                                                onClick = { if (editMaxRequests < 10) editMaxRequests++ },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = "Increase", tint = Color(0xFF16A34A), modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            // Trip Notes (Optional)
                            OutlinedTextField(
                                value = editHelperNotes,
                                onValueChange = { editHelperNotes = it },
                                label = { Text("Trip Notes (Optional)") },
                                placeholder = { Text("e.g. Can carry groceries & pharmacy items") },
                                leadingIcon = {
                                    Surface(
                                        modifier = Modifier.padding(start = 8.dp).size(32.dp),
                                        shape = CircleShape,
                                        color = TLPaleBlue
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Notes, contentDescription = null, tint = TLBlue, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                },
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = TLBlue,
                                    unfocusedBorderColor = Color(0xFFE2E8F0),
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color(0xFFF8FAFC),
                                    focusedLabelColor = TLBlue,
                                    unfocusedLabelColor = TLMutedText
                                )
                            )
                        }
                        PostType.TRAVEL -> {
                            // Vehicle Model
                            OutlinedTextField(
                                value = editVehicle,
                                onValueChange = { editVehicle = it },
                                label = { Text("Vehicle Model") },
                                placeholder = { Text("e.g. Toyota Camry 2022") },
                                leadingIcon = {
                                    Surface(
                                        modifier = Modifier.padding(start = 8.dp).size(32.dp),
                                        shape = CircleShape,
                                        color = TLPaleBlue
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = TLBlue, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = TLBlue,
                                    unfocusedBorderColor = Color(0xFFE2E8F0),
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color(0xFFF8FAFC),
                                    focusedLabelColor = TLBlue,
                                    unfocusedLabelColor = TLMutedText
                                )
                            )

                            // Seats Stepper Card
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFF8FAFC),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            modifier = Modifier.size(36.dp),
                                            shape = CircleShape,
                                            color = TLPaleBlue
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.AirlineSeatReclineNormal, contentDescription = null, tint = TLBlue, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "AVAILABLE SEATS",
                                                style = Typography.labelSmall,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TLMutedText,
                                                letterSpacing = 0.5.sp
                                            )
                                            Text(
                                                text = "$editSeats seats",
                                                style = Typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = IOSNavy
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = Color.White,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1))
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                        ) {
                                            IconButton(
                                                onClick = { if (editSeats > 1) editSeats-- },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = Color(0xFFDC2626), modifier = Modifier.size(14.dp))
                                            }
                                            Text(
                                                text = "$editSeats",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = IOSNavy,
                                                modifier = Modifier.padding(horizontal = 6.dp)
                                            )
                                            IconButton(
                                                onClick = { if (editSeats < 8) editSeats++ },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = "Increase", tint = Color(0xFF16A34A), modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        else -> {}
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEditDialog = false
                        val parsedContrib = editContribution.toDoubleOrNull()
                        when (post.type) {
                            PostType.SHOPPING -> {
                                val currentShopping = post.shoppingDetails ?: ShoppingOfferDetails(
                                    locationName = post.origin ?: "Store",
                                    deliveryArea = post.destination ?: "Any Nearby place"
                                )
                                val updatedShopping = currentShopping.copy(
                                    helperContribution = parsedContrib,
                                    maxRequests = editMaxRequests,
                                    helperNotes = editHelperNotes.ifBlank { null }
                                )
                                val updatedPost = post.copy(
                                    scheduledTime = editTime,
                                    rawContributionAmount = parsedContrib,
                                    shoppingDetails = updatedShopping
                                )
                                onUpdatePost(updatedPost)
                            }
                            PostType.PARCEL -> {
                                val currentParcel = post.parcelDetails
                                val updatedParcel = currentParcel?.copy(
                                    deliveryFee = parsedContrib
                                )
                                val updatedPost = post.copy(
                                    scheduledTime = editTime,
                                    rawContributionAmount = parsedContrib,
                                    parcelDetails = updatedParcel
                                )
                                onUpdatePost(updatedPost)
                            }
                            else -> {
                                val currentTravel = post.travelDetails ?: TravelDetails()
                                val updatedTravel = currentTravel.copy(
                                    contributionAmount = parsedContrib ?: currentTravel.contributionAmount ?: 0.0,
                                    seatsCount = editSeats,
                                    vehicleModel = editVehicle
                                )
                                val updatedPost = post.copy(
                                    scheduledTime = editTime,
                                    rawContributionAmount = parsedContrib ?: 0.0,
                                    rawVehicleModel = editVehicle,
                                    rawSeatsAvailable = editSeats,
                                    travelDetails = updatedTravel
                                )
                                onUpdatePost(updatedPost)
                            }
                        }
                    },
                    modifier = Modifier.height(46.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TLBlue),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Changes", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showEditDialog = false },
                    modifier = Modifier.height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF475569))
                ) {
                    Text("Cancel", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(32.dp),
                    shape = CircleShape,
                    color = TLPaleBlue
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (post.type == PostType.SHOPPING) Icons.Default.ShoppingBag else Icons.Default.DirectionsCar,
                            contentDescription = null,
                            tint = TLBlue,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when (post.type) {
                        PostType.SHOPPING -> "Shopping Trip Management"
                        PostType.PARCEL -> "Delivery Management"
                        else -> "Ride Management"
                    },
                    style = Typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = IOSNavy
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Edit Button
                OutlinedButton(
                    onClick = { showEditDialog = true },
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, TLBlue),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = TLBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Edit", color = TLBlue, fontWeight = FontWeight.Bold, style = Typography.bodyMedium, maxLines = 1)
                }

                // Cancel Button
                if (post.status != "Cancelled") {
                    OutlinedButton(
                        onClick = { showCancelConfirm = true },
                        modifier = Modifier.weight(1f).height(42.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF3B30)),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        Icon(Icons.Default.Cancel, contentDescription = null, tint = Color(0xFFFF3B30), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Cancel", color = Color(0xFFFF3B30), fontWeight = FontWeight.Bold, style = Typography.bodyMedium, maxLines = 1)
                    }
                }

                // Delete Button
                Button(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF3B30)),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Delete", color = Color.White, fontWeight = FontWeight.Bold, style = Typography.bodyMedium, maxLines = 1)
                }
            }
        }
    }
}

// Section 6: Compact Ride Statistics Cards
@Composable
fun IOSRideStatisticsRow(post: Post) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (post.type) {
            PostType.TRAVEL -> {
                val label = if (post.category == PostCategory.OFFER) "Seats" else "Passengers"
                val value = if (post.category == PostCategory.OFFER) "${post.seatsAvailable ?: 0} left" else "${post.travelDetails?.passengerCount ?: 1} people"
                val contribVal = if (post.contributionAmount != null) com.example.travelloop.ui.util.CountryManager.formatAmount(post.contributionAmount) else "Not specified"
                val vehicleVal = post.vehicleModel ?: "Not specified"

                IOSStatCard(modifier = Modifier.weight(1f), icon = Icons.Default.EventSeat, label = label, value = value, iconColor = IOSGreen)
                IOSStatCard(modifier = Modifier.weight(1f), icon = Icons.Default.VolunteerActivism, label = "Contrib.", value = contribVal, iconColor = IOSBlue)
                IOSStatCard(modifier = Modifier.weight(1f), icon = Icons.Default.DirectionsCar, label = "Vehicle", value = vehicleVal, iconColor = IOSNavy)
            }
            PostType.PARCEL -> {
                IOSStatCard(modifier = Modifier.weight(1f), icon = Icons.Default.Inventory2, label = "Category", value = post.parcelDetails?.category ?: "Package", iconColor = IOSBlue)
                IOSStatCard(modifier = Modifier.weight(1f), icon = Icons.Default.Scale, label = "Weight", value = "${post.parcelDetails?.weightKg ?: 0.0} kg", iconColor = IOSNavy)
                IOSStatCard(modifier = Modifier.weight(1f), icon = Icons.Default.Payments, label = "Fee", value = com.example.travelloop.ui.util.CountryManager.formatAmount(post.parcelDetails?.deliveryFee), iconColor = IOSGreen)
            }
            PostType.SHOPPING -> {
                IOSStatCard(modifier = Modifier.weight(1f), icon = Icons.Default.ShoppingBasket, label = "Capacity", value = post.shoppingDetails?.capacityType ?: "Medium", iconColor = IOSBlue)
                IOSStatCard(modifier = Modifier.weight(1f), icon = Icons.Default.Payments, label = "Max Value", value = com.example.travelloop.ui.util.CountryManager.formatAmount(post.shoppingDetails?.maxOrderValue), iconColor = IOSNavy)
                IOSStatCard(modifier = Modifier.weight(1f), icon = Icons.Default.PersonAdd, label = "Requests", value = "${post.shoppingDetails?.maxRequests ?: 0} limit", iconColor = IOSGreen)
            }
            PostType.OTHER -> {
                IOSStatCard(modifier = Modifier.weight(1f), icon = Icons.Default.Info, label = "Priority", value = post.announcementDetails?.urgency ?: "Normal", iconColor = IOSBlue)
                IOSStatCard(modifier = Modifier.weight(1f), icon = Icons.Default.Update, label = "Expires", value = post.announcementDetails?.expiryTime ?: "Never", iconColor = IOSNavy)
            }
        }
    }
}

@Composable
fun IOSStatCard(modifier: Modifier, icon: ImageVector, label: String, value: String, iconColor: Color) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = IOSCardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, IOSBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = label, style = Typography.bodySmall, color = IOSSecondaryText, fontSize = 11.sp)
            Text(text = value, style = Typography.bodySmall, fontWeight = FontWeight.Bold, color = IOSPrimaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// Section 7: Segmented Tabs (Overview | Route | People)
@Composable
fun IOSSegmentedTabs(
    tabs: List<String>,
    selectedTab: Int,
    onTabSelect: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = IOSBorder.copy(alpha = 0.5f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { index, title ->
                val isSelected = selectedTab == index
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clickable { onTabSelect(index) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) IOSCardBg else Color.Transparent,
                    shadowElevation = if (isSelected) 2.dp else 0.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = title,
                            style = Typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) IOSNavy else IOSSecondaryText
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OverviewTabContent(post: Post) {
    Column(modifier = Modifier.padding(vertical = 12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = IOSCardBg),
            border = androidx.compose.foundation.BorderStroke(1.dp, IOSBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Overview", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = IOSNavy)
                Spacer(modifier = Modifier.height(8.dp))

                val desc = post.description ?: "No additional information provided."
                Text(text = desc, style = Typography.bodyMedium, color = IOSPrimaryText)

                if (post.type == PostType.TRAVEL) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = "Preferences", style = Typography.titleSmall, fontWeight = FontWeight.Bold, color = IOSNavy)
                    Spacer(modifier = Modifier.height(8.dp))

                    val tags = mutableListOf<String>()
                    if (post.travelDetails?.hasAc == true) tags.add("Air Conditioned")
                    tags.addAll(post.travelDetails?.preferences ?: emptyList())

                    if (tags.isEmpty()) {
                        Text(text = "Standard preferences", style = Typography.bodySmall, color = IOSSecondaryText)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            tags.forEach { tag ->
                                Surface(color = IOSPaleBlue, shape = RoundedCornerShape(100.dp)) {
                                    Text(text = tag, style = Typography.bodySmall, color = IOSBlue, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RouteTabContent(
    post: Post,
    userDistanceToStart: String? = null,
    directionsService: com.example.travelloop.data.location.DirectionsService
) {
    val context = LocalContext.current
    val savedPolyline = post.routeInfo?.encodedPolyline
    
    var dynamicPath by remember(savedPolyline) {
        mutableStateOf(
            savedPolyline?.let { com.example.travelloop.ui.util.PolylineUtil.decode(it) } ?: emptyList()
        )
    }
    var isFetchingRoute by remember { mutableStateOf(false) }
    var routeError by remember { mutableStateOf<String?>(null) }

    val startLat = post.travelDetails?.originLat
    val startLng = post.travelDetails?.originLng
    val destLat = post.travelDetails?.destLat
    val destLng = post.travelDetails?.destLng

    // Geocode fallback if LatLngs are missing
    val originLatLng = remember(startLat, post.origin) {
        if (startLat != null && startLat != 0.0 && startLng != null && startLng != 0.0) {
            LatLng(startLat, startLng)
        } else {
            try {
                val geocoder = android.location.Geocoder(context, Locale.getDefault())
                val addresses = geocoder.getFromLocationName(post.origin ?: "Muscat", 1)
                if (addresses?.isNotEmpty() == true) {
                    LatLng(addresses[0].latitude, addresses[0].longitude)
                } else LatLng(23.5880, 58.3829)
            } catch (e: Exception) {
                LatLng(23.5880, 58.3829)
            }
        }
    }

    val destLatLng = remember(destLat, post.destination) {
        if (destLat != null && destLat != 0.0 && destLng != null && destLng != 0.0) {
            LatLng(destLat, destLng)
        } else {
            try {
                val geocoder = android.location.Geocoder(context, Locale.getDefault())
                val addresses = geocoder.getFromLocationName(post.destination ?: "Nizwa", 1)
                if (addresses?.isNotEmpty() == true) {
                    LatLng(addresses[0].latitude, addresses[0].longitude)
                } else LatLng(22.9333, 57.5333)
            } catch (e: Exception) {
                LatLng(22.9333, 57.5333)
            }
        }
    }

    // Compute route dynamically using Google Routes API if not already stored
    LaunchedEffect(originLatLng, destLatLng) {
        if (dynamicPath.isEmpty()) {
            isFetchingRoute = true
            routeError = null
            try {
                val routeInfo = directionsService.getRoute(originLatLng, destLatLng)
                if (routeInfo?.encodedPolyline != null) {
                    val decoded = com.example.travelloop.ui.util.PolylineUtil.decode(routeInfo.encodedPolyline)
                    if (decoded.isNotEmpty()) {
                        dynamicPath = decoded
                    } else {
                        routeError = "Google Maps API: Enable Billing on Google Cloud Console (console.cloud.google.com/billing)"
                    }
                } else {
                    routeError = "Google Maps API: Enable Billing on Google Cloud Console (console.cloud.google.com/billing)"
                }
            } catch (e: Exception) {
                routeError = "Google Maps API: Enable Billing on Google Cloud Console (console.cloud.google.com/billing)"
            } finally {
                isFetchingRoute = false
            }
        }
    }

    Column(modifier = Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Distance from Current Location Banner
        if (!userDistanceToStart.isNullOrBlank()) {
            Surface(
                color = IOSPaleGreen,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = null, tint = IOSGreen, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Distance from your location to Start Point (A):", style = Typography.labelSmall, color = IOSSecondaryText)
                        Text(userDistanceToStart, style = Typography.bodyMedium, fontWeight = FontWeight.Bold, color = IOSPrimaryText)
                    }
                }
            }
        }

        // Map Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp),
            shape = RoundedCornerShape(18.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, IOSBorder)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val cameraPositionState = rememberCameraPositionState {
                    position = CameraPosition.fromLatLngZoom(originLatLng, 10f)
                }

                LaunchedEffect(originLatLng, destLatLng, dynamicPath) {
                    val boundsBuilder = LatLngBounds.builder().apply {
                        include(originLatLng)
                        include(destLatLng)
                        dynamicPath.forEach { include(it) }
                    }
                    try {
                        cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 100))
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    uiSettings = MapUiSettings(zoomControlsEnabled = false, tiltGesturesEnabled = false)
                ) {
                    Marker(state = rememberMarkerState(position = originLatLng), title = "A. ${post.origin ?: "Origin"}")
                    Marker(state = rememberMarkerState(position = destLatLng), title = "B. ${post.destination ?: "Destination"}")
                    
                    if (dynamicPath.isNotEmpty()) {
                        Polyline(
                            points = dynamicPath,
                            color = Color(0xFF1A73E8), // Official Google Maps Blue
                            width = 12f
                        )
                    }
                }

                if (isFetchingRoute) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = Color.White)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Calculating road route...", color = Color.White, style = Typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        // Error message if Routes API failed
        if (routeError != null && dynamicPath.isEmpty()) {
            Surface(
                color = Color(0xFFFFE5E5),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = IOSRed, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(routeError!!, color = IOSRed, style = Typography.bodySmall, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Navigation Action Buttons
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Button 1: Navigate from My Location to Start Point (A)
            Button(
                onClick = {
                    val destParam = "${originLatLng.latitude},${originLatLng.longitude}"
                    val mapsUrl = "https://www.google.com/maps/dir/?api=1&destination=$destParam"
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
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IOSGreen)
            ) {
                Icon(Icons.Default.Navigation, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Navigate My Location → Start Point (A)", color = Color.White, fontWeight = FontWeight.Bold, style = Typography.bodyMedium)
            }

            // Button 2: Full Route Directions (A -> B)
            OutlinedButton(
                onClick = {
                    val originParam = "${originLatLng.latitude},${originLatLng.longitude}"
                    val destParam = "${destLatLng.latitude},${destLatLng.longitude}"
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
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, IOSBlue)
            ) {
                Icon(Icons.Default.Map, contentDescription = null, tint = IOSBlue, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Directions in Google Maps (A → B)", color = IOSBlue, fontWeight = FontWeight.Bold, style = Typography.bodyMedium)
            }
        }

        // Ordered Journey Stops Timeline
        Text(text = "Journey Stops (Click to navigate)", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = IOSNavy)

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = IOSCardBg),
            border = androidx.compose.foundation.BorderStroke(1.dp, IOSBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                NumberedStopItem(
                    letter = "A",
                    title = post.origin ?: "Origin",
                    subtitle = "Start Point",
                    time = post.scheduledTime ?: "Start",
                    badgeColor = IOSGreen,
                    isLast = false,
                    onClickNavigate = {
                        val destParam = "${originLatLng.latitude},${originLatLng.longitude}"
                        val mapsUrl = "https://www.google.com/maps/dir/?api=1&destination=$destParam"
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mapsUrl)))
                    }
                )
                NumberedStopItem(
                    letter = "B",
                    title = post.destination ?: "Destination",
                    subtitle = "End Point",
                    time = "",
                    badgeColor = IOSBlue,
                    isLast = true,
                    onClickNavigate = {
                        val destParam = "${destLatLng.latitude},${destLatLng.longitude}"
                        val mapsUrl = "https://www.google.com/maps/dir/?api=1&destination=$destParam"
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mapsUrl)))
                    }
                )
            }
        }
    }
}

@Composable
fun NumberedStopItem(
    letter: String,
    title: String,
    subtitle: String,
    time: String,
    badgeColor: Color,
    isLast: Boolean = false,
    onClickNavigate: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClickNavigate() }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                modifier = Modifier.size(32.dp),
                shape = CircleShape,
                color = badgeColor
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = letter, style = Typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            if (!isLast) {
                Box(modifier = Modifier.width(2.dp).height(28.dp).background(IOSBorder))
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = Typography.bodyMedium, fontWeight = FontWeight.Bold, color = IOSPrimaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) {
                Text(text = subtitle, style = Typography.bodySmall, color = IOSSecondaryText)
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (time.isNotBlank()) {
                Text(text = time, style = Typography.bodySmall, color = IOSBlue, fontWeight = FontWeight.Medium)
            }
            Surface(
                modifier = Modifier.size(28.dp),
                shape = CircleShape,
                color = IOSPaleBlue
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Navigation, contentDescription = null, tint = IOSBlue, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@Composable
fun PeopleTabContent(post: Post) {
    Column(modifier = Modifier.padding(vertical = 12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = IOSCardBg),
            border = androidx.compose.foundation.BorderStroke(1.dp, IOSBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Capacity Information", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = IOSNavy)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "Details are visible only where members choose to share them.", style = Typography.bodySmall, color = IOSSecondaryText)

                Spacer(modifier = Modifier.height(16.dp))

                val total = post.totalCapacity
                val available = post.seatsAvailable ?: total
                val confirmed = (total - available).coerceAtLeast(0)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = IOSNavy
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "$available seats available", style = Typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(text = "Total capacity $total seats ($confirmed confirmed)", style = Typography.bodySmall, color = IOSPaleBlue)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShoppingOverviewContent(post: Post) {
    Column(modifier = Modifier.padding(vertical = 12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = IOSCardBg),
            border = androidx.compose.foundation.BorderStroke(1.dp, IOSBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "About this shopping trip", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = IOSNavy)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = post.description ?: "No notes provided.", style = Typography.bodyMedium)

                Spacer(modifier = Modifier.height(16.dp))

                Text(text = "Accepted Categories", style = Typography.titleSmall, fontWeight = FontWeight.Bold, color = IOSNavy)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (category in post.acceptedShoppingCategories) {
                        Surface(color = IOSPaleBlue, shape = RoundedCornerShape(100.dp)) {
                            Text(text = category, style = Typography.bodySmall, color = IOSBlue, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShopTabContent(post: Post) {
    Column(modifier = Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = IOSCardBg),
            border = androidx.compose.foundation.BorderStroke(1.dp, IOSBorder)
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Store, contentDescription = null, tint = IOSBlue, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(text = "Shopping Location", style = Typography.labelSmall, color = IOSSecondaryText)
                    Text(text = post.shoppingLocationName ?: "Store", style = Typography.bodyLarge, fontWeight = FontWeight.Bold, color = IOSPrimaryText)
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = IOSCardBg),
            border = androidx.compose.foundation.BorderStroke(1.dp, IOSBorder)
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.NearMe, contentDescription = null, tint = IOSGreen, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(text = "Delivery Area", style = Typography.labelSmall, color = IOSSecondaryText)
                    Text(text = post.deliveryArea ?: "Area", style = Typography.bodyLarge, fontWeight = FontWeight.Bold, color = IOSPrimaryText)
                }
            }
        }
    }
}

@Composable
fun ShoppingRequestsTabContent(post: Post) {
    Column(modifier = Modifier.padding(vertical = 12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = IOSNavy)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                val available = (post.maxRequests ?: 0) - post.acceptedRequestsCount
                Text(text = "$available requests available", style = Typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                Text(text = "Capacity: ${post.capacityType ?: "Medium order"}", style = Typography.bodySmall, color = IOSPaleBlue)
            }
        }
    }
}

// Section 9: Fixed Bottom Action Bar (Navy, 54dp Height)
@Composable
fun StickyJoinAction(
    requestStatus: RequestStatus?,
    isOwner: Boolean,
    onJoinClick: () -> Unit,
    onManageJourneyClick: () -> Unit = {}
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = IOSCardBg,
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = IOSBorder)
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                if (isOwner) {
                    Button(
                        onClick = onManageJourneyClick,
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IOSNavy)
                    ) {
                        Text(text = "Manage Journey", color = Color.White, fontWeight = FontWeight.Bold, style = Typography.titleMedium)
                    }
                } else {
                    val (buttonText, buttonColor, enabled) = when (requestStatus) {
                        RequestStatus.PENDING -> Triple("Request Pending", Color.Gray, false)
                        RequestStatus.ACCEPTED -> Triple("Accepted", IOSGreen, false)
                        RequestStatus.DECLINED -> Triple("Declined", IOSRed, false)
                        else -> Triple("Request to Join", IOSBlue, true)
                    }

                    Button(
                        onClick = onJoinClick,
                        enabled = enabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = buttonColor, disabledContainerColor = buttonColor.copy(alpha = 0.6f))
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = buttonText, style = Typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            if (enabled) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.Default.PersonAdd, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StickyShoppingAction(
    shoppingRequest: ShoppingRequest?,
    isOwner: Boolean,
    isSending: Boolean = false,
    ownerPhone: String? = null,
    onJoinClick: () -> Unit,
    onManageClick: () -> Unit,
    onViewMyRequestClick: (String) -> Unit = {},
    onWithdrawClick: () -> Unit = {},
    onReviewOfferClick: () -> Unit = {},
    onConfirmAssignmentClick: () -> Unit = {},
    onBrowseOtherOffersClick: () -> Unit = {}
) {
    val context = LocalContext.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = IOSCardBg,
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = IOSBorder)
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                if (isOwner) {
                    Button(
                        onClick = onManageClick,
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IOSNavy)
                    ) {
                        Text(text = "Manage Shopping Requests", color = Color.White, fontWeight = FontWeight.Bold, style = Typography.titleMedium)
                    }
                } else {
                    val isRtl = com.example.travelloop.ui.util.LanguageManager.currentLanguage.isRtl

                    if (isSending) {
                        Button(
                            onClick = { },
                            enabled = false,
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(disabledContainerColor = IOSBlue.copy(alpha = 0.6f))
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (isRtl) "جاري إرسال الطلب…" else "Sending Request…",
                                    style = Typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        val logicalStatus = shoppingRequest?.status?.logicalStatus ?: LogicalShoppingStatus.NOT_REQUESTED

                        when (logicalStatus) {
                            LogicalShoppingStatus.PENDING -> {
                                // STATE B — PENDING
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEBF5FF)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, IOSBlue.copy(alpha = 0.3f))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = IOSBlue, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = com.example.travelloop.ui.util.LanguageManager.getString("request_sent_waiting"),
                                                style = Typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = IOSNavy
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = if (isRtl) "تم إرسال طلبك. سيتم إشعارك عندما يرد المساعد." else "Your request has been sent. You'll be notified when the helper responds.",
                                            style = Typography.bodySmall,
                                            color = IOSSecondaryText
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TextButton(onClick = onWithdrawClick) {
                                                Text(com.example.travelloop.ui.util.LanguageManager.getString("withdraw_request"), color = IOSRed, style = Typography.labelMedium)
                                            }
                                            Button(
                                                onClick = { shoppingRequest?.id?.let(onViewMyRequestClick) },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = IOSBlue),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                            ) {
                                                Text(com.example.travelloop.ui.util.LanguageManager.getString("view_my_request"), color = Color.White, style = Typography.labelMedium, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }

                            LogicalShoppingStatus.NEGOTIATING -> {
                                // STATE C — NEGOTIATING
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E5)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFB300))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("☕", fontSize = 18.sp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = com.example.travelloop.ui.util.LanguageManager.getString("tea_amount_discussion"),
                                                style = Typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = IOSNavy
                                            )
                                        }
                                        if (shoppingRequest?.counterContribution != null || shoppingRequest?.teaAmount != null) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "${shoppingRequest.currency} ${String.format(Locale.US, "%.3f", shoppingRequest.counterContribution ?: shoppingRequest.teaAmount)}",
                                                style = Typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = IOSNavy
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Button(
                                            onClick = onReviewOfferClick,
                                            modifier = Modifier.fillMaxWidth().height(44.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9500))
                                        ) {
                                            Text(com.example.travelloop.ui.util.LanguageManager.getString("view_offer"), color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            LogicalShoppingStatus.ACCEPTED -> {
                                // STATE D — ACCEPTED
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F8F1)),
                                    border = androidx.compose.foundation.BorderStroke(1.5.dp, IOSGreen)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = IOSGreen, modifier = Modifier.size(24.dp))
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = com.example.travelloop.ui.util.LanguageManager.getString("request_accepted_banner"),
                                                style = Typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = IOSNavy
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = com.example.travelloop.ui.util.LanguageManager.getString("contact_helper_disclaimer"),
                                            style = Typography.bodySmall,
                                            color = IOSNavy
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = com.example.travelloop.ui.util.LanguageManager.getString("financial_disclaimer"),
                                            style = Typography.bodySmall,
                                            color = IOSSecondaryText
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Button(
                                            onClick = { shoppingRequest?.id?.let(onViewMyRequestClick) },
                                            modifier = Modifier.fillMaxWidth().height(46.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = IOSGreen)
                                        ) {
                                            Text(com.example.travelloop.ui.util.LanguageManager.getString("view_accepted_request"), color = Color.White, fontWeight = FontWeight.Bold)
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        // Direct Communication Buttons (Call & WhatsApp)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    val phone = ownerPhone ?: "99887766"
                                                    val intent = Intent(Intent.ACTION_DIAL).apply {
                                                        data = Uri.parse("tel:$phone")
                                                    }
                                                    context.startActivity(intent)
                                                },
                                                modifier = Modifier.weight(1f).height(40.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, IOSBlue),
                                                contentPadding = PaddingValues(horizontal = 4.dp)
                                            ) {
                                                Icon(Icons.Default.Phone, contentDescription = null, tint = IOSBlue, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(com.example.travelloop.ui.util.LanguageManager.getString("call"), color = IOSBlue, fontWeight = FontWeight.Bold, style = Typography.labelMedium)
                                            }

                                            Button(
                                                onClick = {
                                                    val rawPhone = ownerPhone ?: "96899887766"
                                                    val cleanPhone = rawPhone.replace("[^0-9]".toRegex(), "")
                                                    val message = "Hello! I saw your shopping help post on TravelLoop and want to coordinate my accepted request."
                                                    val encodedMessage = Uri.encode(message)
                                                    val whatsappUrl = if (cleanPhone.isNotBlank()) {
                                                        "https://api.whatsapp.com/send?phone=$cleanPhone&text=$encodedMessage"
                                                    } else {
                                                        "https://api.whatsapp.com/send?text=$encodedMessage"
                                                    }
                                                    try {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(whatsappUrl)))
                                                    } catch (e: Exception) {
                                                        Toast.makeText(context, "WhatsApp is not installed on this device", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                modifier = Modifier.weight(1.2f).height(40.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = IOSGreen),
                                                contentPadding = PaddingValues(horizontal = 4.dp)
                                            ) {
                                                Icon(Icons.Default.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("WhatsApp", color = Color.White, fontWeight = FontWeight.Bold, style = Typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }

                            LogicalShoppingStatus.DECLINED -> {
                                // STATE E — DECLINED
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0F0)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, IOSRed.copy(alpha = 0.3f))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Cancel, contentDescription = null, tint = IOSRed, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = com.example.travelloop.ui.util.LanguageManager.getString("request_declined"),
                                                style = Typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = IOSRed
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = com.example.travelloop.ui.util.LanguageManager.getString("helper_declined_desc"),
                                            style = Typography.bodySmall,
                                            color = IOSSecondaryText
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = onBrowseOtherOffersClick,
                                            modifier = Modifier.fillMaxWidth().height(44.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = IOSBlue)
                                        ) {
                                            Text(com.example.travelloop.ui.util.LanguageManager.getString("browse_other_offers"), color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            LogicalShoppingStatus.CANCELLED -> {
                                // STATE F — CANCELLED
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, IOSBorder)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Info, contentDescription = null, tint = IOSSecondaryText, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = com.example.travelloop.ui.util.LanguageManager.getString("request_cancelled"),
                                                style = Typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = IOSPrimaryText
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = com.example.travelloop.ui.util.LanguageManager.getString("request_cancelled_desc"),
                                            style = Typography.bodySmall,
                                            color = IOSSecondaryText
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = onJoinClick,
                                            modifier = Modifier.fillMaxWidth().height(48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = IOSBlue)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(com.example.travelloop.ui.util.LanguageManager.getString("request_shopping_help"), color = Color.White, fontWeight = FontWeight.Bold)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Icon(Icons.Default.ShoppingBasket, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            LogicalShoppingStatus.COMPLETED -> {
                                // STATE G — COMPLETED
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = IOSPaleGreen),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, IOSGreen.copy(alpha = 0.3f))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = IOSGreen, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = com.example.travelloop.ui.util.LanguageManager.getString("shopping_completed"),
                                                style = Typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = IOSGreen
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (isRtl) "تم اكتمال طلب مساعدة التسوق بنجاح." else "This shopping help request has been successfully completed.",
                                            style = Typography.bodySmall,
                                            color = IOSSecondaryText
                                        )
                                    }
                                }
                            }

                            LogicalShoppingStatus.NOT_REQUESTED -> {
                                // STATE A — NOT REQUESTED
                                Button(
                                    onClick = onJoinClick,
                                    modifier = Modifier.fillMaxWidth().height(54.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = IOSBlue)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = com.example.travelloop.ui.util.LanguageManager.getString("request_shopping_help"),
                                            style = Typography.titleMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(Icons.Default.ShoppingBasket, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShoppingRequestForm(
    postId: String,
    onDismiss: () -> Unit,
    onSubmit: (ShoppingRequest) -> Unit
) {
    com.example.travelloop.ui.screens.shoploop.ShoppingRequestForm3Step(
        postId = postId,
        onDismiss = onDismiss,
        onSubmit = onSubmit
    )
}
