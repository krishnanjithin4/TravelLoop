package com.example.travelloop.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.travelloop.domain.model.SavedPlace
import com.example.travelloop.ui.components.base.TLPrimaryButton
import com.example.travelloop.ui.components.base.TLTopAppBar
import com.example.travelloop.ui.theme.TLBlue
import com.example.travelloop.ui.theme.TLMist
import com.example.travelloop.ui.theme.TLNavy

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritePlacesScreen(
    onNavigateBack: () -> Unit,
    onAddLocation: () -> Unit,
    locationResult: Triple<String, Double, Double>? = null,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val savedPlaces by viewModel.savedPlaces.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var tempResult by remember { mutableStateOf<Triple<String, Double, Double>?>(null) }
    var nickname by remember { mutableStateOf("") }
    
    var placeToDelete by remember { mutableStateOf<SavedPlace?>(null) }

    LaunchedEffect(locationResult) {
        locationResult?.let {
            tempResult = it
            showAddDialog = true
        }
    }

    if (placeToDelete != null) {
        AlertDialog(
            onDismissRequest = { placeToDelete = null },
            title = { Text("Delete favourite place?") },
            text = { Text("Are you sure you want to remove '${placeToDelete!!.nickname}' from your saved places?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        placeToDelete!!.id?.let { viewModel.deleteSavedPlace(it) }
                        placeToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFC42B1C)) // Muted Red
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { placeToDelete = null }) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        )
    }

    if (showAddDialog && tempResult != null) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Save Favourite Place") },
            text = {
                Column {
                    Text(tempResult!!.first, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { nickname = it },
                        label = { Text("Nickname (e.g. Home, Office)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveCurrentLocation(nickname, tempResult!!.first, tempResult!!.second, tempResult!!.third)
                    showAddDialog = false
                    nickname = ""
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TLTopAppBar(
                title = "Favourite Places",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onAddLocation) {
                        Icon(Icons.Default.AddLocationAlt, contentDescription = "Add", tint = TLBlue)
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
            TLPrimaryButton(
                onClick = onAddLocation,
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add New Favourite Place", fontWeight = FontWeight.Bold, color = Color.White)
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text("Your Saved Places", style = MaterialTheme.typography.titleMedium, color = TLNavy)
            Spacer(modifier = Modifier.height(16.dp))
            
            if (savedPlaces.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No saved places yet.", color = Color.Gray)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(savedPlaces) { place ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = androidx.compose.foundation.BorderStroke(1.dp, TLMist)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(40.dp).background(TLBlue.copy(alpha = 0.1f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Favorite, contentDescription = null, tint = TLBlue, modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(place.nickname, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text(place.address, style = MaterialTheme.typography.bodySmall, color = Color.Gray, maxLines = 1)
                                }
                                IconButton(onClick = { placeToDelete = place }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFC42B1C).copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
