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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.Add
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
fun ItemsScreen(
    onBack: () -> Unit,
    viewModel: ItemsViewModel = hiltViewModel()
) {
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
    var showContent by remember { mutableStateOf(false) }

    var showSortSheet by remember { mutableStateOf(false) }
    var longPressedItem by remember { mutableStateOf<Item?>(null) }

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

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Items",
                subtitle = "${items.size} items",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { showAddSheet = true }) {
                        Icon(Icons.Rounded.Add, "Add Item", tint = colors.primary)
                    }
                }
            )
        },
        floatingActionButton = {
            AppFAB(
                onClick = { showAddSheet = true },
                icon = Icons.Default.Add,
                label = "Add Item"
            )
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .background(colors.background)
        ) {
            Column(Modifier.fillMaxSize()) {
                // Search and Filter inline
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.xl, vertical = spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    AppSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Search items...",
                        modifier = Modifier.weight(1f)
                    )
                    AppFilterButton(
                        onClick = { showSortSheet = true },
                        isActive = sortMode != ItemSortMode.RECENT
                    )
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
                                            onTap = { editingItem = item },
                                            onLongPress = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                longPressedItem = item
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
                                        onTap = { editingItem = item },
                                        onLongPress = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            longPressedItem = item
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Delete confirmation
    if (itemToDelete != null) {
        DeleteConfirmDialog(
            title = "Delete Item?",
            message = "Are you sure you want to delete '${itemToDelete?.name}'?",
            onConfirm = {
                itemToDelete?.let { viewModel.deleteItem(it) }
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

    // Sort sheet modal
    if (showSortSheet) {
        SortBottomSheet(
            currentSort = sortMode,
            onSortSelected = { sortMode = it },
            onDismiss = { showSortSheet = false }
        )
    }

    // Long press action sheet modal
    longPressedItem?.let { item ->
        LongPressActionSheet(
            title = item.name,
            subtitle = if (item.category.isNotBlank()) "${item.category} • ৳${String.format("%,.0f", item.price)}" else "৳${String.format("%,.0f", item.price)}",
            actions = listOf(
                LongPressAction(label = "Edit", icon = Icons.Default.Edit) {
                    editingItem = item
                    longPressedItem = null
                },
                LongPressAction(label = "Delete", icon = Icons.Default.Delete, destructive = true) {
                    itemToDelete = item
                    longPressedItem = null
                }
            ),
            onDismiss = { longPressedItem = null }
        )
    }

    DisposableEffect(Unit) {
        ItemsScreenState.onAddClick = { showAddSheet = true }
        onDispose { ItemsScreenState.onAddClick = null }
    }
}

object ItemsScreenState {
    var onAddClick: (() -> Unit)? = null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SortBottomSheet(
    currentSort: ItemSortMode,
    onSortSelected: (ItemSortMode) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.xxl)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Text(
                "Sort Items",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            Spacer(Modifier.height(spacing.xs))
            ItemSortMode.entries.forEach { mode ->
                val selected = currentSort == mode
                Surface(
                    onClick = {
                        onSortSelected(mode)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(radius.md),
                    color = if (selected) colors.primary.copy(alpha = 0.08f) else Color.Transparent,
                    border = BorderStroke(1.dp, if (selected) colors.primary.copy(alpha = 0.2f) else Color.Transparent)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) colors.primary else colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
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
private fun ItemCard(
    item: Item,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        shape = RoundedCornerShape(radius.lg),
        color = colors.card,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier.fillMaxWidth().combinedClickable(onClick = onTap, onLongClick = onLongPress)
    ) {
        Row(Modifier.padding(spacing.lg), verticalAlignment = Alignment.CenterVertically) {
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
