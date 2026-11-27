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
import com.example.travelloop.ui.util.CountryManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingRequestDetailsScreen(
    initialRequest: ShoppingRequest,
    defaultSavedAddress: String = "",
    onPickLocation: (String) -> Unit, // "SHOP_LOCATION" or "DELIVERY_LOCATION"
    onReviewClick: (ShoppingRequest, saveAsDefault: Boolean) -> Unit,
    onNavigateBack: () -> Unit
) {
    var shopLocation by remember { mutableStateOf(initialRequest.shopName ?: "") }
    var deliveryArea by remember { mutableStateOf((initialRequest.deliveryArea ?: "").ifEmpty { defaultSavedAddress }) }
    var saveAsDefaultAddress by remember { mutableStateOf(false) }
    var deliveryTiming by remember { mutableStateOf(initialRequest.deliveryTiming ?: "As soon as convenient") }
    var budget by remember { mutableStateOf(initialRequest.estimatedBudget?.toString() ?: "") }
    var contribution by remember { mutableStateOf(initialRequest.helperContribution?.toString() ?: "") }
    var instructions by remember { mutableStateOf(initialRequest.deliveryInstructions ?: "") }

    val activeCurrency = CountryManager.activeCountry.currencyCode
    val timings = listOf("As soon as convenient", "Today", "Tomorrow", "Choose date and time")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Where and When", style = Typography.titleLarge, fontWeight = FontWeight.Bold, color = TLNavy) },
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
                                shopName = shopLocation,
                                deliveryArea = deliveryArea,
                                deliveryTiming = deliveryTiming,
                                estimatedBudget = budget.toDoubleOrNull() ?: 0.0,
                                helperContribution = contribution.toDoubleOrNull() ?: 0.0,
                                currency = activeCurrency,
                                countryCode = CountryManager.activeCountry.code,
                                deliveryInstructions = instructions.ifBlank { null }
                            )
                            onReviewClick(updated, saveAsDefaultAddress)
                        },
                        enabled = shopLocation.isNotBlank() && deliveryArea.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TLBlue)
                    ) {
                        Text("Review Request", color = Color.White, fontWeight = FontWeight.Bold)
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
            Text("Shopping & Delivery Location (Mandatory)", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)

            OutlinedTextField(
                value = shopLocation,
                onValueChange = { shopLocation = it },
                label = { Text("Shopping Store / Area *") },
                placeholder = { Text("e.g. Local Hypermarket / Shopping Center") },
                trailingIcon = {
                    IconButton(onClick = { onPickLocation("SHOP_LOCATION") }) {
                        Icon(Icons.Default.Place, contentDescription = "Pick Shop", tint = TLBlue)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = deliveryArea,
                    onValueChange = { deliveryArea = it },
                    label = { Text("Delivery Address & Handover Spot *") },
                    placeholder = { Text("e.g. Building 12, Way 3405, Central District") },
                    trailingIcon = {
                        IconButton(onClick = { onPickLocation("DELIVERY_LOCATION") }) {
                            Icon(Icons.Default.NearMe, contentDescription = "Pick Delivery", tint = TLGreen)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Quick Action Buttons: Use Current Location & Use Saved Default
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

                // Checkbox: Save as Default Address
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { saveAsDefaultAddress = !saveAsDefaultAddress }
                ) {
                    Checkbox(
                        checked = saveAsDefaultAddress,
                        onCheckedChange = { saveAsDefaultAddress = it },
                        colors = CheckboxDefaults.colors(checkedColor = TLBlue)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Save as my Default Delivery Address for future requests", style = Typography.bodySmall, color = TLNavy)
                }
            }

            Text("Delivery Timing", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                timings.forEach { tm ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { deliveryTiming = tm }
                    ) {
                        RadioButton(selected = deliveryTiming == tm, onClick = { deliveryTiming = tm })
                        Text(tm, style = Typography.bodyMedium)
                    }
                }
            }

            Text("Financials ($activeCurrency)", style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)

            OutlinedTextField(
                value = budget,
                onValueChange = { budget = it },
                label = { Text("Estimated Items Cost ($activeCurrency)") },
                placeholder = { Text("e.g. 15.000") },
                prefix = { Text("$activeCurrency ") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = contribution,
                onValueChange = { contribution = it },
                label = { Text("Suggested Helper Fee ($activeCurrency) [Optional]") },
                placeholder = { Text("e.g. 2.000") },
                prefix = { Text("$activeCurrency ") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = { Text("Special Instructions / Notes") },
                placeholder = { Text("e.g. Please call before purchasing substitutions") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
        }
    }
}
