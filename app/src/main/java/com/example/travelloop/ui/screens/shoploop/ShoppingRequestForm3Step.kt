package com.example.travelloop.ui.screens.shoploop

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.travelloop.domain.model.ShoppingRequest
import com.example.travelloop.domain.model.ShoppingRequestItem
import com.example.travelloop.ui.components.legal.LegalDisclaimerModal
import com.example.travelloop.ui.screens.post.LocationPickerScreen
import com.example.travelloop.ui.theme.*
import com.example.travelloop.ui.util.CountryManager
import com.example.travelloop.ui.util.LanguageManager
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.model.AutocompletePrediction
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private val IOSNavy = Color(0xFF1C1C1E)
private val IOSBlue = Color(0xFF007AFF)
private val IOSBg = Color(0xFFF2F2F7)
private val IOSCardBg = Color(0xFFFFFFFF)
private val IOSSecondaryText = Color(0xFF8E8E93)
private val IOSGreen = Color(0xFF34C759)
private val IOSRed = Color(0xFFFF3B30)

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ShoppingPlacesEntryPoint {
    fun placesService(): com.example.travelloop.data.location.PlacesService
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingRequestForm3Step(
    postId: String? = null,
    initialShopName: String? = null,
    onPickLocation: (String) -> Unit = {}, // "SHOP_LOCATION" or "DELIVERY_LOCATION"
    onDismiss: () -> Unit,
    onSubmit: (ShoppingRequest) -> Unit
) {
    val isRtl = LanguageManager.currentLanguage.isRtl
    val country = CountryManager.activeCountry
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val placesService = remember(context) {
        try {
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                ShoppingPlacesEntryPoint::class.java
            ).placesService()
        } catch (_: Exception) {
            null
        }
    }

    var currentStep by remember { mutableIntStateOf(1) } // 1, 2, 3

    // Step 1 States
    var items by remember { mutableStateOf(listOf(ShoppingRequestItem(name = "", quantity = "1", unit = "pcs"))) }

    // Step 2 States - Independent Shop & Delivery States
    var shopSelectionType by remember { mutableStateOf(if (!initialShopName.isNull_or_blank_helper()) "SPECIFIC" else "ANY") }
    var shopName by remember { mutableStateOf(initialShopName ?: "") }
    var shopAddress by remember { mutableStateOf("") }
    var shopLat by remember { mutableStateOf<Double?>(null) }
    var shopLng by remember { mutableStateOf<Double?>(null) }
    var shopPlaceId by remember { mutableStateOf<String?>(null) }

    var deliveryArea by remember { mutableStateOf("") } // Delivery Address & Handover Spot
    var deliveryMapAddress by remember { mutableStateOf("") } // Confirmed address from Google Maps picker
    var deliveryLat by remember { mutableStateOf<Double?>(null) }
    var deliveryLng by remember { mutableStateOf<Double?>(null) }

    var pickingTarget by remember { mutableStateOf<String?>(null) } // "SHOP" or "DELIVERY"
    var estimatedBudgetInput by remember { mutableStateOf("") }

    // Autocomplete states for Shop Name & Shop Location
    var shopNameSuggestions by remember { mutableStateOf<List<AutocompletePrediction>>(emptyList()) }
    var shopLocationSuggestions by remember { mutableStateOf<List<AutocompletePrediction>>(emptyList()) }

    // Step 2 inline error triggers
    var showStep2Errors by remember { mutableStateOf(false) }

    // Step 3 States
    var teaAmountInput by remember { mutableStateOf("") }
    var helperNotes by remember { mutableStateOf("") }
    var showLegalDisclaimer by remember { mutableStateOf(false) }

    // Places autocomplete debounce for Shop Name
    LaunchedEffect(shopName) {
        if (placesService != null && shopSelectionType == "SPECIFIC" && shopName.trim().length >= 2 && pickingTarget == null) {
            delay(300)
            try {
                val results = placesService.getAutocompletePredictions(
                    query = shopName.trim(),
                    countryCode = country.code
                )
                shopNameSuggestions = results
            } catch (_: Exception) {
                shopNameSuggestions = emptyList()
            }
        } else {
            shopNameSuggestions = emptyList()
        }
    }

    // Places autocomplete debounce for Shop Location
    LaunchedEffect(shopAddress) {
        if (placesService != null && shopSelectionType == "SPECIFIC" && shopAddress.trim().length >= 2 && pickingTarget == null) {
            delay(300)
            try {
                val results = placesService.getAutocompletePredictions(
                    query = shopAddress.trim(),
                    countryCode = country.code
                )
                shopLocationSuggestions = results
            } catch (_: Exception) {
                shopLocationSuggestions = emptyList()
            }
        } else {
            shopLocationSuggestions = emptyList()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = IOSCardBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
        ) {
            // Header & Step Indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = if (isRtl) "طلب مساعدة تسوق" else "Request Shopping Help",
                        style = Typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = IOSNavy
                    )
                    Text(
                        text = when (currentStep) {
                            1 -> if (isRtl) "الخطوة ١ من ٣: ماذا تحتاج؟" else "Step 1 of 3: What do you need?"
                            2 -> if (isRtl) "الخطوة ٢ من ٣: أين ومتى؟" else "Step 2 of 3: Where and when?"
                            else -> if (isRtl) "الخطوة ٣ من ٣: مراجعة وتأكيد" else "Step 3 of 3: Review & Post"
                        },
                        style = Typography.bodySmall,
                        color = IOSBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = IOSSecondaryText)
                }
            }

            // Step Progress Bar
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (step in 1..3) {
                    LinearProgressIndicator(
                        progress = { if (step <= currentStep) 1f else 0f },
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp),
                        color = IOSBlue,
                        trackColor = IOSBg
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ==========================================
            // STEP 1 CONTENT: Items Builder
            // ==========================================
            if (currentStep == 1) {
                items.forEachIndexed { index, item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        colors = CardDefaults.cardColors(containerColor = IOSBg),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isRtl) "العنصر ${index + 1}" else "Item ${index + 1}",
                                    style = Typography.labelLarge,
                                    color = IOSBlue,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (items.size > 1) {
                                    IconButton(
                                        onClick = { items = items.filterIndexed { i, _ -> i != index } },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Default.RemoveCircleOutline, contentDescription = null, tint = IOSRed)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedTextField(
                                value = item.name,
                                onValueChange = { name ->
                                    items = items.mapIndexed { i, itm -> if (i == index) itm.copy(name = name) else itm }
                                },
                                label = { Text(if (isRtl) "اسم المنتج *" else "Item Name *") },
                                placeholder = { Text(if (isRtl) "مثال: حليب ألمراعي 2 لتر" else "e.g. Fresh Milk 2L") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = item.quantity,
                                    onValueChange = { qty ->
                                        items = items.mapIndexed { i, itm -> if (i == index) itm.copy(quantity = qty) else itm }
                                    },
                                    label = { Text(if (isRtl) "الكمية" else "Quantity") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                OutlinedTextField(
                                    value = item.brand ?: "",
                                    onValueChange = { brand ->
                                        items = items.mapIndexed { i, itm -> if (i == index) itm.copy(brand = brand.ifBlank { null }) else itm }
                                    },
                                    label = { Text(if (isRtl) "الماركة المفضلة" else "Preferred Brand") },
                                    modifier = Modifier.weight(1.5f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                        }
                    }
                }

                TextButton(
                    onClick = { items = items + ShoppingRequestItem(name = "", quantity = "1", unit = "pcs") },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = IOSBlue)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isRtl) "إضافة منتج آخر" else "Add Another Item", color = IOSBlue, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { currentStep = 2 },
                    enabled = items.any { it.name.isNotBlank() },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IOSBlue)
                ) {
                    Text(if (isRtl) "التالي: المكان والوقت ←" else "Next: Where & When →", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            // ==========================================
            // STEP 2 CONTENT: Where & When
            // ==========================================
            else if (currentStep == 2) {
                Text(
                    text = if (isRtl) "موقع المتجر" else "Shopping Shop Location",
                    style = Typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = IOSNavy
                )
                Spacer(modifier = Modifier.height(6.dp))

                // Segmented Selector: Any Suitable Shop vs Specific Shop
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                shopSelectionType = "ANY"
                                shopNameSuggestions = emptyList()
                                shopLocationSuggestions = emptyList()
                            },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (shopSelectionType == "ANY") IOSBlue else IOSBg
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isRtl) "أي متجر مناسب" else "Any Suitable Shop",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (shopSelectionType == "ANY") Color.White else IOSNavy
                            )
                        }
                    }

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                shopSelectionType = "SPECIFIC"
                            },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (shopSelectionType == "SPECIFIC") IOSBlue else IOSBg
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isRtl) "متجر محدد" else "Specific Shop",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (shopSelectionType == "SPECIFIC") Color.White else IOSNavy
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // =================================================================
                // SPECIFIC SHOP: EXACTLY FOUR VERTICALLY STACKED FULL-WIDTH ROWS
                // =================================================================
                if (shopSelectionType == "SPECIFIC") {
                    // -------------------------------------------------------------
                    // ROW 1 — SHOP NAME (Full-Width, Searchable, Manual Entry, No Map Button)
                    // -------------------------------------------------------------
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (isRtl) "اسم المتجر *" else "Shop Name *",
                            style = Typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = IOSNavy
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = shopName,
                            onValueChange = {
                                shopName = it
                            },
                            placeholder = { Text(if (isRtl) "أدخل أو ابحث عن اسم المتجر" else "Enter or search shop name") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            isError = showStep2Errors && shopName.isBlank(),
                            supportingText = if (showStep2Errors && shopName.isBlank()) {
                                { Text(if (isRtl) "اسم المتجر مطلوب *" else "Shop name is required *", color = IOSRed, fontSize = 12.sp) }
                            } else null
                        )

                        // Google Places Autocomplete dropdown for Shop Name
                        AnimatedVisibility(
                            visible = shopNameSuggestions.isNotEmpty(),
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = IOSCardBg),
                                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                                border = BorderStroke(1.dp, IOSBg)
                            ) {
                                LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                                    items(shopNameSuggestions) { suggestion ->
                                        ListItem(
                                            headlineContent = {
                                                Text(suggestion.getPrimaryText(null).toString(), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            },
                                            supportingContent = {
                                                Text(suggestion.getSecondaryText(null).toString(), fontSize = 11.sp, color = IOSSecondaryText)
                                            },
                                            leadingContent = {
                                                Icon(Icons.Default.Storefront, contentDescription = null, tint = IOSBlue, modifier = Modifier.size(18.dp))
                                            },
                                            modifier = Modifier.clickable {
                                                shopName = suggestion.getPrimaryText(null).toString()
                                                val placeId = suggestion.placeId
                                                shopNameSuggestions = emptyList()
                                                if (shopAddress.isBlank()) {
                                                    coroutineScope.launch {
                                                        try {
                                                            val place = placesService?.getPlaceDetails(placeId)
                                                            if (place != null) {
                                                                shopAddress = place.formattedAddress ?: place.displayName ?: suggestion.getSecondaryText(null).toString()
                                                                place.latLng?.let { latLng ->
                                                                    shopLat = latLng.latitude
                                                                    shopLng = latLng.longitude
                                                                }
                                                                shopPlaceId = place.id
                                                            }
                                                        } catch (_: Exception) {}
                                                    }
                                                }
                                            }
                                        )
                                        HorizontalDivider(color = IOSBg)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // -------------------------------------------------------------
                    // ROW 2 — SHOP LOCATION (Full-Width, Searchable / Manual / Map Pin)
                    // -------------------------------------------------------------
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (isRtl) "موقع المتجر *" else "Shop Location *",
                            style = Typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = IOSNavy
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = shopAddress,
                            onValueChange = {
                                shopAddress = it
                                // If manually modified, coordinates will need re-confirmation or Places selection
                            },
                            placeholder = { Text(if (isRtl) "أدخل أو اختر موقع المتجر" else "Enter or select shop location") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            trailingIcon = {
                                IconButton(onClick = {
                                    pickingTarget = "SHOP"
                                    onPickLocation("SHOP_LOCATION")
                                }) {
                                    Icon(
                                        Icons.Default.Place,
                                        contentDescription = if (isRtl) "اختر موقع المتجر على الخريطة" else "Select Shop Location on Map",
                                        tint = if (shopLat != null && shopLng != null) IOSGreen else IOSBlue
                                    )
                                }
                            },
                            isError = showStep2Errors && (shopAddress.isBlank() || shopLat == null || shopLng == null),
                            supportingText = {
                                if (showStep2Errors && shopAddress.isBlank()) {
                                    Text(if (isRtl) "موقع المتجر مطلوب *" else "Shop location is required *", color = IOSRed, fontSize = 12.sp)
                                } else if (showStep2Errors && (shopLat == null || shopLng == null)) {
                                    Text(if (isRtl) "يرجى تحديد موقع المتجر على الخريطة لتثبيت الإحداثيات *" else "Please confirm shop location on map using the pin icon *", color = IOSRed, fontSize = 12.sp)
                                } else if (shopLat != null && shopLng != null) {
                                    Text(if (isRtl) "✓ تم تأكيد إحداثيات موقع المتجر" else "✓ Shop location coordinates confirmed", color = IOSGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        )

                        // Google Places Autocomplete dropdown for Shop Location
                        AnimatedVisibility(
                            visible = shopLocationSuggestions.isNotEmpty(),
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = IOSCardBg),
                                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                                border = BorderStroke(1.dp, IOSBg)
                            ) {
                                LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                                    items(shopLocationSuggestions) { suggestion ->
                                        ListItem(
                                            headlineContent = {
                                                Text(suggestion.getPrimaryText(null).toString(), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            },
                                            supportingContent = {
                                                Text(suggestion.getSecondaryText(null).toString(), fontSize = 11.sp, color = IOSSecondaryText)
                                            },
                                            leadingContent = {
                                                Icon(Icons.Default.Place, contentDescription = null, tint = IOSBlue, modifier = Modifier.size(18.dp))
                                            },
                                            modifier = Modifier.clickable {
                                                val placeId = suggestion.placeId
                                                shopLocationSuggestions = emptyList()
                                                coroutineScope.launch {
                                                    try {
                                                        val place = placesService?.getPlaceDetails(placeId)
                                                        if (place != null) {
                                                            shopAddress = place.formattedAddress ?: place.displayName ?: suggestion.getFullText(null).toString()
                                                            place.latLng?.let { latLng ->
                                                                shopLat = latLng.latitude
                                                                shopLng = latLng.longitude
                                                            }
                                                            shopPlaceId = place.id
                                                        }
                                                    } catch (_: Exception) {}
                                                }
                                            }
                                        )
                                        HorizontalDivider(color = IOSBg)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                }

                // -----------------------------------------------------------------
                // DELIVERY ROW 1 (ROW 3 FOR SPECIFIC / ROW 1 FOR ANY) — DELIVERY ADDRESS & HANDOVER SPOT
                // Full-Width, Multiline, Completely Independent, No Map Button Beside It
                // -----------------------------------------------------------------
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isRtl) "عنوان التسليم ونقطة الالتقاء *" else "Delivery Address & Handover Spot *",
                        style = Typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = IOSNavy
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = deliveryArea,
                        onValueChange = { deliveryArea = it },
                        placeholder = {
                            Text(
                                if (shopSelectionType == "SPECIFIC") {
                                    if (isRtl) "أدخل المبنى والشارع والمنطقة وتعليمات التسليم" else "Enter building, street, area, and handover instructions"
                                } else {
                                    if (isRtl) "أدخل عنوان التسليم" else "Enter your delivery address"
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        isError = showStep2Errors && deliveryArea.isBlank(),
                        supportingText = if (showStep2Errors && deliveryArea.isBlank()) {
                            { Text(if (isRtl) "عنوان التسليم والالتقاء مطلوب *" else "Delivery address & handover instructions are required *", color = IOSRed, fontSize = 12.sp) }
                        } else null
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // -----------------------------------------------------------------
                // DELIVERY ROW 2 (ROW 4 FOR SPECIFIC / ROW 2 FOR ANY) — DELIVERY LOCATION MAP PICKER
                // Separate Full-Width Clickable Row
                // -----------------------------------------------------------------
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isRtl) "موقع التسليم *" else "Delivery Location *",
                        style = Typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = IOSNavy
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    if (deliveryLat == null || deliveryLng == null) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    pickingTarget = "DELIVERY"
                                    onPickLocation("DELIVERY_LOCATION")
                                },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = IOSBg),
                            border = BorderStroke(
                                1.dp,
                                if (showStep2Errors) IOSRed else IOSBlue.copy(alpha = 0.5f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Place, contentDescription = null, tint = IOSBlue, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = if (isRtl) "📍 حدد موقع التسليم على الخريطة ←" else "📍 Select Delivery Location on Map →",
                                        color = IOSNavy,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                }
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = IOSBlue, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (showStep2Errors) {
                            Text(
                                text = if (isRtl) "يرجى تحديد موقع التسليم على الخريطة *" else "Please select delivery location on map *",
                                color = IOSRed,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                            )
                        }
                    } else {
                        // After selection state: [📍 Delivery Location Selected ✓] [Address] [Change Location →]
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    pickingTarget = "DELIVERY"
                                    onPickLocation("DELIVERY_LOCATION")
                                },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF0FDF4)),
                            border = BorderStroke(1.dp, IOSGreen.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = IOSGreen, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isRtl) "📍 تم تحديد موقع التسليم ✓" else "📍 Delivery Location Selected ✓",
                                            color = IOSGreen,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                    Text(
                                        text = if (isRtl) "تغيير الموقع ←" else "Change Location →",
                                        color = IOSBlue,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = deliveryMapAddress.ifBlank {
                                        String.format(Locale.US, "Lat: %.5f, Lng: %.5f", deliveryLat, deliveryLng)
                                    },
                                    style = Typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = IOSNavy,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Estimated Shopping Budget
                Text(
                    text = if (isRtl) "الميزانية التقديرية للتسوق (بدون الشاي)" else "Estimated Shopping Budget (Excl. Tea)",
                    style = Typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = IOSNavy
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = estimatedBudgetInput,
                    onValueChange = { estimatedBudgetInput = it },
                    placeholder = { Text("e.g. 10.000") },
                    prefix = { Text("${country.currencyCode} ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                // Inline validation warning summary banner
                val isShopNameValid = shopSelectionType != "SPECIFIC" || shopName.isNotBlank()
                val isShopLocationValid = shopSelectionType != "SPECIFIC" || (shopAddress.isNotBlank() && shopLat != null && shopLng != null)
                val isDeliveryAddressValid = deliveryArea.isNotBlank()
                val isDeliveryLocationValid = deliveryLat != null && deliveryLng != null
                val canProceed = isShopNameValid && isShopLocationValid && isDeliveryAddressValid && isDeliveryLocationValid

                if (showStep2Errors && !canProceed) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF1F0)),
                        border = BorderStroke(1.dp, IOSRed.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = IOSRed, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isRtl) "يرجى استكمال البيانات المطلوبة:" else "Please complete the required fields:",
                                    color = IOSRed,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            if (!isShopNameValid) {
                                Text(if (isRtl) "• اسم المتجر مطلوب" else "• Shop Name is required", fontSize = 12.sp, color = IOSNavy)
                            }
                            if (!isShopLocationValid) {
                                Text(if (isRtl) "• موقع المتجر وتأكيد الخريطة مطلوب" else "• Shop Location and map confirmation is required", fontSize = 12.sp, color = IOSNavy)
                            }
                            if (!isDeliveryAddressValid) {
                                Text(if (isRtl) "• عنوان التسليم والالتقاء مطلوب" else "• Delivery Address & Handover Spot is required", fontSize = 12.sp, color = IOSNavy)
                            }
                            if (!isDeliveryLocationValid) {
                                Text(if (isRtl) "• تحديد موقع التسليم على الخريطة مطلوب" else "• Delivery Location on map is required", fontSize = 12.sp, color = IOSNavy)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Bottom Navigation Buttons
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { currentStep = 1 },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (isRtl) "← السابق" else "← Back")
                    }
                    Button(
                        onClick = {
                            if (canProceed) {
                                showStep2Errors = false
                                currentStep = 3
                            } else {
                                showStep2Errors = true
                            }
                        },
                        modifier = Modifier.weight(1.5f).height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IOSBlue)
                    ) {
                        Text(if (isRtl) "التالي: المراجعة ←" else "Next: Review →", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            // ==========================================
            // STEP 3 CONTENT: Review & Confirm
            // ==========================================
            else {
                // Summary Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = IOSBg),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (isRtl) "ملخص الطلب" else "Order Summary",
                            style = Typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = IOSBlue
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // Items summary
                        Text(
                            text = if (isRtl) "قائمة المشتريات (${items.filter { it.name.isNotBlank() }.size} عناصر):" else "Shopping Items (${items.filter { it.name.isNotBlank() }.size} ${if (items.filter { it.name.isNotBlank() }.size == 1) "item" else "items"}):",
                            style = Typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = IOSNavy
                        )
                        items.filter { it.name.isNotBlank() }.forEach { item ->
                            Text(
                                text = "• ${item.quantity} ${item.unit} ${item.name}${if (!item.brand.isNull_or_blank_helper()) " (${item.brand})" else ""}",
                                style = Typography.bodySmall,
                                color = IOSNavy,
                                modifier = Modifier.padding(start = 8.dp, top = 2.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = Color(0xFFE5E5EA))
                        Spacer(modifier = Modifier.height(10.dp))

                        // Shop details
                        Text(
                            text = if (isRtl) "المتجر:" else "Shopping Shop:",
                            style = Typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = IOSNavy
                        )
                        if (shopSelectionType == "ANY") {
                            Text(
                                text = if (isRtl) "أي متجر مناسب" else "Any Suitable Shop",
                                style = Typography.bodySmall,
                                color = IOSSecondaryText,
                                modifier = Modifier.padding(start = 8.dp, top = 2.dp)
                            )
                        } else {
                            Text(
                                text = if (isRtl) "اسم المتجر: $shopName" else "Shop Name: $shopName",
                                style = Typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = IOSNavy,
                                modifier = Modifier.padding(start = 8.dp, top = 2.dp)
                            )
                            if (shopAddress.isNotBlank()) {
                                Text(
                                    text = if (isRtl) "موقع المتجر: $shopAddress" else "Shop Location: $shopAddress",
                                    style = Typography.bodySmall,
                                    color = IOSSecondaryText,
                                    modifier = Modifier.padding(start = 8.dp, top = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = Color(0xFFE5E5EA))
                        Spacer(modifier = Modifier.height(10.dp))

                        // Delivery details
                        Text(
                            text = if (isRtl) "تفاصيل التسليم:" else "Delivery Details:",
                            style = Typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = IOSNavy
                        )
                        Text(
                            text = if (isRtl) "عنوان التسليم والالتقاء: $deliveryArea" else "Delivery Address & Handover Spot: $deliveryArea",
                            style = Typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = IOSNavy,
                            modifier = Modifier.padding(start = 8.dp, top = 2.dp)
                        )
                        if (deliveryMapAddress.isNotBlank()) {
                            Text(
                                text = if (isRtl) "موقع الخريطة: $deliveryMapAddress" else "Map Location: $deliveryMapAddress",
                                style = Typography.bodySmall,
                                color = IOSSecondaryText,
                                modifier = Modifier.padding(start = 8.dp, top = 2.dp)
                            )
                        }

                        if (estimatedBudgetInput.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = Color(0xFFE5E5EA))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (isRtl) "الميزانية التقديرية: ${country.currencyCode} $estimatedBudgetInput" else "Estimated Budget: ${country.currencyCode} $estimatedBudgetInput",
                                style = Typography.bodySmall,
                                color = IOSGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Offer a Tea Amount
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F7FF)),
                    border = BorderStroke(1.dp, IOSBlue.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocalCafe, contentDescription = null, tint = IOSBlue, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isRtl) "☕ تقديم مبلغ الشاي" else "☕ Offer a Tea Amount",
                                style = Typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = IOSNavy
                            )
                        }
                        Text(
                            text = if (isRtl) "هل ترغب في تقديم شكر بسيط للمساعد؟ (اختياري)" else "Want to offer a little thank-you for the help?",
                            style = Typography.bodySmall,
                            color = IOSSecondaryText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = teaAmountInput,
                            onValueChange = { teaAmountInput = it },
                            placeholder = { Text("e.g. 0.500") },
                            prefix = { Text("${country.currencyCode} ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Notes for Helper
                OutlinedTextField(
                    value = helperNotes,
                    onValueChange = { helperNotes = it },
                    label = { Text(if (isRtl) "ملاحظات للمساعد (اختياري)" else "Notes for Helper (Optional)") },
                    placeholder = { Text(if (isRtl) "أي شيء يجب أن يعرفه المساعد؟" else "Anything the helper should know?") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { currentStep = 2 },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (isRtl) "← السابق" else "← Back")
                    }
                    Button(
                        onClick = { showLegalDisclaimer = true },
                        modifier = Modifier.weight(1.5f).height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IOSBlue)
                    ) {
                        Text(if (isRtl) "نشر طلب التسوق 🚀" else "Publish Request 🚀", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // ==========================================
        // Legal Disclaimer Modal
        // ==========================================
        if (showLegalDisclaimer) {
            LegalDisclaimerModal(
                actionTitle = if (isRtl) "أوافق وأرسل الطلب" else "I Agree & Send Request",
                onDismiss = { showLegalDisclaimer = false },
                onConfirmAccepted = {
                    showLegalDisclaimer = false
                    val validItems = items.filter { it.name.isNotBlank() }
                    val firstItem = validItems.firstOrNull()
                    val primaryItemName = firstItem?.name?.ifBlank { null } ?: "Shopping List"
                    val primaryQuantity = firstItem?.quantity?.ifBlank { null } ?: (if (validItems.isNotEmpty()) validItems.size.toString() else "1")
                    val request = ShoppingRequest(
                        postId = postId,
                        requesterId = "",
                        itemName = primaryItemName,
                        quantity = primaryQuantity,
                        items = validItems,
                        shopName = if (shopSelectionType == "SPECIFIC") shopName.trim().ifBlank { null } else null,
                        shopAddress = if (shopSelectionType == "SPECIFIC") shopAddress.trim().ifBlank { null } else null,
                        shopLat = if (shopSelectionType == "SPECIFIC") shopLat else null,
                        shopLng = if (shopSelectionType == "SPECIFIC") shopLng else null,
                        shopPlaceId = if (shopSelectionType == "SPECIFIC") shopPlaceId else null,
                        deliveryArea = deliveryArea.trim(),
                        deliveryLat = deliveryLat,
                        deliveryLng = deliveryLng,
                        estimatedBudget = estimatedBudgetInput.toDoubleOrNull(),
                        helperContribution = teaAmountInput.toDoubleOrNull() ?: 0.0,
                        deliveryInstructions = helperNotes.trim().ifBlank { null },
                        currency = country.currencyCode,
                        countryCode = country.code
                    )
                    onSubmit(request)
                }
            )
        }

        // ==========================================
        // Google Maps Location Picker Dialog
        // ==========================================
        if (pickingTarget != null) {
            Dialog(
                onDismissRequest = { pickingTarget = null },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false
                )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    LocationPickerScreen(
                        title = if (pickingTarget == "SHOP") {
                            if (isRtl) "اختر موقع المتجر على الخريطة" else "Select Shop Location on Map"
                        } else {
                            if (isRtl) "اختر موقع التسليم على الخريطة" else "Select Delivery Location on Map"
                        },
                        initialLatLng = if (pickingTarget == "SHOP") {
                            if (shopLat != null && shopLng != null) LatLng(shopLat!!, shopLng!!) else null
                        } else {
                            if (deliveryLat != null && deliveryLng != null) LatLng(deliveryLat!!, deliveryLng!!) else null
                        },
                        onLocationSelected = { address, lat, lng ->
                            if (pickingTarget == "SHOP") {
                                shopAddress = address
                                shopLat = lat
                                shopLng = lng
                            } else {
                                deliveryMapAddress = address
                                deliveryLat = lat
                                deliveryLng = lng
                                if (deliveryArea.isBlank()) {
                                    deliveryArea = address
                                }
                            }
                            pickingTarget = null
                        },
                        onBack = { pickingTarget = null }
                    )
                }
            }
        }
    }
}

private fun String?.isNull_or_blank_helper(): Boolean {
    return this == null || this.isBlank()
}
