package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DiningTable
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.data.model.OrderType
import com.example.i18n.UiStrings
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.ItemEditorDialog
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.KadaiPillSearchBar
import com.example.ui.components.KadaiSegmentedTabs
import com.example.ui.components.QuantityStepper
import com.example.ui.components.SegmentedTabOption
import com.example.ui.theme.AppIcons
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.Chilli
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceWhite
import com.example.util.BusinessDayUtils

@Composable
internal fun MenuSettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var catInput by remember { mutableStateOf("") }
    var catError by remember { mutableStateOf<String?>(null) }
    var editingCategory by remember { mutableStateOf<MenuCategory?>(null) }
    var renameCatText by remember { mutableStateOf("") }

    var searchQuery by remember { mutableStateOf("") }
    var showItemDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<MenuItem?>(null) }

    val menuTabOptions = remember(strings) {
        listOf(
            SegmentedTabOption(strings.itemsTab, "menu_tab_items"),
            SegmentedTabOption(strings.categoriesTab, "menu_tab_categories")
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        KadaiSegmentedTabs(
            options = menuTabOptions,
            selectedIndex = tabIndex,
            onSelect = { tabIndex = it },
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp)
        )

        if (tabIndex == 0) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KadaiPillSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = strings.searchMenuHint,
                        clearDescription = strings.clearSearchDesc,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            editingItem = null
                            showItemDialog = true
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.add)
                    }
                }

                val groupedItems = remember(snapshot.categories, snapshot.items, searchQuery) {
                    val trimmedQuery = searchQuery.trim()
                    snapshot.categories.mapNotNull { cat ->
                        val catItems = snapshot.items.filter { item ->
                            item.categoryId == cat.id &&
                                (trimmedQuery.isEmpty() || item.name.contains(trimmedQuery, ignoreCase = true))
                        }
                        if (catItems.isNotEmpty()) cat to catItems else null
                    }
                }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    groupedItems.forEach { (cat, catItems) ->
                        run {
                            item(key = "header_${cat.id}", contentType = "category_header") {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = BananaLeaf,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(
                                items = catItems,
                                key = { it.id },
                                contentType = { "menu_item_row" }
                            ) { item ->
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = SurfaceWhite,
                                    border = BorderStroke(1.dp, Steel),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            editingItem = item
                                            showItemDialog = true
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        ItemThumbnail(item.name, item.photoBase64, size = 48.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                            Text(BusinessDayUtils.formatRupees(item.pricePaise), color = BananaLeaf)
                                        }
                                        Switch(
                                            checked = item.active,
                                            onCheckedChange = { viewModel.toggleItemActive(item.id, it) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = catInput,
                        onValueChange = { if (it.length <= 40) catInput = it; catError = null },
                        label = { Text(strings.categoryNameLabel) },
                        singleLine = true,
                        isError = catError != null,
                        supportingText = { if (catError != null) Text(catError.orEmpty(), color = Chilli) },
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val trimmed = catInput.trim()
                            when {
                                trimmed.isEmpty() -> catError = strings.errCategoryEmpty
                                snapshot.categories.any { it.name.equals(trimmed, ignoreCase = true) } ->
                                    catError = strings.errCategoryDuplicate
                                else -> viewModel.addCategory(trimmed, snapshot.categories.size.toLong()) { res ->
                                    res.onSuccess { catInput = "" }
                                    res.onFailure { catError = it.localizedMessage }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .height(52.dp)
                    ) {
                        Text(strings.add)
                    }
                }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(
                        items = snapshot.categories,
                        key = { _, cat -> cat.id },
                        contentType = { _, _ -> "category_row" }
                    ) { idx, cat ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, Steel),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val ids = snapshot.categories.map { it.id }.toMutableList()
                                            val moved = ids.removeAt(idx)
                                            ids.add(idx - 1, moved)
                                            viewModel.reorderCategories(ids)
                                        }
                                    },
                                    enabled = idx > 0
                                ) {
                                    Icon(AppIcons.ArrowUpward, contentDescription = "Move up")
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < snapshot.categories.lastIndex) {
                                            val ids = snapshot.categories.map { it.id }.toMutableList()
                                            val moved = ids.removeAt(idx)
                                            ids.add(idx + 1, moved)
                                            viewModel.reorderCategories(ids)
                                        }
                                    },
                                    enabled = idx < snapshot.categories.lastIndex
                                ) {
                                    Icon(AppIcons.ArrowDownward, contentDescription = "Move down")
                                }
                                IconButton(onClick = {
                                    editingCategory = cat
                                    renameCatText = cat.name
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                                }
                                IconButton(onClick = {
                                    val hasItems = snapshot.items.any { it.categoryId == cat.id }
                                    if (hasItems) {
                                        catError = strings.moveOrDeleteItemsFirst
                                    } else {
                                        viewModel.deleteCategory(cat.id) { res ->
                                            res.onFailure { catError = it.localizedMessage }
                                        }
                                    }
                                }) {
                                    Icon(AppIcons.DeleteOutline, contentDescription = strings.delete, tint = Chilli)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showItemDialog) {
        ItemEditorDialog(
            existingItem = editingItem,
            categories = snapshot.categories,
            allItems = snapshot.items,
            strings = strings,
            onAddInlineCategory = { name, onCreated ->
                viewModel.addCategory(name, snapshot.categories.size.toLong()) { res ->
                    res.onSuccess { onCreated(it) }
                }
            },
            onDismiss = { showItemDialog = false },
            onSave = { name, pricePaise, categoryId, active, photoBase64 ->
                viewModel.saveItem(editingItem?.id, categoryId, name, pricePaise, active, photoBase64) { res ->
                    res.onSuccess { showItemDialog = false }
                }
            },
            onDelete = editingItem?.let { item ->
                {
                    viewModel.archiveItem(item.id) { res ->
                        res.onSuccess { showItemDialog = false }
                    }
                }
            }
        )
    }

    editingCategory?.let { cat ->
        AlertDialog(
            onDismissRequest = { editingCategory = null },
            title = { Text(strings.edit) },
            text = {
                OutlinedTextField(
                    value = renameCatText,
                    onValueChange = { if (it.length <= 40) renameCatText = it },
                    label = { Text(strings.categoryNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = renameCatText.trim()
                        if (trimmed.isNotEmpty()) {
                            viewModel.renameCategory(cat.id, trimmed, cat.sortOrder) { res ->
                                res.onSuccess { editingCategory = null }
                            }
                        }
                    },
                    enabled = renameCatText.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf)
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCategory = null }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
internal fun TablesSettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel
) {
    var nameInput by remember { mutableStateOf("") }
    var seatsInput by remember { mutableIntStateOf(4) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var editingTable by remember { mutableStateOf<DiningTable?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = SurfaceWhite,
            border = BorderStroke(1.dp, Steel),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 20) nameInput = it; errorMsg = null },
                    label = { Text(strings.tableNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.seatsLabel, style = MaterialTheme.typography.titleMedium)
                    QuantityStepper(
                        quantity = seatsInput,
                        onDecrement = { if (seatsInput > 1) seatsInput -= 1 },
                        onIncrement = { if (seatsInput < 20) seatsInput += 1 },
                        canDecrement = seatsInput > 1,
                        canIncrement = seatsInput < 20
                    )
                }
                if (errorMsg != null) Text(errorMsg.orEmpty(), color = Chilli)
                Button(
                    onClick = {
                        val trimmed = nameInput.trim()
                        when {
                            trimmed.isEmpty() -> errorMsg = strings.errTableName
                            snapshot.tables.any { it.name.equals(trimmed, ignoreCase = true) } ->
                                errorMsg = strings.errTableDuplicate
                            else -> viewModel.saveTable(null, trimmed, seatsInput.toLong()) { res ->
                                res.onSuccess { nameInput = "" }
                                res.onFailure { errorMsg = it.localizedMessage }
                            }
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(strings.addTable)
                }
            }
        }

        val tableUsageById = remember(snapshot.orders, snapshot.tables) {
            val activeSeatsByTable = HashMap<String, Int>()
            val hasActiveByTable = HashMap<String, Boolean>()
            snapshot.activeOrders
                .asSequence()
                .filter { it.typeEnum == OrderType.DINE_IN }
                .forEach { order ->
                    order.effectiveAllocations().forEach { alloc ->
                        if (alloc.seatsCount > 0L) {
                            hasActiveByTable[alloc.tableId] = true
                            activeSeatsByTable[alloc.tableId] =
                                (activeSeatsByTable[alloc.tableId] ?: 0) + alloc.seatsCount.toInt()
                        }
                    }
                }
            snapshot.tables.associate { table ->
                val activeSeats = activeSeatsByTable[table.id] ?: 0
                val usedSeats = activeSeats.coerceAtLeast(table.occupiedSeats.toInt())
                val freeSeats = (table.totalSeats.toInt() - usedSeats).coerceAtLeast(0)
                val inUse = (hasActiveByTable[table.id] == true) || usedSeats > 0
                table.id to Triple(freeSeats, usedSeats, inUse)
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(
                items = snapshot.tables,
                key = { it.id },
                contentType = { "table_row" }
            ) { table ->
                val (freeSeats, _, tableInUse) = tableUsageById[table.id]
                    ?: Triple(snapshot.freeSeatsForTable(table), 0, false)
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, Steel),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(table.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${table.totalSeats} ${strings.seatsLabel} · ${strings.freeLabel.format(freeSeats)}", color = FilterCoffeeMuted)
                        }
                        IconButton(onClick = { editingTable = table }) {
                            Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                        }
                        IconButton(onClick = {
                            if (tableInUse) {
                                errorMsg = strings.tableInUseNoDelete
                            } else {
                                viewModel.deleteTable(table.id) { res ->
                                    res.onFailure { errorMsg = it.localizedMessage }
                                }
                            }
                        }) {
                            Icon(AppIcons.DeleteOutline, contentDescription = strings.delete, tint = Chilli)
                        }
                    }
                }
            }
        }
    }

    editingTable?.let { tbl ->
        val usedSeats = remember(snapshot.orders, tbl) {
            snapshot.activeOrders
                .filter { it.typeEnum == OrderType.DINE_IN }
                .sumOf { order ->
                    order.effectiveAllocations()
                        .filter { it.tableId == tbl.id }
                        .sumOf { it.seatsCount.toInt() }
                }
                .coerceAtLeast(tbl.occupiedSeats.toInt())
        }
        var editName by remember(tbl) { mutableStateOf(tbl.name) }
        var editSeats by remember(tbl) { mutableIntStateOf(tbl.totalSeats.toInt()) }
        var dialogError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { editingTable = null },
            title = { Text(strings.edit) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { if (it.length <= 20) editName = it; dialogError = null },
                        label = { Text(strings.tableNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.seatsLabel)
                        QuantityStepper(
                            quantity = editSeats,
                            onDecrement = {
                                if (editSeats - 1 < usedSeats) {
                                    dialogError = strings.seatsBelowInUse.format(usedSeats)
                                } else if (editSeats > 1) {
                                    editSeats -= 1
                                    dialogError = null
                                }
                            },
                            onIncrement = { if (editSeats < 20) editSeats += 1 },
                            canDecrement = editSeats > maxOf(1, usedSeats),
                            canIncrement = editSeats < 20
                        )
                    }
                    if (dialogError != null) Text(dialogError.orEmpty(), color = Chilli)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = editName.trim()
                        when {
                            trimmed.isEmpty() -> dialogError = strings.errTableName
                            snapshot.tables.any { it.id != tbl.id && it.name.equals(trimmed, ignoreCase = true) } ->
                                dialogError = strings.errTableDuplicate
                            editSeats < usedSeats -> dialogError = strings.seatsBelowInUse.format(usedSeats)
                            else -> viewModel.saveTable(tbl.id, trimmed, editSeats.toLong()) { res ->
                                res.onSuccess { editingTable = null }
                                res.onFailure { dialogError = it.localizedMessage }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf)
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTable = null }) { Text(strings.cancel) }
            }
        )
    }
}
