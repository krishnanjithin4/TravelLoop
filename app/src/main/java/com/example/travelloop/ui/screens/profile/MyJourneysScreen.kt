package com.example.travelloop.ui.screens.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.travelloop.ui.components.base.TLTopAppBar
import com.example.travelloop.ui.screens.home.SharedJourneyCard
import com.example.travelloop.ui.screens.home.Stop
import com.example.travelloop.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyJourneysScreen(
    onNavigateBack: () -> Unit,
    onJourneyClick: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Upcoming", "Ongoing", "Completed", "Cancelled")

    Scaffold(
        topBar = {
            TLTopAppBar(
                title = "My Journeys",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.White,
                contentColor = TLBlue,
                edgePadding = 20.dp,
                divider = {}
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }

            // Dummy for now but based on SharedJourneyCard
            LazyColumn(
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    SharedJourneyCard(
                        category = "Upcoming",
                        match = "Confirmed",
                        origin = "Muscat",
                        destination = "Nizwa",
                        date = "Oct 28 · 8:00 AM",
                        stops = listOf(
                            Stop("Muscat", "8:00 AM", TLGreen),
                            Stop("Nizwa", "9:45 AM", TLBlue)
                        ),
                        member = "Host: Salim Al-Abri",
                        initials = "SA",
                        vehicle = "SUV · White",
                        availability = "1 Seat Confirmed",
                        tags = listOf("AC", "Silent Trip"),
                        contribution = "OMR 2.500",
                        distance = "165 km",
                        duration = "≈ 1 hr 45 min",
                        onClick = { onJourneyClick("1") }
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyJourneysState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
            Spacer(modifier = Modifier.height(16.dp))
            Text("No journeys yet.", color = Color.Gray)
            Text("Your upcoming and completed journeys will appear here.", color = Color.Gray, fontSize = 12.sp)
        }
    }
}
