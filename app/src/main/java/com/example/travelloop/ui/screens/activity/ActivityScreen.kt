package com.example.travelloop.ui.screens.activity

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.travelloop.domain.model.*
import com.example.travelloop.ui.components.base.*
import com.example.travelloop.ui.theme.*
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityScreen(
    onHomeClick: () -> Unit,
    onExploreClick: () -> Unit,
    onCreatePost: () -> Unit,
    onProfileClick: () -> Unit,
    onNavigateBack: () -> Unit,
    onPostClick: (String) -> Unit = {},
    onShoppingRequestClick: (String) -> Unit = {},
    viewModel: ActivityViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        com.example.travelloop.ui.util.LanguageManager.getString("requests"),
        com.example.travelloop.ui.util.LanguageManager.getString("matched"),
        com.example.travelloop.ui.util.LanguageManager.getString("journeys")
    )
    
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var requestSubTab by remember { mutableIntStateOf(0) } // 0 = Received, 1 = Sent

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.observeActivity()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var isRefreshing by remember { mutableStateOf(false) }
    var selectedPassengerRequest by remember { mutableStateOf<com.example.travelloop.domain.model.JoinRequest?>(null) }
    var selectedPassengerProfileForPopup by remember { mutableStateOf<com.example.travelloop.domain.model.UserProfile?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TLMist)
    ) {
        if (selectedPassengerRequest != null) {
            PassengerDetailsModal(
                request = selectedPassengerRequest!!,
                onDismiss = { selectedPassengerRequest = null },
                onApprove = {
                    viewModel.acceptRequest(selectedPassengerRequest!!)
                    selectedPassengerRequest = null
                },
                onDecline = {
                    viewModel.declineRequest(selectedPassengerRequest!!)
                    selectedPassengerRequest = null
                },
                onViewPassengerProfile = { profile ->
                    selectedPassengerProfileForPopup = profile
                }
            )
        }

        if (selectedPassengerProfileForPopup != null) {
            ModalBottomSheet(
                onDismissRequest = { selectedPassengerProfileForPopup = null },
                containerColor = TLMist,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                com.example.travelloop.ui.screens.profile.PublicProfileScreen(
                    profile = selectedPassengerProfileForPopup!!,
                    onNavigateBack = { selectedPassengerProfileForPopup = null }
                )
            }
        }
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                scope.launch {
                    isRefreshing = true
                    viewModel.observeActivity()
                    kotlinx.coroutines.delay(800)
                    isRefreshing = false
                }
            },
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Header
                ActivityHeader()

                // Tabs
                TabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = Color.White,
                    contentColor = TLBlue,
                    divider = { HorizontalDivider(color = TLDivider) }
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTabIndex == index,
                            onClick = { selectedTabIndex = index },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(title, style = Typography.titleSmall)
                                    val pendingCount = state.requestsReceived.count { it.status == com.example.travelloop.domain.model.RequestStatus.PENDING } + state.requestsSent.count { it.status == com.example.travelloop.domain.model.RequestStatus.PENDING }
                                    if (index == 0 && pendingCount > 0) {
                                        Badge(containerColor = TLBlue, contentColor = Color.White, modifier = Modifier.padding(start = 4.dp)) {
                                            Text("$pendingCount")
                                        }
                                    }
                                }
                            }
                        )
                    }
                }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (selectedTabIndex) {
                    0 -> { // Requests
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.weight(1f).height(38.dp).clickable { requestSubTab = 0 },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (requestSubTab == 0) TLBlue else TLWhite,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, if (requestSubTab == 0) TLBlue else TLDivider)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("Received (${state.requestsReceived.size + state.shoppingRequestsHelping.size})", color = if (requestSubTab == 0) Color.White else TLNavy, fontWeight = FontWeight.Bold, style = Typography.bodySmall)
                                    }
                                }

                                Surface(
                                    modifier = Modifier.weight(1f).height(38.dp).clickable { requestSubTab = 1 },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (requestSubTab == 1) TLBlue else TLWhite,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, if (requestSubTab == 1) TLBlue else TLDivider)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("Sent (${state.requestsSent.size + state.shoppingRequestsSent.size})", color = if (requestSubTab == 1) Color.White else TLNavy, fontWeight = FontWeight.Bold, style = Typography.bodySmall)
                                    }
                                }
                            }
                        }

                        if (requestSubTab == 0) {
                            if (state.requestsReceived.isEmpty() && state.shoppingRequestsHelping.isEmpty()) {
                                item { Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { Text("No incoming requests yet", color = TLMutedText) } }
                            } else {
                                items(state.requestsReceived) { request ->
                                    ActivityCard(
                                        id = request.id ?: "",
                                        title = "${request.senderName ?: "Passenger"} requested ${request.seatsRequested} seat(s)",
                                        description = "${request.postOrigin} → ${request.postDestination} · ${request.scheduledTime}",
                                        time = request.status.name,
                                        icon = Icons.Default.PersonAdd,
                                        iconColor = TLBlue,
                                        iconBg = TLPaleBlue,
                                        showActions = request.status == com.example.travelloop.domain.model.RequestStatus.PENDING,
                                        onClick = { selectedPassengerRequest = request },
                                        onAccept = { viewModel.acceptRequest(request) },
                                        onDecline = { viewModel.declineRequest(request) },
                                        onHide = { id -> viewModel.hideItem(id) },
                                        isHidden = state.hiddenItems.contains(request.id)
                                    )
                                }
                                items(state.shoppingRequestsHelping) { shopReq ->
                                    ActivityCard(
                                        id = shopReq.id ?: "",
                                        title = "Shopping Request: ${shopReq.itemDescription ?: "${shopReq.items.size} item(s)"}",
                                        description = "${shopReq.shopName ?: "Store"} → ${shopReq.deliveryArea} · Tea: ${shopReq.currency} ${shopReq.teaAmount}",
                                        time = shopReq.status.name,
                                        icon = Icons.Default.ShoppingBasket,
                                        iconColor = TLTeal,
                                        iconBg = TLPaleTeal,
                                        status = shopReq.status.name,
                                        onClick = { shopReq.id?.let { onShoppingRequestClick(it) } },
                                        onHide = { id -> viewModel.hideItem(id) },
                                        isHidden = state.hiddenItems.contains(shopReq.id)
                                    )
                                }
                            }
                        } else {
                            if (state.requestsSent.isEmpty() && state.shoppingRequestsSent.isEmpty()) {
                                item { Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { Text("No sent requests yet", color = TLMutedText) } }
                            } else {
                                items(state.requestsSent) { request ->
                                    ActivityCard(
                                        id = request.id ?: "",
                                        title = "Request sent to ${request.senderName ?: "Host"}",
                                        description = "${request.postOrigin} → ${request.postDestination} · ${request.seatsRequested} seat(s)",
                                        time = request.scheduledTime ?: "Today",
                                        icon = Icons.Default.Outbond,
                                        iconColor = TLNavy,
                                        iconBg = Color(0xFFF2F2F7),
                                        status = request.status.name,
                                        onClick = { onPostClick(request.postId) },
                                        onHide = { id -> viewModel.hideItem(id) },
                                        isHidden = state.hiddenItems.contains(request.id)
                                    )
                                }
                                items(state.shoppingRequestsSent) { shopReq ->
                                    ActivityCard(
                                        id = shopReq.id ?: "",
                                        title = "ShopLoop: ${shopReq.itemDescription ?: "${shopReq.items.size} item(s)"}",
                                        description = "${shopReq.shopName ?: "Store"} → ${shopReq.deliveryArea}",
                                        time = shopReq.status.name,
                                        icon = Icons.Default.ShoppingBag,
                                        iconColor = TLTeal,
                                        iconBg = TLPaleTeal,
                                        status = shopReq.status.name,
                                        onClick = { shopReq.id?.let { onShoppingRequestClick(it) } },
                                        onHide = { id -> viewModel.hideItem(id) },
                                        isHidden = state.hiddenItems.contains(shopReq.id)
                                    )
                                }
                            }
                        }
                    }
                    1 -> { // Matched
                        val matchedRequests = state.requestsSent.filter { it.status == com.example.travelloop.domain.model.RequestStatus.ACCEPTED }
                        val matchedShoppingRequests = (state.shoppingRequestsSent + state.shoppingRequestsHelping).filter { it.status == ShoppingRequestStatus.ACCEPTED || it.status == ShoppingRequestStatus.SHOPPING }
                        if (matchedRequests.isEmpty() && matchedShoppingRequests.isEmpty()) {
                            item { Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) { Text("No matches yet", color = TLMutedText) } }
                        } else {
                            if (matchedRequests.isNotEmpty()) {
                                item { SectionHeader("Journey Confirmed") }
                                items(matchedRequests) { request ->
                                    val ctx = androidx.compose.ui.platform.LocalContext.current
                                    ActivityCard(
                                        id = request.id ?: "",
                                        title = "Matched for your journey",
                                        description = "${request.postOrigin} → ${request.postDestination} · Ready",
                                        time = "Recently",
                                        icon = Icons.Default.CheckCircle,
                                        iconColor = TLGreen,
                                        iconBg = TLPaleGreen,
                                        status = "Confirmed",
                                        showContact = true,
                                        onClick = { onPostClick(request.postId) },
                                        onContactUser = {
                                            val phone = request.senderPhone ?: "99887766"
                                            val intent = Intent(Intent.ACTION_DIAL).apply {
                                                data = Uri.parse("tel:$phone")
                                            }
                                            ctx.startActivity(intent)
                                        },
                                        onHide = { id -> viewModel.hideItem(id) },
                                        isHidden = state.hiddenItems.contains(request.id)
                                    )
                                }
                            }
                            if (matchedShoppingRequests.isNotEmpty()) {
                                item { SectionHeader("Shopping Help Confirmed") }
                                items(matchedShoppingRequests) { shopReq ->
                                    ActivityCard(
                                        id = shopReq.id ?: "",
                                        title = "Shopping Help: ${shopReq.itemDescription ?: "${shopReq.items.size} item(s)"}",
                                        description = "${shopReq.shopName ?: "Store"} → ${shopReq.deliveryArea} · Tea: ${shopReq.currency} ${shopReq.teaAmount}",
                                        time = "Confirmed",
                                        icon = Icons.Default.CheckCircle,
                                        iconColor = TLGreen,
                                        iconBg = TLPaleGreen,
                                        status = shopReq.status.name,
                                        showContact = true,
                                        onClick = { shopReq.id?.let { onShoppingRequestClick(it) } },
                                        onContactUser = {
                                            shopReq.postId?.let { onPostClick(it) }
                                        },
                                        onHide = { id -> viewModel.hideItem(id) },
                                        isHidden = state.hiddenItems.contains(shopReq.id)
                                    )
                                }
                            }
                        }
                    }
                    2 -> { // Journeys
                        if (state.journeys.isEmpty()) {
                            item { Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) { Text("No journeys yet", color = TLMutedText) } }
                        } else {
                            items(state.journeys) { journey ->
                                ActivityCard(
                                    id = journey.id ?: "",
                                    title = "Journey status: ${journey.status}",
                                    description = "Track your journey in real-time.",
                                    time = "Recently",
                                    icon = Icons.Default.DirectionsCar,
                                    iconColor = TLBlue,
                                    iconBg = TLPaleBlue,
                                    showLiveAction = true,
                                    onClick = { onPostClick(journey.postId) },
                                    onHide = { id -> viewModel.hideItem(id) },
                                    isHidden = state.hiddenItems.contains(journey.id)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
        
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)
        )
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = Typography.labelLarge,
        color = TLMutedText,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
fun ActivityHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TLWordmark(fontSize = 14)
        
        Surface(
            modifier = Modifier.size(42.dp),
            shape = CircleShape,
            color = TLPaleBlue
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.MoreHoriz,
                    contentDescription = "More",
                    tint = TLBlue,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
    
    Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp)) {
        Text(text = "Activity", style = Typography.displayLarge)
    }
}

@Composable
fun ActivityCard(
    id: String,
    title: String,
    description: String,
    time: String,
    icon: ImageVector,
    iconColor: Color,
    iconBg: Color,
    showActions: Boolean = false,
    onAccept: () -> Unit = {},
    onDecline: () -> Unit = {},
    onHide: (String) -> Unit = {},
    isNew: Boolean = false,
    status: String? = null,
    showContact: Boolean = false,
    onContactUser: () -> Unit = {},
    showJoinAction: Boolean = false,
    showLiveAction: Boolean = false,
    isHidden: Boolean = false,
    onClick: () -> Unit = {}
) {
    if (isHidden) return

    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = TLWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                    color = iconBg
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(24.dp))
                    }
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = title, style = Typography.titleMedium, modifier = Modifier.weight(1f))
                        
                        var showMenu by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { showMenu = true }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.MoreVert, contentDescription = null, tint = Color.LightGray)
                            }
                            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("Hide from Activity") },
                                    onClick = { 
                                        onHide(id)
                                        showMenu = false 
                                    }
                                )
                            }
                        }
                    }
                    
                    if (status != null) {
                        Surface(
                            color = if (status == "Confirmed") TLPaleGreen else TLPaleBlue,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = status,
                                style = Typography.labelSmall,
                                color = if (status == "Confirmed") TLGreen else TLBlue,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    
                    Text(text = description, style = Typography.bodySmall)
                    Text(text = time, style = Typography.bodySmall, color = TLMutedText, modifier = Modifier.padding(top = 4.dp))
                }
            }
            
            if (showActions || showContact || showJoinAction || showLiveAction) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (showActions) {
                        Button(
                            onClick = onDecline,
                            modifier = Modifier.weight(1f).height(40.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TLMist, contentColor = TLMutedText)
                        ) {
                            Text(text = "Decline", style = Typography.labelLarge)
                        }
                        TLPrimaryButton(
                            onClick = onAccept,
                            modifier = Modifier.weight(1f).height(40.dp),
                        ) {
                            Text(text = "Accept", style = Typography.labelLarge, color = Color.White)
                        }
                    } else if (showContact) {
                        val context = androidx.compose.ui.platform.LocalContext.current
                        TLPrimaryButton(
                            onClick = {
                                onContactUser()
                            },
                            modifier = Modifier.fillMaxWidth().height(40.dp),
                        ) {
                            Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Contact User", style = Typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    } else if (showJoinAction) {
                        TLPrimaryButton(
                            onClick = { },
                            modifier = Modifier.fillMaxWidth().height(40.dp),
                        ) {
                            Icon(Icons.Default.NearMe, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "View Live Journey", style = Typography.labelLarge, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PassengerDetailsModal(
    request: JoinRequest,
    onDismiss: () -> Unit,
    onApprove: () -> Unit = {},
    onDecline: () -> Unit = {},
    onViewPassengerProfile: (UserProfile) -> Unit = {}
) {
    val context = LocalContext.current
    var passengerProfile by remember { mutableStateOf<UserProfile?>(null) }

    LaunchedEffect(request.senderId) {
        try {
            val entryPoint = dagger.hilt.android.EntryPointAccessors.fromApplication(
                context.applicationContext,
                com.example.travelloop.di.SupabaseEntryPoint::class.java
            )
            val postgrest = entryPoint.postgrest()
            passengerProfile = postgrest.from("profiles").select {
                filter { eq("id", request.senderId) }
            }.decodeSingleOrNull<UserProfile>()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = TLWhite,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Passenger Request Details", style = Typography.titleLarge, fontWeight = FontWeight.Bold, color = TLNavy)

            // Passenger Profile Header Card (Clickable to open Ratings & Profile)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { passengerProfile?.let { onViewPassengerProfile(it) } },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = TLPaleBlue),
                border = androidx.compose.foundation.BorderStroke(1.dp, TLBlue.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(52.dp),
                        shape = CircleShape,
                        color = TLWhite
                    ) {
                        if (!passengerProfile?.avatar_url.isNullOrBlank()) {
                            coil.compose.AsyncImage(
                                model = passengerProfile?.avatar_url,
                                contentDescription = "Avatar",
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = (passengerProfile?.full_name ?: request.senderName ?: "P").take(1).uppercase(Locale.getDefault()),
                                    style = Typography.titleLarge,
                                    color = TLBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = passengerProfile?.full_name ?: request.senderName ?: "Passenger",
                            style = Typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TLNavy
                        )
                        Text(
                            text = "Requested ${request.seatsRequested} seat(s) · Tap to view ratings & reviews",
                            style = Typography.bodySmall,
                            color = TLBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Icon(Icons.Default.ChevronRight, contentDescription = "View Ratings", tint = TLBlue)
                }
            }

            // Contact Actions: Call & WhatsApp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val phone = passengerProfile?.phone ?: request.senderPhone ?: "99887766"
                        val intent = Intent(Intent.ACTION_DIAL).apply {
                            data = Uri.parse("tel:$phone")
                        }
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, TLBlue),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Default.Phone, contentDescription = null, tint = TLBlue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Call", color = TLBlue, fontWeight = FontWeight.Bold, style = Typography.bodyMedium, maxLines = 1)
                }

                Button(
                    onClick = {
                        val rawPhone = passengerProfile?.phone ?: request.senderPhone ?: "96899887766"
                        val cleanPhone = rawPhone.replace("[^0-9]".toRegex(), "")
                        val message = "Hello ${passengerProfile?.full_name ?: request.senderName ?: "Passenger"}! Regarding your request for my journey on TravelLoop."
                        val encodedMessage = Uri.encode(message)
                        val whatsappUrl = if (cleanPhone.isNotBlank()) {
                            "https://api.whatsapp.com/send?phone=$cleanPhone&text=$encodedMessage"
                        } else {
                            "https://api.whatsapp.com/send?text=$encodedMessage"
                        }
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(whatsappUrl))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TLGreen)
                ) {
                    Text("WhatsApp", color = Color.White, fontWeight = FontWeight.Bold, style = Typography.bodyMedium)
                }
            }

            // Journey Route Card (From -> To)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = TLWhite),
                border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("JOURNEY ROUTE", style = Typography.labelSmall, fontWeight = FontWeight.Bold, color = TLMutedText)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(10.dp).background(TLGreen, CircleShape))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(text = request.postOrigin ?: "Origin", style = Typography.bodyMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                    }

                    Box(modifier = Modifier.padding(start = 4.dp).width(2.dp).height(16.dp).background(TLDivider))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(10.dp).background(TLBlue, CircleShape))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(text = request.postDestination ?: "Destination", style = Typography.bodyMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = "Scheduled: ${request.scheduledTime ?: "Today"}", style = Typography.bodySmall, color = TLMutedText)
                }
            }

            // Status & Approval Actions
            if (request.status == RequestStatus.PENDING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onApprove,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TLGreen)
                    ) {
                        Text("Approve Request", color = Color.White, fontWeight = FontWeight.Bold, style = Typography.titleMedium)
                    }

                    OutlinedButton(
                        onClick = onDecline,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, TLError)
                    ) {
                        Text("Decline", color = TLError, fontWeight = FontWeight.Bold, style = Typography.titleMedium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
