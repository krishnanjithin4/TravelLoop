package com.example.travelloop.ui.screens.shoploop

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.unit.sp
import com.example.travelloop.domain.model.ShoppingRequest
import com.example.travelloop.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickupRequestScreen(
    initialRequest: ShoppingRequest,
    defaultSavedAddress: String = "",
    onPickLocation: (String) -> Unit, // "PICKUP_LOCATION" or "DELIVERY_LOCATION"
    onNextStepClick: (ShoppingRequest) -> Unit,
    onNavigateBack: () -> Unit
) {
    var itemDescription by remember { mutableStateOf(initialRequest.itemDescription ?: "") }
    var pickupLocation by remember { mutableStateOf(initialRequest.shopName ?: "") }
    var deliveryArea by remember { mutableStateOf((initialRequest.deliveryArea ?: "").ifEmpty { defaultSavedAddress }) }
    var itemSize by remember { mutableStateOf(initialRequest.itemSize ?: "Medium") }
    var pickupTiming by remember { mutableStateOf(initialRequest.deliveryTiming ?: "Today") }
    var pickupRef by remember { mutableStateOf(initialRequest.pickupReference ?: "") }
    var instructions by remember { mutableStateOf(initialRequest.deliveryInstructions ?: "") }

    val sizes = listOf("Small", "Medium", "Large")
    val timings = listOf("As soon as convenient", "Today", "Tomorrow")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pickup & Collection", style = Typography.titleLarge, fontWeight = FontWeight.Bold, color = TLNavy) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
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
                        onClick = {
                            val updated = initialRequest.copy(
                                requestType = "PICKUP",
                                itemDescription = itemDescription,
                                shopName = pickupLocation,
                                deliveryArea = deliveryArea,
                                itemSize = itemSize,
                                deliveryTiming = pickupTiming,
                                pickupReference = pickupRef.ifBlank { null },
                                deliveryInstructions = instructions.ifBlank { null }
                            )
                            onNextStepClick(updated)
                        },
                        enabled = itemDescription.isNotBlank() && pickupLocation.isNotBlank() && deliveryArea.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TLBlue)
                    ) {
                        Text("Continue to Details", color = Color.White, fontWeight = FontWeight.Bold)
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
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = TLPaleTeal)
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocalShipping, contentDescription = null, tint = TLTeal)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Item Pickup & Collection", style = Typography.titleSmall, fontWeight = FontWeight.Bold, color = TLNavy)
                        Text("For collecting paid orders, documents, or repaired items.", style = Typography.bodySmall, color = TLTeal)
                    }
                }
            }

            OutlinedTextField(
                value = itemDescription,
                onValueChange = { itemDescription = it },
                label = { Text("What item needs collection? *") },
                placeholder = { Text("e.g. Repaired laptop from Tech Service / Documents from office") },
                modifier = Modifier.fillMaxWidth()
            )

            // Pickup Location Picker (Mandatory)
            OutlinedTextField(
                value = pickupLocation,
                onValueChange = { pickupLocation = it },
                label = { Text("Pickup Location / Store *") },
                placeholder = { Text("Tap location icon to select on map") },
                trailingIcon = {
                    IconButton(onClick = { onPickLocation("PICKUP_LOCATION") }) {
                        Icon(Icons.Default.Place, contentDescription = "Pick", tint = TLBlue)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            // Delivery Location Picker (Mandatory)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = deliveryArea,
                    onValueChange = { deliveryArea = it },
                    label = { Text("Delivery Address / Destination *") },
                    placeholder = { Text("Tap location icon to select on map") },
                    trailingIcon = {
                        IconButton(onClick = { onPickLocation("DELIVERY_LOCATION") }) {
                            Icon(Icons.Default.NearMe, contentDescription = "Pick", tint = TLGreen)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            deliveryArea = "Current Location (GPS Pin)"
                        },
                        modifier = Modifier.weight(1f).height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, tint = TLGreen, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Current Location", fontSize = 11.sp, color = TLGreen, fontWeight = FontWeight.Bold)
                    }

                    if (defaultSavedAddress.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                deliveryArea = defaultSavedAddress
                            },
                            modifier = Modifier.weight(1f).height(36.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Icon(Icons.Default.Home, contentDescription = null, tint = TLBlue, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Use Saved Address", fontSize = 11.sp, color = TLBlue, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Text("Item Size", style = Typography.titleSmall, fontWeight = FontWeight.Bold, color = TLNavy)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                sizes.forEach { sz ->
                    FilterChip(
                        selected = itemSize == sz,
                        onClick = { itemSize = sz },
                        label = { Text(sz, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text("Preferred Pickup Timing", style = Typography.titleSmall, fontWeight = FontWeight.Bold, color = TLNavy)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                timings.forEach { tm ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { pickupTiming = tm }
                    ) {
                        RadioButton(selected = pickupTiming == tm, onClick = { pickupTiming = tm })
                        Text(tm, style = Typography.bodyMedium)
                    }
                }
            }

            OutlinedTextField(
                value = pickupRef,
                onValueChange = { pickupRef = it },
                label = { Text("Order / Collection Reference Code (Secure)") },
                placeholder = { Text("Shared ONLY with accepted helper") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = { Text("Additional Pickup Instructions") },
                placeholder = { Text("e.g. Ask for Mohamed at counter 3") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
        }
    }
}
