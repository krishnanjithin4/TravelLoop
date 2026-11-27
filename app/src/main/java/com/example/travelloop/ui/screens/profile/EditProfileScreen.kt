package com.example.travelloop.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.travelloop.domain.model.UserProfile
import com.example.travelloop.ui.components.base.TLPrimaryButton
import com.example.travelloop.ui.components.base.TLTopAppBar
import com.example.travelloop.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditProfileScreen(
    onNavigateBack: () -> Unit,
    onPickLocation: (String) -> Unit,
    homeLocationResult: Triple<String, Double, Double>? = null,
    officeLocationResult: Triple<String, Double, Double>? = null,
    viewModel: EditProfileViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    
    var fullName by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Male") }
    var phone by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var languages by remember { mutableStateOf(setOf<String>()) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    
    var homeAddress by remember { mutableStateOf("") }
    var homeLat by remember { mutableStateOf<Double?>(null) }
    var homeLng by remember { mutableStateOf<Double?>(null) }
    
    var officeAddress by remember { mutableStateOf("") }
    var officeLat by remember { mutableStateOf<Double?>(null) }
    var officeLng by remember { mutableStateOf<Double?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return utcTimeMillis <= System.currentTimeMillis()
            }
        }
    )

    val context = androidx.compose.ui.platform.LocalContext.current
    var showPhotoOptions by remember { mutableStateOf(false) }
    var localAvatarBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    var rawPendingBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var showCropDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
    ) { uri: android.net.Uri? ->
        uri?.let {
            try {
                val bitmap = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                    android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(context.contentResolver, it))
                } else {
                    @Suppress("DEPRECATION")
                    android.provider.MediaStore.Images.Media.getBitmap(context.contentResolver, it)
                }
                rawPendingBitmap = bitmap
                showCropDialog = true
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    val cameraLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.TakePicturePreview()
    ) { bitmap: android.graphics.Bitmap? ->
        bitmap?.let {
            rawPendingBitmap = it
            showCropDialog = true
        }
    }

    if (showCropDialog && rawPendingBitmap != null) {
        ImageCropDialog(
            bitmap = rawPendingBitmap!!,
            onDismiss = { showCropDialog = false },
            onCropConfirmed = { cropped ->
                showCropDialog = false
                localAvatarBitmap = cropped
                viewModel.uploadAvatarBitmap(context, cropped)
            }
        )
    }

    if (showPhotoOptions) {
        ModalBottomSheet(
            onDismissRequest = { showPhotoOptions = false },
            containerColor = TLWhite,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
            ) {
                Text("Profile Photo", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                Spacer(modifier = Modifier.height(16.dp))

                ListItem(
                    headlineContent = { Text("Take Photo (Camera)", fontWeight = FontWeight.Bold) },
                    leadingContent = { Icon(Icons.Default.CameraAlt, contentDescription = null, tint = TLBlue) },
                    modifier = Modifier.clickable {
                        showPhotoOptions = false
                        cameraLauncher.launch(null)
                    }
                )
                HorizontalDivider(color = TLDivider)

                ListItem(
                    headlineContent = { Text("Choose from Gallery", fontWeight = FontWeight.Bold) },
                    leadingContent = { Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = TLBlue) },
                    modifier = Modifier.clickable {
                        showPhotoOptions = false
                        photoPickerLauncher.launch(
                            androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )

                if (!state.profile?.avatar_url.isNullOrBlank() || localAvatarBitmap != null) {
                    HorizontalDivider(color = TLDivider)
                    ListItem(
                        headlineContent = { Text("Remove Profile Photo", fontWeight = FontWeight.Bold, color = TLError) },
                        leadingContent = { Icon(Icons.Default.Delete, contentDescription = null, tint = TLError) },
                        modifier = Modifier.clickable {
                            showPhotoOptions = false
                            localAvatarBitmap = null
                            viewModel.removeAvatar()
                        }
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Update state from profile load
    LaunchedEffect(state.profile) {
        state.profile?.let {
            fullName = it.full_name ?: ""
            gender = it.gender ?: "Male"
            phone = it.phone ?: ""
            dob = it.dob ?: ""
            languages = it.languages?.split(",")?.filter { it.isNotEmpty() }?.toSet() ?: emptySet()
            homeAddress = it.home_address ?: ""
            homeLat = it.home_lat
            homeLng = it.home_lng
            officeAddress = it.office_address ?: ""
            officeLat = it.office_lat
            officeLng = it.office_lng
            
            // Set date picker state if DOB exists
            if (dob.isNotEmpty()) {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                try {
                    val date = sdf.parse(dob)
                    datePickerState.selectedDateMillis = date?.time
                } catch (e: Exception) {}
            }
        }
    }

    // Update from location results
    LaunchedEffect(homeLocationResult) {
        homeLocationResult?.let {
            homeAddress = it.first
            homeLat = it.second
            homeLng = it.third
        }
    }
    LaunchedEffect(officeLocationResult) {
        officeLocationResult?.let {
            officeAddress = it.first
            officeLat = it.second
            officeLng = it.third
        }
    }

    LaunchedEffect(state.saveSuccess) {
        if (state.saveSuccess) {
            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            TLTopAppBar(
                title = "Edit Profile",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = {
                        state.profile?.let {
                            val updatedProfile = it.copy(
                                full_name = fullName,
                                gender = gender,
                                phone = phone,
                                dob = dob,
                                languages = languages.joinToString(","),
                                home_address = homeAddress,
                                home_lat = homeLat,
                                home_lng = homeLng,
                                office_address = officeAddress,
                                office_lat = officeLat,
                                office_lng = officeLng
                            )
                            viewModel.saveProfile(updatedProfile)
                        }
                    }) {
                        Text("Save", color = TLBlue, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { padding ->
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Profile Photo
                item {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Box {
                            Surface(
                                modifier = Modifier
                                    .size(100.dp)
                                    .clickable { showPhotoOptions = true },
                                shape = CircleShape,
                                color = TLPaleBlue,
                                border = androidx.compose.foundation.BorderStroke(2.dp, TLBlue)
                            ) {
                                if (localAvatarBitmap != null) {
                                    androidx.compose.foundation.Image(
                                        bitmap = localAvatarBitmap!!.asImageBitmap(),
                                        contentDescription = "Profile Avatar",
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else if (!state.profile?.avatar_url.isNullOrBlank()) {
                                    AsyncImage(
                                        model = state.profile?.avatar_url,
                                        contentDescription = "Profile Avatar",
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = fullName.take(1).uppercase(Locale.getDefault()).ifBlank { "U" },
                                            style = Typography.displayLarge,
                                            color = TLBlue
                                        )
                                    }
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable { showPhotoOptions = true },
                                color = TLBlue
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.padding(6.dp))
                            }
                        }
                    }
                }

                // Personal Info
                item {
                    Text("Personal Information", style = MaterialTheme.typography.titleMedium, color = TLNavy)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                item {
                    Text("Gender", style = MaterialTheme.typography.bodyMedium)
                    Row(modifier = Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = gender == "Male",
                            onClick = { gender = "Male" },
                            label = { Text("Male") },
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        FilterChip(
                            selected = gender == "Female",
                            onClick = { gender = "Female" },
                            label = { Text("Female") },
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        FilterChip(
                            selected = gender == "Other",
                            onClick = { gender = "Other" },
                            label = { Text("Other") }
                        )
                    }
                }

                item {
                    Box(modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true }) {
                        OutlinedTextField(
                            value = dob,
                            onValueChange = { },
                            readOnly = true,
                            label = { Text("Date of Birth") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = false,
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = Color.Black,
                                disabledBorderColor = Color.LightGray,
                                disabledLabelColor = Color.Gray,
                                disabledTrailingIconColor = TLBlue
                            ),
                            shape = RoundedCornerShape(12.dp),
                            trailingIcon = { 
                                Icon(Icons.Default.CalendarToday, contentDescription = null) 
                            }
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Contact Number") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        placeholder = { Text("+968 XXXX XXXX") }
                    )
                }

                // Languages
                item {
                    Text("Languages Known", style = MaterialTheme.typography.titleMedium, color = TLNavy)
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        languages.forEach { lang ->
                            InputChip(
                                selected = true,
                                onClick = { languages = languages - lang },
                                label = { Text(lang, style = Typography.bodySmall) },
                                shape = RoundedCornerShape(100.dp),
                                colors = InputChipDefaults.inputChipColors(
                                    selectedContainerColor = TLPaleBlue,
                                    selectedLabelColor = TLBlue
                                ),
                                border = null,
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp), tint = TLBlue) }
                            )
                        }
                        
                        AssistChip(
                            onClick = { showLanguageSheet = true },
                            label = { Text("Add Language", style = Typography.bodySmall) },
                            shape = RoundedCornerShape(100.dp),
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = AssistChipDefaults.assistChipColors(labelColor = TLNavy)
                        )
                    }
                }

                // Locations
                item {
                    Text("My Locations", style = MaterialTheme.typography.titleMedium, color = TLNavy)
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    LocationField(
                        label = "Home Location",
                        address = homeAddress,
                        onClick = { onPickLocation("home") }
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    LocationField(
                        label = "Office Location",
                        address = officeAddress,
                        onClick = { onPickLocation("office") }
                    )
                }
                
                item {
                    Spacer(modifier = Modifier.height(40.dp))
                }
            }
        }

        if (showDatePicker) {
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        datePickerState.selectedDateMillis?.let {
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                            dob = sdf.format(Date(it))
                        }
                        showDatePicker = false
                    }) { Text("Confirm") }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }

        if (showLanguageSheet) {
            LanguageSelectionBottomSheet(
                initialSelected = languages,
                onDismiss = { showLanguageSheet = false },
                onDone = { selected ->
                    languages = selected
                    showLanguageSheet = false
                }
            )
        }

        if (state.isSaving) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun LanguageSelectionBottomSheet(
    initialSelected: Set<String>,
    onDismiss: () -> Unit,
    onDone: (Set<String>) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedLanguages by remember { mutableStateOf(initialSelected) }
    
    val allLanguages = listOf(
        "English", "Arabic — العربية", "Bengali (Bangla) — বাংলা", "Hindi — हिन्दी",
        "Malayalam — മലയാളം", "Tamil — தமிழ்", "Urdu — اردو", "Kannada — ಕನ್ನಡ",
        "Telugu — తెలుగు", "Marathi — मराठी", "Gujarati — ગુજરાતી", "Punjabi — ਪੰਜਾਬੀ",
        "Nepali — नेपाली", "Sinhala — සිංහල", "French — Français", "Spanish — Español",
        "German — Deutsch", "Portuguese — Português", "Tagalog", "Indonesian — Bahasa Indonesia",
        "Chinese — 中文", "Japanese — 日本語", "Korean — 한국어"
    )

    val filteredLanguages = if (searchQuery.isEmpty()) allLanguages
    else allLanguages.filter { it.contains(searchQuery, ignoreCase = true) }

    val hasChanges = selectedLanguages != initialSelected
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle(width = 40.dp) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = TLWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight(0.9f)
                .fillMaxWidth()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Select Languages", style = Typography.headlineSmall, color = TLNavy)
                    Text(
                        text = "Choose the languages you can communicate in",
                        style = Typography.bodySmall,
                        color = TLMutedText
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = TLNavy)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Search Field
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search languages", color = TLMutedText) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                shape = RoundedCornerShape(16.dp),
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TLBlue) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TLBlue,
                    unfocusedBorderColor = TLDivider,
                    unfocusedContainerColor = TLMist,
                    focusedContainerColor = TLMist
                ),
                singleLine = true
            )

            // Selected Chips Section
            if (selectedLanguages.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    selectedLanguages.forEach { lang ->
                        FilterChip(
                            selected = true,
                            onClick = { selectedLanguages = selectedLanguages - lang },
                            label = { Text(lang.split(" — ").first(), style = Typography.bodySmall) },
                            trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TLPaleBlue,
                                selectedLabelColor = TLBlue,
                                selectedLeadingIconColor = TLBlue,
                                selectedTrailingIconColor = TLBlue
                            ),
                            border = null,
                            shape = RoundedCornerShape(100.dp)
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Language List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredLanguages) { lang ->
                    val isSelected = selectedLanguages.contains(lang)
                    LanguageRow(
                        language = lang,
                        isSelected = isSelected,
                        onClick = {
                            selectedLanguages = if (isSelected) selectedLanguages - lang else selectedLanguages + lang
                        }
                    )
                }
            }

            // Fixed Bottom Action Area
            Surface(
                modifier = Modifier.fillMaxWidth(),
                tonalElevation = 2.dp,
                shadowElevation = 8.dp,
                color = TLWhite
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", style = Typography.titleMedium, color = TLMutedText)
                    }
                    
                    TLPrimaryButton(
                        onClick = { onDone(selectedLanguages) },
                        modifier = Modifier.weight(1.5f),
                        enabled = hasChanges && selectedLanguages.isNotEmpty()
                    ) {
                        Text(
                            text = if (selectedLanguages.isEmpty()) "Done" else "Done (${selectedLanguages.size})",
                            style = Typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageRow(
    language: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val parts = language.split(" — ")
    val mainName = parts[0]
    val nativeName = if (parts.size > 1) parts[1] else ""

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(if (isSelected) TLPaleBlue.copy(alpha = 0.5f) else Color.Transparent)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = mainName,
                    style = Typography.bodyLarge,
                    color = if (isSelected) TLBlue else TLNavy,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
                if (nativeName.isNotEmpty()) {
                    Text(
                        text = " — $nativeName",
                        style = Typography.bodyLarge,
                        color = if (isSelected) TLBlue.copy(alpha = 0.7f) else TLMutedText,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        }
        
        if (isSelected) {
            Icon(
                Icons.Default.Check,
                contentDescription = "Selected",
                tint = TLBlue,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun LocationField(label: String, address: String, onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = TLWhite)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.LocationOn, contentDescription = null, tint = TLBlue)
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = Color.Gray)
                Text(
                    text = address.ifEmpty { "Not set - Tap to select" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (address.isEmpty()) Color.LightGray else Color.Black
                )
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray)
        }
    }
}

@Composable
fun ImageCropDialog(
    bitmap: android.graphics.Bitmap,
    onDismiss: () -> Unit,
    onCropConfirmed: (android.graphics.Bitmap) -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crop & Align Photo", fontWeight = FontWeight.Bold, color = TLNavy) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Drag to reposition · Pinch to zoom in/out", style = Typography.bodySmall, color = TLMutedText, textAlign = TextAlign.Center)

                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .clip(CircleShape)
                        .background(Color.Black)
                        .border(2.dp, TLBlue, CircleShape)
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 3.5f)
                                offsetX += pan.x
                                offsetY += pan.y
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Crop preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offsetX,
                                translationY = offsetY
                            )
                    )
                }

                TextButton(onClick = { scale = 1f; offsetX = 0f; offsetY = 0f }) {
                    Text("Reset Alignment", color = TLBlue, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    try {
                        val cropped = cropBitmap(bitmap, scale, offsetX, offsetY)
                        onCropConfirmed(cropped)
                    } catch (e: Exception) {
                        onCropConfirmed(bitmap)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = TLBlue),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Crop & Apply", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TLMutedText)
            }
        }
    )
}

private fun cropBitmap(original: android.graphics.Bitmap, scale: Float, offsetX: Float, offsetY: Float): android.graphics.Bitmap {
    val width = original.width
    val height = original.height
    val minDim = minOf(width, height)

    val cropSize = (minDim / scale).toInt().coerceIn(1, minDim)
    val startX = ((width - cropSize) / 2 - (offsetX / scale)).toInt().coerceIn(0, width - cropSize)
    val startY = ((height - cropSize) / 2 - (offsetY / scale)).toInt().coerceIn(0, height - cropSize)

    val croppedSquare = android.graphics.Bitmap.createBitmap(original, startX, startY, cropSize, cropSize)
    return android.graphics.Bitmap.createScaledBitmap(croppedSquare, 512, 512, true)
}
