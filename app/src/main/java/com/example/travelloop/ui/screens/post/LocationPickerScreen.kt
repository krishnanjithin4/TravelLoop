package com.example.travelloop.ui.screens.post

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.travelloop.ui.components.base.TLPrimaryButton
import com.example.travelloop.ui.theme.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerScreen(
    title: String,
    initialLatLng: LatLng? = null,
    onLocationSelected: (address: String, lat: Double, lng: Double) -> Unit,
    onBack: () -> Unit,
    viewModel: LocationPickerViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val activeCountryCode = com.example.travelloop.ui.util.CountryManager.activeCountry.code
    val defaultCountryLatLng = remember(activeCountryCode) {
        when (activeCountryCode) {
            "AE" -> LatLng(25.2048, 55.2708) // Dubai
            "SA" -> LatLng(24.7136, 46.6753) // Riyadh
            "QA" -> LatLng(25.2854, 51.5310) // Doha
            "KW" -> LatLng(29.3759, 47.9774) // Kuwait City
            "BH" -> LatLng(26.2285, 50.5860) // Manama
            "IN" -> LatLng(28.6139, 77.2090) // New Delhi
            else -> LatLng(23.5859, 58.4059) // Muscat
        }
    }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(initialLatLng ?: defaultCountryLatLng, 13f)
    }

    LaunchedEffect(initialLatLng) {
        if (initialLatLng != null) {
            viewModel.onMapMoved(initialLatLng)
        }
    }

    var locationPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    // Permission handling
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.values.all { it }
        if (granted) {
            locationPermissionGranted = true
            viewModel.useCurrentLocation()
        }
    }

    // Camera movement detection for reverse geocoding
    LaunchedEffect(cameraPositionState.isMoving) {
        if (!cameraPositionState.isMoving) {
            viewModel.onMapMoved(cameraPositionState.position.target)
        }
    }

    // Handle updates from ViewModel to camera (only for initial load or suggestions)
    LaunchedEffect(state.selectedLatLng) {
        val latLng = state.selectedLatLng
        if (latLng != null && !cameraPositionState.isMoving) {
            // Check if we are far from the target to avoid small jitters resetting zoom
            val distance = FloatArray(1)
            android.location.Location.distanceBetween(
                cameraPositionState.position.target.latitude,
                cameraPositionState.position.target.longitude,
                latLng.latitude,
                latLng.longitude,
                distance
            )
            if (distance[0] > 10) { // 10 meters threshold
                cameraPositionState.animate(
                    com.google.android.gms.maps.CameraUpdateFactory.newLatLngZoom(latLng, 15f)
                )
            }
        }
    }

    Scaffold(
        containerColor = TLWhite
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Full screen Map
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false),
                properties = MapProperties(isMyLocationEnabled = locationPermissionGranted)
            )

            // Fixed Center Pin
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = TLBlue,
                    modifier = Modifier.size(44.dp).offset(y = (-22).dp)
                )
            }

            // Top Search & Header
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .fillMaxWidth()
                    .padding(16.dp)
                    .zIndex(2f)
            ) {
                Surface(
                    color = TLWhite,
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        TextField(
                            value = state.searchQuery,
                            onValueChange = { viewModel.onSearchQueryChange(it) },
                            placeholder = { Text(if (title.isNotBlank()) title else "Search location...") },
                            modifier = Modifier.weight(1f),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            singleLine = true
                        )
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    }
                }

                // Suggestions Panel
                AnimatedVisibility(
                    visible = state.suggestions.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = TLWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                    ) {
                        LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                            items(state.suggestions) { suggestion ->
                                ListItem(
                                    headlineContent = { Text(suggestion.getPrimaryText(null).toString(), fontWeight = FontWeight.Bold) },
                                    supportingContent = { Text(suggestion.getSecondaryText(null).toString(), style = Typography.bodySmall) },
                                    leadingContent = { Icon(Icons.Default.Place, contentDescription = null, tint = TLBlue.copy(alpha = 0.6f)) },
                                    modifier = Modifier.clickable {
                                        viewModel.onSuggestionSelected(suggestion)
                                    }
                                )
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = TLMist)
                            }
                        }
                    }
                }
            }

            // My Location Button
            FloatingActionButton(
                onClick = {
                    if (locationPermissionGranted) {
                        viewModel.useCurrentLocation()
                    } else {
                        permissionLauncher.launch(
                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                        )
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 200.dp, end = 16.dp),
                containerColor = TLWhite,
                contentColor = TLBlue,
                shape = CircleShape,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp)
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "My Location")
            }

            // Bottom Address Sheet
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = TLWhite,
                shadowElevation = 24.dp
            ) {
                Column(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(24.dp)
                        .fillMaxWidth()
                ) {
                    Text(text = "Selected Location", style = Typography.labelLarge, color = TLBlue)
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(TLMist, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Place, contentDescription = null, tint = TLNavy, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            if (state.isLoadingAddress) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp), color = TLBlue, trackColor = TLPaleBlue)
                            } else {
                                val addressParts = state.selectedAddress.split(",")
                                Text(
                                    text = if (state.selectedAddress.isNotEmpty()) addressParts.first().trim() else "Pin location on map",
                                    style = Typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                if (addressParts.size > 1) {
                                    Text(
                                        text = addressParts.drop(1).joinToString(",").trim(),
                                        color = TLMutedText,
                                        style = Typography.bodySmall,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    TLPrimaryButton(
                        onClick = {
                            state.selectedLatLng?.let {
                                onLocationSelected(state.selectedAddress, it.latitude, it.longitude)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        enabled = !state.isLoadingAddress && state.selectedLatLng != null
                    ) {
                        Text("Confirm Location", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Loading indicator for locating
            if (state.isLocating) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White)
                }
            }
        }
    }
}
