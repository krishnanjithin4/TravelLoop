package com.example.travelloop.ui.screens.home

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.travelloop.domain.model.UserProfile
import com.example.travelloop.ui.components.base.*
import com.example.travelloop.ui.theme.*
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onCreatePost: () -> Unit,
    onExploreClick: () -> Unit,
    onSearchClick: (origin: String, destination: String, date: String, timePref: String) -> Unit,
    onPickLocation: (type: String) -> Unit = {},
    onNotificationsClick: () -> Unit,
    onActivityClick: () -> Unit,
    onProfileClick: () -> Unit,
    onCategoryClick: (String) -> Unit,
    onPostClick: (String) -> Unit,
    fromResult: Triple<String, Double, Double>? = null,
    toResult: Triple<String, Double, Double>? = null,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var fromLocation by remember { mutableStateOf("Current Location") }
    var toLocation by remember { mutableStateOf("Choose destination") }

    LaunchedEffect(fromResult) {
        fromResult?.let { fromLocation = it.first }
    }

    LaunchedEffect(toResult) {
        toResult?.let { toLocation = it.first }
    }

    // Permission handling
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.values.all { it }
        if (granted) {
            viewModel.refreshLocation()
        }
    }

    // Refresh location on foreground
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val hasPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (hasPermission) {
                    viewModel.refreshLocation()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TLMist)
    ) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                scope.launch {
                    isRefreshing = true
                    viewModel.refreshLocation()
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
            // Header Section
            item {
                HomeHeader(
                    userName = state.userName,
                    locationName = state.currentLocationName,
                    isLocating = state.isLocating,
                    error = state.locationError,
                    onNotificationsClick = onNotificationsClick,
                    onRefreshLocation = {
                        val hasPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        if (hasPermission) {
                            viewModel.refreshLocation()
                        } else {
                            permissionLauncher.launch(
                                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                            )
                        }
                    },
                    onOpenSettings = {
                        val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                        context.startActivity(intent)
                    }
                )
            }

            // Search Card
            item {
                HomeSearchCard(
                    initialFrom = fromLocation,
                    initialTo = toLocation,
                    onFindMatches = { from, to, date, timePref ->
                        if (to == "Choose destination" || to.isBlank()) {
                            onPickLocation("TO")
                        } else {
                            onSearchClick(from, to, date, timePref)
                        }
                    },
                    onPickFrom = { onPickLocation("FROM") },
                    onPickTo = { onPickLocation("TO") }
                )
            }

            // Categories Section
            item {
                HomeCategoriesSection(onViewAll = onExploreClick, onCategoryClick = onCategoryClick)
            }

            // Quick Action Banner
            item {
                HomeQuickActionBanner(onClick = onCreatePost)
            }

            // Nearby Matches
            item {
                HomeNearbyMatches(
                    nearbyTrips = state.nearbyTrips,
                    onExploreClick = onExploreClick,
                    onPostClick = onPostClick
                )
            }
        }
    }
}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeHeader(
    userName: String,
    locationName: String,
    isLocating: Boolean,
    error: String?,
    onNotificationsClick: () -> Unit,
    onRefreshLocation: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    var showCountrySheet by remember { mutableStateOf(false) }

    val greeting = remember {
        val calendar = Calendar.getInstance()
        when (calendar.get(Calendar.HOUR_OF_DAY)) {
            in 0..11 -> "Good morning"
            in 12..15 -> "Good afternoon"
            in 16..20 -> "Good evening"
            else -> "Good night"
        }
    }

    if (showCountrySheet) {
        ModalBottomSheet(
            onDismissRequest = { showCountrySheet = false },
            containerColor = TLWhite,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    text = "Select Operating Region / Country",
                    style = Typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TLNavy
                )
                Spacer(modifier = Modifier.height(16.dp))

                com.example.travelloop.domain.model.CountryRegistry.supportedCountries.forEach { country ->
                    val isSel = country.code == com.example.travelloop.ui.util.CountryManager.activeCountry.code
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                com.example.travelloop.ui.util.CountryManager.setCountry(context, country)
                                showCountrySheet = false
                                onRefreshLocation()
                            }
                            .padding(vertical = 10.dp),
                        color = Color.Transparent
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = country.flagEmoji, fontSize = 22.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = country.name, style = Typography.bodyLarge, fontWeight = FontWeight.Bold, color = TLNavy)
                                Text(text = "Currency: ${country.currencyCode} (${country.currencySymbol})", style = Typography.bodySmall, color = TLMutedText)
                            }
                            if (isSel) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = TLBlue, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    HorizontalDivider(color = TLDivider)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TLWordmark(showP = true, fontSize = 16)
            
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                // Country Selector Badge: 🇴🇲 Oman ▼
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = TLPaleBlue,
                    border = androidx.compose.foundation.BorderStroke(1.dp, TLBlue.copy(alpha = 0.3f)),
                    onClick = { showCountrySheet = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${com.example.travelloop.ui.util.CountryManager.activeCountry.flagEmoji} ${com.example.travelloop.ui.util.CountryManager.activeCountry.name}",
                            style = Typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TLNavy,
                            maxLines = 1
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = TLBlue, modifier = Modifier.size(14.dp))
                    }
                }

                // Quick Language Switcher EN / عربي
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = TLPaleBlue,
                    border = androidx.compose.foundation.BorderStroke(1.dp, TLBlue.copy(alpha = 0.3f)),
                    onClick = { com.example.travelloop.ui.util.LanguageManager.toggleLanguage(context) }
                ) {
                    Text(
                        text = if (com.example.travelloop.ui.util.LanguageManager.currentLanguage == com.example.travelloop.ui.util.AppLanguage.EN) "عربي" else "EN",
                        style = Typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = TLBlue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = CircleShape,
                    color = TLPaleBlue,
                    onClick = onNotificationsClick
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.NotificationsNone,
                            contentDescription = "Notifications",
                            tint = TLBlue,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val translatedGreeting = when (greeting) {
                    "Good morning" -> com.example.travelloop.ui.util.LanguageManager.getString("good_morning")
                    "Good afternoon" -> com.example.travelloop.ui.util.LanguageManager.getString("good_afternoon")
                    "Good evening" -> com.example.travelloop.ui.util.LanguageManager.getString("good_evening")
                    else -> com.example.travelloop.ui.util.LanguageManager.getString("good_night")
                }
                Text(
                    text = "$translatedGreeting, $userName",
                    style = Typography.displayLarge,
                    color = TLNavy
                )
                Text(
                    text = com.example.travelloop.ui.util.LanguageManager.getString("where_today_takes_you"),
                    style = Typography.bodyMedium,
                    color = TLMutedText
                )
            }
            
            Surface(
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = TLPaleBlue
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = userName.take(1),
                        style = Typography.titleMedium,
                        color = TLBlue
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Surface(
            modifier = Modifier
                .wrapContentWidth()
                .clickable { onRefreshLocation() }
                .border(1.dp, if (error != null) TLError.copy(alpha = 0.5f) else TLDivider, RoundedCornerShape(100.dp)),
            shape = RoundedCornerShape(100.dp),
            color = TLWhite
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isLocating) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = TLBlue)
                    Text(text = "Locating...", style = Typography.bodySmall)
                } else {
                    Icon(
                        Icons.Default.MyLocation,
                        contentDescription = null,
                        tint = if (error != null) TLError else TLGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = locationName,
                        style = Typography.bodySmall,
                        color = if (error != null) TLError else TLPrimaryText,
                        fontWeight = FontWeight.Bold
                    )
                    if (error != null) {
                        TextButton(onClick = onOpenSettings, contentPadding = PaddingValues(0.dp), modifier = Modifier.height(20.dp)) {
                            Text("Fix", style = Typography.labelSmall, color = TLBlue)
                        }
                    } else {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = TLNavy.copy(alpha = 0.5f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeSearchCard(
    initialFrom: String = "Current Location",
    initialTo: String = "Choose destination",
    onFindMatches: (from: String, to: String, date: String, timePref: String) -> Unit,
    onPickFrom: () -> Unit = {},
    onPickTo: () -> Unit = {}
) {
    var fromText by remember(initialFrom) { mutableStateOf(initialFrom) }
    var toText by remember(initialTo) { mutableStateOf(initialTo) }
    var selectedDateText by remember { mutableStateOf("Today") }
    var timePrefText by remember { mutableStateOf("Flexible time") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimeSheet by remember { mutableStateOf(false) }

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
                    Text("OK", color = TLBlue, fontWeight = FontWeight.Bold)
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
                                timePrefText = label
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
                            if (timePrefText == label) {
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

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .shadow(6.dp, RoundedCornerShape(24.dp), spotColor = TLNavy.copy(alpha = 0.08f)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = TLWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = com.example.travelloop.ui.util.LanguageManager.getString("where_do_you_want_to_go"),
                style = Typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TLNavy
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // FROM Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPickFrom() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = TLPaleGreen
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.TripOrigin, contentDescription = null, tint = TLGreen, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = com.example.travelloop.ui.util.LanguageManager.getString("from"), style = Typography.labelLarge, color = TLMutedText, fontSize = 10.sp)
                    Text(text = if (fromText == "Current Location") com.example.travelloop.ui.util.LanguageManager.getString("current_location") else fromText, style = Typography.bodyMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                }
            }
            
            HorizontalDivider(
                modifier = Modifier.padding(start = 52.dp, top = 10.dp, bottom = 10.dp),
                color = TLDivider
            )
            
            // TO Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPickTo() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = TLPaleBlue
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = TLBlue, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = com.example.travelloop.ui.util.LanguageManager.getString("to"), style = Typography.labelLarge, color = TLMutedText, fontSize = 10.sp)
                    Text(text = if (toText == "Choose destination") com.example.travelloop.ui.util.LanguageManager.getString("choose_destination") else toText, style = Typography.bodyMedium, color = if (toText == "Choose destination") TLMutedText else TLNavy, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onPickTo) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit destination", tint = TLBlue, modifier = Modifier.size(18.dp))
                }
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // Date & Time Preferences
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TLMist,
                    onClick = { showDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = TLBlue, modifier = Modifier.size(16.dp))
                        Text(text = if (selectedDateText == "Today") com.example.travelloop.ui.util.LanguageManager.getString("today") else selectedDateText, style = Typography.bodySmall, fontWeight = FontWeight.Bold, color = TLNavy)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TLPaleBlue,
                    onClick = { showTimeSheet = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = TLBlue, modifier = Modifier.size(16.dp))
                        Text(text = if (timePrefText == "Flexible time") com.example.travelloop.ui.util.LanguageManager.getString("flexible_time") else timePrefText, style = Typography.bodySmall, fontWeight = FontWeight.Bold, color = TLBlue)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            Button(
                onClick = { onFindMatches(fromText, toText, selectedDateText, timePrefText) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TLBlue),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(text = com.example.travelloop.ui.util.LanguageManager.getString("find_matches"), style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLWhite)
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TLWhite, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun HomeCategoriesSection(onViewAll: () -> Unit, onCategoryClick: (String) -> Unit) {
    val categories = listOf(
        HomeCategory(com.example.travelloop.ui.util.LanguageManager.getString("shared_travel"), Icons.Default.DirectionsCar, TLBlue, TLPaleBlue),
        HomeCategory(com.example.travelloop.ui.util.LanguageManager.getString("parcel_delivery"), Icons.Default.Inventory2, TLOrange, TLPaleOrange),
        HomeCategory(com.example.travelloop.ui.util.LanguageManager.getString("shopping"), Icons.Default.ShoppingBag, TLTeal, TLPaleTeal)
    )
    
    Column(modifier = Modifier.padding(vertical = 16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = com.example.travelloop.ui.util.LanguageManager.getString("what_can_we_help_with"), style = Typography.headlineMedium)
            Text(
                text = com.example.travelloop.ui.util.LanguageManager.getString("view_all"),
                style = Typography.bodyMedium,
                color = TLBlue,
                modifier = Modifier.clickable { onViewAll() }
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(categories) { category ->
                Card(
                    modifier = Modifier
                        .width(100.dp)
                        .height(120.dp)
                        .clickable { onCategoryClick(category.name) },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TLWhite),
                    border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            color = category.bgColor
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(category.icon, contentDescription = null, tint = category.color, modifier = Modifier.size(24.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = category.name,
                            style = Typography.bodySmall,
                            color = TLPrimaryText,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }
    }
}

data class HomeCategory(val name: String, val icon: ImageVector, val color: Color, val bgColor: Color)

@Composable
fun HomeQuickActionBanner(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = TLNavy)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(12.dp),
                color = TLBlue
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = TLWhite)
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = com.example.travelloop.ui.util.LanguageManager.getString("already_on_move"), style = Typography.titleMedium, color = TLWhite)
                Text(
                    text = com.example.travelloop.ui.util.LanguageManager.getString("share_route_help"),
                    style = Typography.bodySmall,
                    color = TLWhite.copy(alpha = 0.7f)
                )
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TLWhite, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun HomeNearbyMatches(
    nearbyTrips: List<com.example.travelloop.domain.model.Post>,
    onExploreClick: () -> Unit,
    onPostClick: (String) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = com.example.travelloop.ui.util.LanguageManager.getString("nearby_matches"), style = Typography.headlineMedium)
            Text(
                text = com.example.travelloop.ui.util.LanguageManager.getString("explore"),
                style = Typography.bodyMedium,
                color = TLBlue,
                modifier = Modifier.clickable { onExploreClick() }
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        if (nearbyTrips.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(text = com.example.travelloop.ui.util.LanguageManager.getString("no_nearby_matches"), style = Typography.bodyMedium, color = TLMutedText)
            }
        } else {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                nearbyTrips.forEach { post ->
                    if (post.type == com.example.travelloop.domain.model.PostType.OTHER) {
                        com.example.travelloop.ui.screens.feed.CommunityAnnouncementCard(
                            post = post,
                            onClick = { post.id?.let { onPostClick(it) } }
                        )
                    } else {
                        SharedJourneyCard(
                            category = post.subType?.name ?: post.type.name,
                            match = "New",
                            origin = post.origin ?: "Unknown",
                            destination = post.destination ?: "Unknown",
                            date = "${post.departureDate ?: "Today"} · ${post.scheduledTime ?: ""}",
                            stops = emptyList(), // Can be loaded if needed
                            member = "Host", // Should be fetched from profile
                            initials = "H",
                            vehicle = post.vehicleModel ?: "Vehicle",
                            availability = "${post.seatsAvailable ?: 0} seats available",
                            tags = post.languages,
                            contribution = com.example.travelloop.ui.util.CountryManager.formatAmount(post.contributionAmount),
                            distance = post.distanceKm,
                            duration = post.durationText,
                            onClick = { post.id?.let { onPostClick(it) } }
                        )
                    }
                }
            }
        }
    }
}

data class Stop(val name: String, val time: String, val color: Color)

@Composable
fun SharedJourneyCard(
    category: String,
    match: String,
    origin: String,
    destination: String,
    date: String,
    stops: List<Stop>,
    member: String,
    initials: String,
    vehicle: String,
    availability: String,
    tags: List<String>,
    contribution: String,
    distance: String? = null,
    duration: String? = null,
    avatarUrl: String? = null,
    contributionLabel: String = "Suggested contribution",
    customStatusBadge: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    
    // Format origin and destination to short clean names
    val cleanOrigin = origin.split(",").firstOrNull()?.trim().takeIf { !it.isNullOrBlank() } ?: origin
    val cleanDest = destination.split(",").firstOrNull()?.trim().takeIf { !it.isNullOrBlank() } ?: destination
    val showDestination = cleanDest.isNotBlank() && cleanDest != cleanOrigin && cleanDest != "Community Location" && cleanDest != "Destination" && cleanDest != "Unknown"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = TLNavy.copy(alpha = 0.05f))
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = TLWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Category Badge & Match/Distance Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (category == "Shared Travel" || category == "TRAVEL") TLPaleBlue else TLPaleGreen,
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text(
                        text = category,
                        style = Typography.labelMedium,
                        color = if (category == "Shared Travel" || category == "TRAVEL") TLBlue else TLGreen,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                
                if (customStatusBadge != null) {
                    customStatusBadge()
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!distance.isNullOrBlank()) {
                            Text(
                                text = "$distance • $duration",
                                style = Typography.labelSmall,
                                color = TLBlue,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = TLBlue, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = match, style = Typography.bodySmall, color = TLBlue, fontWeight = FontWeight.Bold)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Route Origin -> Destination
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = cleanOrigin,
                    style = Typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TLNavy,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                
                if (showDestination) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = TLBlue,
                        modifier = Modifier.padding(horizontal = 8.dp).size(18.dp)
                    )
                    Text(
                        text = cleanDest,
                        style = Typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TLNavy,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Date & Time
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = TLMutedText, modifier = Modifier.size(14.dp))
                Text(text = date, style = Typography.bodySmall, color = TLMutedText)
            }
            
            // Timeline Stops (only if present)
            if (stops.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    stops.forEachIndexed { index, stop ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(stop.color, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(text = stop.name, style = Typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            Text(text = stop.time, style = Typography.bodySmall, color = TLMutedText)
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = TLDivider)
            Spacer(modifier = Modifier.height(12.dp))
            
            // Member info row
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = CircleShape,
                    color = TLPaleBlue,
                    border = androidx.compose.foundation.BorderStroke(1.dp, TLBlue.copy(alpha = 0.3f))
                ) {
                    if (!avatarUrl.isNullOrBlank()) {
                        coil.compose.AsyncImage(
                            model = avatarUrl,
                            contentDescription = "Avatar",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = initials, style = Typography.bodyMedium, color = TLBlue, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = member, style = Typography.bodyMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                    Text(text = "$vehicle · $availability", style = Typography.bodySmall, color = TLMutedText)
                }
                
                IconButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_DIAL).apply {
                            data = Uri.parse("tel:99887766")
                        }
                        context.startActivity(intent)
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .background(TLPaleBlue, CircleShape)
                ) {
                    Icon(Icons.Default.Phone, contentDescription = "Call", tint = TLBlue, modifier = Modifier.size(18.dp))
                }
            }
            
            if (tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tags.take(3).forEach { tag ->
                        Surface(
                            color = TLPaleBlue.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text(
                                text = tag,
                                style = Typography.labelSmall,
                                color = TLMutedText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Contribution footer
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = TLMist,
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = contributionLabel, style = Typography.bodySmall, color = TLMutedText)
                    Text(text = contribution, style = Typography.titleSmall, color = TLNavy, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
