package com.example.travelloop.ui.screens.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.travelloop.ui.components.base.TLTopAppBar
import com.example.travelloop.ui.theme.TLBlue
import com.example.travelloop.ui.theme.TLWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageRegionScreen(
    onNavigateBack: () -> Unit
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember(ctx) { ctx.getSharedPreferences("travelloop_prefs", android.content.Context.MODE_PRIVATE) }
    
    var appLanguage by remember {
        mutableStateOf(
            if (com.example.travelloop.ui.util.LanguageManager.currentLanguage == com.example.travelloop.ui.util.AppLanguage.AR) "Arabic — العربية" else "English"
        )
    }
    var region by remember { mutableStateOf(prefs.getString("selected_region", "Oman") ?: "Oman") }
    var currency by remember { mutableStateOf(prefs.getString("selected_currency", "OMR (Rial)") ?: "OMR (Rial)") }
    var dateFormat by remember { mutableStateOf(prefs.getString("selected_date_format", "DD/MM/YYYY") ?: "DD/MM/YYYY") }
    
    Scaffold(
        topBar = {
            TLTopAppBar(
                title = "Language & Region",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            val selectedAppLang = if (appLanguage.startsWith("Arabic")) com.example.travelloop.ui.util.AppLanguage.AR else com.example.travelloop.ui.util.AppLanguage.EN
                            com.example.travelloop.ui.util.LanguageManager.setLanguage(ctx, selectedAppLang)
                            
                            prefs.edit()
                                .putString("selected_region", region)
                                .putString("selected_currency", currency)
                                .putString("selected_date_format", dateFormat)
                                .apply()
                                
                            android.widget.Toast.makeText(ctx, "Settings saved successfully!", android.widget.Toast.LENGTH_SHORT).show()
                            onNavigateBack()
                        }
                    ) {
                        Text("Save", color = TLBlue, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item {
                SettingsSection(title = "System & Localization") {
                    SettingsDropdown(
                        label = "Application Language",
                        selected = appLanguage,
                        options = listOf("English", "Arabic — العربية"),
                        onSelect = {
                            appLanguage = it
                            val selectedAppLang = if (it.startsWith("Arabic")) com.example.travelloop.ui.util.AppLanguage.AR else com.example.travelloop.ui.util.AppLanguage.EN
                            com.example.travelloop.ui.util.LanguageManager.setLanguage(ctx, selectedAppLang)
                        }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    SettingsDropdown(
                        label = "Region / Country",
                        selected = region,
                        options = listOf("Oman", "United Arab Emirates", "Saudi Arabia", "Qatar", "Kuwait", "Bahrain", "India"),
                        onSelect = { selectedRegion ->
                            region = selectedRegion
                            val country = com.example.travelloop.domain.model.CountryRegistry.findByName(selectedRegion)
                            com.example.travelloop.ui.util.CountryManager.setCountry(ctx, country)
                            currency = "${country.currencyCode} (${country.currencySymbol})"
                        }
                    )
                }
            }

            item {
                SettingsSection(title = "Format & Currency Units") {
                    SettingsDropdown(
                        label = "Currency",
                        selected = currency,
                        options = listOf("OMR (Rial)", "AED (Dirham)", "SAR (Riyal)", "QAR (Riyal)", "KWD (Dinar)", "BHD (Dinar)", "INR (₹)", "USD ($)"),
                        onSelect = { currency = it }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    SettingsDropdown(
                        label = "Date Format",
                        selected = dateFormat,
                        options = listOf("DD/MM/YYYY", "MM/DD/YYYY", "YYYY-MM-DD"),
                        onSelect = { dateFormat = it }
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDropdown(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(),
            shape = RoundedCornerShape(12.dp),
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { selectionOption ->
                DropdownMenuItem(
                    text = { Text(selectionOption) },
                    onClick = {
                        onSelect(selectionOption)
                        expanded = false
                    },
                    trailingIcon = if (selectionOption == selected) {
                        { Icon(Icons.Default.Check, contentDescription = null, tint = TLBlue) }
                    } else null
                )
            }
        }
    }
}
