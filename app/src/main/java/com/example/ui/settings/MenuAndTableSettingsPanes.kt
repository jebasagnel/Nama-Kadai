package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.COMBOS_CATEGORY_ID
import com.example.data.model.DiningTable
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.data.model.OrderType
import com.example.data.model.UNASSIGNED_CATEGORY_ID
import com.example.i18n.UiStrings
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.DietaryMark
import com.example.ui.components.ItemEditorDialog
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.KadaiPillSearchBar
import com.example.ui.components.KadaiSegmentedTabs
import com.example.ui.components.QuantityStepper
import com.example.ui.components.SegmentedTabOption
import com.example.ui.theme.AppIcons
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.BananaLeafSoft
import com.example.ui.theme.Chilli
import com.example.ui.theme.FilterCoffee
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TurmericSoft
import com.example.util.BusinessDayUtils
import com.example.util.TrackScrollJankState

@Composable
internal fun MenuSettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onShowMessage: (String) -> Unit = {}
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var catInput by remember { mutableStateOf("") }
    var catError by remember { mutableStateOf<String?>(null) }
    var editingCategory by remember { mutableStateOf<MenuCategory?>(null) }
    var isSavingCategory by remember { mutableStateOf(false) }
    var categoryEditError by remember { mutableStateOf<String?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var showItemDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<MenuItem?>(null) }
    var showManageCombos by remember { mutableStateOf(false) }

    var showImportDialog by remember { mutableStateOf(false) }
    var isImportingMenu by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }

    val combosEnabled by viewModel.combosEnabled.collectAsStateWithLifecycle()
    val combos by viewModel.combos.collectAsStateWithLifecycle()

    LaunchedEffect(combosEnabled) {
        if (!combosEnabled) {
            showManageCombos = false
        }
    }

    if (showManageCombos && combosEnabled) {
        ManageCombosPane(
            combos = combos,
            categories = snapshot.categories,
            allItems = snapshot.items,
            strings = strings,
            onBack = { showManageCombos = false },
            onSaveCombo = { comboId, name, pricePaise, active, photoBase64, includedItems, onDone ->
                viewModel.saveCombo(comboId, name, pricePaise, active, photoBase64, includedItems, onDone)
            },
            onToggleActive = { comboId, active -> viewModel.toggleComboActive(comboId, active) },
            onDeleteCombo = { comboId, onDone -> viewModel.deleteCombo(comboId, onDone) }
        )
        return
    }

    val menuTabOptions = remember(strings) {
        listOf(
            SegmentedTabOption(strings.itemsTab, "menu_tab_items"),
            SegmentedTabOption(strings.categoriesTab, "menu_tab_categories")
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 12.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (combosEnabled) SurfaceWhite else SurfaceWhite,
                border = BorderStroke(
                    1.dp,
                    if (combosEnabled) BananaLeaf.copy(alpha = 0.45f) else Steel
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.setCombosEnabled(!combosEnabled) }
                    .testTag("menu_enable_combos_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (combosEnabled) BananaLeafSoft else TurmericSoft)
                    ) {
                        Icon(
                            imageVector = AppIcons.RestaurantMenu,
                            contentDescription = null,
                            tint = if (combosEnabled) BananaLeaf else FilterCoffee,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.enableCombosTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = FilterCoffee
                        )
                        Text(
                            text = if (combosEnabled) strings.enableCombosOnSub else strings.enableCombosOffSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = FilterCoffeeMuted
                        )
                    }
                    Switch(
                        checked = combosEnabled,
                        onCheckedChange = { viewModel.setCombosEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = BananaLeaf,
                            uncheckedThumbColor = FilterCoffeeMuted,
                            uncheckedTrackColor = Steel
                        ),
                        modifier = Modifier.testTag("menu_enable_combos_switch")
                    )
                }
            }

            if (combosEnabled) {
                val activeComboCount = remember(combos) { combos.count { it.active } }
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = BananaLeafSoft.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, BananaLeaf.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showManageCombos = true }
                        .testTag("menu_manage_combos_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = strings.manageCombosTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = BananaLeaf
                            )
                            Text(
                                text = strings.manageCombosSub.format(activeComboCount, combos.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = FilterCoffeeMuted
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = BananaLeaf
                        )
                    }
                }
            }
        }

        KadaiSegmentedTabs(
            options = menuTabOptions,
            selectedIndex = tabIndex,
            onSelect = { tabIndex = it },
            modifier = Modifier.padding(start = 16.dp, top = 10.dp, end = 16.dp)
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
                        inputTestTag = "menu_settings_search_input",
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

                val groupedItems = remember(snapshot.categories, snapshot.items, searchQuery, strings.unassignedCategoryLabel) {
                    val trimmedQuery = searchQuery.trim()
                    val activeMenuItems = snapshot.items.filter { !it.archived && it.categoryId != COMBOS_CATEGORY_ID }
                    val validCatIds = snapshot.categories.map { it.id }.toSet()
                    val categorizedGroups = snapshot.categories.mapNotNull { cat ->
                        val catItems = activeMenuItems.filter { item ->
                            item.categoryId == cat.id &&
                                (trimmedQuery.isEmpty() || item.name.contains(trimmedQuery, ignoreCase = true))
                        }
                        if (catItems.isNotEmpty()) cat to catItems else null
                    }
                    val uncategorizedItems = activeMenuItems.filter { item ->
                        item.categoryId !in validCatIds &&
                            (trimmedQuery.isEmpty() || item.name.contains(trimmedQuery, ignoreCase = true))
                    }
                    if (uncategorizedItems.isNotEmpty()) {
                        categorizedGroups + (
                            MenuCategory(
                                id = UNASSIGNED_CATEGORY_ID,
                                name = strings.unassignedCategoryLabel
                            ) to uncategorizedItems
                        )
                    } else {
                        categorizedGroups
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    OutlinedButton(
                        onClick = { showImportDialog = true },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, BananaLeaf.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("menu_import_open_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = BananaLeaf, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.importMenuButton, color = BananaLeaf, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = { showExportDialog = true },
                        enabled = snapshot.items.any { !it.archived },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Steel),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("menu_export_open_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = FilterCoffee, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.exportMenuButton, color = FilterCoffee, fontWeight = FontWeight.SemiBold)
                    }
                }

                val itemsListState = rememberLazyListState()
                TrackScrollJankState("menu_items_list", itemsListState)

                LazyColumn(
                    state = itemsListState,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    groupedItems.forEach { (cat, catItems) ->
                        run {
                            item(key = "header_${cat.id}", contentType = "category_header") {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (cat.id == UNASSIGNED_CATEGORY_ID) FilterCoffeeMuted else BananaLeaf,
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
                                    border = BorderStroke(width = 1.dp, color = Steel),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            editingItem = item
                                            showItemDialog = true
                                        }
                                        .testTag("menu_item_row_${item.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        ItemThumbnail(item.name, item.photoBase64, size = 48.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                DietaryMark(
                                                    isVeg = item.isVeg,
                                                    size = 14.dp,
                                                    modifier = Modifier.padding(top = 3.dp)
                                                )
                                                Text(
                                                    text = item.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                            }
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
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .height(52.dp)
                    ) {
                        Text(strings.add)
                    }
                }

                val categoryItemCounts = remember(snapshot.items) {
                    snapshot.items
                        .filter { !it.archived }
                        .groupingBy { it.categoryId }
                        .eachCount()
                }
                val categoriesListState = rememberLazyListState()
                TrackScrollJankState("menu_categories_list", categoriesListState)

                LazyColumn(
                    state = categoriesListState,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        items = snapshot.categories,
                        key = { _, cat -> cat.id },
                        contentType = { _, _ -> "category_row" }
                    ) { idx, cat ->
                        val itemCount = categoryItemCounts[cat.id] ?: 0
                        val countSubtitle = if (itemCount == 1) {
                            strings.categorySingleItemCountLabel
                        } else {
                            strings.categoryItemCountLabel.format(itemCount)
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, Steel),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("menu_category_row_${cat.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = countSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (itemCount == 0) FilterCoffeeMuted else BananaLeaf
                                    )
                                }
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
                                IconButton(
                                    onClick = {
                                        categoryEditError = null
                                        editingCategory = cat
                                    },
                                    modifier = Modifier.testTag("menu_category_edit_${cat.id}")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                                }
                                IconButton(
                                    onClick = {
                                        val hasItems = snapshot.items.any { !it.archived && it.categoryId == cat.id }
                                        if (hasItems) {
                                            catError = strings.moveOrDeleteItemsFirst
                                        } else {
                                            viewModel.deleteCategory(cat.id) { res ->
                                                res.onFailure { catError = it.localizedMessage }
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("menu_category_delete_${cat.id}")
                                ) {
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
            onSave = { name, pricePaise, categoryId, active, photoBase64, dietaryType ->
                viewModel.saveItem(editingItem?.id, categoryId, name, pricePaise, active, photoBase64, dietaryType) { res ->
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
        EditCategoryBottomSheet(
            category = cat,
            existingCategories = snapshot.categories,
            allItems = snapshot.items,
            strings = strings,
            isSaving = isSavingCategory,
            errorMessage = categoryEditError,
            onDismiss = {
                editingCategory = null
                categoryEditError = null
            },
            onSave = { newName, delta ->
                if (isSavingCategory) return@EditCategoryBottomSheet
                isSavingCategory = true
                categoryEditError = null
                viewModel.saveCategoryWithAssignments(
                    categoryId = cat.id,
                    name = newName,
                    sortOrder = cat.sortOrder,
                    itemIdsToAssign = delta.itemIdsToAssign,
                    itemIdsToUnassign = delta.itemIdsToUnassign
                ) { res ->
                    isSavingCategory = false
                    res.onSuccess {
                        editingCategory = null
                        onShowMessage(strings.categorySavedMsg)
                    }
                    res.onFailure { err ->
                        categoryEditError = err.localizedMessage ?: strings.errCategoryEmpty
                    }
                }
            }
        )
    }

    if (showImportDialog) {
        MenuImportDialog(
            existingItems = snapshot.items,
            strings = strings,
            isImporting = isImportingMenu,
            onShowMessage = onShowMessage,
            onInsertSingleItem = { singleItem, onDone ->
                if (isImportingMenu) {
                    onDone(Result.failure(IllegalStateException("Import in progress")))
                    return@MenuImportDialog
                }
                isImportingMenu = true
                viewModel.importMenuCatalog(listOf(singleItem)) { res ->
                    isImportingMenu = false
                    res.onSuccess {
                        onShowMessage(strings.importSingleSuccessMsg.format(singleItem.name))
                        onDone(Result.success(Unit))
                    }
                    res.onFailure { err ->
                        onShowMessage(err.localizedMessage ?: strings.importEmptyError)
                        onDone(Result.failure(err))
                    }
                }
            },
            onImportConfirm = { batchItems ->
                if (isImportingMenu) return@MenuImportDialog
                isImportingMenu = true
                viewModel.importMenuCatalog(batchItems) { res ->
                    isImportingMenu = false
                    res.onSuccess { importedCount ->
                        showImportDialog = false
                        onShowMessage(strings.importSuccessMsg.format(importedCount))
                    }
                    res.onFailure { err ->
                        onShowMessage(err.localizedMessage ?: strings.importEmptyError)
                    }
                }
            },
            onDismiss = { showImportDialog = false }
        )
    }

    if (showExportDialog) {
        MenuExportDialog(
            restaurantName = snapshot.profile?.restaurantName.orEmpty(),
            categories = snapshot.categories,
            items = snapshot.items,
            strings = strings,
            onShowMessage = onShowMessage,
            onDismiss = { showExportDialog = false }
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
    val tableManagementEnabled by viewModel.tableManagementEnabled.collectAsStateWithLifecycle()
    val quickPayNowEnabled by viewModel.quickPayNowEnabled.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = if (tableManagementEnabled) SurfaceWhite else TurmericSoft.copy(alpha = 0.45f),
            border = BorderStroke(
                1.dp,
                if (tableManagementEnabled) Steel else BananaLeaf.copy(alpha = 0.35f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.setTableManagementEnabled(!tableManagementEnabled) }
                .testTag("tables_pane_toggle_card")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (tableManagementEnabled) BananaLeafSoft else TurmericSoft)
                ) {
                    Icon(
                        imageVector = AppIcons.TableRestaurant,
                        contentDescription = null,
                        tint = if (tableManagementEnabled) BananaLeaf else FilterCoffee,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.settingsTableManagementTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = FilterCoffee
                    )
                    Text(
                        text = if (tableManagementEnabled) {
                            strings.settingsTableManagementOnSub
                        } else {
                            strings.settingsTableManagementOffSub
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = FilterCoffeeMuted
                    )
                }
                Switch(
                    checked = tableManagementEnabled,
                    onCheckedChange = { viewModel.setTableManagementEnabled(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = BananaLeaf,
                        uncheckedThumbColor = FilterCoffeeMuted,
                        uncheckedTrackColor = Steel
                    ),
                    modifier = Modifier.testTag("tables_pane_table_management_switch")
                )
            }
        }

        Surface(
            shape = MaterialTheme.shapes.large,
            color = if (!tableManagementEnabled) {
                if (quickPayNowEnabled) BananaLeafSoft.copy(alpha = 0.55f) else TurmericSoft.copy(alpha = 0.6f)
            } else {
                SurfaceWhite.copy(alpha = 0.85f)
            },
            border = BorderStroke(
                1.dp,
                if (!tableManagementEnabled) BananaLeaf.copy(alpha = 0.35f) else Steel
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.setQuickPayNowEnabled(!quickPayNowEnabled) }
                .testTag("tables_pane_quick_pay_card")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (quickPayNowEnabled) BananaLeafSoft else TurmericSoft)
                ) {
                    Icon(
                        imageVector = if (quickPayNowEnabled) AppIcons.TakeoutDining else AppIcons.ReceiptLong,
                        contentDescription = null,
                        tint = if (quickPayNowEnabled) BananaLeaf else FilterCoffee,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = strings.settingsQuickPayNowTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = FilterCoffee
                    )
                    Text(
                        text = if (quickPayNowEnabled) {
                            strings.settingsQuickPayNowOnSub
                        } else {
                            strings.settingsQuickPayNowOffSub
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = FilterCoffeeMuted
                    )
                    if (tableManagementEnabled) {
                        Text(
                            text = strings.settingsQuickPayNowAppliesNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = FilterCoffeeMuted
                        )
                    }
                }
                Switch(
                    checked = quickPayNowEnabled,
                    onCheckedChange = { viewModel.setQuickPayNowEnabled(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = BananaLeaf,
                        uncheckedThumbColor = FilterCoffeeMuted,
                        uncheckedTrackColor = Steel
                    ),
                    modifier = Modifier.testTag("tables_pane_quick_pay_switch")
                )
            }
        }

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

        val tablesListState = rememberLazyListState()
        TrackScrollJankState("settings_tables_list", tablesListState)

        LazyColumn(
            state = tablesListState,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
