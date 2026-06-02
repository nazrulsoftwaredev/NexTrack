package com.nazrul.nextrack.features.items

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Item
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.ui.components.textField.AppTextField

enum class ItemSortMode(val label: String) {
    NAME("Name"), PRICE_HIGH("Price ↓"), PRICE_LOW("Price ↑"), RECENT("Recent"), CATEGORY("Category")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ItemsScreen(viewModel: ItemsViewModel = hiltViewModel()) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val items by viewModel.items.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    var showAddSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<Item?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var itemToDelete by remember { mutableStateOf<Item?>(null) }
    var sortMode by remember { mutableStateOf(ItemSortMode.RECENT) }
    var selectedItems by remember { mutableStateOf(setOf<Long>()) }
    var showContent by remember { mutableStateOf(false) }

    val isSelectionMode = selectedItems.isNotEmpty()
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

    LaunchedEffect(Unit) { showContent = true }

    val filteredItems = remember(items, searchQuery, sortMode) {
        val filtered = if (searchQuery.isBlank()) items
        else items.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.category.contains(searchQuery, ignoreCase = true)
        }
        when (sortMode) {
            ItemSortMode.NAME -> filtered.sortedBy { it.name.lowercase() }
            ItemSortMode.PRICE_HIGH -> filtered.sortedByDescending { it.price }
            ItemSortMode.PRICE_LOW -> filtered.sortedBy { it.price }
            ItemSortMode.RECENT -> filtered.sortedByDescending { it.createdAt }
            ItemSortMode.CATEGORY -> filtered.sortedBy { it.category.ifBlank { "zzz" } }
        }
    }

    val groupedItems = remember(filteredItems, sortMode) {
        if (sortMode == ItemSortMode.CATEGORY) {
            filteredItems.groupBy { it.category.ifBlank { "General" } }
                .toSortedMap(compareBy { if (it == "General") "zzz" else it })
        } else null
    }

    val totalValue = remember(items) { items.sumOf { it.price } }
    val categoryCount = remember(items) { items.map { it.category.ifBlank { "General" } }.distinct().size }

    Box(Modifier.fillMaxSize().background(colors.background)) {
        Column(Modifier.fillMaxSize()) {
            // Bulk action bar
            if (isSelectionMode) {
                Surface(
                    color = colors.primaryVariant.copy(alpha = 0.15f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.statusBarsPadding().padding(horizontal = spacing.xl, vertical = spacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { selectedItems = emptySet() }) {
                            Icon(Icons.Default.Close, "Clear", tint = colors.textPrimary)
                        }
                        Text("${selectedItems.size} selected", color = colors.textPrimary, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { selectedItems = items.map { it.id }.toSet() }) {
                            Text("All", color = colors.primary)
                        }
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            itemToDelete = Item(id = -1, name = "${selectedItems.size} items", price = 0.0)
                        }) {
                            Icon(Icons.Default.Delete, "Delete selected", tint = colors.error)
                        }
                    }
                }
            }

            // Stats row
            if (!isSelectionMode && items.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = spacing.xl, vertical = spacing.md),
                    horizontalArrangement = Arrangement.spacedBy(spacing.md)
                ) {
                    MiniStat(label = "Items", value = "${items.size}", icon = Icons.Default.Inventory2, color = colors.primary, modifier = Modifier.weight(1f))
                    MiniStat(label = "Value", value = "৳${String.format("%,.0f", totalValue)}", icon = Icons.Default.Sell, color = colors.success, modifier = Modifier.weight(1f))
                    MiniStat(label = "Categories", value = "$categoryCount", icon = Icons.Default.Category, color = colors.accent, modifier = Modifier.weight(1f))
                }
            }

            // Search
            if (!isSelectionMode) {
                AppSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search items...",
                    modifier = Modifier.padding(horizontal = spacing.xl, vertical = spacing.sm)
                )
            }

            // Sort
            if (!isSelectionMode) {
                Column {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = spacing.xl),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        items(ItemSortMode.entries) { mode ->
                            FilterChip(
                                selected = sortMode == mode,
                                onClick = { sortMode = mode },
                                label = { Text(mode.label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colors.surface,
                                    selectedContainerColor = colors.primary.copy(alpha = 0.12f),
                                    labelColor = colors.textSecondary,
                                    selectedLabelColor = colors.primary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = sortMode == mode,
                                    borderColor = colors.border,
                                    selectedBorderColor = colors.primary
                                )
                            )
                        }
                    }
                    Spacer(Modifier.height(spacing.md))
                }
            }

            // Content
            if (items.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Inventory2, null, tint = colors.border, modifier = Modifier.size(64.dp))
                        Spacer(Modifier.height(spacing.lg))
                        Text("No items yet", color = colors.textSecondary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text("Create presets for quick transaction entry", color = colors.textMuted, fontSize = 13.sp)
                        Spacer(Modifier.height(spacing.xxl))
                        AppButton(text = "Add First Item", onClick = { showAddSheet = true })
                    }
                }
            } else if (filteredItems.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.SearchOff, null, tint = colors.textMuted, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(spacing.md))
                        Text("No results for \"$searchQuery\"", color = colors.textSecondary, fontSize = 15.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    state = listState,
                    contentPadding = PaddingValues(start = spacing.xl, end = spacing.xl, bottom = 100.dp, top = spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    if (groupedItems != null) {
                        groupedItems.forEach { (category, categoryItems) ->
                            stickyHeader(key = "header_$category") {
                                CategoryHeader(category = category, count = categoryItems.size)
                            }
                            items(categoryItems, key = { it.id }) { item ->
                                SwipeToDismissItem(
                                    onDismiss = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.deleteItem(item)
                                    },
                                    modifier = Modifier
                                ) {
                                    ItemCard(
                                        item = item,
                                        isSelected = item.id in selectedItems,
                                        isSelectionMode = isSelectionMode,
                                        onTap = {
                                            if (isSelectionMode) {
                                                selectedItems = if (item.id in selectedItems) selectedItems - item.id else selectedItems + item.id
                                            } else {
                                                editingItem = item
                                            }
                                        },
                                        onLongPress = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            selectedItems = selectedItems + item.id
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredItems, key = { it.id }) { item ->
                            SwipeToDismissItem(
                                onDismiss = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.deleteItem(item)
                                },
                                modifier = Modifier
                            ) {
                                ItemCard(
                                    item = item,
                                    isSelected = item.id in selectedItems,
                                    isSelectionMode = isSelectionMode,
                                    onTap = {
                                        if (isSelectionMode) {
                                            selectedItems = if (item.id in selectedItems) selectedItems - item.id else selectedItems + item.id
                                        } else {
                                            editingItem = item
                                        }
                                    },
                                    onLongPress = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        selectedItems = selectedItems + item.id
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // FAB
        Box(modifier = Modifier.align(Alignment.BottomEnd).padding(end = spacing.lg, bottom = 96.dp)) {
            com.nazrul.nextrack.core.ui.components.AppFAB(
                onClick = { showAddSheet = true },
                icon = Icons.Default.Add,
                label = "Add Item"
            )
        }
    }

    // Delete confirmation
    if (itemToDelete != null) {
        DeleteConfirmDialog(
            title = if (itemToDelete?.id == -1L) "Delete ${selectedItems.size} Items?" else "Delete Item?",
            message = if (itemToDelete?.id == -1L) "This will permanently delete all selected items."
            else "Are you sure you want to delete '${itemToDelete?.name}'?",
            onConfirm = {
                if (itemToDelete?.id == -1L) {
                    items.filter { it.id in selectedItems }.forEach { viewModel.deleteItem(it) }
                    selectedItems = emptySet()
                } else {
                    itemToDelete?.let { viewModel.deleteItem(it) }
                }
                itemToDelete = null
            },
            onDismiss = { itemToDelete = null }
        )
    }

    // Edit sheet
    editingItem?.let { item ->
        EditItemSheet(
            item = item,
            onDismiss = { editingItem = null },
            onSave = { name, price, category ->
                viewModel.updateItem(item.copy(name = name, price = price, category = category))
                editingItem = null
            },
            onDelete = { itemToDelete = item; editingItem = null }
        )
    }

    if (showAddSheet) {
        AddItemSheet(onDismiss = { showAddSheet = false }, onAdd = { name, price, category ->
            viewModel.addItem(name, price, category)
            showAddSheet = false
        })
    }

    DisposableEffect(Unit) {
        ItemsScreenState.onAddClick = { showAddSheet = true }
        onDispose { ItemsScreenState.onAddClick = null }
    }
}

object ItemsScreenState {
    var onAddClick: (() -> Unit)? = null
}

@Composable
private fun MiniStat(
    label: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        shape = RoundedCornerShape(radius.lg),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.15f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.textSecondary
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(color.copy(alpha = 0.12f), RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = color,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
        }
    }
}

@Composable
private fun CategoryHeader(category: String, count: Int) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Row(
        modifier = Modifier.fillMaxWidth().background(colors.background).padding(vertical = spacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(category, color = colors.primary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
        Text("$count", color = colors.textMuted, fontSize = 12.sp)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ItemCard(item: Item, isSelected: Boolean, isSelectionMode: Boolean, onTap: () -> Unit, onLongPress: () -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val borderColor = if (isSelected) colors.primary.copy(alpha = 0.5f) else colors.border
    val bgColor = if (isSelected) colors.primary.copy(alpha = 0.06f) else colors.card

    Surface(
        shape = RoundedCornerShape(radius.lg),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onTap, onLongClick = onLongPress)
    ) {
        Row(Modifier.padding(spacing.lg), verticalAlignment = Alignment.CenterVertically) {
            if (isSelectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onTap() },
                    colors = CheckboxDefaults.colors(checkedColor = colors.primary, uncheckedColor = colors.textMuted)
                )
                Spacer(Modifier.width(spacing.sm))
            }

            Box(
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(radius.md))
                    .background(colors.primary.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Text(item.name.firstOrNull()?.uppercase() ?: "?", color = colors.primary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {
                Text(item.name, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1)
                if (item.category.isNotBlank()) {
                    Text(item.category, color = colors.textMuted, fontSize = 12.sp)
                }
            }

            Text("৳${String.format("%,.0f", item.price)}", color = colors.success, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddItemSheet(onDismiss: () -> Unit, onAdd: (String, Double, String) -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(spacing.xxl), verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
            Text("New Item", fontSize = 20.sp, fontWeight = FontWeight.Black, color = colors.textPrimary)
            Text("Create a preset for quick transaction entry", fontSize = 13.sp, color = colors.textMuted)

            AppTextField(
                value = name, onValueChange = { name = it },
                label = "Name", placeholder = "e.g. Broadband Bill",
                modifier = Modifier.fillMaxWidth()
            )
            AppTextField(
                value = price, onValueChange = { price = it },
                label = "Price (৳)",
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            AppTextField(
                value = category, onValueChange = { category = it },
                label = "Category", placeholder = "e.g. Utility",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(spacing.xs))
            AppButton(
                text = "Save Item", onClick = { price.toDoubleOrNull()?.let { onAdd(name, it, category) } },
                modifier = Modifier.fillMaxWidth(), enabled = name.isNotBlank() && price.toDoubleOrNull() != null
            )
            Spacer(Modifier.height(spacing.lg))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditItemSheet(item: Item, onDismiss: () -> Unit, onSave: (String, Double, String) -> Unit, onDelete: () -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    var name by remember { mutableStateOf(item.name) }
    var price by remember { mutableStateOf(item.price.toString()) }
    var category by remember { mutableStateOf(item.category) }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(spacing.xxl), verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Edit Item", fontSize = 20.sp, fontWeight = FontWeight.Black, color = colors.textPrimary)
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, "Delete", tint = colors.error) }
            }

            AppTextField(
                value = name, onValueChange = { name = it },
                label = "Name",
                modifier = Modifier.fillMaxWidth()
            )
            AppTextField(
                value = price, onValueChange = { price = it },
                label = "Price (৳)",
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            AppTextField(
                value = category, onValueChange = { category = it },
                label = "Category",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(spacing.xs))
            AppButton(
                text = "Update", onClick = { price.toDoubleOrNull()?.let { onSave(name, it, category) } },
                modifier = Modifier.fillMaxWidth(), enabled = name.isNotBlank() && price.toDoubleOrNull() != null
            )
            Spacer(Modifier.height(spacing.lg))
        }
    }
}
