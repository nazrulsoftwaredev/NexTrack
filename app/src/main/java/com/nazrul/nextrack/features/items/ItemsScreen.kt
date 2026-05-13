package com.nazrul.nextrack.features.items

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Item
import com.nazrul.nextrack.core.ui.components.AppBottomSheet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.PremiumSearchInput
import com.nazrul.nextrack.core.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ItemsScreen(viewModel: ItemsViewModel = hiltViewModel()) {
    val items by viewModel.items.collectAsState()
    val haptic = LocalHapticFeedback.current
    var showAddSheet by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var itemToDelete by remember { mutableStateOf<Item?>(null) }

    val filteredItems = remember(items, searchQuery) {
        if (searchQuery.isBlank()) items
        else items.filter { 
            it.name.contains(searchQuery, ignoreCase = true) || 
            it.category.contains(searchQuery, ignoreCase = true) 
        }
    }

    val groupedItems = remember(filteredItems) {
        filteredItems.groupBy { it.category.ifBlank { "General" } }
            .toSortedMap(compareBy { if (it == "General") "" else it })
    }

    Box(Modifier.fillMaxSize().background(NexTheme.colors.background)) {
        Column(Modifier.fillMaxSize()) {
            // Search Bar
            PremiumSearchInput(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "Search items or categories...",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                brandColor = NexTheme.colors.primary
            )

            if (items.isEmpty()) {
                Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Inventory2, null, tint = Neutral500, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No items yet", color = Neutral400, fontSize = 16.sp)
                    Text("Tap + to add items for quick tracking", color = Neutral500, fontSize = 13.sp)
                }
            } else if (filteredItems.isEmpty()) {
                Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Search, null, tint = Neutral500, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No results found", color = Neutral400, fontSize = 16.sp)
                    Text("Try a different search term", color = Neutral500, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 100.dp)
                ) {
                    groupedItems.forEach { (category, categoryItems) ->
                        stickyHeader(key = category) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(NexTheme.colors.background)
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = category,
                                    color = NexTheme.colors.primary,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }
                        }

                        items(categoryItems, key = { it.id }) { item ->
                            ItemCard(
                                item = item, 
                                onDelete = { 
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    itemToDelete = item 
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Deletion Confirmation Dialog
    if (itemToDelete != null) {
        com.nazrul.nextrack.core.ui.components.DeleteConfirmDialog(
            title = "Delete Item?",
            message = "Are you sure you want to delete '${itemToDelete?.name}'? This action cannot be undone.",
            onConfirm = { itemToDelete?.let { viewModel.deleteItem(it) }; itemToDelete = null },
            onDismiss = { itemToDelete = null }
        )
    }

    if (showAddSheet) {
        AddItemSheet(onDismiss = { showAddSheet = false }, onAdd = { name, price, category ->
            viewModel.addItem(name, price, category)
            showAddSheet = false
        })
    }

    // Expose the showAddSheet trigger for the nav bar + button
    DisposableEffect(Unit) {
        ItemsScreenState.onAddClick = { showAddSheet = true }
        onDispose { ItemsScreenState.onAddClick = null }
    }
}

// Simple state holder so the shell can trigger the add modal
object ItemsScreenState {
    var onAddClick: (() -> Unit)? = null
}

@Composable
private fun ItemCard(item: Item, onDelete: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Neutral800.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.03f)),
        modifier = Modifier.fillMaxWidth().animateContentSize()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(NexTheme.colors.primary.copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.name.firstOrNull()?.uppercase() ?: "?",
                    color = NexTheme.colors.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
            
            Spacer(Modifier.width(16.dp))
            
            Column(Modifier.weight(1f)) {
                Text(item.name, color = Neutral100, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (item.category.isNotBlank()) {
                    Text(
                        text = item.category, 
                        color = Neutral400, 
                        fontSize = 12.sp,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            
            Column(horizontalAlignment = Alignment.End) {
                Text("৳${item.price}", color = Success400, fontWeight = FontWeight.Black, fontSize = 16.sp)
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Delete, "Delete", tint = Error400.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddItemSheet(onDismiss: () -> Unit, onAdd: (String, Double, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Create New Preset", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Neutral100)

            OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { Text("Item Name") },
                placeholder = { Text("e.g. Broadband Bill") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary500, unfocusedBorderColor = Neutral600,
                    focusedLabelColor = Primary400, unfocusedLabelColor = Neutral400,
                    cursorColor = Primary500, focusedTextColor = Neutral100, unfocusedTextColor = Neutral200
                )
            )
            OutlinedTextField(
                value = price, onValueChange = { price = it },
                label = { Text("Price") },
                placeholder = { Text("0.00") },
                prefix = { Text("৳ ", color = Neutral400) },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary500, unfocusedBorderColor = Neutral600,
                    focusedLabelColor = Primary400, unfocusedLabelColor = Neutral400,
                    cursorColor = Primary500, focusedTextColor = Neutral100, unfocusedTextColor = Neutral200
                )
            )
            OutlinedTextField(
                value = category, onValueChange = { category = it },
                label = { Text("Category") },
                placeholder = { Text("e.g. Utility, Food") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary500, unfocusedBorderColor = Neutral600,
                    focusedLabelColor = Primary400, unfocusedLabelColor = Neutral400,
                    cursorColor = Primary500, focusedTextColor = Neutral100, unfocusedTextColor = Neutral200
                )
            )

            Spacer(Modifier.height(8.dp))
            AppButton(
                text = "Save Item",
                onClick = { price.toDoubleOrNull()?.let { onAdd(name, it, category) } },
                modifier = Modifier.fillMaxWidth(),
                enabled = name.isNotBlank() && price.toDoubleOrNull() != null
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
