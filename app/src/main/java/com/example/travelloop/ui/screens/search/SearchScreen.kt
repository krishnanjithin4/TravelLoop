package com.example.travelloop.ui.screens.search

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.travelloop.domain.model.Post
import com.example.travelloop.ui.screens.feed.ExploreJourneyCard
import com.example.travelloop.ui.theme.*
import java.util.*

private val IOSBg = Color(0xFFF5F7FA)
private val IOSCardBg = Color(0xFFFFFFFF)
private val IOSNavy = Color(0xFF0B2D66)
private val IOSBlue = Color(0xFF007AFF)
private val IOSPrimaryText = Color(0xFF172B4D)
private val IOSSecondaryText = Color(0xFF667085)
private val IOSGreen = Color(0xFF22C55E)
private val IOSRed = Color(0xFFFF3B30)
private val IOSBorder = Color(0xFFE2E8F0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    initialOrigin: String = "",
    initialDestination: String = "",
    initialDate: String = "",
    initialTimePref: String = "",
    onNavigateBack: () -> Unit,
    onPostClick: (String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    var origin by remember { mutableStateOf(if (initialOrigin == "Current Location") "" else initialOrigin) }
    var destination by remember { mutableStateOf(if (initialDestination == "Choose destination") "" else initialDestination) }
    var selectedDateText by remember { mutableStateOf(if (initialDate.isNotBlank()) initialDate else "Today") }
    var selectedTimePref by remember { mutableStateOf(if (initialTimePref.isNotBlank()) initialTimePref else "Flexible time") }
    
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimeSheet by remember { mutableStateOf(false) }

    val state by viewModel.state.collectAsState()

    // Automatically trigger search if parameters were passed from Home Page
    LaunchedEffect(initialOrigin, initialDestination, initialDate, initialTimePref) {
        if (initialOrigin.isNotBlank() || initialDestination.isNotBlank()) {
            viewModel.search(origin, destination, selectedDateText, selectedTimePref)
        }
    }

    val datePickerState = rememberDatePickerState(
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val cal = Calendar.getInstance()
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                return utcTimeMillis >= cal.timeInMillis
            }
        }
    )

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    showDatePicker = false
                    datePickerState.selectedDateMillis?.let { millis ->
                        val sdf = java.text.SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                        selectedDateText = sdf.format(Date(millis))
                    }
                }) {
                    Text("OK", color = IOSBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTimeSheet = false },
            containerColor = IOSCardBg,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
            ) {
                Text(text = "Select Time Preference", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = IOSNavy)
                Spacer(modifier = Modifier.height(16.dp))

                val options = listOf(
                    "Flexible time" to "Any departure time",
                    "Morning" to "6:00 AM – 12:00 PM",
                    "Afternoon" to "12:00 PM – 5:00 PM",
                    "Evening" to "5:00 PM – 9:00 PM",
                    "Night" to "9:00 PM – 6:00 AM"
                )

                options.forEach { (label, desc) ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedTimePref = label
                                showTimeSheet = false
                            }
                            .padding(vertical = 10.dp),
                        color = Color.Transparent
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = label, style = Typography.bodyLarge, fontWeight = FontWeight.Bold, color = IOSNavy)
                                Text(text = desc, style = Typography.bodySmall, color = IOSSecondaryText)
                            }
                            if (selectedTimePref == label) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = IOSBlue)
                            }
                        }
                    }
                    HorizontalDivider(color = IOSBorder)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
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
                        Text("Find Matches", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = IOSNavy)
                        Text("Find people going your way", style = Typography.labelSmall, color = IOSSecondaryText)
                    }
                }
            }
        },
        containerColor = IOSBg
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // iOS Compact Search Form
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = IOSCardBg),
                border = androidx.compose.foundation.BorderStroke(1.dp, IOSBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // From Field
                    OutlinedTextField(
                        value = origin,
                        onValueChange = { origin = it },
                        label = { Text("From") },
                        placeholder = { Text("Search pickup location...") },
                        leadingIcon = { Icon(Icons.Default.TripOrigin, contentDescription = null, tint = IOSGreen) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // To Field
                    OutlinedTextField(
                        value = destination,
                        onValueChange = { destination = it },
                        label = { Text("To") },
                        placeholder = { Text("Search destination...") },
                        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, tint = IOSBlue) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Date & Time Filters
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = IOSBg,
                            onClick = { showDatePicker = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = IOSBlue, modifier = Modifier.size(16.dp))
                                Text(selectedDateText, style = Typography.bodySmall, fontWeight = FontWeight.Bold, color = IOSNavy)
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = IOSBg,
                            onClick = { showTimeSheet = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Schedule, contentDescription = null, tint = IOSBlue, modifier = Modifier.size(16.dp))
                                Text(selectedTimePref, style = Typography.bodySmall, fontWeight = FontWeight.Bold, color = IOSBlue)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { viewModel.search(origin, destination, selectedDateText, selectedTimePref) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IOSNavy)
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Find Matches", color = Color.White, fontWeight = FontWeight.Bold, style = Typography.bodyMedium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Search Results State
            when (val currentState = state) {
                is SearchState.Loading -> {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = IOSBlue)
                    }
                }
                is SearchState.Error -> {
                    Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(currentState.message, color = IOSRed, style = Typography.bodyMedium)
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { viewModel.search(origin, destination, selectedDateText, selectedTimePref) },
                                colors = ButtonDefaults.buttonColors(containerColor = IOSBlue)
                            ) {
                                Text("Retry", color = Color.White)
                            }
                        }
                    }
                }
                is SearchState.Success -> {
                    if (currentState.results.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("No rides found for your selected date and route.", color = IOSSecondaryText, style = Typography.bodyMedium)
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = {
                                        origin = ""
                                        destination = ""
                                        selectedDateText = "Today"
                                        selectedTimePref = "Flexible time"
                                        viewModel.search("", "")
                                    },
                                    border = androidx.compose.foundation.BorderStroke(1.dp, IOSBlue),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Clear Filters", color = IOSBlue)
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "${currentState.results.size} Rides Available",
                            fontWeight = FontWeight.Bold,
                            color = IOSNavy,
                            style = Typography.titleSmall,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(currentState.results) { post ->
                                ExploreJourneyCard(
                                    post = post,
                                    onClick = { post.id?.let { onPostClick(it) } }
                                )
                            }
                        }
                    }
                }
                else -> {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("Enter pickup and destination to find matches.", color = IOSSecondaryText, style = Typography.bodyMedium)
                    }
                }
            }
        }
    }
}
