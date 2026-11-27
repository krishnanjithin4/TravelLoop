package com.example.travelloop.ui.screens.post

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.travelloop.domain.model.ShoppingRequest
import com.example.travelloop.domain.model.ShoppingRequestStatus
import com.example.travelloop.ui.components.base.TLPrimaryButton
import com.example.travelloop.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingDashboardScreen(
    postId: String,
    onNavigateBack: () -> Unit,
    viewModel: ShoppingDashboardViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var showReceiptDialog by remember { mutableStateOf<String?>(null) } // requestId

    LaunchedEffect(postId) {
        viewModel.loadDashboard(postId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Shopping Dashboard", style = Typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = TLWhite)
            )
        },
        containerColor = TLMist
    ) { padding ->
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = TLBlue)
            }
        } else if (!state.isPostOwner) {
            Box(modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TLWhite),
                    border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(modifier = Modifier.size(54.dp), shape = CircleShape, color = Color(0xFFFFF0F0)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFFF3B30), modifier = Modifier.size(28.dp))
                            }
                        }
                        Text("Access Restricted", style = Typography.titleLarge, fontWeight = FontWeight.Bold, color = TLNavy)
                        Text(
                            text = "Only the creator/helper of this shopping trip can access and manage incoming requests. Requesters can track their request status from their own Activity screen.",
                            style = Typography.bodyMedium,
                            color = TLMutedText,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onNavigateBack,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TLBlue)
                        ) {
                            Text("Go Back", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    DashboardSummaryCard(state.acceptedCount, state.maxRequests)
                }

                item {
                    Text(text = "Shopping Requests", style = Typography.headlineSmall, color = TLNavy)
                }

                if (state.requests.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                            Text(text = "No requests yet", color = TLMutedText)
                        }
                    }
                } else {
                    items(state.requests) { request ->
                        ShoppingRequestCard(
                            request = request,
                            isPostOwner = state.isPostOwner,
                            currentUserId = state.currentUserId,
                            onStatusChange = { newStatus -> viewModel.updateRequestStatus(request.id!!, newStatus) },
                            onAddReceipt = { showReceiptDialog = request.id }
                        )
                    }
                }
            }
        }
        
        if (showReceiptDialog != null) {
            AddReceiptDialog(
                onDismiss = { showReceiptDialog = null },
                onConfirm = { amount ->
                    viewModel.updateActualAmount(showReceiptDialog!!, amount)
                    showReceiptDialog = null
                }
            )
        }
    }
}

@Composable
fun AddReceiptDialog(
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Purchase Receipt") },
        text = {
            Column {
                Text("Enter the actual amount spent for this item.")
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Actual Amount (OMR)") },
                    prefix = { Text("OMR ") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { /* Simulate Image Picker */ }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = TLMist, contentColor = TLBlue)) {
                    Icon(Icons.Default.AddAPhoto, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Upload Receipt Photo")
                }
            }
        },
        confirmButton = {
            Button(onClick = { amount.toDoubleOrNull()?.let { onConfirm(it) } }, enabled = amount.isNotBlank()) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun DashboardSummaryCard(accepted: Int, total: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = TLNavy)
    ) {
        Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Capacity Used", style = Typography.labelLarge, color = TLPaleBlue)
                Text(text = "$accepted / $total Requests", style = Typography.headlineMedium, color = TLWhite)
            }
            Box(modifier = Modifier.size(60.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { accepted.toFloat() / total.toFloat() },
                    modifier = Modifier.fillMaxSize(),
                    color = TLBlue,
                    trackColor = TLWhite.copy(alpha = 0.2f),
                    strokeWidth = 6.dp
                )
                Text(text = "${(accepted.toFloat() / total * 100).toInt()}%", color = TLWhite, fontSize = 12.sp)
            }
        }
    }
}

private fun formatDashboardDate(isoString: String?): String {
    if (isoString.isNullOrBlank()) return "just now"
    return try {
        val clean = isoString.substringBefore(".").substringBefore("+").substringBefore("Z")
        val inputFormat = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US)
        inputFormat.timeZone = java.util.TimeZone.getTimeZone("UTC")
        val date = inputFormat.parse(clean) ?: return isoString.substringBefore("T")
        val outputFormat = java.text.SimpleDateFormat("MMM dd, hh:mm a", java.util.Locale.getDefault())
        outputFormat.format(date)
    } catch (_: Exception) {
        isoString.substringBefore("T")
    }
}

@Composable
fun ShoppingRequestCard(
    request: ShoppingRequest,
    isPostOwner: Boolean = false,
    currentUserId: String? = null,
    onStatusChange: (ShoppingRequestStatus) -> Unit,
    onAddReceipt: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = TLWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(modifier = Modifier.size(40.dp), shape = CircleShape, color = TLPaleBlue) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = request.requesterName?.take(1) ?: "U", fontWeight = FontWeight.Bold, color = TLBlue)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = request.requesterName ?: "User", style = Typography.titleMedium)
                    Text(text = "Requested ${formatDashboardDate(request.createdAt)}", style = Typography.bodySmall, color = TLMutedText)
                }
                StatusBadge(request.status)
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "Items", style = Typography.labelLarge, color = TLBlue)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                if (request.items.isNotEmpty()) {
                    request.items.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = "• ${item.quantity}x ${item.name}", style = Typography.bodyLarge, fontWeight = FontWeight.Bold)
                            if (item.brand != null) Text(text = item.brand, style = Typography.bodySmall, color = TLMutedText)
                        }
                    }
                } else if (!request.itemName.isNullOrBlank()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = "• ${request.quantity ?: "1"}x ${request.itemName}", style = Typography.bodyLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Payments, contentDescription = null, tint = TLTeal, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                val budgetFormatted = if (request.estimatedBudget != null) {
                    String.format(java.util.Locale.US, "%.3f", request.estimatedBudget)
                } else "0.000"
                Text(text = "Estimated Total: OMR $budgetFormatted", style = Typography.bodySmall, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.NearMe, contentDescription = null, tint = TLGreen, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                val destText = request.deliveryArea?.ifBlank { null } 
                    ?: request.shopAddress?.ifBlank { null } 
                    ?: "Specified Location"
                Text(text = "Deliver to: $destText", style = Typography.bodySmall)
            }

            if (!request.deliveryInstructions.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(color = TLMist, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(text = "\"${request.deliveryInstructions}\"", style = Typography.bodySmall, modifier = Modifier.padding(8.dp))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            
            // Actions based on status - Strictly restricted to Helper (not Requester)
            val canManageThisRequest = isPostOwner && currentUserId != null && currentUserId != request.requesterId

            if (!canManageThisRequest) {
                Surface(
                    color = Color(0xFFF1F5F9),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (currentUserId == request.requesterId) "Your Request (Waiting for helper response)" else "Read-only: Managed by trip host",
                        style = Typography.bodySmall,
                        color = TLMutedText,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (request.status) {
                        ShoppingRequestStatus.OPEN, ShoppingRequestStatus.OFFERED -> {
                        OutlinedButton(
                            onClick = { onStatusChange(ShoppingRequestStatus.DECLINED) },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFFF3B30).copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xFFFFF0F0),
                                contentColor = Color(0xFFFF3B30)
                            )
                        ) {
                            Text(
                                text = "Reject",
                                color = Color(0xFFFF3B30),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        Button(
                            onClick = { onStatusChange(ShoppingRequestStatus.ACCEPTED) },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TLBlue,
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = "Accept",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                    ShoppingRequestStatus.ACCEPTED -> {
                        Button(
                            onClick = { onStatusChange(ShoppingRequestStatus.SHOPPING) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TLBlue,
                                contentColor = Color.White
                            )
                        ) {
                            Text("Start Shopping", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                    ShoppingRequestStatus.SHOPPING -> {
                        Button(
                            onClick = onAddReceipt,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TLPaleTeal,
                                contentColor = TLTeal
                            )
                        ) {
                            Icon(Icons.Default.Receipt, contentDescription = null, tint = TLTeal)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Receipt", color = TLTeal, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onStatusChange(ShoppingRequestStatus.READY_FOR_HANDOVER) },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TLGreen,
                                contentColor = Color.White
                            )
                        ) {
                            Text("Ready for Handover", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    ShoppingRequestStatus.READY_FOR_HANDOVER -> {
                        Button(
                            onClick = { onStatusChange(ShoppingRequestStatus.DELIVERED) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TLGreen,
                                contentColor = Color.White
                            )
                        ) {
                            Text("Mark Delivered", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                    else -> {}
                }
            }
        }
    }
}
}

@Composable
fun StatusBadge(status: ShoppingRequestStatus) {
    val color = when (status) {
        ShoppingRequestStatus.OPEN, ShoppingRequestStatus.OFFERED -> TLBlue
        ShoppingRequestStatus.ACCEPTED -> TLGreen
        ShoppingRequestStatus.SHOPPING -> TLTeal
        ShoppingRequestStatus.READY_FOR_HANDOVER -> TLOrange
        ShoppingRequestStatus.DELIVERED -> TLGreen
        ShoppingRequestStatus.COMPLETED -> Color(0xFF34C759)
        ShoppingRequestStatus.CANCELLED, ShoppingRequestStatus.WITHDRAWN, ShoppingRequestStatus.DECLINED -> TLError
        else -> Color.Gray
    }
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(100.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Text(
            text = status.name,
            color = color,
            style = Typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
