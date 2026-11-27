package com.example.travelloop.ui.screens.shoploop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelloop.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopLoopEntryScreen(
    onNavigateBack: () -> Unit,
    onCreateRequestClick: () -> Unit,
    onOfferHelpClick: () -> Unit,
    onExploreRouteRequestsClick: () -> Unit,
    onQuickShoppingNowClick: () -> Unit,
    onSavedListsClick: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("ShopLoop", style = Typography.titleLarge, fontWeight = FontWeight.Bold, color = TLNavy)
                        Text("Community Shopping & Pickup Assistance", style = Typography.labelSmall, color = TLTeal)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TLNavy)
                    }
                },
                actions = {
                    IconButton(onClick = onSavedListsClick) {
                        Icon(Icons.Default.BookmarkBorder, contentDescription = "Saved Lists", tint = TLBlue)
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
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Banner
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = TLNavy)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Surface(
                        color = TLTeal.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text(
                            text = "COMMUNITY ASSISTANCE",
                            style = Typography.labelSmall,
                            color = TLTeal,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Shopping & Pickup Help",
                        style = Typography.headlineMedium,
                        color = TLWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Get help from someone already going your way.",
                        style = Typography.bodyMedium,
                        color = TLPaleBlue
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // Quick Action Button "I'm Shopping Now"
                    Button(
                        onClick = onQuickShoppingNowClick,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TLTeal)
                    ) {
                        Icon(Icons.Default.FlashOn, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("I'm Shopping Now (Quick Broadcast)", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            Text(
                text = "Choose your ShopLoop path",
                style = Typography.titleMedium,
                color = TLNavy,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )

            // OPTION A — I NEED SOMETHING
            ShopLoopOptionCard(
                title = "I Need Something",
                subtitle = "Create a shopping list or request an item pickup.",
                icon = Icons.Default.ShoppingBag,
                iconColor = TLBlue,
                actionLabel = "Create Request",
                onClick = onCreateRequestClick
            )

            // OPTION B — I'M GOING SHOPPING
            ShopLoopOptionCard(
                title = "I'm Going Shopping",
                subtitle = "Let nearby members know you can help while shopping.",
                icon = Icons.Default.ShoppingCart,
                iconColor = TLTeal,
                actionLabel = "Offer Shopping Help",
                onClick = onOfferHelpClick
            )

            // OPTION C — HELP ALONG MY ROUTE
            ShopLoopOptionCard(
                title = "Help Along My Route",
                subtitle = "Find shopping and pickup requests near your journey.",
                icon = Icons.Default.Route,
                iconColor = TLOrange,
                actionLabel = "Explore Route Requests",
                onClick = onExploreRouteRequestsClick
            )
        }
    }
}

@Composable
fun ShopLoopOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    actionLabel: String,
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
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(52.dp),
                    shape = CircleShape,
                    color = iconColor.copy(alpha = 0.12f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(28.dp))
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = Typography.titleLarge,
                        color = TLNavy,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = Typography.bodySmall,
                        color = TLMutedText
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = iconColor)
            ) {
                Text(actionLabel, color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}
