package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.COMBOS_CATEGORY_ID
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.data.model.UNASSIGNED_CATEGORY_ID
import com.example.i18n.UiStrings
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.LocalFloatingBottomBarInset
import com.example.ui.components.DietaryMark
import com.example.ui.components.ItemEditorDialog
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.KadaiPillSearchBar
import com.example.ui.components.KadaiSegmentedTabs
import com.example.ui.components.SegmentedTabOption
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import com.example.util.BusinessDayUtils
import com.example.util.TrackScrollJankState

@Composable
internal fun ItemsAndCategoriesPane(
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

    val dietaryBadgesEnabled by viewModel.dietaryBadgesEnabled.collectAsStateWithLifecycle()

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
                modifier = Modifier.fillMaxSize()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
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
                        colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("menu_add_item_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = strings.add,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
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

                val itemsListState = rememberLazyListState()
                TrackScrollJankState("menu_items_list", itemsListState)

                val floatingBottomInset = LocalFloatingBottomBarInset.current
                LazyColumn(
                    state = itemsListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp + floatingBottomInset),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (groupedItems.isEmpty()) {
                        item(key = "menu_items_empty", contentType = "empty_state") {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = KadaiTheme.colors.surfaceWhite,
                                border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (searchQuery.isNotBlank()) {
                                        strings.menuItemsEmptySearchMsg
                                    } else {
                                        strings.noMenuItemsYet
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KadaiTheme.colors.filterCoffeeMuted,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        groupedItems.forEach { (cat, catItems) ->
                            item(key = "header_${cat.id}", contentType = "category_header") {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (cat.id == UNASSIGNED_CATEGORY_ID) KadaiTheme.colors.filterCoffeeMuted else KadaiTheme.colors.bananaLeaf,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(
                                items = catItems,
                                key = { it.id },
                                contentType = { "menu_item_row" }
                            ) { item ->
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = KadaiTheme.colors.surfaceWhite,
                                    border = BorderStroke(width = 1.dp, color = KadaiTheme.colors.steel),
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
                                                if (dietaryBadgesEnabled) {
                                                    DietaryMark(
                                                        isVeg = item.isVeg,
                                                        size = 14.dp,
                                                        modifier = Modifier.padding(top = 3.dp)
                                                    )
                                                }
                                                Text(
                                                    text = item.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                            }
                                            Text(BusinessDayUtils.formatRupees(item.pricePaise), color = KadaiTheme.colors.bananaLeaf)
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
                modifier = Modifier.fillMaxSize()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 6.dp)
                ) {
                    OutlinedTextField(
                        value = catInput,
                        onValueChange = { if (it.length <= 40) catInput = it; catError = null },
                        label = { Text(strings.categoryNameLabel) },
                        singleLine = true,
                        isError = catError != null,
                        supportingText = { if (catError != null) Text(catError.orEmpty(), color = KadaiTheme.colors.chilli) },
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
                        colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .height(52.dp)
                    ) {
                        Text(
                            text = strings.add,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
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

                val floatingBottomInset = LocalFloatingBottomBarInset.current
                LazyColumn(
                    state = categoriesListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp + floatingBottomInset),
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
                            color = KadaiTheme.colors.surfaceWhite,
                            border = BorderStroke(1.dp, KadaiTheme.colors.steel),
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
                                        color = if (itemCount == 0) KadaiTheme.colors.filterCoffeeMuted else KadaiTheme.colors.bananaLeaf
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
                                    Icon(AppIcons.DeleteOutline, contentDescription = strings.delete, tint = KadaiTheme.colors.chilli)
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
            showDietarySelector = dietaryBadgesEnabled,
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
}
