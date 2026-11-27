package com.example.travelloop.ui.screens.shoploop

import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.travelloop.domain.model.ShoppingRequest
import com.example.travelloop.ui.components.legal.LegalDisclaimerModal
import com.example.travelloop.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublishShoppingRequestScreen(
    request: ShoppingRequest,
    isPublishing: Boolean,
    onPublishClick: () -> Unit,
    onNavigateBack: () -> Unit
) {
    var showLegalDisclaimer by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Review & Publish", style = Typography.titleLarge, fontWeight = FontWeight.Bold, color = TLNavy) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, enabled = !isPublishing) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TLNavy)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = TLWhite)
            )
        },
        bottomBar = {
            Surface(modifier = Modifier.fillMaxWidth(), shadowElevation = 8.dp, color = TLWhite) {
                Box(modifier = Modifier.padding(16.dp)) {
                    Button(
                        onClick = { showLegalDisclaimer = true },
                        enabled = !isPublishing,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TLBlue)
                    ) {
                        if (isPublishing) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        } else {
                            Icon(Icons.Default.Send, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Publish Request", color = Color.White, fontWeight = FontWeight.Bold, style = Typography.titleMedium)
                        }
                    }
                }
            }
        },
        containerColor = TLMist
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = TLWhite),
                border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(44.dp),
                            shape = CircleShape,
                            color = if (request.requestType == "PICKUP") TLPaleTeal else TLPaleBlue
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (request.requestType == "PICKUP") Icons.Default.LocalShipping else Icons.Default.ShoppingBag,
                                    contentDescription = null,
                                    tint = if (request.requestType == "PICKUP") TLTeal else TLBlue
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                if (request.requestType == "PICKUP") "Pickup & Collection Request" else "Shopping Request",
                                style = Typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TLNavy
                            )
                            Text(request.scheduledTime ?: request.deliveryTiming ?: "Flexible", style = Typography.bodySmall, color = TLMutedText)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = TLDivider)
                    Spacer(modifier = Modifier.height(16.dp))

                    if (request.requestType == "PICKUP") {
                        Text("Item Description", style = Typography.labelLarge, color = TLBlue)
                        Text(request.itemDescription ?: "N/A", style = Typography.bodyLarge, fontWeight = FontWeight.Bold)
                        if (!request.itemSize.isNullOrBlank()) {
                            Text("Size: ${request.itemSize}", style = Typography.bodySmall, color = TLMutedText)
                        }
                    } else {
                        Text("Shopping List (${request.items.size} items)", style = Typography.labelLarge, color = TLBlue)
                        Spacer(modifier = Modifier.height(4.dp))
                        request.items.forEach { item ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("• ${item.quantity} ${item.unit} ${item.name}", style = Typography.bodyMedium, fontWeight = FontWeight.Bold)
                                item.estimatedPrice?.let { p -> Text("$p ${request.currency}", style = Typography.bodySmall, color = TLTeal) }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = TLDivider)
                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Locations", style = Typography.labelLarge, color = TLBlue)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        Icon(Icons.Default.Store, contentDescription = null, tint = TLBlue, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Shop: ${request.shopName ?: "Any suitable store"}", style = Typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        Icon(Icons.Default.NearMe, contentDescription = null, tint = TLGreen, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Deliver to: ${request.deliveryArea}", style = Typography.bodySmall)
                    }

                    if (request.estimatedBudget != null || request.helperContribution != null) {
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = TLDivider)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Budget & Contributions", style = Typography.labelLarge, color = TLBlue)
                        request.estimatedBudget?.let { b ->
                            Text("Est. Items Cost: $b ${request.currency}", style = Typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                        request.helperContribution?.let { c ->
                            Text("Suggested Helper Fee: $c ${request.currency}", style = Typography.bodySmall, color = TLTeal, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (!request.deliveryInstructions.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Surface(color = TLMist, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("\"${request.deliveryInstructions}\"", style = Typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                }
            }
        }

        // Legal Disclaimer Modal
        if (showLegalDisclaimer) {
            LegalDisclaimerModal(
                actionTitle = "I Agree & Publish Request",
                countryCode = request.countryCode,
                onDismiss = { showLegalDisclaimer = false },
                onConfirmAccepted = {
                    showLegalDisclaimer = false
                    onPublishClick()
                }
            )
        }
    }
}
