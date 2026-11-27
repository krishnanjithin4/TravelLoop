package com.example.travelloop.ui.screens.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.travelloop.domain.model.*
import com.example.travelloop.ui.components.base.*
import com.example.travelloop.ui.screens.home.SharedJourneyCard
import com.example.travelloop.ui.screens.home.Stop
import com.example.travelloop.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    onCreatePost: () -> Unit,
    onHomeClick: () -> Unit,
    onSearchClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onActivityClick: () -> Unit,
    onProfileClick: () -> Unit,
    onPostClick: (String) -> Unit,
    onDashboardClick: (String) -> Unit,
    viewModel: FeedViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val filters by viewModel.filters.collectAsState()
    var showFilters by remember { mutableStateOf(false) }
    
    val categoryOptions = listOf("All", "Travel", "Parcel", "Shopping", "Other")

    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.fetchPosts()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TLMist)
    ) {
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                scope.launch {
                    isRefreshing = true
                    viewModel.fetchPosts()
                    kotlinx.coroutines.delay(800)
                    isRefreshing = false
                }
            },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
            // Header
            item {
                ExploreHeader(onFilterClick = { showFilters = true })
            }

            // Search Bar
            item {
                ExploreSearchBar(
                    query = filters.searchQuery,
                    onQueryChange = { viewModel.onSearchQueryChange(it) }
                )
            }

            // Filters
            item {
                ExploreFilters(
                    filters = categoryOptions,
                    selectedFilter = filters.type?.name?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "All",
                    onFilterSelect = { category ->
                        val type = when (category) {
                            "Travel" -> com.example.travelloop.domain.model.PostType.TRAVEL
                            "Parcel" -> com.example.travelloop.domain.model.PostType.PARCEL
                            "Shopping" -> com.example.travelloop.domain.model.PostType.SHOPPING
                            "Other" -> com.example.travelloop.domain.model.PostType.OTHER
                            else -> null
                        }
                        viewModel.setPostType(type)
                    }
                )
            }

            // Date Selection Strip
            item {
                ExploreDateSelection(
                    selectedIndex = filters.selectedDateIndex,
                    onSelect = { viewModel.setDateIndex(it) }
                )
            }

            // Result Heading
            item {
                when (val s = state) {
                    is FeedState.Success -> ExploreResultHeading(s.posts.size, filters.sortBy)
                    else -> ExploreResultHeading(0, filters.sortBy)
                }
            }

            // Results
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (val s = state) {
                        is FeedState.Loading -> {
                            Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = TLBlue)
                            }
                        }
                        is FeedState.Error -> {
                            Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                                Text(text = s.message, color = TLError)
                            }
                        }
                        is FeedState.Success -> {
                            if (s.posts.isEmpty()) {
                                Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                                    Text(text = "No matches found", color = TLMutedText)
                                }
                            } else {
                                s.posts.forEach { post ->
                                    ExploreJourneyCard(
                                        post = post,
                                        userShoppingRequest = s.userShoppingRequests[post.id],
                                        onClick = { post.id?.let { onPostClick(it) } }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showFilters) {
            RefineMatchesSheet(
                currentSort = filters.sortBy,
                onSortSelect = { viewModel.setSortBy(it) },
                onDismiss = { showFilters = false },
                onShowMatches = { from, to, date, timePref ->
                    viewModel.applyRefinedFilters(from, to, date, timePref)
                    showFilters = false
                }
            )
        }
    }
}
}

@Composable
fun ExploreHeader(onFilterClick: () -> Unit) {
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
            color = TLPaleBlue,
            onClick = onFilterClick
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Tune,
                    contentDescription = "Filters",
                    tint = TLBlue,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
    
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Text(text = com.example.travelloop.ui.util.LanguageManager.getString("explore_connections"), style = Typography.displayLarge)
        Text(text = com.example.travelloop.ui.util.LanguageManager.getString("journeys_moving_way"), style = Typography.bodyMedium, color = TLMutedText)
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun ExploreSearchBar(
    query: String,
    onQueryChange: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .height(54.dp)
            .border(1.dp, TLDivider, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = TLWhite
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = TLBlue, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            TextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = com.example.travelloop.ui.util.LanguageManager.getString("search_placeholder"),
                        style = Typography.bodyMedium,
                        color = TLMutedText
                    )
                },
                modifier = Modifier.weight(1f),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                singleLine = true,
                textStyle = Typography.bodyMedium
            )
            Icon(Icons.Outlined.MicNone, contentDescription = "Voice search", tint = TLMutedText, modifier = Modifier.size(20.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreFilters(
    filters: List<String>,
    selectedFilter: String,
    onFilterSelect: (String) -> Unit
) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        filters.forEach { filter ->
            val isSelected = selectedFilter == filter
            Surface(
                modifier = Modifier.clickable { onFilterSelect(filter) },
                shape = RoundedCornerShape(100.dp),
                color = if (isSelected) TLPaleBlue else TLWhite,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isSelected) TLBlue else TLDivider
                )
            ) {
                Text(
                    text = filter,
                    style = Typography.bodyMedium,
                    color = if (isSelected) TLBlue else TLMutedText,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun ExploreDateSelection(
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val calendar = Calendar.getInstance()
    val dateItems = mutableListOf<Pair<Int, String>>()
    
    (0..3).forEach { i ->
        val cal = calendar.clone() as Calendar
        cal.add(Calendar.DAY_OF_YEAR, i)
        val label = when (i) {
            0 -> com.example.travelloop.ui.util.LanguageManager.getString("today")
            1 -> com.example.travelloop.ui.util.LanguageManager.getString("tomorrow")
            else -> SimpleDateFormat("EEE dd", Locale.getDefault()).format(cal.time)
        }
        dateItems.add(i to label)
    }
    dateItems.add(-1 to "All Upcoming")

    androidx.compose.foundation.lazy.LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(dateItems) { (index, label) ->
            val isSelected = selectedIndex == index
            Surface(
                onClick = { onSelect(index) },
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) TLPaleBlue else Color.White,
                border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = Typography.bodyMedium,
                        color = if (isSelected) TLBlue else TLNavy,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun ExploreResultHeading(count: Int, sortBy: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(text = "$count helpful matches", style = Typography.bodyMedium, fontWeight = FontWeight.Bold)
            Text(text = "Sorted by $sortBy", style = Typography.bodySmall)
        }
        
        Surface(
            color = TLPaleGreen,
            shape = RoundedCornerShape(100.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Default.Bolt, contentDescription = null, tint = TLGreen, modifier = Modifier.size(14.dp))
                Text(text = "Live filters", style = Typography.labelLarge, color = TLGreen)
            }
        }
    }
}

@Composable
fun ExploreJourneyCard(
    post: Post,
    userShoppingRequest: ShoppingRequest? = null,
    onClick: () -> Unit
) {
    val categoryLabel = when (post.type) {
        PostType.TRAVEL -> post.travelDetails?.subType?.name ?: "Travel"
        PostType.PARCEL -> "Parcel"
        PostType.SHOPPING -> com.example.travelloop.ui.util.LanguageManager.getString("shopping_help")
        PostType.OTHER -> post.announcementDetails?.category ?: "Announcement"
    }.lowercase().replaceFirstChar { it.uppercase() }

    val vehicleText = when (post.type) {
        PostType.TRAVEL -> post.vehicleModel ?: "Shared Ride"
        PostType.PARCEL -> post.parcelDetails?.category ?: "Parcel Delivery"
        PostType.SHOPPING -> com.example.travelloop.ui.util.LanguageManager.getString("shopping_help")
        PostType.OTHER -> post.announcementDetails?.urgency ?: "Announcement"
    }

    val availabilityText = when (post.type) {
        PostType.TRAVEL -> {
            if (post.category == PostCategory.OFFER) "${post.seatsAvailable ?: 0} seats left"
            else "${post.travelDetails?.passengerCount ?: 1} passengers"
        }
        PostType.PARCEL -> post.parcelDetails?.size ?: "Medium size"
        PostType.SHOPPING -> "${post.shoppingDetails?.maxRequests ?: 1} ${com.example.travelloop.ui.util.LanguageManager.getString("available_requests")}"
        PostType.OTHER -> "Active"
    }

    val displayDate = if (post.travelDetails?.subType == TravelSubtype.OFFICE && post.travelDetails.recurringDays.isNotEmpty()) {
        val days = post.travelDetails.recurringDays.joinToString(" • ") { it.shortName }
        "Every $days"
    } else {
        post.scheduledTime ?: "Today"
    }

    val matchScore = if ((post.seatsAvailable ?: 0) > 0) "95% Match" else "90% Match"

    if (post.type == PostType.OTHER) {
        CommunityAnnouncementCard(post = post, onClick = onClick)
    } else {
        val isShopping = post.type == PostType.SHOPPING
        val contributionLabel = if (isShopping) {
            com.example.travelloop.ui.util.LanguageManager.getString("tea_amount")
        } else {
            "Suggested contribution"
        }

        val customStatusBadge: (@Composable () -> Unit)? = if (isShopping) {
            val logicalStatus = userShoppingRequest?.status?.logicalStatus
            when (logicalStatus) {
                LogicalShoppingStatus.PENDING -> {
                    {
                        Surface(
                            color = Color(0xFFEBF5FF),
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text(
                                text = com.example.travelloop.ui.util.LanguageManager.getString("request_sent"),
                                style = Typography.labelSmall,
                                color = Color(0xFF007AFF),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                LogicalShoppingStatus.NEGOTIATING -> {
                    {
                        Surface(
                            color = Color(0xFFFFF8E5),
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text(
                                text = com.example.travelloop.ui.util.LanguageManager.getString("tea_amount_discussion_badge"),
                                style = Typography.labelSmall,
                                color = Color(0xFFFF9500),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                LogicalShoppingStatus.ACCEPTED -> {
                    {
                        Surface(
                            color = Color(0xFFE8F8F1),
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text(
                                text = com.example.travelloop.ui.util.LanguageManager.getString("request_accepted"),
                                style = Typography.labelSmall,
                                color = Color(0xFF34C759),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                LogicalShoppingStatus.DECLINED -> {
                    {
                        Surface(
                            color = Color(0xFFFFF0F0),
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text(
                                text = com.example.travelloop.ui.util.LanguageManager.getString("declined"),
                                style = Typography.labelSmall,
                                color = Color(0xFFFF3B30),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                LogicalShoppingStatus.COMPLETED -> {
                    {
                        Surface(
                            color = Color(0xFFE8F8F1),
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text(
                                text = com.example.travelloop.ui.util.LanguageManager.getString("completed"),
                                style = Typography.labelSmall,
                                color = Color(0xFF34C759),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                else -> {
                    {
                        Box {}
                    }
                }
            }
        } else null

        SharedJourneyCard(
            category = categoryLabel,
            match = matchScore,
            origin = post.origin ?: "Somewhere",
            destination = post.destination ?: "Everywhere",
            date = displayDate,
            stops = listOf(
                Stop(post.origin ?: "", post.scheduledTime?.split("·")?.lastOrNull()?.trim() ?: "", TLGreen),
                Stop(post.destination ?: "", "", TLBlue)
            ),
            member = "Host",
            initials = "H",
            vehicle = vehicleText,
            availability = availabilityText,
            tags = post.travelDetails?.preferences ?: emptyList(),
            contribution = post.contributionFormatted,
            distance = post.distanceKm,
            duration = post.durationText,
            contributionLabel = contributionLabel,
            customStatusBadge = customStatusBadge,
            onClick = onClick
        )
    }
}

@Composable
fun CommunityAnnouncementCard(
    post: Post,
    onClick: () -> Unit
) {
    val details = post.announcementDetails ?: return
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = TLWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = TLPurple.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text(
                        text = details.category.uppercase(),
                        style = Typography.labelLarge,
                        color = TLPurple,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Campaign, contentDescription = null, tint = TLPurple, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = details.urgency, style = Typography.bodySmall, color = TLPurple, fontWeight = FontWeight.Bold)
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(text = details.title, style = Typography.titleLarge, color = TLNavy, fontWeight = FontWeight.Bold)
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = details.description,
                style = Typography.bodyMedium,
                color = TLMutedText,
                maxLines = 3,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            HorizontalDivider(color = TLDivider)
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Place, contentDescription = null, tint = TLBlue, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = details.locationName ?: "Community", style = Typography.bodySmall, color = TLNavy)
                Spacer(modifier = Modifier.weight(1f))
                Text(text = "• ${post.createdAt ?: "Just now"}", style = Typography.labelSmall, color = TLMutedText)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RefineMatchesSheet(
    currentSort: String,
    onSortSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    onShowMatches: (from: String, to: String, date: String, timePref: String) -> Unit
) {
    var fromText by remember { mutableStateOf("Current location") }
    var toText by remember { mutableStateOf("Choose destination") }
    var selectedDateText by remember { mutableStateOf("Today") }
    var selectedTimePref by remember { mutableStateOf("Flexible time") }

    var showRouteDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimeSheet by remember { mutableStateOf(false) }

    var editFromInput by remember { mutableStateOf("") }
    var editToInput by remember { mutableStateOf("") }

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

    if (showRouteDialog) {
        AlertDialog(
            onDismissRequest = { showRouteDialog = false },
            title = { Text("Set Search Route", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = editFromInput,
                        onValueChange = { editFromInput = it },
                        label = { Text("From (Origin)") },
                        placeholder = { Text("e.g. Muscat") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editToInput,
                        onValueChange = { editToInput = it },
                        label = { Text("To (Destination)") },
                        placeholder = { Text("e.g. Nizwa") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRouteDialog = false
                        if (editFromInput.isNotBlank()) fromText = editFromInput.trim()
                        if (editToInput.isNotBlank()) toText = editToInput.trim()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TLBlue)
                ) {
                    Text("Apply Route", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRouteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    showDatePicker = false
                    datePickerState.selectedDateMillis?.let { millis ->
                        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                        selectedDateText = sdf.format(Date(millis))
                        showTimeSheet = true
                    }
                }) {
                    Text("Next", color = TLBlue, fontWeight = FontWeight.Bold)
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
            containerColor = TLWhite,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
            ) {
                Text(text = "Select Time Preference", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)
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
                                Text(text = label, style = Typography.bodyLarge, fontWeight = FontWeight.Bold, color = TLNavy)
                                Text(text = desc, style = Typography.bodySmall, color = TLMutedText)
                            }
                            if (selectedTimePref == label) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = TLBlue)
                            }
                        }
                    }
                    HorizontalDivider(color = TLDivider)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = TLWhite,
        dragHandle = { BottomSheetDefaults.DragHandle(width = 40.dp) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 40.dp)
        ) {
            Text(text = "Refine your matches", style = Typography.headlineMedium)
            Text(text = "Filters help you find a route that fits your plans.", style = Typography.bodyMedium, color = TLMutedText)
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // ROUTE field (Clickable!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showRouteDialog = true }
                    .border(1.dp, TLDivider, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text(text = "ROUTE", style = Typography.labelLarge, color = TLMutedText)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$fromText → $toText",
                        style = Typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = TLNavy,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Icon(Icons.Default.Edit, contentDescription = "Edit Route", tint = TLBlue, modifier = Modifier.size(18.dp))
                }
            }
            
            Spacer(modifier = Modifier.height(14.dp))
            
            // DATE field (Clickable!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
                    .border(1.dp, TLDivider, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text(text = "DATE", style = Typography.labelLarge, color = TLMutedText)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$selectedDateText · $selectedTimePref",
                        style = Typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = TLNavy,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Default.CalendarToday, contentDescription = "Select Date", tint = TLBlue, modifier = Modifier.size(18.dp))
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(text = "Sort by", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)
            Spacer(modifier = Modifier.height(12.dp))
            
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Best Match", "Nearest", "Soonest", "Cheapest")) { sort ->
                    val isSelected = sort == currentSort
                    Surface(
                        onClick = { onSortSelect(sort) },
                        shape = RoundedCornerShape(100.dp),
                        color = if (isSelected) TLPaleBlue else TLWhite,
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) TLBlue else TLDivider)
                    ) {
                        Text(
                            text = sort,
                            style = Typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) TLBlue else TLMutedText,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(28.dp))
            
            Button(
                onClick = { onShowMatches(fromText, toText, selectedDateText, selectedTimePref) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TLBlue)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "Show matches", style = Typography.titleMedium, color = TLWhite, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TLWhite, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
