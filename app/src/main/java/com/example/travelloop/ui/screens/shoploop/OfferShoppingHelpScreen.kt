package com.example.travelloop.ui.screens.shoploop

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.travelloop.ui.components.legal.LegalDisclaimerModal
import com.example.travelloop.ui.theme.*
import com.example.travelloop.ui.util.LanguageManager
import java.text.SimpleDateFormat
import java.util.*

private val IOSNavy = Color(0xFF1C1C1E)
private val IOSBlue = Color(0xFF007AFF)
private val IOSBg = Color(0xFFF2F2F7)
private val IOSCardBg = Color(0xFFFFFFFF)
private val IOSSecondaryText = Color(0xFF8E8E93)
private val IOSGreen = Color(0xFF34C759)
private val IOSRed = Color(0xFFFF3B30)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OfferShoppingHelpScreen(
    quickNowMode: Boolean = false,
    initialShopName: String = "",
    initialDeliveryArea: String = "",
    onPickLocation: (String) -> Unit = {},
    onPublishOfferClick: (
        availabilityType: String,
        startingArea: String?,
        shopName: String,
        deliveryAreasList: List<String>,
        isAlreadyAtShop: Boolean,
        plannedArrivalTime: String?,
        timing: String,
        expiryTimestamp: String?,
        maxRequests: Int,
        capacityType: String,
        restrictions: List<String>,
        helperNotes: String?
    ) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val isRtl = LanguageManager.currentLanguage.isRtl

    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
    val todayStr = remember { dateFormat.format(Date()) }
    val tomorrowCal = remember {
        Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
    }
    val tomorrowStr = remember { dateFormat.format(tomorrowCal.time) }

    // Requirement 2: Shopping Availability Type ("NOW" or "LATER")
    var availabilityType by remember { mutableStateOf(if (quickNowMode) "NOW" else "NOW") }

    // Requirement 3: My Shopping Route
    var startingArea by remember { mutableStateOf("") }
    var isAlreadyAtShop by remember { mutableStateOf(false) }
    var shopName by remember { mutableStateOf(initialShopName) }
    var deliveryAreasList by remember {
        mutableStateOf(if (initialDeliveryArea.isNotBlank()) listOf(initialDeliveryArea) else emptyList<String>())
    }
    var newDeliveryInput by remember { mutableStateOf("") }

    // Requirement 5: Shopping Date & Time
    var selectedDateText by remember { mutableStateOf(todayStr) }
    var selectedTimeText by remember { mutableStateOf("Now") }
    var expiryHoursText by remember { mutableStateOf("2 hours") }
    var plannedArrivalTime by remember { mutableStateOf("") }

    // Requirement 6: Assistance Capacity (Default: 1 person)
    var maxRequests by remember { mutableIntStateOf(1) }
    var customCapacityInput by remember { mutableStateOf("") }
    var isCustomCapacity by remember { mutableStateOf(false) }

    // Requirement 7: Item Size Capacity
    var capacityType by remember { mutableStateOf("Regular groceries") }
    var selectedRestrictions by remember { mutableStateOf(setOf<String>()) }

    // Requirement 8: Helper Notes
    var helperNotes by remember { mutableStateOf("") }

    // Requirement 9: Preview & Disclaimer
    var showPreviewModal by remember { mutableStateOf(false) }
    var showLegalDisclaimer by remember { mutableStateOf(false) }

    val allItemSizes = listOf(
        "Small shopping bags",
        "Regular groceries",
        "Large items"
    )

    val allRestrictions = listOf(
        "No fragile items",
        "No heavy packages",
        "No temperature-sensitive items"
    )

    // Sync initial locations
    LaunchedEffect(initialShopName) {
        if (initialShopName.isNotBlank()) shopName = initialShopName
    }
    LaunchedEffect(initialDeliveryArea) {
        if (initialDeliveryArea.isNotBlank() && !deliveryAreasList.contains(initialDeliveryArea)) {
            deliveryAreasList = deliveryAreasList + initialDeliveryArea
        }
    }

    // "I'm already at the shop" logic
    LaunchedEffect(isAlreadyAtShop, shopName) {
        if (isAlreadyAtShop && shopName.isNotBlank()) {
            startingArea = shopName
        }
    }

    fun openDatePicker() {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val selectedCal = Calendar.getInstance()
                selectedCal.set(year, month, dayOfMonth)
                // Prevent past dates
                if (selectedCal.before(Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0) })) {
                    selectedDateText = todayStr
                } else {
                    selectedDateText = dateFormat.format(selectedCal.time)
                }
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.minDate = System.currentTimeMillis() - 1000
        }.show()
    }

    fun openTimePicker(onTimeSelected: (String) -> Unit) {
        val cal = Calendar.getInstance()
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                val isPm = hourOfDay >= 12
                val displayHour = if (hourOfDay % 12 == 0) 12 else hourOfDay % 12
                val displayMin = String.format(Locale.getDefault(), "%02d", minute)
                val amPm = if (isPm) "PM" else "AM"
                onTimeSelected("$displayHour:$displayMin $amPm")
            },
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            false
        ).show()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isRtl) "تقديم مساعدة في التسوق" else "Offer Shopping Help",
                            style = Typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = IOSNavy
                        )
                        Text(
                            text = if (isRtl) "أخبر الأعضاء القريبين بمكان تسوقك والمكان الذي يمكنك المساعدة فيه." else "Let nearby members know where you're shopping and where you can help.",
                            style = Typography.labelSmall,
                            color = IOSSecondaryText
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = IOSNavy)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = IOSCardBg)
            )
        },
        bottomBar = {
            Surface(modifier = Modifier.fillMaxWidth(), shadowElevation = 8.dp, color = IOSCardBg) {
                Box(modifier = Modifier.padding(16.dp)) {
                    Button(
                        onClick = { showPreviewModal = true },
                        enabled = shopName.isNotBlank() && (deliveryAreasList.isNotEmpty() || newDeliveryInput.isNotBlank()),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IOSBlue)
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isRtl) "مراجعة وتأكيد الجاهزية" else "Review & Publish Availability",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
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
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // REQUIREMENT 2: SHOPPING AVAILABILITY TYPE
            Text(
                text = if (isRtl) "نوع التوافر للتسوق" else "Shopping Availability Type",
                style = Typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = IOSNavy
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                // Card 1: Shopping Now
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { availabilityType = "NOW" },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (availabilityType == "NOW") Color(0xFFEBF5FF) else IOSCardBg
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        width = if (availabilityType == "NOW") 2.dp else 1.dp,
                        color = if (availabilityType == "NOW") IOSBlue else Color.Transparent
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.FlashOn,
                                contentDescription = null,
                                tint = if (availabilityType == "NOW") IOSBlue else IOSSecondaryText
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isRtl) "تسوق الآن" else "Shopping Now",
                                style = Typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = IOSNavy
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isRtl) "أنا أتسوق حالياً أو متوجه للمتجر" else "I'm shopping or heading to a shop.",
                            style = Typography.bodySmall,
                            color = IOSSecondaryText
                        )
                    }
                }

                // Card 2: Shopping Later
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { availabilityType = "LATER" },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (availabilityType == "LATER") Color(0xFFEBF5FF) else IOSCardBg
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        width = if (availabilityType == "LATER") 2.dp else 1.dp,
                        color = if (availabilityType == "LATER") IOSBlue else Color.Transparent
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = if (availabilityType == "LATER") IOSBlue else IOSSecondaryText
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isRtl) "تسوق لاحقاً" else "Shopping Later",
                                style = Typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = IOSNavy
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isRtl) "أخطط لرحلة تسوق قادمة" else "I'm planning a shopping trip.",
                            style = Typography.bodySmall,
                            color = IOSSecondaryText
                        )
                    }
                }
            }

            // REQUIREMENT 3: MY SHOPPING ROUTE
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = IOSCardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isRtl) "مسار التسوق الخاص بي" else "My Shopping Route",
                        style = Typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = IOSNavy
                    )

                    // Starting From (Optional)
                    OutlinedTextField(
                        value = startingArea,
                        onValueChange = { startingArea = it },
                        label = { Text(if (isRtl) "نقطة الانطلاق (اختياري)" else "Starting From (Optional)") },
                        placeholder = { Text(if (isRtl) "اختر المنطقة التقريبية للبدء" else "Select your starting area e.g. Al Khuwair") },
                        leadingIcon = { Icon(Icons.Default.MyLocation, contentDescription = null, tint = IOSBlue) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Checkbox: I'm already at the shop
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                isAlreadyAtShop = !isAlreadyAtShop
                                if (isAlreadyAtShop && shopName.isNotBlank()) startingArea = shopName
                            }
                    ) {
                        Checkbox(
                            checked = isAlreadyAtShop,
                            onCheckedChange = {
                                isAlreadyAtShop = it
                                if (it && shopName.isNotBlank()) startingArea = shopName
                            },
                            colors = CheckboxDefaults.colors(checkedColor = IOSBlue)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isRtl) "أنا متواجد بالمتجر حالياً" else "I'm already at the shop",
                            style = Typography.bodySmall,
                            color = IOSNavy
                        )
                    }

                    HorizontalDivider(color = IOSBg)

                    // Shopping At (Required)
                    OutlinedTextField(
                        value = shopName,
                        onValueChange = { shopName = it },
                        label = { Text(if (isRtl) "المتجر / منطقة التسوق *" else "Shopping At (Shop / Area) *") },
                        placeholder = { Text(if (isRtl) "مثال: لولو هايبرماركت، الخوير" else "Select shop e.g. Lulu Hypermarket") },
                        leadingIcon = { Icon(Icons.Default.Store, contentDescription = null, tint = IOSBlue) },
                        trailingIcon = {
                            IconButton(onClick = { onPickLocation("SHOP_LOCATION") }) {
                                Icon(Icons.Default.Place, contentDescription = "Map", tint = IOSBlue)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Delivering To (Required - Multiple areas)
                    Text(
                        text = if (isRtl) "مناطق التوصيل *" else "Delivering To (Delivery Areas) *",
                        style = Typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = IOSNavy
                    )

                    // Delivery Chips list
                    if (deliveryAreasList.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            deliveryAreasList.forEach { area ->
                                InputChip(
                                    selected = true,
                                    onClick = { },
                                    label = { Text(area, fontSize = 12.sp) },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Remove",
                                            modifier = Modifier.size(16.dp).clickable {
                                                deliveryAreasList = deliveryAreasList - area
                                            }
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // Add new delivery area field
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = newDeliveryInput,
                            onValueChange = { newDeliveryInput = it },
                            placeholder = { Text(if (isRtl) "أضف منطقة توصيل جديدة" else "Select delivery area e.g. Ghubrah") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        IconButton(
                            onClick = {
                                if (newDeliveryInput.isNotBlank() && !deliveryAreasList.contains(newDeliveryInput.trim())) {
                                    deliveryAreasList = deliveryAreasList + newDeliveryInput.trim()
                                    newDeliveryInput = ""
                                }
                            },
                            modifier = Modifier.background(IOSBlue, CircleShape)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.White)
                        }
                    }
                }
            }

            // REQUIREMENT 5: SHOPPING DATE & TIME
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = IOSCardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isRtl) "تاريخ ووقت التوافر" else "Shopping Date & Availability Time",
                        style = Typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = IOSNavy
                    )

                    if (availabilityType == "NOW") {
                        Surface(
                            color = Color(0xFFEBF5FF),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.FlashOn, contentDescription = null, tint = IOSBlue)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(if (isRtl) "متوفر حالياً" else "Available Now", fontWeight = FontWeight.Bold, color = IOSNavy)
                                    Text(if (isRtl) "حدد مدة التوافر المتاحة لاستقبال الطلبات" else "Set availability duration for incoming requests.", style = Typography.bodySmall, color = IOSSecondaryText)
                                }
                            }
                        }

                        // Expiry duration selector
                        Text(
                            text = if (isRtl) "متاح لغاية:" else "Available Until / Expiry Duration:",
                            style = Typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = IOSNavy
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("1 hour", "2 hours", "3 hours", "4 hours").forEach { dur ->
                                val isSelected = expiryHoursText == dur
                                Surface(
                                    selected = isSelected,
                                    onClick = { expiryHoursText = dur },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) IOSBlue else Color.White,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) IOSBlue else Color(0xFFD1D5DB)
                                    ),
                                    shadowElevation = if (isSelected) 2.dp else 0.dp
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dur,
                                            color = if (isSelected) Color.White else IOSNavy,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = plannedArrivalTime,
                            onValueChange = { plannedArrivalTime = it },
                            label = { Text(if (isRtl) "وقت الوصول المخطط (اختياري)" else "Planned Arrival Time (Optional)") },
                            placeholder = { Text("e.g. Arriving at store in 15 mins") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    } else {
                        // Shopping Later controls
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = selectedDateText,
                                onValueChange = { },
                                readOnly = true,
                                label = { Text(if (isRtl) "تاريخ التسوق" else "Shopping Date") },
                                trailingIcon = {
                                    IconButton(onClick = { openDatePicker() }) {
                                        Icon(Icons.Default.CalendarMonth, contentDescription = "Pick Date", tint = IOSBlue)
                                    }
                                },
                                modifier = Modifier.weight(1.2f),
                                shape = RoundedCornerShape(12.dp)
                            )

                            OutlinedTextField(
                                value = selectedTimeText,
                                onValueChange = { },
                                readOnly = true,
                                label = { Text(if (isRtl) "وقت التسوق" else "Planned Time") },
                                trailingIcon = {
                                    IconButton(onClick = { openTimePicker { selectedTimeText = it } }) {
                                        Icon(Icons.Default.Schedule, contentDescription = "Pick Time", tint = IOSBlue)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }

                        OutlinedTextField(
                            value = expiryHoursText,
                            onValueChange = { expiryHoursText = it },
                            label = { Text(if (isRtl) "متاح حتى (وقت انتهاء التوافر)" else "Available Until (Expiry Time)") },
                            trailingIcon = {
                                IconButton(onClick = { openTimePicker { expiryHoursText = "Until $it" } }) {
                                    Icon(Icons.Default.Timer, contentDescription = "Expiry", tint = IOSBlue)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            // REQUIREMENT 6: ASSISTANCE CAPACITY
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = IOSCardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isRtl) "كم عدد الأشخاص الذين يمكنك مساعدتهم؟" else "How many people can you help?",
                        style = Typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = IOSNavy
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            1 to (if (isRtl) "شخص 1" else "1 person"),
                            2 to (if (isRtl) "شخصان" else "2 people"),
                            3 to (if (isRtl) "3 أشخاص" else "3 people")
                        ).forEach { (num, label) ->
                            val isSelected = !isCustomCapacity && maxRequests == num
                            Surface(
                                selected = isSelected,
                                onClick = {
                                    isCustomCapacity = false
                                    maxRequests = num
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) IOSBlue else Color.White,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) IOSBlue else Color(0xFFD1D5DB)
                                ),
                                shadowElevation = if (isSelected) 2.dp else 0.dp
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isSelected) Color.White else IOSNavy,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        val isCustomSelected = isCustomCapacity
                        Surface(
                            selected = isCustomSelected,
                            onClick = { isCustomCapacity = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCustomSelected) IOSBlue else Color.White,
                            border = BorderStroke(
                                width = if (isCustomSelected) 1.5.dp else 1.dp,
                                color = if (isCustomSelected) IOSBlue else Color(0xFFD1D5DB)
                            ),
                            shadowElevation = if (isCustomSelected) 2.dp else 0.dp
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isRtl) "مخصص" else "Custom",
                                    color = if (isCustomSelected) Color.White else IOSNavy,
                                    fontWeight = if (isCustomSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (isCustomCapacity) {
                        OutlinedTextField(
                            value = customCapacityInput,
                            onValueChange = { input ->
                                customCapacityInput = input
                                input.toIntOrNull()?.let { maxRequests = it }
                            },
                            label = { Text(if (isRtl) "عدد الأشخاص المخصص" else "Custom Number of People") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            // REQUIREMENT 7: ITEM SIZE CAPACITY & RESTRICTIONS
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = IOSCardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isRtl) "ما الذي يمكنك حمله؟" else "What can you carry?",
                        style = Typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = IOSNavy
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        allItemSizes.forEach { size ->
                            val isSelected = capacityType == size
                            Surface(
                                selected = isSelected,
                                onClick = { capacityType = size },
                                modifier = Modifier.height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) IOSBlue else Color.White,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) IOSBlue else Color(0xFFD1D5DB)
                                ),
                                shadowElevation = if (isSelected) 2.dp else 0.dp
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = size,
                                        color = if (isSelected) Color.White else IOSNavy,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = IOSBg)

                    Text(
                        text = if (isRtl) "قيود العناصر (اختياري)" else "Restrictions (Optional)",
                        style = Typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = IOSNavy
                    )

                    allRestrictions.forEach { res ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedRestrictions = if (selectedRestrictions.contains(res)) selectedRestrictions - res else selectedRestrictions + res
                                }
                        ) {
                            Checkbox(
                                checked = selectedRestrictions.contains(res),
                                onCheckedChange = { checked ->
                                    selectedRestrictions = if (checked) selectedRestrictions + res else selectedRestrictions - res
                                },
                                colors = CheckboxDefaults.colors(checkedColor = IOSBlue)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(res, style = Typography.bodySmall, color = IOSNavy)
                        }
                    }
                }
            }

            // REQUIREMENT 8: HELPER NOTES
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = IOSCardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isRtl) "هل هناك شيء يجب أن يعرفه المتسوقون؟" else "Anything shoppers should know?",
                        style = Typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = IOSNavy
                    )
                    OutlinedTextField(
                        value = helperNotes,
                        onValueChange = { helperNotes = it },
                        placeholder = { Text("Example: I'm shopping at Lulu and can deliver around Ghubrah before 8 PM.") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // REQUIREMENT 9: SUMMARY PREVIEW MODAL
        if (showPreviewModal) {
            val finalDeliveryList = if (deliveryAreasList.isEmpty() && newDeliveryInput.isNotBlank()) listOf(newDeliveryInput.trim()) else deliveryAreasList
            val finalTimingStr = if (availabilityType == "NOW") "Now · Available for $expiryHoursText" else "$selectedDateText at $selectedTimeText ($expiryHoursText)"

            ModalBottomSheet(
                onDismissRequest = { showPreviewModal = false },
                containerColor = IOSCardBg,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = if (isRtl) "معاينة الجاهزية للتسوق" else "Shopping Availability Preview",
                        style = Typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = IOSNavy
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = IOSBg),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Type: ${if (availabilityType == "NOW") "Shopping Now ⚡" else "Shopping Later 🗓️"}", fontWeight = FontWeight.Bold, color = IOSBlue)
                            if (startingArea.isNotBlank()) Text("Starting From: $startingArea", style = Typography.bodySmall)
                            Text("Shopping At: $shopName", fontWeight = FontWeight.Bold, color = IOSNavy)
                            Text("Delivering To: ${finalDeliveryList.joinToString(", ")}", style = Typography.bodySmall)
                            Text("Timing: $finalTimingStr", style = Typography.bodySmall)
                            Text("Capacity: Help $maxRequests person(s) · $capacityType", style = Typography.bodySmall)
                            if (selectedRestrictions.isNotEmpty()) Text("Restrictions: ${selectedRestrictions.joinToString(", ")}", style = Typography.bodySmall, color = IOSRed)
                            if (helperNotes.isNotBlank()) Text("Notes: \"$helperNotes\"", style = Typography.bodySmall, color = IOSSecondaryText)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { showPreviewModal = false },
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (isRtl) "تعديل" else "Edit")
                        }
                        Button(
                            onClick = {
                                showPreviewModal = false
                                showLegalDisclaimer = true
                            },
                            modifier = Modifier.weight(1.5f).height(50.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IOSBlue)
                        ) {
                            Text(if (isRtl) "نشر التوافر 🚀" else "Publish Availability 🚀", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        // Legal Disclaimer Modal
        if (showLegalDisclaimer) {
            val finalDeliveryList = if (deliveryAreasList.isEmpty() && newDeliveryInput.isNotBlank()) listOf(newDeliveryInput.trim()) else deliveryAreasList
            val mainDeliveryArea = finalDeliveryList.firstOrNull() ?: "Nearby areas"
            val finalTimingStr = if (availabilityType == "NOW") "Now · Available for $expiryHoursText" else "$selectedDateText at $selectedTimeText ($expiryHoursText)"

            LegalDisclaimerModal(
                actionTitle = if (isRtl) "أوافق وأنشُر التوافر" else "I Agree & Publish Availability",
                onDismiss = { showLegalDisclaimer = false },
                onConfirmAccepted = {
                    showLegalDisclaimer = false
                    onPublishOfferClick(
                        availabilityType,
                        startingArea.ifBlank { null },
                        shopName,
                        finalDeliveryList,
                        isAlreadyAtShop,
                        plannedArrivalTime.ifBlank { null },
                        finalTimingStr,
                        expiryHoursText,
                        maxRequests,
                        capacityType,
                        selectedRestrictions.toList(),
                        helperNotes.ifBlank { null }
                    )
                }
            )
        }
    }
}
