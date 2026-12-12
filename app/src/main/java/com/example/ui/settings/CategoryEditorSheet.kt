package com.example.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.COMBOS_CATEGORY_ID
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.i18n.UiStrings
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.KadaiPillSearchBar
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.BananaLeafSoft
import com.example.ui.theme.Chilli
import com.example.ui.theme.FilterCoffee
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceWhite
import com.example.util.BusinessDayUtils

data class CategoryAssignmentDelta(
    val itemIdsToAssign: List<String>,
    val itemIdsToUnassign: List<String>
)

data class EditCategoryDraftState(
    val categoryId: String,
    val categoryName: String,
    val initialAssignedItemIds: Set<String>,
    val stagedAssignedItemIds: Set<String>,
    val isAddingItems: Boolean = false,
    val pickerSearchQuery: String = "",
    val attemptedSave: Boolean = false
) {
    val trimmedName: String get() = categoryName.trim()

    fun isDuplicateName(existingCategories: List<MenuCategory>): Boolean =
        trimmedName.isNotEmpty() && existingCategories.any {
            it.id != categoryId && it.name.trim().equals(trimmedName, ignoreCase = true)
        }

    fun isNameValid(existingCategories: List<MenuCategory>): Boolean =
        trimmedName.length in 1..40 && !isDuplicateName(existingCategories)

    fun assignItem(itemId: String): EditCategoryDraftState {
        if (itemId.isBlank() || itemId == COMBOS_CATEGORY_ID) return this
        return copy(stagedAssignedItemIds = stagedAssignedItemIds + itemId)
    }

    fun removeItem(itemId: String): EditCategoryDraftState =
        copy(stagedAssignedItemIds = stagedAssignedItemIds - itemId)

    fun stagedAssignedItems(allItems: List<MenuItem>): List<MenuItem> =
        allItems
            .filter {
                !it.archived &&
                    it.id in stagedAssignedItemIds &&
                    it.categoryId != COMBOS_CATEGORY_ID
            }
            .sortedBy { it.name.lowercase() }

    fun assignableItems(allItems: List<MenuItem>): List<MenuItem> {
        val trimmedQuery = pickerSearchQuery.trim()
        return allItems
            .filter { item ->
                !item.archived &&
                    item.categoryId != COMBOS_CATEGORY_ID &&
                    item.id !in stagedAssignedItemIds &&
                    (trimmedQuery.isEmpty() || item.name.contains(trimmedQuery, ignoreCase = true))
            }
            .sortedBy { it.name.lowercase() }
    }

    fun computeDelta(): CategoryAssignmentDelta = CategoryAssignmentDelta(
        itemIdsToAssign = (stagedAssignedItemIds - initialAssignedItemIds).sorted(),
        itemIdsToUnassign = (initialAssignedItemIds - stagedAssignedItemIds).sorted()
    )

    companion object {
        fun initial(category: MenuCategory, allItems: List<MenuItem>): EditCategoryDraftState {
            val initialIds = allItems
                .filter { !it.archived && it.categoryId == category.id }
                .map { it.id }
                .toSet()
            return EditCategoryDraftState(
                categoryId = category.id,
                categoryName = category.name,
                initialAssignedItemIds = initialIds,
                stagedAssignedItemIds = initialIds
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditCategoryBottomSheet(
    category: MenuCategory,
    existingCategories: List<MenuCategory>,
    allItems: List<MenuItem>,
    strings: UiStrings,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (name: String, delta: CategoryAssignmentDelta) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(category.id) {
        mutableStateOf(EditCategoryDraftState.initial(category, allItems))
    }
    val categoryNamesById = remember(existingCategories) {
        existingCategories.associate { it.id to it.name }
    }
    val assignedItems = remember(allItems, draft.stagedAssignedItemIds) {
        draft.stagedAssignedItems(allItems)
    }
    val assignableItems = remember(allItems, draft.stagedAssignedItemIds, draft.pickerSearchQuery) {
        draft.assignableItems(allItems)
    }
    val isDuplicate = remember(draft.categoryName, existingCategories, category.id) {
        draft.isDuplicateName(existingCategories)
    }
    val isNameValid = remember(draft.categoryName, existingCategories, category.id) {
        draft.isNameValid(existingCategories)
    }

    BackHandler(enabled = draft.isAddingItems && !isSaving) {
        draft = draft.copy(isAddingItems = false, pickerSearchQuery = "")
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        containerColor = SurfaceWhite,
        modifier = Modifier.testTag("edit_category_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!draft.isAddingItems) {
                Text(
                    text = strings.editCategoryTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = FilterCoffee
                )

                val showNameError = !isNameValid && (draft.attemptedSave || draft.categoryName != category.name)
                OutlinedTextField(
                    value = draft.categoryName,
                    onValueChange = { input ->
                        if (input.length <= 40) {
                            draft = draft.copy(categoryName = input)
                        }
                    },
                    label = { Text(strings.categoryNameLabel) },
                    singleLine = true,
                    enabled = !isSaving,
                    isError = showNameError,
                    supportingText = if (showNameError) {
                        {
                            Text(
                                text = if (isDuplicate) strings.errCategoryDuplicate else strings.errCategoryEmpty,
                                color = Chilli
                            )
                        }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_category_name_input")
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.assignedItemsHeader.format(assignedItems.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FilterCoffee,
                        modifier = Modifier.testTag("edit_category_assigned_header")
                    )
                    OutlinedButton(
                        onClick = {
                            draft = draft.copy(isAddingItems = true, pickerSearchQuery = "")
                        },
                        enabled = !isSaving,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, BananaLeaf.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("edit_category_add_items_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = BananaLeaf,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = strings.add,
                            color = BananaLeaf,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (assignedItems.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceMuted,
                        border = BorderStroke(1.dp, Steel),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_category_empty_assigned")
                    ) {
                        Text(
                            text = strings.noAssignedItemsMsg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = FilterCoffeeMuted,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .testTag("edit_category_assigned_list")
                    ) {
                        items(
                            items = assignedItems,
                            key = { it.id }
                        ) { item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, Steel),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_category_assigned_row_${item.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ItemThumbnail(
                                        name = item.name,
                                        photoBase64 = item.photoBase64,
                                        size = 38.dp
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = FilterCoffee,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = BusinessDayUtils.formatRupees(item.pricePaise),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = BananaLeaf,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    IconButton(
                                        onClick = { draft = draft.removeItem(item.id) },
                                        enabled = !isSaving,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("edit_category_remove_item_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = strings.removeFromCategoryDesc.format(item.name),
                                            tint = Chilli,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_category_picker_view")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(
                            onClick = {
                                draft = draft.copy(isAddingItems = false, pickerSearchQuery = "")
                            },
                            enabled = !isSaving,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("edit_category_picker_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.back,
                                tint = FilterCoffee
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.addItemsPickerTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = FilterCoffee,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = strings.assignedItemsHeader.format(assignedItems.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = BananaLeaf,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        TextButton(
                            onClick = {
                                draft = draft.copy(isAddingItems = false, pickerSearchQuery = "")
                            },
                            enabled = !isSaving,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("edit_category_picker_done")
                        ) {
                            Text(
                                text = strings.done,
                                color = BananaLeaf,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    KadaiPillSearchBar(
                        query = draft.pickerSearchQuery,
                        onQueryChange = { draft = draft.copy(pickerSearchQuery = it) },
                        placeholder = strings.searchItemsPlaceholder,
                        clearDescription = strings.clearSearchDesc,
                        inputTestTag = "edit_category_picker_search",
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (assignableItems.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceMuted,
                            border = BorderStroke(1.dp, Steel),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_category_picker_empty")
                        ) {
                            Text(
                                text = if (draft.pickerSearchQuery.isNotBlank()) {
                                    strings.addItemsEmptySearchMsg
                                } else {
                                    strings.noAssignableItemsMsg
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = FilterCoffeeMuted,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                                .testTag("edit_category_picker_list")
                        ) {
                            items(
                                items = assignableItems,
                                key = { it.id }
                            ) { item ->
                                val currentCatLabel = categoryNamesById[item.categoryId]
                                    ?: strings.unassignedCategoryLabel
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SurfaceWhite,
                                    border = BorderStroke(1.dp, Steel),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isSaving) {
                                            draft = draft.assignItem(item.id)
                                        }
                                        .testTag("edit_category_pick_item_${item.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ItemThumbnail(
                                            name = item.name,
                                            photoBase64 = item.photoBase64,
                                            size = 38.dp
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = FilterCoffee,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${BusinessDayUtils.formatRupees(item.pricePaise)} · $currentCatLabel",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = FilterCoffeeMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = BananaLeafSoft,
                                            border = BorderStroke(1.dp, BananaLeaf.copy(alpha = 0.45f))
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = null,
                                                    tint = BananaLeaf,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(2.dp))
                                                Text(
                                                    text = strings.add,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = BananaLeaf
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    color = Chilli,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("edit_category_error_text")
                )
            }

            HorizontalDivider(color = Steel.copy(alpha = 0.7f))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Steel),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("edit_category_cancel_button")
                ) {
                    Text(
                        text = strings.cancel,
                        color = FilterCoffee,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = {
                        draft = draft.copy(attemptedSave = true)
                        if (draft.isNameValid(existingCategories)) {
                            onSave(draft.trimmedName, draft.computeDelta())
                        }
                    },
                    enabled = !isSaving && isNameValid,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("edit_category_save_button")
                ) {
                    Text(
                        text = if (isSaving) strings.loading else strings.save,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
