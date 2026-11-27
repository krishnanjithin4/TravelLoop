package com.example.travelloop.ui.screens.shoploop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.example.travelloop.domain.model.SavedShoppingList
import com.example.travelloop.domain.model.ShoppingRequestItem
import com.example.travelloop.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingListBuilderScreen(
    items: List<ShoppingRequestItem>,
    savedLists: List<SavedShoppingList>,
    onItemsChange: (List<ShoppingRequestItem>) -> Unit,
    onSaveListAsTemplate: (String, List<ShoppingRequestItem>) -> Unit,
    onNextStepClick: () -> Unit,
    onNavigateBack: () -> Unit
) {
    var showAddItemDialog by remember { mutableStateOf(false) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var showSavedListsSheet by remember { mutableStateOf(false) }
    var editingIndex by remember { mutableIntStateOf(-1) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Build Shopping List", style = Typography.titleLarge, fontWeight = FontWeight.Bold, color = TLNavy) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TLNavy)
                    }
                },
                actions = {
                    if (savedLists.isNotEmpty()) {
                        TextButton(onClick = { showSavedListsSheet = true }) {
                            Icon(Icons.Default.Bookmark, contentDescription = null, tint = TLBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Saved Lists", color = TLBlue, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = TLWhite)
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 8.dp,
                color = TLWhite
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (items.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showSaveTemplateDialog = true },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, TLBlue)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, tint = TLBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save List", color = TLBlue, fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = onNextStepClick,
                        enabled = items.isNotEmpty(),
                        modifier = Modifier.weight(1.5f).height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TLBlue)
                    ) {
                        Text("Continue (${items.size} items)", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        containerColor = TLMist
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = TLPaleBlue)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = TLBlue)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Add your requested items", style = Typography.titleSmall, fontWeight = FontWeight.Bold, color = TLNavy)
                            Text("Specify quantity, brand preferences, or price limits.", style = Typography.bodySmall, color = TLBlue)
                        }
                    }
                }
            }

            if (items.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.AddShoppingCart, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(56.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Your shopping list is empty", style = Typography.titleMedium, color = TLNavy, fontWeight = FontWeight.Bold)
                            Text("Tap '+ Add Item' below to add items.", style = Typography.bodySmall, color = TLMutedText)
                        }
                    }
                }
            } else {
                itemsIndexed(items) { index, item ->
                    ShoppingListItemRow(
                        item = item,
                        onEdit = {
                            editingIndex = index
                            showAddItemDialog = true
                        },
                        onDelete = {
                            val newList = items.toMutableList()
                            newList.removeAt(index)
                            onItemsChange(newList)
                        },
                        onDuplicate = {
                            val newList = items.toMutableList()
                            newList.add(index + 1, item.copy(id = null))
                            onItemsChange(newList)
                        }
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        editingIndex = -1
                        showAddItemDialog = true
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TLTeal)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Item", fontWeight = FontWeight.Bold, color = Color.White, style = Typography.titleMedium)
                }
            }
        }

        // Add/Edit Item Dialog
        if (showAddItemDialog) {
            val currentItem = if (editingIndex in items.indices) items[editingIndex] else null
            AddItemDialog(
                initialItem = currentItem,
                onDismiss = { showAddItemDialog = false },
                onConfirm = { newItem ->
                    val newList = items.toMutableList()
                    if (editingIndex in items.indices) {
                        newList[editingIndex] = newItem
                    } else {
                        newList.add(newItem)
                    }
                    onItemsChange(newList)
                    showAddItemDialog = false
                }
            )
        }

        // Save Template Dialog
        if (showSaveTemplateDialog) {
            SaveTemplateDialog(
                onDismiss = { showSaveTemplateDialog = false },
                onConfirm = { title ->
                    onSaveListAsTemplate(title, items)
                    showSaveTemplateDialog = false
                }
            )
        }

        // Saved Lists Sheet
        if (showSavedListsSheet) {
            ModalBottomSheet(
                onDismissRequest = { showSavedListsSheet = false },
                containerColor = TLWhite,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp).fillMaxWidth()) {
                    Text("Your Saved Lists", style = Typography.titleLarge, fontWeight = FontWeight.Bold, color = TLNavy)
                    Spacer(modifier = Modifier.height(16.dp))

                    savedLists.forEach { savedList ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    val mappedItems = savedList.items.map {
                                        ShoppingRequestItem(
                                            name = it.name,
                                            quantity = it.quantity,
                                            unit = it.unit,
                                            category = it.category,
                                            brand = it.brand,
                                            estimatedPrice = it.estimatedPrice,
                                            instructions = it.instructions,
                                            substitutionPreference = it.substitutionPreference
                                        )
                                    }
                                    onItemsChange(mappedItems)
                                    showSavedListsSheet = false
                                },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = TLMist)
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.FormatListBulleted, contentDescription = null, tint = TLBlue)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(savedList.title, style = Typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("${savedList.items.size} items", style = Typography.bodySmall, color = TLMutedText)
                                }
                                Text("Use", color = TLBlue, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShoppingListItemRow(
    item: ShoppingRequestItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = TLWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, TLDivider)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = CircleShape,
                    color = TLPaleBlue
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(item.quantity, color = TLBlue, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, style = Typography.titleMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(color = TLMist, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = item.category,
                                style = Typography.labelSmall,
                                color = TLMutedText,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (!item.brand.isNullOrBlank()) {
                            Text(
                                text = "• ${item.brand}",
                                style = Typography.bodySmall,
                                color = TLMutedText,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                if (item.estimatedPrice != null) {
                    Text(
                        text = "${item.estimatedPrice} OMR",
                        style = Typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TLTeal
                    )
                }

                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = TLBlue, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = TLError, modifier = Modifier.size(20.dp))
                }
            }

            if (!item.instructions.isNullOrBlank() || !item.substitutionPreference.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = TLDivider)
                Spacer(modifier = Modifier.height(8.dp))
                if (!item.substitutionPreference.isNullOrBlank()) {
                    Text("Substitution: ${item.substitutionPreference}", style = Typography.bodySmall, color = TLBlue, fontWeight = FontWeight.Bold)
                }
                if (!item.instructions.isNullOrBlank()) {
                    Text("Note: \"${item.instructions}\"", style = Typography.bodySmall, color = TLMutedText)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddItemDialog(
    initialItem: ShoppingRequestItem?,
    onDismiss: () -> Unit,
    onConfirm: (ShoppingRequestItem) -> Unit
) {
    var name by remember { mutableStateOf(initialItem?.name ?: "") }
    var quantity by remember { mutableStateOf(initialItem?.quantity ?: "1") }
    var unit by remember { mutableStateOf(initialItem?.unit ?: "pcs") }
    var category by remember { mutableStateOf(initialItem?.category ?: "Groceries") }
    var brand by remember { mutableStateOf(initialItem?.brand ?: "") }
    var price by remember { mutableStateOf(initialItem?.estimatedPrice?.toString() ?: "") }
    var instructions by remember { mutableStateOf(initialItem?.instructions ?: "") }
    var subPref by remember { mutableStateOf(initialItem?.substitutionPreference ?: "Ask before substituting") }

    val categories = listOf("Groceries", "Household", "Personal care", "Electronics", "Auto parts", "Other")
    val subPrefs = listOf("Exact item only", "Ask before substituting", "Any equivalent item allowed")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialItem == null) "Add Item" else "Edit Item", style = Typography.titleLarge, fontWeight = FontWeight.Bold, color = TLNavy) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name *") },
                    placeholder = { Text("e.g. Fresh Milk") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { quantity = it },
                        label = { Text("Quantity") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        placeholder = { Text("kg / pcs / Litre") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text("Brand (Optional)") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text("Est. Price") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Category", style = Typography.labelMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.take(3).forEach { cat ->
                        val isSelected = category == cat
                        Surface(
                            selected = isSelected,
                            onClick = { category = cat },
                            modifier = Modifier.height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) TLBlue else TLWhite,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) TLBlue else Color(0xFFD1D5DB)
                            ),
                            shadowElevation = if (isSelected) 2.dp else 0.dp
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cat,
                                    color = if (isSelected) Color.White else TLNavy,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Text("Substitution Preference", style = Typography.labelMedium, fontWeight = FontWeight.Bold, color = TLNavy)
                subPrefs.forEach { pref ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { subPref = pref }
                    ) {
                        RadioButton(selected = subPref == pref, onClick = { subPref = pref })
                        Text(pref, style = Typography.bodySmall, color = TLNavy)
                    }
                }

                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Instructions / Notes") },
                    placeholder = { Text("e.g. expiry date after next week") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(
                            ShoppingRequestItem(
                                id = initialItem?.id,
                                name = name,
                                quantity = quantity,
                                unit = unit,
                                category = category,
                                brand = brand.ifBlank { null },
                                estimatedPrice = price.toDoubleOrNull(),
                                instructions = instructions.ifBlank { null },
                                substitutionPreference = subPref
                            )
                        )
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TLBlue,
                    contentColor = Color.White
                )
            ) {
                Text("Save Item", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TLNavy, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
fun SaveTemplateDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Shopping List", color = TLNavy, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Enter a name for this list template to reuse it anytime.", color = TLNavy)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("List Name") },
                    placeholder = { Text("e.g. Weekly Groceries") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank()) onConfirm(title) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TLBlue,
                    contentColor = Color.White
                )
            ) {
                Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TLNavy, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
