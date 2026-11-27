package com.example.travelloop.ui.screens.post

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.*
import com.example.travelloop.domain.model.*
import com.example.travelloop.ui.components.base.*
import com.example.travelloop.ui.theme.*
import java.util.*
import java.text.SimpleDateFormat
import kotlin.math.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostScreen(
    onNavigateBack: () -> Unit,
    onHomeClick: () -> Unit,
    onPickLocation: (String) -> Unit = {},
    onOpenShopLoop: () -> Unit = {},
    originResult: Triple<String, Double, Double>? = null,
    destinationResult: Triple<String, Double, Double>? = null,
    viewModel: CreatePostViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showLegalDisclaimer by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.status) {
        if (uiState.status is CreatePostState.Success) {
            onHomeClick()
            viewModel.reset()
        }
    }

    BackHandler {
        if (uiState.currentStep > 1) {
            viewModel.prevStep()
        } else if (uiState.draft != null) {
            showDiscardDialog = true
        } else {
            onNavigateBack()
        }
    }

    val currentStatus = uiState.status
    if (currentStatus is CreatePostState.Error) {
        AlertDialog(
            onDismissRequest = { viewModel.clearError() },
            title = { Text("Publish Failed") },
            text = { Text(currentStatus.message) },
            confirmButton = {
                TextButton(onClick = { 
                    viewModel.clearError()
                    viewModel.publishPost() 
                }) {
                    Text("Retry", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearError() }) {
                    Text("Dismiss")
                }
            }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard draft?") },
            text = { Text("You have unsaved information. If you leave now, your changes will be lost.") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    viewModel.reset()
                    onNavigateBack()
                }) {
                    Text("Discard", color = TLError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Keep Editing")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            CreatePostTopBar(
                currentStep = if (uiState.draft == null) 1 else uiState.currentStep,
                onBack = {
                    if (uiState.currentStep > 1) {
                        viewModel.prevStep()
                    } else if (uiState.draft != null) {
                        viewModel.backToServiceSelection()
                    } else {
                        onNavigateBack()
                    }
                },
                onClose = {
                    if (uiState.draft != null) showDiscardDialog = true else onNavigateBack()
                }
            )
        },
        containerColor = TLWhite,
        bottomBar = {
            if (uiState.draft == null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shadowElevation = 8.dp,
                    color = TLWhite
                ) {
                    Row(
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(24.dp)
                    ) {
                        TLPrimaryButton(
                            onClick = {
                                if (uiState.selectedServiceType == PostType.SHOPPING) {
                                    onOpenShopLoop()
                                } else {
                                    viewModel.startServiceFlow()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = uiState.selectedServiceType != null
                        ) {
                            Text("Continue", color = Color.White, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when {
                uiState.draft == null -> {
                    ServiceSelectionScreen(
                        selectedType = uiState.selectedServiceType,
                        onServiceSelect = { viewModel.selectServiceType(it) }
                    )
                }
                else -> {
                    val savedPlaces by viewModel.savedPlaces.collectAsState()
                    CreationShell(
                        uiState = uiState,
                        savedPlaces = savedPlaces,
                        onUpdateDraft = { viewModel.updateDraft(it) },
                        onNext = { viewModel.nextStep() },
                        onPrev = { viewModel.prevStep() },
                        onPublish = { showLegalDisclaimer = true },
                        onPickLocation = onPickLocation,
                        originResult = originResult,
                        destinationResult = destinationResult
                    )
                }
            }
        }

        if (showLegalDisclaimer) {
            com.example.travelloop.ui.components.legal.LegalDisclaimerModal(
                actionTitle = "I Agree & Publish Post",
                onDismiss = { showLegalDisclaimer = false },
                onConfirmAccepted = {
                    showLegalDisclaimer = false
                    viewModel.publishPost()
                }
            )
        }
        
        if (uiState.status is CreatePostState.Loading) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = TLWhite)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostTopBar(
    currentStep: Int,
    onBack: () -> Unit,
    onClose: () -> Unit
) {
    CenterAlignedTopAppBar(
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Create Post",
                    style = Typography.titleMedium,
                    color = TLNavy,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Step $currentStep of 4",
                    style = Typography.labelSmall,
                    color = TLBlue
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TLNavy)
            }
        },
        actions = {
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = TLNavy)
            }
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = TLWhite)
    )
}

@Composable
fun ServiceSelectionScreen(
    selectedType: PostType?,
    onServiceSelect: (PostType) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "What would you like to do?",
            style = Typography.headlineSmall,
            color = TLNavy,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Choose a service to get started",
            style = Typography.bodyMedium,
            color = TLMutedText
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        ServiceCard(
            title = "Travel",
            subtitle = "Offer or request a ride for commuters, airport, or events.",
            icon = Icons.Default.DirectionsCar,
            color = TLBlue,
            selected = selectedType == PostType.TRAVEL,
            onClick = { onServiceSelect(PostType.TRAVEL) }
        )
        
        ServiceCard(
            title = "Parcel",
            subtitle = "Carry a package or find someone to deliver your parcel.",
            icon = Icons.Default.Inventory2,
            color = TLOrange,
            selected = selectedType == PostType.PARCEL,
            onClick = { onServiceSelect(PostType.PARCEL) }
        )
        
        ServiceCard(
            title = "Shopping",
            subtitle = "Offer shopping help while you're out or ask for assistance.",
            icon = Icons.Default.ShoppingBag,
            color = TLTeal,
            selected = selectedType == PostType.SHOPPING,
            onClick = { onServiceSelect(PostType.SHOPPING) }
        )
        
        ServiceCard(
            title = "Community Announcement",
            subtitle = "Post local updates, events, or lost & found notices.",
            icon = Icons.Default.Campaign,
            color = TLPurple,
            selected = selectedType == PostType.OTHER,
            onClick = { onServiceSelect(PostType.OTHER) }
        )
        
        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
fun ServiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 94.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) TLBlue.copy(alpha = 0.05f) else TLWhite
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) TLBlue else TLDivider.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(14.dp),
                color = color.copy(alpha = 0.1f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = Typography.titleMedium,
                    color = TLNavy,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = Typography.bodySmall,
                    color = TLMutedText,
                    lineHeight = 16.sp
                )
            }
            
            if (selected) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "Selected",
                    tint = TLBlue,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = TLDivider,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun CreationShell(
    uiState: CreatePostUiState,
    savedPlaces: List<SavedPlace>,
    onUpdateDraft: ( (PostDraft) -> PostDraft ) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onPublish: () -> Unit,
    onPickLocation: (String) -> Unit,
    originResult: Triple<String, Double, Double>?,
    destinationResult: Triple<String, Double, Double>?
) {
    val draft = uiState.draft!!
    
    Column(modifier = Modifier.fillMaxSize()) {
        // Progress Indicator
        LinearProgressIndicator(
            progress = { uiState.currentStep / 4f },
            modifier = Modifier.fillMaxWidth().height(2.dp),
            color = TLBlue,
            trackColor = TLMist
        )

        // Content Area
        Box(modifier = Modifier.weight(1f)) {
            if (draft is PostDraft.Announcement) {
                when (uiState.currentStep) {
                    1 -> Step1AnnouncementInfo(draft, onUpdateDraft)
                    2 -> Step2AnnouncementLocation(draft, onUpdateDraft, onPickLocation, originResult)
                    3 -> Step3AnnouncementSchedule(draft, onUpdateDraft)
                    4 -> Step4Review(draft)
                }
            } else {
                when (uiState.currentStep) {
                    1 -> Step1Intent(draft, onUpdateDraft)
                    2 -> Step2Schedule(draft, savedPlaces, onUpdateDraft, onNext, onPickLocation, originResult, destinationResult)
                    3 -> Step3Details(draft, onUpdateDraft, onNext)
                    4 -> Step4Review(draft)
                }
            }
        }
        
        // Navigation Buttons
        Surface(
            modifier = Modifier.fillMaxWidth(),
            tonalElevation = 8.dp,
            shadowElevation = 16.dp,
            color = TLWhite
        ) {
            Row(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (uiState.currentStep > 1) {
                    OutlinedButton(
                        onClick = onPrev,
                        modifier = Modifier.weight(1f).height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
                    ) {
                        Text("Back", color = TLNavy)
                    }
                }
                
                TLPrimaryButton(
                    onClick = if (uiState.currentStep < 4) onNext else onPublish,
                    modifier = Modifier.weight(if (uiState.currentStep > 1) 1.5f else 1f),
                    enabled = isStepValid(uiState.currentStep, draft) && (uiState.status !is CreatePostState.Loading)
                ) {
                    val text = when {
                        uiState.status is CreatePostState.Loading -> "Publishing..."
                        uiState.currentStep < 4 -> "Continue"
                        else -> "Publish Post"
                    }
                    if (uiState.status is CreatePostState.Loading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Text(text, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

fun isStepValid(step: Int, draft: PostDraft): Boolean {
    return when (step) {
        1 -> {
            if (draft is PostDraft.Announcement) {
                draft.title.isNotBlank() && draft.description.isNotBlank() && draft.announcementCategory.isNotBlank()
            } else true
        }
        2 -> {
            when (draft) {
                is PostDraft.Travel -> draft.origin.isNotBlank() && draft.destination.isNotBlank() && draft.date.isNotBlank() && draft.time.isNotBlank()
                is PostDraft.Parcel -> draft.origin.isNotBlank() && draft.destination.isNotBlank() && draft.date.isNotBlank() && draft.time.isNotBlank()
                is PostDraft.Shopping -> draft.shopName.isNotBlank() && draft.deliveryArea.isNotBlank() && draft.date.isNotBlank() && draft.startTime.isNotBlank()
                is PostDraft.Announcement -> draft.location.isNotBlank()
            }
        }
        3 -> {
             when (draft) {
                 is PostDraft.Travel -> {
                     val basicValid = (if (draft.category == PostCategory.OFFER) draft.vehicleModel.isNotBlank() else true) && draft.contribution.isNotBlank()
                     if (draft.subType == TravelSubtype.OFFICE) {
                         basicValid && draft.officeName.isNotBlank() && draft.recurringDays.isNotEmpty() && draft.startDate.isNotBlank()
                     } else {
                         basicValid
                     }
                 }
                 is PostDraft.Parcel -> draft.weightKg.isNotBlank() && draft.deliveryFee.isNotBlank()
                 is PostDraft.Shopping -> draft.maxRequests > 0
                 is PostDraft.Announcement -> true // Photo/Schedule is mostly valid by default
             }
        }
        else -> true
    }
}

// --- STEP 1: INTENT & TYPE ---

@Composable
fun Step1Intent(
    draft: PostDraft,
    onUpdateDraft: ( (PostDraft) -> PostDraft ) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "What are you planning?",
            style = Typography.headlineSmall,
            color = TLNavy,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Choose whether you're offering or looking for travel, then select the trip type.",
            style = Typography.bodyMedium,
            color = TLMutedText
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        IntentSelector(
            selected = draft.category,
            onSelect = { cat -> 
                onUpdateDraft { current ->
                    when (current) {
                        is PostDraft.Travel -> current.copy(category = cat)
                        is PostDraft.Parcel -> current.copy(category = cat)
                        is PostDraft.Shopping -> current.copy(category = cat)
                        else -> current
                    }
                }
            },
            isParcel = draft is PostDraft.Parcel
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Text(
            text = "Choose your travel type",
            style = Typography.titleMedium,
            color = TLNavy,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "We'll tailor the next steps based on your selection.",
            style = Typography.labelSmall,
            color = TLMutedText
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (draft) {
                is PostDraft.Travel -> {
                    TravelTypeCard(
                        title = "General Travel",
                        subtitle = "City or intercity trips",
                        helperLabel = "Flexible",
                        icon = Icons.Default.DirectionsCar,
                        iconContainerColor = TLBlue,
                        selected = draft.subType == TravelSubtype.GENERAL,
                        onClick = { onUpdateDraft { (it as PostDraft.Travel).copy(subType = TravelSubtype.GENERAL) } }
                    )
                    
                    TravelTypeCard(
                        title = "Airport Trip",
                        subtitle = "To or from the airport",
                        helperLabel = "Flight friendly",
                        icon = Icons.Default.LocalAirport,
                        iconContainerColor = TLTeal,
                        selected = draft.subType == TravelSubtype.AIRPORT,
                        onClick = { onUpdateDraft { (it as PostDraft.Travel).copy(subType = TravelSubtype.AIRPORT) } }
                    )
                    
                    TravelTypeCard(
                        title = "Office Commute",
                        subtitle = "Recurring work travel",
                        helperLabel = "Weekly",
                        icon = Icons.Default.Work,
                        iconContainerColor = TLNavy,
                        selected = draft.subType == TravelSubtype.OFFICE,
                        onClick = { onUpdateDraft { (it as PostDraft.Travel).copy(subType = TravelSubtype.OFFICE) } }
                    )
                    
                    TravelTypeCard(
                        title = "Event Travel",
                        subtitle = "Concerts, functions & events",
                        helperLabel = "One-time",
                        icon = Icons.Default.ConfirmationNumber,
                        iconContainerColor = TLPurple,
                        selected = draft.subType == TravelSubtype.EVENT,
                        onClick = { onUpdateDraft { (it as PostDraft.Travel).copy(subType = TravelSubtype.EVENT) } }
                    )
                }
                is PostDraft.Parcel -> {
                    TravelTypeCard(
                        title = "Parcel Delivery",
                        subtitle = "Carry or send items safely",
                        helperLabel = "Secure",
                        icon = Icons.Default.Inventory2,
                        iconContainerColor = TLOrange,
                        selected = true,
                        onClick = {}
                    )
                }
                is PostDraft.Shopping -> {
                    TravelTypeCard(
                        title = "Shopping Helper",
                        subtitle = "Shop for others while you are out",
                        helperLabel = "Local",
                        icon = Icons.Default.ShoppingBag,
                        iconContainerColor = TLTeal,
                        selected = true,
                        onClick = {}
                    )
                }
                is PostDraft.Announcement -> {
                    TravelTypeCard(
                        title = "Community Update",
                        subtitle = "Local news, events or notices",
                        helperLabel = "Social",
                        icon = Icons.Default.Campaign,
                        iconContainerColor = TLPurple,
                        selected = true,
                        onClick = {}
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
fun IntentSelector(
    selected: PostCategory,
    onSelect: (PostCategory) -> Unit,
    isParcel: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(76.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(TLMist)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IntentOption(
            title = if (isParcel) "Carrying" else "Offer",
            subtitle = if (isParcel) "I have space" else "I have seats",
            icon = if (isParcel) Icons.Default.LocalShipping else Icons.Default.DirectionsCar,
            selected = selected == PostCategory.OFFER,
            onClick = { onSelect(PostCategory.OFFER) },
            modifier = Modifier.weight(1f)
        )
        IntentOption(
            title = if (isParcel) "Sending" else "Need",
            subtitle = if (isParcel) "I need delivery" else "I need a ride",
            icon = if (isParcel) Icons.Default.Inventory2 else Icons.Default.PersonSearch,
            selected = selected == PostCategory.NEED,
            onClick = { onSelect(PostCategory.NEED) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun IntentOption(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxHeight()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (selected) TLBlue else Color.Transparent,
        tonalElevation = if (selected) 4.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else TLNavy,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = Typography.titleSmall,
                    color = if (selected) Color.White else TLNavy,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 16.sp
                )
                Text(
                    text = subtitle,
                    style = Typography.labelSmall,
                    color = if (selected) Color.White.copy(alpha = 0.8f) else TLMutedText
                )
            }
        }
    }
}

@Composable
fun TravelTypeCard(
    title: String,
    subtitle: String,
    helperLabel: String,
    icon: ImageVector,
    iconContainerColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) TLBlue.copy(alpha = 0.05f) else TLWhite
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) TLBlue else TLDivider.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(12.dp),
                color = if (selected) TLBlue.copy(alpha = 0.1f) else iconContainerColor.copy(alpha = 0.1f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) TLBlue else iconContainerColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = Typography.titleMedium,
                        color = TLNavy,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = TLMist,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = helperLabel,
                            style = Typography.labelSmall,
                            color = TLMutedText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 9.sp
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = Typography.bodySmall,
                    color = TLMutedText
                )
            }
            
            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Selected",
                    tint = TLBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// --- STEP 2: LOCATION & SCHEDULE ---

@Composable
fun Step2Schedule(
    draft: PostDraft,
    savedPlaces: List<SavedPlace>,
    onUpdateDraft: ( (PostDraft) -> PostDraft ) -> Unit,
    onNext: () -> Unit,
    onPickLocation: (String) -> Unit,
    originResult: Triple<String, Double, Double>?,
    destinationResult: Triple<String, Double, Double>?
) {
    // Handle location results
    LaunchedEffect(originResult) {
        originResult?.let { (addr, lat, lng) ->
            onUpdateDraft { current ->
                when (current) {
                    is PostDraft.Travel -> current.copy(origin = addr, originLat = lat, originLng = lng)
                    is PostDraft.Parcel -> current.copy(origin = addr, originLat = lat, originLng = lng)
                    is PostDraft.Shopping -> current.copy(shopName = addr, originLat = lat, originLng = lng)
                    is PostDraft.Announcement -> current.copy(location = addr, originLat = lat, originLng = lng)
                }
            }
        }
    }
    LaunchedEffect(destinationResult) {
        destinationResult?.let { (addr, lat, lng) ->
            onUpdateDraft { current ->
                when (current) {
                    is PostDraft.Travel -> current.copy(destination = addr, destLat = lat, destLng = lng)
                    is PostDraft.Parcel -> current.copy(destination = addr, destLat = lat, destLng = lng)
                    is PostDraft.Shopping -> current.copy(deliveryArea = addr, destLat = lat, destLng = lng)
                    else -> current
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Text(text = "Where and when?", style = Typography.headlineMedium, color = TLNavy)
        
        // If Airport Trip, display Airport Selector in Step 2
        if (draft is PostDraft.Travel && draft.subType == TravelSubtype.AIRPORT) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = TLWhite),
                border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    AirportSelectionSection(
                        draft = draft,
                        onUpdateDraft = onUpdateDraft
                    )
                }
            }
        }
        
        // Compact Route Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = TLWhite),
            border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                val origin = when (draft) {
                    is PostDraft.Travel -> draft.origin
                    is PostDraft.Parcel -> draft.origin
                    is PostDraft.Shopping -> draft.shopName
                    is PostDraft.Announcement -> draft.location
                }
                val destination = when (draft) {
                    is PostDraft.Travel -> draft.destination
                    is PostDraft.Parcel -> draft.destination
                    is PostDraft.Shopping -> draft.deliveryArea
                    else -> ""
                }

                RouteSelectionItem(
                    label = "From",
                    value = origin,
                    onClick = { onPickLocation("origin") },
                    isStart = true
                )
                
                if (draft !is PostDraft.Announcement) {
                    Box(modifier = Modifier.padding(start = 11.dp).width(2.dp).height(20.dp).background(TLDivider))
                    
                    RouteSelectionItem(
                        label = "To",
                        value = destination,
                        onClick = { onPickLocation("destination") },
                        isEnd = true
                    )
                }
            }
        }

        // Favorite Places
        if (savedPlaces.isNotEmpty()) {
            FavoritePlacesRow(savedPlaces) { place ->
                onUpdateDraft { current ->
                    when (current) {
                        is PostDraft.Travel -> current.copy(origin = place.address, originLat = place.latitude, originLng = place.longitude)
                        is PostDraft.Parcel -> current.copy(origin = place.address, originLat = place.latitude, originLng = place.longitude)
                        is PostDraft.Shopping -> current.copy(shopName = place.address, originLat = place.latitude, originLng = place.longitude)
                        is PostDraft.Announcement -> current.copy(location = place.address, originLat = place.latitude, originLng = place.longitude)
                    }
                }
            }
        }

        DateTimeSection(
            date = when(draft) {
                is PostDraft.Travel -> draft.date
                is PostDraft.Parcel -> draft.date
                is PostDraft.Shopping -> draft.date
                is PostDraft.Announcement -> draft.expiryDate
            },
            time = when(draft) {
                is PostDraft.Travel -> draft.time
                is PostDraft.Parcel -> draft.time
                is PostDraft.Shopping -> draft.startTime
                else -> ""
            },
            onDateChange = { d -> 
                onUpdateDraft { current ->
                    when (current) {
                        is PostDraft.Travel -> current.copy(date = d)
                        is PostDraft.Parcel -> current.copy(date = d)
                        is PostDraft.Shopping -> current.copy(date = d)
                        is PostDraft.Announcement -> current.copy(expiryDate = d)
                    }
                }
            },
            onTimeChange = { t ->
                onUpdateDraft { current ->
                    when (current) {
                        is PostDraft.Travel -> current.copy(time = t)
                        is PostDraft.Parcel -> current.copy(time = t)
                        is PostDraft.Shopping -> current.copy(startTime = t)
                        else -> current
                    }
                }
            }
        )

        val routeInfo = when (draft) {
            is PostDraft.Travel -> draft.routeInfo
            is PostDraft.Parcel -> draft.routeInfo
            is PostDraft.Shopping -> draft.routeInfo
            else -> null
        }

        if (routeInfo != null) {
            val km = routeInfo.distanceMeters / 1000.0
            val distanceText = if (km < 10) String.format(Locale.getDefault(), "%.1f km", km) else "${km.toInt()} km"
            val mins = routeInfo.durationSeconds / 60
            val durationText = if (mins < 60) "≈ $mins min" else "${mins / 60} hr ${mins % 60} min"

            Surface(
                color = TLPaleBlue,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Route, contentDescription = null, tint = TLBlue, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Estimated Journey",
                            style = Typography.labelSmall,
                            color = TLBlue
                        )
                        Text(
                            text = "$distanceText • $durationText",
                            style = Typography.titleMedium,
                            color = TLNavy,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FavoritePlacesRow(savedPlaces: List<SavedPlace>, onSelect: (SavedPlace) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        savedPlaces.forEach { place ->
            AssistChip(
                onClick = { onSelect(place) },
                label = { Text(place.nickname) },
                leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp)) },
                colors = AssistChipDefaults.assistChipColors(containerColor = TLPaleBlue, labelColor = TLBlue, leadingIconContentColor = TLBlue),
                border = null
            )
        }
    }
}


@Composable
fun LocationField(label: String, value: String, onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = TLWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (value.isNotBlank()) TLBlue else TLDivider)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.LocationOn, contentDescription = null, tint = if (value.isNotBlank()) TLBlue else TLMutedText)
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = label, style = Typography.labelSmall, color = TLMutedText)
                Text(text = value.ifBlank { "Select from map" }, style = Typography.bodyLarge, color = if (value.isNotBlank()) TLNavy else Color.LightGray)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTimeSection(date: String, time: String, onDateChange: (String) -> Unit, onTimeChange: (String) -> Unit) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()
    
    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                        onDateChange(sdf.format(Date(it)))
                    }
                    showDatePicker = false
                }) { Text("OK") }
            }
        ) { DatePicker(state = datePickerState) }
    }

    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = { TextButton(onClick = { showTimePicker = false }) { Text("Done") } },
            title = { Text("Select Time") },
            text = { WheelTimePicker(onTimeSelected = onTimeChange) },
            containerColor = TLWhite,
            shape = RoundedCornerShape(28.dp)
        )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedCard(
            onClick = { showDatePicker = true },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Date", style = Typography.labelSmall, color = TLMutedText)
                Text(date.ifBlank { "Choose Date" }, style = Typography.bodyMedium)
            }
        }
        OutlinedCard(
            onClick = { showTimePicker = true },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Time", style = Typography.labelSmall, color = TLMutedText)
                Text(time.ifBlank { "Choose Time" }, style = Typography.bodyMedium)
            }
        }
    }
}

// --- STEP 3: SERVICE DETAILS ---

@Composable
fun Step3Details(
    draft: PostDraft,
    onUpdateDraft: ( (PostDraft) -> PostDraft ) -> Unit,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(text = "Final details", style = Typography.titleLarge, color = TLNavy)
        
        when (draft) {
            is PostDraft.Travel -> TravelDetailsForm(draft, onUpdateDraft)
            is PostDraft.Parcel -> ParcelDetailsForm(draft, onUpdateDraft)
            is PostDraft.Shopping -> ShoppingDetailsForm(draft, onUpdateDraft)
            else -> {}
        }
    }
}

@Composable
fun TravelDetailsForm(draft: PostDraft.Travel, onUpdateDraft: ( (PostDraft) -> PostDraft ) -> Unit) {
    val isOffer = draft.category == PostCategory.OFFER
    
    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        // Vehicle & Capacity Card
        DetailsSectionCard(title = if (isOffer) "Vehicle & Capacity" else "Travelers") {
            if (isOffer) {
                TLInputField(
                    label = "Car Model",
                    value = draft.vehicleModel,
                    onValueChange = { v -> onUpdateDraft { (it as PostDraft.Travel).copy(vehicleModel = v) } },
                    icon = Icons.Default.DirectionsCar,
                    placeholder = "e.g. Toyota Camry"
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            CounterField(
                label = if (isOffer) "Available Seats" else "Number of Passengers",
                value = if (isOffer) draft.seatsCount else draft.passengerCount,
                onValueChange = { count ->
                    onUpdateDraft { current ->
                        if (isOffer) (current as PostDraft.Travel).copy(seatsCount = count)
                        else (current as PostDraft.Travel).copy(passengerCount = count)
                    }
                }
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TLSwitch(
                    checked = draft.hasAc,
                    onCheckedChange = { a -> onUpdateDraft { (it as PostDraft.Travel).copy(hasAc = a) } }
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text("Air Conditioning", style = Typography.bodyMedium)
            }
        }

        // Contribution Card
        val activeCurrency = com.example.travelloop.ui.util.CountryManager.activeCountry.currencyCode
        DetailsSectionCard(title = "Contribution") {
            TLInputField(
                label = if (isOffer) "Suggested Contribution ($activeCurrency)" else "Maximum Budget ($activeCurrency)",
                value = draft.contribution,
                onValueChange = { c -> onUpdateDraft { (it as PostDraft.Travel).copy(contribution = c) } },
                icon = Icons.Default.Payments,
                placeholder = "0.00"
            )
            Text(
                text = "Per passenger",
                style = Typography.labelSmall,
                color = TLMutedText,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }

        // Template Specific Details
        if (draft.subType != TravelSubtype.GENERAL) {
            DetailsSectionCard(title = "Template Details") {
                when (draft.subType) {
                    TravelSubtype.AIRPORT -> {
                        AirportSelectionSection(
                            draft = draft,
                            onUpdateDraft = onUpdateDraft
                        )
                    }
                    TravelSubtype.OFFICE -> {
                        TLInputField(
                            label = "Workplace / Company",
                            value = draft.officeName,
                            onValueChange = { o -> onUpdateDraft { (it as PostDraft.Travel).copy(officeName = o) } },
                            icon = Icons.Default.Work
                        )
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        WeekdaySelector(
                            selectedDays = draft.recurringDays,
                            onDayToggle = { day ->
                                onUpdateDraft { current ->
                                    val d = current as PostDraft.Travel
                                    val newDays = if (d.recurringDays.contains(day)) d.recurringDays - day else d.recurringDays + day
                                    d.copy(recurringDays = newDays, isRecurring = newDays.isNotEmpty())
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(24.dp))
                        
                        DateRangeSection(
                            startDate = draft.startDate,
                            endDate = draft.endDate,
                            isOngoing = draft.isOngoing,
                            onStartDateChange = { d -> onUpdateDraft { (it as PostDraft.Travel).copy(startDate = d) } },
                            onEndDateChange = { d -> onUpdateDraft { (it as PostDraft.Travel).copy(endDate = d) } },
                            onOngoingToggle = { o -> onUpdateDraft { (it as PostDraft.Travel).copy(isOngoing = o) } }
                        )
                    }
                    TravelSubtype.EVENT -> {
                        TLInputField(
                            label = "Event Name",
                            value = draft.eventName,
                            onValueChange = { e -> onUpdateDraft { (it as PostDraft.Travel).copy(eventName = e) } },
                            icon = Icons.Default.Event
                        )
                    }
                    else -> {}
                }
            }
        }
    }
}

@Composable
fun DetailsSectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = TLWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(text = title.uppercase(), style = Typography.labelSmall, color = TLBlue, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParcelDetailsForm(draft: PostDraft.Parcel, onUpdateDraft: ( (PostDraft) -> PostDraft ) -> Unit) {
    val categories = listOf("Documents", "Clothing", "Electronics", "Food", "Gifts", "Household", "Other")
    Text("Package Category", style = Typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        categories.forEach { cat ->
            FilterChip(
                selected = draft.parcelCategory == cat,
                onClick = { onUpdateDraft { (it as PostDraft.Parcel).copy(parcelCategory = cat) } },
                label = { Text(cat) }
            )
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = draft.weightKg,
            onValueChange = { w -> onUpdateDraft { (it as PostDraft.Parcel).copy(weightKg = w) } },
            label = { Text("Weight (kg)") },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp)
        )
        OutlinedTextField(
            value = draft.size,
            onValueChange = { s -> onUpdateDraft { (it as PostDraft.Parcel).copy(size = s) } },
            label = { Text("Size (S/M/L)") },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp)
        )
    }

    val activeCurrency = com.example.travelloop.ui.util.CountryManager.activeCountry.currencyCode
    OutlinedTextField(
        value = draft.deliveryFee,
        onValueChange = { f -> onUpdateDraft { (it as PostDraft.Parcel).copy(deliveryFee = f) } },
        label = { Text(if (draft.category == PostCategory.OFFER) "Delivery Fee ($activeCurrency)" else "Maximum Budget ($activeCurrency)") },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        prefix = { Text("$activeCurrency ") }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShoppingDetailsForm(draft: PostDraft.Shopping, onUpdateDraft: ( (PostDraft) -> PostDraft ) -> Unit) {
    val categories = listOf("Groceries", "Pharmacy", "Household", "Food", "Personal care", "Other")
    Text("Accepted Categories", style = Typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        categories.forEach { cat ->
            val isSelected = draft.categories.contains(cat)
            FilterChip(
                selected = isSelected,
                onClick = {
                    onUpdateDraft { current ->
                        val newCats = if (isSelected) draft.categories - cat else draft.categories + cat
                        (current as PostDraft.Shopping).copy(categories = newCats)
                    }
                },
                label = { Text(cat) }
            )
        }
    }

    val activeCurrency = com.example.travelloop.ui.util.CountryManager.activeCountry.currencyCode
    OutlinedTextField(
        value = draft.maxOrderValue,
        onValueChange = { v -> onUpdateDraft { (it as PostDraft.Shopping).copy(maxOrderValue = v) } },
        label = { Text("Maximum Order Value ($activeCurrency)") },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        prefix = { Text("OMR ") }
    )

    CounterField(
        label = "Max Shopping Requests",
        value = draft.maxRequests,
        onValueChange = { count -> onUpdateDraft { (it as PostDraft.Shopping).copy(maxRequests = count) } }
    )
}

// --- COMMUNITY ANNOUNCEMENT STEPS ---

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Step1AnnouncementInfo(
    draft: PostDraft.Announcement,
    onUpdateDraft: ( (PostDraft) -> PostDraft ) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        
        // Icon and Title
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier.size(56.dp),
                shape = RoundedCornerShape(16.dp),
                color = TLPurple.copy(alpha = 0.1f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Campaign, contentDescription = null, tint = TLPurple, modifier = Modifier.size(32.dp))
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = "Community Announcement", style = Typography.titleLarge, color = TLNavy, fontWeight = FontWeight.Bold)
                Text(text = "Share important updates with your local community.", style = Typography.bodySmall, color = TLMutedText)
            }
        }

        // Title
        Column {
            Text(text = "Title *", style = Typography.labelLarge, color = TLNavy)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = draft.title,
                onValueChange = { if (it.length <= 80) onUpdateDraft { d -> (d as PostDraft.Announcement).copy(title = it) } },
                placeholder = { Text("e.g. Street repair on 5th Main Road") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TLBlue),
                supportingText = {
                    Text(text = "${draft.title.length}/80", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                }
            )
        }

        // Category
        Column {
            Text(text = "Category *", style = Typography.labelLarge, color = TLNavy)
            Spacer(modifier = Modifier.height(12.dp))
            val categories = listOf("General", "Event", "Notice", "Lost & Found", "Alert")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = draft.announcementCategory == cat,
                        onClick = { onUpdateDraft { d -> (d as PostDraft.Announcement).copy(announcementCategory = cat) } },
                        label = { Text(cat) },
                        shape = RoundedCornerShape(100.dp)
                    )
                }
            }
        }

        // Description
        Column {
            Text(text = "Description *", style = Typography.labelLarge, color = TLNavy)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = draft.description,
                onValueChange = { if (it.length <= 500) onUpdateDraft { d -> (d as PostDraft.Announcement).copy(description = it) } },
                placeholder = { Text("Add more details about your announcement...") },
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TLBlue),
                supportingText = {
                    Text(text = "${draft.description.length}/500", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                }
            )
        }
        
        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
fun Step2AnnouncementLocation(
    draft: PostDraft.Announcement,
    onUpdateDraft: ( (PostDraft) -> PostDraft ) -> Unit,
    onPickLocation: (String) -> Unit,
    locationResult: Triple<String, Double, Double>?
) {
    LaunchedEffect(locationResult) {
        locationResult?.let { (addr, lat, lng) ->
            onUpdateDraft { d -> (d as PostDraft.Announcement).copy(location = addr, originLat = lat, originLng = lng) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(text = "Location & Reach", style = Typography.headlineSmall, color = TLNavy, fontWeight = FontWeight.Bold)
        
        Column {
            Text(text = "Location", style = Typography.labelLarge, color = TLNavy)
            Spacer(modifier = Modifier.height(8.dp))
            RouteSelectionItem(
                label = "Select area or location",
                value = draft.location,
                onClick = { onPickLocation("origin") },
                isStart = false // Just a generic pin
            )
        }

        Column {
            Text(text = "Visibility Radius", style = Typography.labelLarge, color = TLNavy)
            Spacer(modifier = Modifier.height(12.dp))
            val radii = listOf(1.0 to "1 km", 3.0 to "3 km", 5.0 to "5 km", 10.0 to "10 km", 50.0 to "City/Area")
            radii.forEach { (km, label) ->
                SelectableRow(
                    label = label,
                    selected = draft.radius == km,
                    onClick = { onUpdateDraft { d -> (d as PostDraft.Announcement).copy(radius = km) } }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
        
        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
fun Step3AnnouncementSchedule(
    draft: PostDraft.Announcement,
    onUpdateDraft: ( (PostDraft) -> PostDraft ) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(text = "Photo & Schedule", style = Typography.headlineSmall, color = TLNavy, fontWeight = FontWeight.Bold)
        
        // Photo Section
        DetailsSectionCard(title = "Add Photo (Optional)") {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(text = "Add a photo to make your post more informative.", style = Typography.bodySmall, color = TLMutedText)
                Spacer(modifier = Modifier.height(16.dp))
                
                Surface(
                    modifier = Modifier.size(100.dp).clickable { /* TODO: Image Picker */ },
                    shape = RoundedCornerShape(16.dp),
                    color = TLMist,
                    border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = TLBlue, modifier = Modifier.size(32.dp))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "Add Photo", style = Typography.labelLarge, color = TLBlue)
            }
        }

        // Schedule Section
        Text(text = "Post Schedule", style = Typography.titleMedium, color = TLNavy)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ScheduleCard(label = "Starts", value = draft.startsAt, modifier = Modifier.weight(1f))
            ScheduleCard(label = "Expires", value = draft.expiryDate, modifier = Modifier.weight(1f))
        }
        
        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
fun CounterField(label: String, value: Int, onValueChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = Typography.titleMedium, color = TLNavy)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { if (value > 1) onValueChange(value - 1) },
                modifier = Modifier.size(40.dp).background(TLMist, CircleShape)
            ) { Icon(Icons.Default.Remove, contentDescription = null, tint = TLBlue) }
            
            Text(text = value.toString(), modifier = Modifier.padding(horizontal = 20.dp), style = Typography.headlineSmall)
            
            IconButton(
                onClick = { onValueChange(value + 1) },
                modifier = Modifier.size(40.dp).background(TLPaleBlue, CircleShape)
            ) { Icon(Icons.Default.Add, contentDescription = null, tint = TLBlue) }
        }
    }
}

@Composable
fun SelectableRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (selected) TLPaleBlue else TLWhite,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) TLBlue else TLDivider)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text = label, modifier = Modifier.weight(1f), style = Typography.bodyLarge, color = if (selected) TLBlue else TLNavy)
            if (selected) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = TLBlue)
        }
    }
}

@Composable
fun ScheduleCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = TLWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = label, style = Typography.labelSmall, color = TLMutedText)
            Text(text = value, style = Typography.bodyMedium, fontWeight = FontWeight.Bold, color = TLNavy)
        }
    }
}

// --- STEP 4: REVIEW ---

@Composable
fun Step4Review(draft: PostDraft) {
    val routeInfo = when (draft) {
        is PostDraft.Travel -> draft.routeInfo
        is PostDraft.Parcel -> draft.routeInfo
        is PostDraft.Shopping -> draft.routeInfo
        else -> null
    }
    
    val decodedPath = remember(routeInfo?.encodedPolyline) {
        routeInfo?.encodedPolyline?.let { com.example.travelloop.ui.util.PolylineUtil.decode(it) } ?: emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Text(text = "Review your post", style = Typography.headlineMedium, color = TLNavy)
        Text(text = "Check everything before publishing", style = Typography.bodyMedium, color = TLMutedText)

        // Route Map Card
        if (draft !is PostDraft.Announcement) {
            val originLat = when(draft) {
                is PostDraft.Travel -> draft.originLat
                is PostDraft.Parcel -> draft.originLat
                is PostDraft.Shopping -> draft.originLat
                else -> null
            }
            val originLng = when(draft) {
                is PostDraft.Travel -> draft.originLng
                is PostDraft.Parcel -> draft.originLng
                is PostDraft.Shopping -> draft.originLng
                else -> null
            }
            val destLat = when(draft) {
                is PostDraft.Travel -> draft.destLat
                is PostDraft.Parcel -> draft.destLat
                is PostDraft.Shopping -> draft.destLat
                else -> null
            }
            val destLng = when(draft) {
                is PostDraft.Travel -> draft.destLng
                is PostDraft.Parcel -> draft.destLng
                is PostDraft.Shopping -> draft.destLng
                else -> null
            }

            if (originLat != null && originLng != null && destLat != null && destLng != null) {
                val origin = LatLng(originLat, originLng)
                val destination = LatLng(destLat, destLng)
                
                Card(
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    shape = RoundedCornerShape(24.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val cameraPositionState = rememberCameraPositionState {
                            position = CameraPosition.fromLatLngZoom(origin, 12f)
                        }
                        
                        // Fit bounds once when path is available
                        LaunchedEffect(decodedPath) {
                            if (decodedPath.isNotEmpty()) {
                                val bounds = com.google.android.gms.maps.model.LatLngBounds.builder().apply {
                                    decodedPath.forEach { include(it) }
                                }.build()
                                cameraPositionState.animate(
                                    com.google.android.gms.maps.CameraUpdateFactory.newLatLngBounds(bounds, 100)
                                )
                            }
                        }

                        GoogleMap(
                            modifier = Modifier.fillMaxSize(),
                            cameraPositionState = cameraPositionState,
                            uiSettings = MapUiSettings(zoomControlsEnabled = false, tiltGesturesEnabled = false)
                        ) {
                            Marker(state = rememberMarkerState(position = origin), title = "Origin")
                            Marker(state = rememberMarkerState(position = destination), title = "Destination")
                            if (decodedPath.isNotEmpty()) {
                                Polyline(
                                    points = decodedPath,
                                    color = TLBlue,
                                    width = 12f
                                )
                            }
                        }

                        val scope = rememberCoroutineScope()
                        // Recenter Button
                        IconButton(
                            onClick = {
                                if (decodedPath.isNotEmpty()) {
                                    val bounds = com.google.android.gms.maps.model.LatLngBounds.builder().apply {
                                        decodedPath.forEach { include(it) }
                                    }.build()
                                    scope.launch {
                                        cameraPositionState.animate(com.google.android.gms.maps.CameraUpdateFactory.newLatLngBounds(bounds, 100))
                                    }
                                }
                            },
                            modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp).background(TLWhite, CircleShape).size(36.dp)
                        ) {
                            Icon(Icons.Default.FilterCenterFocus, contentDescription = "Recenter", tint = TLBlue, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        // Information Cards
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Route Card
            ReviewCard(title = "Route") {
                val origin = when(draft) {
                    is PostDraft.Travel -> draft.origin
                    is PostDraft.Parcel -> draft.origin
                    is PostDraft.Shopping -> draft.shopName
                    is PostDraft.Announcement -> draft.location
                }
                val destination = when(draft) {
                    is PostDraft.Travel -> draft.destination
                    is PostDraft.Parcel -> draft.destination
                    is PostDraft.Shopping -> draft.deliveryArea
                    else -> ""
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "FROM", style = Typography.labelSmall, color = TLMutedText)
                        Text(text = origin, style = Typography.bodyLarge, fontWeight = FontWeight.Medium)
                        
                        if (destination.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(text = "TO", style = Typography.labelSmall, color = TLMutedText)
                            Text(text = destination, style = Typography.bodyLarge, fontWeight = FontWeight.Medium)
                        }
                    }
                    
                    if (routeInfo != null) {
                        val km = routeInfo.distanceMeters / 1000.0
                        val dist = if (km < 10) String.format(Locale.getDefault(), "%.1f km", km) else "${km.toInt()} km"
                        val mins = routeInfo.durationSeconds / 60
                        val dur = if (mins < 60) "≈ $mins min" else "${mins / 60} hr ${mins % 60} min"
                        
                        Surface(color = TLPaleBlue, shape = RoundedCornerShape(12.dp)) {
                            Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = dist, style = Typography.labelLarge, color = TLBlue, fontWeight = FontWeight.Bold)
                                Text(text = dur, style = Typography.labelSmall, color = TLBlue)
                            }
                        }
                    }
                }
            }

            // Schedule Card
            ReviewCard(title = "Schedule") {
                val date = when(draft) {
                    is PostDraft.Travel -> draft.date
                    is PostDraft.Parcel -> draft.date
                    is PostDraft.Shopping -> draft.date
                    is PostDraft.Announcement -> draft.expiryDate
                }
                val time = when(draft) {
                    is PostDraft.Travel -> draft.time
                    is PostDraft.Parcel -> draft.time
                    is PostDraft.Shopping -> draft.startTime
                    else -> ""
                }
                
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Column {
                        Text(text = "DATE", style = Typography.labelSmall, color = TLMutedText)
                        Text(text = date, style = Typography.bodyLarge, fontWeight = FontWeight.Medium)
                    }
                    if (time.isNotEmpty()) {
                        Column {
                            Text(text = "TIME", style = Typography.labelSmall, color = TLMutedText)
                            Text(text = time, style = Typography.bodyLarge, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                
                if (draft is PostDraft.Travel && draft.subType == TravelSubtype.OFFICE && draft.recurringDays.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = "RECURRING", style = Typography.labelSmall, color = TLMutedText)
                    Text(text = draft.recurringDays.joinToString(", ") { it.shortName }, style = Typography.bodyMedium, color = TLBlue)
                }
            }

            // Details Card
            ReviewCard(title = "Post Details") {
                when (draft) {
                    is PostDraft.Travel -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            val isOffer = draft.category == PostCategory.OFFER
                            DetailChip(icon = Icons.Default.People, text = "${if (isOffer) draft.seatsCount else draft.passengerCount} ${if (isOffer) "seats" else "passengers"}")
                            if (isOffer && draft.vehicleModel.isNotEmpty()) DetailChip(icon = Icons.Default.DirectionsCar, text = draft.vehicleModel)
                            if (draft.hasAc) DetailChip(icon = Icons.Default.AcUnit, text = "AC")
                        }
                    }
                    is PostDraft.Parcel -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            DetailChip(icon = Icons.Default.Inventory2, text = "${draft.parcelCategory} (${draft.size})")
                            DetailChip(icon = Icons.Default.MonitorWeight, text = "${draft.weightKg} kg")
                        }
                    }
                    is PostDraft.Shopping -> {
                        Text(text = "CATEGORIES", style = Typography.labelSmall, color = TLMutedText)
                        Text(text = draft.categories.joinToString(", "), style = Typography.bodyLarge)
                    }
                    is PostDraft.Announcement -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ReviewItem(label = "Category", value = draft.announcementCategory)
                            ReviewItem(label = "Title", value = draft.title)
                            ReviewItem(label = "Description", value = draft.description)
                        }
                    }
                }
            }

            // Contribution/Radius Card
            if (draft !is PostDraft.Announcement) {
                ReviewCard(title = "Contribution") {
                    val amount = when(draft) {
                        is PostDraft.Travel -> draft.contribution
                        is PostDraft.Parcel -> draft.deliveryFee
                        is PostDraft.Shopping -> draft.contribution
                        else -> ""
                    }
                    if (amount.isNotEmpty()) {
                        Text(text = "OMR $amount per person", style = Typography.headlineSmall, color = TLNavy, fontWeight = FontWeight.Bold)
                    } else {
                        Text(text = "Free / Negotiable", style = Typography.bodyLarge)
                    }
                }
            } else {
                ReviewCard(title = "Visibility") {
                    DetailChip(icon = Icons.Default.Radar, text = "Visible within ${draft.radius} km radius")
                }
            }
        }
        

    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateRangeSection(
    startDate: String,
    endDate: String,
    isOngoing: Boolean,
    onStartDateChange: (String) -> Unit,
    onEndDateChange: (String) -> Unit,
    onOngoingToggle: (Boolean) -> Unit
) {
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    val startDatePickerState = rememberDatePickerState()
    val endDatePickerState = rememberDatePickerState()

    if (showStartDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    startDatePickerState.selectedDateMillis?.let {
                        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                        onStartDateChange(sdf.format(Date(it)))
                    }
                    showStartDatePicker = false
                }) { Text("OK") }
            }
        ) { DatePicker(state = startDatePickerState) }
    }

    if (showEndDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    endDatePickerState.selectedDateMillis?.let {
                        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                        onEndDateChange(sdf.format(Date(it)))
                    }
                    showEndDatePicker = false
                }) { Text("OK") }
            }
        ) { DatePicker(state = endDatePickerState) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OutlinedCard(
            onClick = { showStartDatePicker = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = TLBlue)
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text("Start Date", style = Typography.labelSmall, color = TLMutedText)
                    Text(startDate.ifBlank { "Choose Start Date" }, style = Typography.bodyMedium)
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = isOngoing,
                onCheckedChange = onOngoingToggle,
                colors = CheckboxDefaults.colors(checkedColor = TLBlue)
            )
            Text(text = "No end date / Ongoing commute", style = Typography.bodyMedium)
        }

        if (!isOngoing) {
            OutlinedCard(
                onClick = { showEndDatePicker = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = TLBlue)
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text("End Date", style = Typography.labelSmall, color = TLMutedText)
                        Text(endDate.ifBlank { "Choose End Date" }, style = Typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun WeekdaySelector(
    selectedDays: Set<Weekday>,
    onDayToggle: (Weekday) -> Unit
) {
    Column {
        Text(
            text = "Work Days",
            style = Typography.titleMedium,
            color = TLNavy
        )
        Text(
            text = "Select the days you usually travel to the office",
            style = Typography.bodySmall,
            color = TLMutedText
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Weekday.entries.forEach { day ->
                val isSelected = selectedDays.contains(day)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) TLBlue else TLMist)
                            .clickable { onDayToggle(day) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(Icons.Default.Add, contentDescription = null, tint = TLMutedText.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = day.shortName,
                        style = Typography.labelSmall,
                        color = if (isSelected) TLBlue else TLNavy,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
fun RouteSelectionItem(
    label: String,
    value: String,
    onClick: () -> Unit,
    isStart: Boolean = false,
    isEnd: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(
                    color = if (isStart) TLGreen.copy(alpha = 0.1f) else if (isEnd) TLBlue.copy(alpha = 0.1f) else TLDivider,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        color = if (isStart) TLGreen else if (isEnd) TLBlue else TLMutedText,
                        shape = CircleShape
                    )
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label.uppercase(), style = Typography.labelSmall, color = TLMutedText)
            Text(
                text = value.ifBlank { "Select location" },
                style = Typography.bodyLarge,
                color = if (value.isNotBlank()) TLNavy else Color.LightGray,
                maxLines = 1
            )
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TLDivider)
    }
}

@Composable
fun ReviewCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = TLWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(text = title.uppercase(), style = Typography.labelSmall, color = TLBlue, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun DetailChip(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = TLBlue, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = text, style = Typography.bodySmall)
    }
}

@Composable
fun ReviewItem(label: String, value: String) {
    Column {
        Text(text = label.uppercase(), style = Typography.labelSmall, color = TLMutedText)
        Text(text = value, style = Typography.bodyLarge, color = TLNavy, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AirportSelectionSection(
    draft: PostDraft.Travel,
    onUpdateDraft: ((PostDraft) -> PostDraft) -> Unit
) {
    val context = LocalContext.current
    val activeCountry = com.example.travelloop.ui.util.CountryManager.activeCountry
    val airportsForCountry = remember(activeCountry) {
        com.example.travelloop.domain.model.AirportRegistry.getAirportsForCountryCode(activeCountry.code)
    }

    var selectedAirport by remember(activeCountry) { mutableStateOf(airportsForCountry.first()) }
    var selectedTerminal by remember(selectedAirport) { mutableStateOf(selectedAirport.terminals.first()) }
    var isLeavingAirport by remember { mutableStateOf(draft.isAirportPickup) }
    var searchQuery by remember { mutableStateOf("") }
    var showCountrySheet by remember { mutableStateOf(false) }

    val filteredAirports = remember(searchQuery, airportsForCountry) {
        if (searchQuery.isBlank()) airportsForCountry
        else airportsForCountry.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
            it.code.contains(searchQuery, ignoreCase = true)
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
                Text("Select Operating Region / Country", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                Spacer(modifier = Modifier.height(16.dp))

                com.example.travelloop.domain.model.CountryRegistry.supportedCountries.forEach { country ->
                    val isSel = country.code == com.example.travelloop.ui.util.CountryManager.activeCountry.code
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                com.example.travelloop.ui.util.CountryManager.setCountry(context, country)
                                showCountrySheet = false
                            }
                            .padding(vertical = 10.dp),
                        color = Color.Transparent
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = country.flagEmoji, fontSize = 22.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = country.name, style = Typography.bodyLarge, fontWeight = FontWeight.Bold, color = TLNavy)
                                Text(text = "Currency: ${country.currencyCode}", style = Typography.bodySmall, color = TLMutedText)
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

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Section Header with Automatic Active Country Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = activeCountry.flagEmoji, fontSize = 20.sp)
                Text(
                    text = "Airports in ${activeCountry.name}",
                    style = Typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TLNavy
                )
            }

            Text(
                text = "Change Region",
                style = Typography.labelSmall,
                color = TLBlue,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { showCountrySheet = true }
            )
        }

        // Segmented Direction Toggle: Going to Airport vs Leaving Airport
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f).height(42.dp).clickable {
                    isLeavingAirport = false
                    val fullAirportName = "${selectedAirport.name} (${selectedAirport.code}) - $selectedTerminal"
                    onUpdateDraft { current ->
                        val travel = current as PostDraft.Travel
                        travel.copy(
                            isAirportPickup = false,
                            airportName = fullAirportName,
                            destination = fullAirportName,
                            destLat = selectedAirport.latitude,
                            destLng = selectedAirport.longitude
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp),
                color = if (!isLeavingAirport) TLBlue else TLMist,
                border = androidx.compose.foundation.BorderStroke(1.dp, if (!isLeavingAirport) TLBlue else TLDivider)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Going to Airport", color = if (!isLeavingAirport) Color.White else TLPrimaryText, fontWeight = FontWeight.Bold, style = Typography.bodySmall)
                }
            }

            Surface(
                modifier = Modifier.weight(1f).height(42.dp).clickable {
                    isLeavingAirport = true
                    val fullAirportName = "${selectedAirport.name} (${selectedAirport.code}) - $selectedTerminal"
                    onUpdateDraft { current ->
                        val travel = current as PostDraft.Travel
                        travel.copy(
                            isAirportPickup = true,
                            airportName = fullAirportName,
                            origin = fullAirportName,
                            originLat = selectedAirport.latitude,
                            originLng = selectedAirport.longitude
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp),
                color = if (isLeavingAirport) TLBlue else TLMist,
                border = androidx.compose.foundation.BorderStroke(1.dp, if (isLeavingAirport) TLBlue else TLDivider)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Leaving Airport", color = if (isLeavingAirport) Color.White else TLPrimaryText, fontWeight = FontWeight.Bold, style = Typography.bodySmall)
                }
            }
        }

        // 1. Searchable Airport Selector
        Text("1. Select Airport", style = Typography.labelMedium, color = TLNavy, fontWeight = FontWeight.Bold)

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search airport name, city, or IATA code...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TLBlue) },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                { IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Default.Close, contentDescription = "Clear") } }
            } else null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            filteredAirports.forEach { airport ->
                val isSel = airport.code == selectedAirport.code
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable {
                        selectedAirport = airport
                        selectedTerminal = airport.terminals.first()
                        
                        val fullAirportName = "${airport.name} (${airport.code}) - $selectedTerminal"
                        onUpdateDraft { current ->
                            val travel = current as PostDraft.Travel
                            if (isLeavingAirport) {
                                travel.copy(
                                    airportName = fullAirportName,
                                    origin = fullAirportName,
                                    originLat = airport.latitude,
                                    originLng = airport.longitude
                                )
                            } else {
                                travel.copy(
                                    airportName = fullAirportName,
                                    destination = fullAirportName,
                                    destLat = airport.latitude,
                                    destLng = airport.longitude
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSel) TLPaleBlue else TLWhite,
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (isSel) TLBlue else TLDivider)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                            color = if (isSel) TLBlue else TLPaleBlue
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Flight, contentDescription = null, tint = if (isSel) Color.White else TLBlue, modifier = Modifier.size(18.dp))
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "${airport.name} (${airport.code})", style = Typography.bodyMedium, fontWeight = FontWeight.Bold, color = if (isSel) TLBlue else TLNavy)
                            Text(text = "${airport.terminals.size} terminals available", style = Typography.labelSmall, color = TLMutedText)
                        }

                        if (isSel) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = TLBlue, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        // 2. Select Terminal
        Text("2. Select Terminal", style = Typography.labelMedium, color = TLNavy, fontWeight = FontWeight.Bold)
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(selectedAirport.terminals) { terminal ->
                val isSel = terminal == selectedTerminal
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = if (isSel) TLPaleBlue else TLWhite,
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (isSel) TLBlue else TLDivider),
                    modifier = Modifier.clickable {
                        selectedTerminal = terminal
                        val fullAirportName = "${selectedAirport.name} (${selectedAirport.code}) - $terminal"
                        onUpdateDraft { current ->
                            val travel = current as PostDraft.Travel
                            if (isLeavingAirport) {
                                travel.copy(
                                    airportName = fullAirportName,
                                    origin = fullAirportName,
                                    originLat = selectedAirport.latitude,
                                    originLng = selectedAirport.longitude
                                )
                            } else {
                                travel.copy(
                                    airportName = fullAirportName,
                                    destination = fullAirportName,
                                    destLat = selectedAirport.latitude,
                                    destLng = selectedAirport.longitude
                                )
                            }
                        }
                    }
                ) {
                    Text(
                        text = terminal,
                        style = Typography.bodySmall,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSel) TLBlue else TLPrimaryText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}
