package com.example.travelloop.ui.screens.shoploop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelloop.domain.model.ShoppingRequest
import com.example.travelloop.ui.components.legal.LegalDisclaimerModal
import com.example.travelloop.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopLoopExploreScreen(
    requests: List<ShoppingRequest>,
    isLoading: Boolean,
    selectedFilter: String,
    onFilterSelect: (String) -> Unit,
    onOfferHelpClick: (ShoppingRequest) -> Unit,
    onRequestClick: (ShoppingRequest) -> Unit,
    onNavigateBack: () -> Unit
) {
    val filterTabs = listOf("ALL", "SHOPPING", "PICKUP", "ALONG MY ROUTE", "TODAY")
    var reqForOfferDisclaimer by remember { mutableStateOf<ShoppingRequest?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Discover Requests", style = Typography.titleLarge, fontWeight = FontWeight.Bold, color = TLNavy)
                        Text("Community Shopping & Pickup Requests", style = Typography.labelSmall, color = TLMutedText)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TLNavy)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = TLWhite)
            )
        },
        containerColor = TLMist
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Filter Bar
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.background(TLWhite)
            ) {
                items(filterTabs) { tab ->
                    FilterChip(
                        selected = selectedFilter == tab,
                        onClick = { onFilterSelect(tab) },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (tab == "ALONG MY ROUTE") {
                                    Icon(Icons.Default.Route, contentDescription = null, tint = if (selectedFilter == tab) Color.White else TLOrange, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(tab, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (tab == "ALONG MY ROUTE") TLOrange else TLBlue,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            HorizontalDivider(color = TLDivider)

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TLBlue)
                }
            } else if (requests.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(48.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("No active requests found", style = Typography.titleMedium, color = TLNavy, fontWeight = FontWeight.Bold)
                        Text("Try selecting a different filter above.", style = Typography.bodySmall, color = TLMutedText)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(requests) { req ->
                        ShoppingRequestCardItem(
                            request = req,
                            onCanHelpClick = { reqForOfferDisclaimer = req },
                            onClick = { onRequestClick(req) }
                        )
                    }
                }
            }
        }

        // Legal Disclaimer Modal for Offering Assistance
        if (reqForOfferDisclaimer != null) {
            LegalDisclaimerModal(
                actionTitle = "I Agree & Respond to Offer",
                countryCode = reqForOfferDisclaimer?.countryCode ?: "OM",
                onDismiss = { reqForOfferDisclaimer = null },
                onConfirmAccepted = {
                    val target = reqForOfferDisclaimer!!
                    reqForOfferDisclaimer = null
                    onOfferHelpClick(target)
                }
            )
        }
    }
}

@Composable
fun ShoppingRequestCardItem(
    request: ShoppingRequest,
    onCanHelpClick: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = TLWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    color = TLPaleBlue
                ) {
                    if (!request.requesterAvatar.isNullOrBlank()) {
                        coil.compose.AsyncImage(
                            model = request.requesterAvatar,
                            contentDescription = "Avatar",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = (request.requesterName ?: "U").take(1),
                                fontWeight = FontWeight.Bold,
                                color = TLBlue
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(text = request.requesterName ?: "User", style = Typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(text = request.deliveryTiming ?: "Flexible timing", style = Typography.bodySmall, color = TLMutedText)
                }

                Surface(
                    color = if (request.requestType == "PICKUP") TLPaleTeal else TLPaleBlue,
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text(
                        text = if (request.requestType == "PICKUP") "PICKUP" else "SHOPPING",
                        color = if (request.requestType == "PICKUP") TLTeal else TLBlue,
                        style = Typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (request.requestType == "PICKUP") {
                Text(
                    text = request.itemDescription ?: "Item Collection",
                    style = Typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = TLNavy
                )
            } else {
                Text(
                    text = "${request.items.size} Item(s): " + request.items.joinToString(", ") { it.name },
                    style = Typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = TLNavy,
                    maxLines = 2
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Store, contentDescription = null, tint = TLBlue, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "From: ${request.shopName ?: "Any shop"}", style = Typography.bodySmall, color = TLNavy)
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                Icon(Icons.Default.NearMe, contentDescription = null, tint = TLGreen, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "To: ${request.deliveryArea}", style = Typography.bodySmall, color = TLNavy)
            }

            if (request.estimatedBudget != null || request.helperContribution != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (request.estimatedBudget != null) {
                        Text(
                            text = "Est. Total: ${request.estimatedBudget} ${request.currency}",
                            style = Typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (request.helperContribution != null && request.helperContribution > 0) {
                        Text(
                            text = "Helper Fee: +${request.helperContribution} ${request.currency}",
                            style = Typography.bodySmall,
                            color = TLTeal,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onCanHelpClick,
                modifier = Modifier.fillMaxWidth().height(42.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TLBlue)
            ) {
                Icon(Icons.Default.Handshake, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("I Can Help", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}
