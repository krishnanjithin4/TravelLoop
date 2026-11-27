package com.example.travelloop.ui.screens.shoploop

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelloop.domain.model.*
import com.example.travelloop.ui.components.legal.LegalDisclaimerModal
import com.example.travelloop.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageShoppingRequestScreen(
    request: ShoppingRequest,
    offers: List<ShoppingHelperOffer>,
    currentUserId: String,
    isLoading: Boolean,
    onAcceptOffer: (ShoppingHelperOffer) -> Unit,
    onProposeCounterFee: (Double, String?) -> Unit,
    onUpdateStatus: (ShoppingRequestStatus) -> Unit,
    onUpdateItemStatus: (itemId: String, status: ItemStatus, subName: String?, subPrice: Double?, subStatus: String?) -> Unit,
    onAddReceipt: (amount: Double) -> Unit,
    onConfirmHandover: (code: String) -> Unit,
    onSubmitReview: (rating: Int, comment: String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val isRequester = currentUserId.isNotBlank() && currentUserId == request.requesterId
    val isHelper = !isRequester && currentUserId.isNotBlank() && currentUserId == request.acceptedHelperId
    var showReceiptDialog by remember { mutableStateOf(false) }
    var showOtpDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var showCounterFeeDialog by remember { mutableStateOf(false) }
    var subProposeItemId by remember { mutableStateOf<String?>(null) }

    // Legal Disclaimer Popup for Accepting Offer
    var offerToAccept by remember { mutableStateOf<ShoppingHelperOffer?>(null) }

    fun openGoogleMaps(lat: Double?, lng: Double?, address: String?) {
        val uri = if (lat != null && lng != null && lat != 0.0 && lng != 0.0) {
            Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng")
        } else {
            Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(address ?: "")}")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri)
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            if (request.requestType == "PICKUP") "Manage Pickup Request" else "Manage Shopping Request",
                            style = Typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TLNavy
                        )
                        Text("Status: ${request.status.name}", style = Typography.labelSmall, color = TLBlue)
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
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = TLBlue)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Lifecycle Progress Tracker
                ShoppingLifecycleStepper(status = request.status)

                // Handover OTP Code Card (For Requester)
                if (isRequester && (request.status == ShoppingRequestStatus.ACCEPTED || request.status == ShoppingRequestStatus.SHOPPING || request.status == ShoppingRequestStatus.READY_FOR_HANDOVER)) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = TLPaleTeal)
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Key, contentDescription = null, tint = TLTeal)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Handover Confirmation OTP", style = Typography.labelSmall, color = TLTeal, fontWeight = FontWeight.Bold)
                                Text(
                                    text = request.confirmationCode ?: "4829",
                                    style = Typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TLNavy,
                                    letterSpacing = 4.sp
                                )
                                Text("Give this 4-digit code to your helper upon receiving items.", style = Typography.bodySmall, color = TLNavy)
                            }
                        }
                    }
                }

                // Offers Section (When status is OPEN or OFFERED)
                if (isRequester && (request.status == ShoppingRequestStatus.OPEN || request.status == ShoppingRequestStatus.OFFERED)) {
                    Text("Helper Offers (${offers.size})", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                    if (offers.isEmpty()) {
                        Surface(color = TLWhite, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                            Text("No helper offers received yet. We will notify you when a helper responds!", style = Typography.bodyMedium, color = TLMutedText, modifier = Modifier.padding(16.dp))
                        }
                    } else {
                        offers.forEach { offer ->
                            HelperOfferCardItem(
                                offer = offer,
                                onAccept = { offerToAccept = offer },
                                onProposeCounterFee = { showCounterFeeDialog = true }
                            )
                        }
                    }
                }

                // Participant Info Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = TLWhite),
                    border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(modifier = Modifier.size(44.dp), shape = CircleShape, color = TLPaleBlue) {
                            Box(contentAlignment = Alignment.Center) {
                                Text((if (isRequester) request.helperName ?: "H" else request.requesterName ?: "R").take(1), fontWeight = FontWeight.Bold, color = TLBlue)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (isRequester) "Assigned Helper: ${request.helperName ?: "Awaiting Acceptance"}" else "Requester: ${request.requesterName ?: "User"}",
                                style = Typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TLNavy
                            )
                            Text("Locations: ${request.shopName ?: "Store"} → ${if (!request.deliveryArea.isNullOrBlank()) request.deliveryArea else "Delivery Location"}", style = Typography.bodySmall, color = TLMutedText)
                        }
                    }
                }

                // Location & Google Maps Redirection Card
                Text("Locations & Maps Navigation", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = TLWhite),
                    border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Store Location
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Store, contentDescription = null, tint = TLBlue, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Shopping Store Location", style = Typography.titleSmall, fontWeight = FontWeight.Bold, color = TLNavy)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(request.shopName ?: "Store Location", style = Typography.bodyMedium, color = TLNavy)
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = { openGoogleMaps(request.shopLat, request.shopLng, request.shopName) },
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, TLBlue)
                            ) {
                                Icon(Icons.Default.Directions, contentDescription = null, tint = TLBlue, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Navigate to Store in Google Maps", color = TLBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center)
                            }
                        }

                        HorizontalDivider(color = TLDivider)

                        // Delivery Address
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.NearMe, contentDescription = null, tint = TLGreen, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Handover Delivery Address", style = Typography.titleSmall, fontWeight = FontWeight.Bold, color = TLNavy)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(request.deliveryArea ?: "Delivery Address", style = Typography.bodyMedium, color = TLNavy, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = { openGoogleMaps(request.deliveryLat, request.deliveryLng, request.deliveryArea) },
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TLGreen)
                            ) {
                                Icon(Icons.Default.Navigation, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Navigate to Delivery Address in Google Maps", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }

                // Financial Summary & Counter-Offer Negotiation Banner
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = TLWhite)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Financial Summary & Fee Offers", style = Typography.titleSmall, fontWeight = FontWeight.Bold, color = TLNavy)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Estimated Items Budget:")
                            Text("${request.estimatedBudget ?: "0.000"} ${request.currency}", fontWeight = FontWeight.Bold)
                        }

                        request.helperContribution?.let { c ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Proposed Helper Fee:")
                                Text("+$c ${request.currency}", fontWeight = FontWeight.Bold, color = TLBlue)
                            }
                        }

                        if (request.feeStatus == "COUNTER_OFFERED" && request.counterContribution != null) {
                            Surface(
                                color = Color(0xFFFFF8E1),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "⚡ Counter-Offer Proposed: ${request.counterContribution} ${request.currency}",
                                        fontWeight = FontWeight.Bold,
                                        color = TLOrange,
                                        style = Typography.bodyMedium
                                    )
                                    if (!request.counterNote.isNullOrBlank()) {
                                        Text("Note: \"${request.counterNote}\"", style = Typography.bodySmall, color = TLNavy)
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                                        Button(
                                            onClick = {
                                                onProposeCounterFee(request.counterContribution, "Agreed counter-fee")
                                                onUpdateStatus(ShoppingRequestStatus.ACCEPTED)
                                            },
                                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 40.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = TLGreen)
                                        ) {
                                            Text("Accept Fee (${request.counterContribution} ${request.currency})", fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                        }
                                        OutlinedButton(
                                            onClick = { showCounterFeeDialog = true },
                                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 40.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Text("Counter-Propose", fontSize = 11.sp, textAlign = TextAlign.Center)
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { showCounterFeeDialog = true },
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, TLBlue)
                        ) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = TLBlue, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Propose / Counter-Offer Helper Fee", color = TLBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center)
                        }
                    }
                }

                // Action Buttons based on status & role
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isHelper) {
                        when (request.status) {
                            ShoppingRequestStatus.ACCEPTED -> {
                                Button(onClick = { onUpdateStatus(ShoppingRequestStatus.SHOPPING) }, modifier = Modifier.fillMaxWidth().height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = TLBlue)) {
                                    Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Start Shopping", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                            ShoppingRequestStatus.SHOPPING -> {
                                Button(onClick = { showReceiptDialog = true }, modifier = Modifier.weight(1f).height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = TLPaleTeal, contentColor = TLTeal)) {
                                    Icon(Icons.Default.Receipt, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add Receipt")
                                }
                                Button(onClick = { onUpdateStatus(ShoppingRequestStatus.READY_FOR_HANDOVER) }, modifier = Modifier.weight(1.2f).height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = TLGreen)) {
                                    Text("Ready for Handover", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                            ShoppingRequestStatus.READY_FOR_HANDOVER -> {
                                Button(onClick = { showOtpDialog = true }, modifier = Modifier.fillMaxWidth().height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = TLBlue)) {
                                    Icon(Icons.Default.Verified, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Confirm Delivery OTP Code", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                            else -> {}
                        }
                    }

                    if (isRequester) {
                        when (request.status) {
                            ShoppingRequestStatus.READY_FOR_HANDOVER -> {
                                Button(onClick = { showOtpDialog = true }, modifier = Modifier.fillMaxWidth().height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = TLGreen)) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Confirm Receipt of Items", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                            ShoppingRequestStatus.DELIVERED -> {
                                Button(onClick = { showReviewDialog = true }, modifier = Modifier.fillMaxWidth().height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = TLOrange)) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Rate Helper & Complete", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                            else -> {}
                        }
                    }
                }
            }
        }

        // Legal Disclaimer Modal for Accepting Offer
        if (offerToAccept != null) {
            LegalDisclaimerModal(
                actionTitle = "I Agree & Accept Helper Offer",
                countryCode = request.countryCode,
                onDismiss = { offerToAccept = null },
                onConfirmAccepted = {
                    onAcceptOffer(offerToAccept!!)
                    offerToAccept = null
                }
            )
        }

        // Counter Fee Proposal Dialog
        if (showCounterFeeDialog) {
            CounterFeeDialog(
                initialFee = request.helperContribution,
                currency = request.currency,
                onDismiss = { showCounterFeeDialog = false },
                onConfirm = { amount, note ->
                    onProposeCounterFee(amount, note)
                    showCounterFeeDialog = false
                }
            )
        }

        // Add Receipt Dialog
        if (showReceiptDialog) {
            AddReceiptAmountDialog(
                onDismiss = { showReceiptDialog = false },
                onConfirm = { amount ->
                    onAddReceipt(amount)
                    showReceiptDialog = false
                }
            )
        }

        // Propose Substitution Dialog
        if (subProposeItemId != null) {
            ProposeSubstitutionDialog(
                onDismiss = { subProposeItemId = null },
                onConfirm = { name, price ->
                    onUpdateItemStatus(subProposeItemId!!, ItemStatus.SUBSTITUTION_PROPOSED, name, price, "PENDING")
                    subProposeItemId = null
                }
            )
        }

        // OTP Confirmation Dialog
        if (showOtpDialog) {
            OtpConfirmDialog(
                onDismiss = { showOtpDialog = false },
                onConfirm = { code ->
                    onConfirmHandover(code)
                    showOtpDialog = false
                }
            )
        }

        // Review & Rating Dialog
        if (showReviewDialog) {
            ReviewSubmissionDialog(
                onDismiss = { showReviewDialog = false },
                onConfirm = { rating, comment ->
                    onSubmitReview(rating, comment)
                    onUpdateStatus(ShoppingRequestStatus.COMPLETED)
                    showReviewDialog = false
                }
            )
        }
    }
}

@Composable
fun CounterFeeDialog(
    initialFee: Double?,
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: (Double, String?) -> Unit
) {
    var feeText by remember { mutableStateOf(initialFee?.toString() ?: "") }
    var noteText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Propose Helper Fee Counter-Offer", style = Typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Enter the proposed helper fee amount for this request.", style = Typography.bodySmall, color = TLMutedText)
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it },
                    label = { Text("Proposed Fee ($currency)") },
                    prefix = { Text("$currency ") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Note / Reason (Optional)") },
                    placeholder = { Text("e.g. Extra distance drive required") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = feeText.toDoubleOrNull() ?: 0.0
                    onConfirm(amount, noteText.ifBlank { null })
                },
                enabled = feeText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = TLBlue, contentColor = Color.White)
            ) {
                Text("Send Counter-Offer", fontWeight = FontWeight.Bold, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFDC2626))
            ) {
                Text("Cancel", fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
            }
        }
    )
}

@Composable
fun ShoppingLifecycleStepper(status: ShoppingRequestStatus) {
    val steps = listOf("OPEN", "ACCEPTED", "SHOPPING", "READY", "DELIVERED")
    val currentIndex = when (status) {
        ShoppingRequestStatus.OPEN, ShoppingRequestStatus.OFFERED -> 0
        ShoppingRequestStatus.ACCEPTED -> 1
        ShoppingRequestStatus.SHOPPING -> 2
        ShoppingRequestStatus.READY_FOR_HANDOVER -> 3
        ShoppingRequestStatus.DELIVERED, ShoppingRequestStatus.COMPLETED -> 4
        else -> 0
    }

    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        steps.forEachIndexed { idx, title ->
            val isActive = idx <= currentIndex
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    modifier = Modifier.size(28.dp),
                    shape = CircleShape,
                    color = if (isActive) TLBlue else Color.LightGray
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("${idx + 1}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(title, fontSize = 10.sp, color = if (isActive) TLNavy else Color.Gray, fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable
fun HelperOfferCardItem(
    offer: ShoppingHelperOffer,
    onAccept: () -> Unit,
    onProposeCounterFee: () -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = TLWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(modifier = Modifier.size(40.dp), shape = CircleShape, color = TLPaleBlue) {
                    Box(contentAlignment = Alignment.Center) {
                        Text((offer.helperName ?: "H").take(1), fontWeight = FontWeight.Bold, color = TLBlue)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(offer.helperName ?: "Helper", style = Typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Rating: ★ ${offer.helperRating ?: 4.8}", style = Typography.bodySmall, color = TLOrange, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onProposeCounterFee, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Text("Counter-Fee", fontSize = 11.sp)
                    }
                    Button(onClick = onAccept, colors = ButtonDefaults.buttonColors(containerColor = TLBlue), shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Text("Accept", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
            if (!offer.notes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("\"${offer.notes}\"", style = Typography.bodySmall, color = TLMutedText)
            }
        }
    }
}

@Composable
fun ItemProgressCard(
    item: ShoppingRequestItem,
    isHelper: Boolean,
    onStatusChange: (ItemStatus) -> Unit,
    onProposeSub: () -> Unit,
    onApproveSub: () -> Unit,
    onRejectSub: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = TLWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${item.quantity} ${item.unit} ${item.name}", style = Typography.bodyLarge, fontWeight = FontWeight.Bold)
                    Text("Substitution: ${item.substitutionPreference}", style = Typography.bodySmall, color = TLMutedText)
                }
                Surface(
                    color = when (item.status) {
                        ItemStatus.PURCHASED, ItemStatus.FOUND -> TLPaleGreen
                        ItemStatus.UNAVAILABLE -> Color(0xFFFFEBEE)
                        ItemStatus.SUBSTITUTION_PROPOSED -> Color(0xFFFFF8E1)
                        else -> TLMist
                    },
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        item.status.name,
                        style = Typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = when (item.status) {
                            ItemStatus.PURCHASED, ItemStatus.FOUND -> TLGreen
                            ItemStatus.UNAVAILABLE -> TLError
                            ItemStatus.SUBSTITUTION_PROPOSED -> TLOrange
                            else -> Color.Gray
                        }
                    )
                }
            }

            if (item.status == ItemStatus.SUBSTITUTION_PROPOSED) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(color = Color(0xFFFFF8E1), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("Proposed Substitution: ${item.proposedSubName} (${item.proposedSubPrice ?: 0.0} OMR)", fontWeight = FontWeight.Bold, style = Typography.bodySmall)
                        if (!isHelper) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                                Button(onClick = onRejectSub, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = TLError)) { Text("Reject") }
                                Button(onClick = onApproveSub, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = TLGreen)) { Text("Approve") }
                            }
                        }
                    }
                }
            }

            if (isHelper && item.status != ItemStatus.PURCHASED) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { onStatusChange(ItemStatus.FOUND) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(4.dp)) { Text("Found", fontSize = 11.sp) }
                    OutlinedButton(onClick = onProposeSub, modifier = Modifier.weight(1.2f), contentPadding = PaddingValues(4.dp)) { Text("Propose Sub", fontSize = 11.sp) }
                    Button(onClick = { onStatusChange(ItemStatus.PURCHASED) }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = TLGreen), contentPadding = PaddingValues(4.dp)) { Text("Bought", fontSize = 11.sp, color = Color.White) }
                }
            }
        }
    }
}

@Composable
fun AddReceiptAmountDialog(onDismiss: () -> Unit, onConfirm: (Double) -> Unit) {
    var amount by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enter Total Purchase Amount") },
        text = {
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("Actual Total Amount") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { amount.toDoubleOrNull()?.let { onConfirm(it) } }, enabled = amount.isNotBlank()) { Text("Confirm") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFDC2626))) {
                Text("Cancel", fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
            }
        }
    )
}

@Composable
fun ProposeSubstitutionDialog(onDismiss: () -> Unit, onConfirm: (String, Double) -> Unit) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Propose Replacement Item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Replacement Item Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Price") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onConfirm(name, price.toDoubleOrNull() ?: 0.0) }, enabled = name.isNotBlank()) { Text("Propose") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFDC2626))) {
                Text("Cancel", fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
            }
        }
    )
}

@Composable
fun OtpConfirmDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var code by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enter 4-Digit Handover Code") },
        text = {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                label = { Text("Confirmation Code") },
                placeholder = { Text("e.g. 4829") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { if (code.isNotBlank()) onConfirm(code) }, enabled = code.isNotBlank()) { Text("Verify & Confirm") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFDC2626))) {
                Text("Cancel", fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
            }
        }
    )
}

@Composable
fun ReviewSubmissionDialog(onDismiss: () -> Unit, onConfirm: (Int, String) -> Unit) {
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rate Your Experience") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..5).forEach { star ->
                        IconButton(onClick = { rating = star }) {
                            Icon(
                                if (star <= rating) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = null,
                                tint = TLOrange,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Comment / Feedback (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(rating, comment) }, colors = ButtonDefaults.buttonColors(containerColor = TLBlue)) { Text("Submit Review") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Skip") } }
    )
}
