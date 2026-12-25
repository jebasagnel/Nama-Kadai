package com.example.ui.settings

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.ui.components.LocalFloatingBottomBarInset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.COMBOS_CATEGORY_ID
import com.example.data.model.ComboIncludedItem
import com.example.data.model.MenuCategory
import com.example.data.model.MenuCombo
import com.example.data.model.MenuItem
import com.example.i18n.UiStrings
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.KadaiPillSearchBar
import com.example.ui.components.SegmentedTabOption
import com.example.ui.components.SlidingSegmentedControl
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import com.example.util.BusinessDayUtils
import com.example.util.ImageEncodeResult
import com.example.util.ImageUtils
import kotlinx.coroutines.launch

@Composable
internal fun ManageCombosPane(
    combos: List<MenuCombo>,
    categories: List<MenuCategory>,
    allItems: List<MenuItem>,
    strings: UiStrings,
    onBack: () -> Unit,
    onSaveCombo: (
        comboId: String?,
        name: String,
        customPricePaise: Long,
        active: Boolean,
        photoBase64: String,
        includedItems: List<ComboIncludedItem>,
        onDone: (Result<MenuCombo>) -> Unit
    ) -> Unit,
    onToggleActive: (comboId: String, active: Boolean) -> Unit,
    onDeleteCombo: (comboId: String, onDone: (Result<Unit>) -> Unit) -> Unit
) {
    BackHandler(onBack = onBack)

    var showBuilderDialog by remember { mutableStateOf(false) }
    var editingCombo by remember { mutableStateOf<MenuCombo?>(null) }
    var deleteConfirmCombo by remember { mutableStateOf<MenuCombo?>(null) }

    val floatingBottomInset = LocalFloatingBottomBarInset.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, top = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = KadaiTheme.colors.surfaceWhite,
            border = BorderStroke(1.dp, KadaiTheme.colors.steel),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("manage_combos_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.manageCombosTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KadaiTheme.colors.filterCoffee
                    )
                    val activeCount = combos.count { it.active }
                    Text(
                        text = strings.manageCombosSub.format(activeCount, combos.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = KadaiTheme.colors.filterCoffeeMuted
                    )
                }
                Button(
                    onClick = {
                        editingCombo = null
                        showBuilderDialog = true
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("manage_combos_create_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.createComboCta, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (combos.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = KadaiTheme.colors.surfaceWhite,
                    border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(KadaiTheme.colors.turmericSoft)
                        ) {
                            Icon(
                                imageVector = AppIcons.RestaurantMenu,
                                contentDescription = null,
                                tint = KadaiTheme.colors.filterCoffee,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = strings.manageCombosEmptyTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = KadaiTheme.colors.filterCoffee,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.manageCombosEmptySub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = KadaiTheme.colors.filterCoffeeMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 20.dp + floatingBottomInset),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = combos,
                    key = { it.id },
                    contentType = { "manage_combo_row" }
                ) { combo ->
                    val syncStatus = remember(combo.includedItems, allItems) {
                        combo.evaluateSyncStatus(allItems)
                    }
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = KadaiTheme.colors.surfaceWhite,
                        border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                editingCombo = combo
                                showBuilderDialog = true
                            }
                            .testTag("manage_combo_card_${combo.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ItemThumbnail(combo.name, combo.photoBase64, size = 56.dp)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = combo.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = KadaiTheme.colors.filterCoffee,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val breakdown = combo.formattedBreakdown()
                                if (breakdown.isNotBlank()) {
                                    Text(
                                        text = breakdown,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KadaiTheme.colors.filterCoffeeMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = BusinessDayUtils.formatRupees(combo.customPricePaise),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = KadaiTheme.colors.bananaLeaf
                                    )
                                    if (combo.savingsPaise > 0L) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = KadaiTheme.colors.bananaLeafSoft
                                        ) {
                                            Text(
                                                text = strings.comboSavingsBadge.format(
                                                    BusinessDayUtils.formatRupees(combo.savingsPaise)
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = KadaiTheme.colors.bananaLeaf,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                if (syncStatus.needsAttention) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (syncStatus.hasRemoved) KadaiTheme.colors.chilliSoft else KadaiTheme.colors.turmericSoft,
                                        border = BorderStroke(
                                            1.dp,
                                            if (syncStatus.hasRemoved) KadaiTheme.colors.chilli.copy(alpha = 0.45f) else KadaiTheme.colors.turmeric
                                        ),
                                        modifier = Modifier.testTag("combo_sync_badge_${combo.id}")
                                    ) {
                                        Text(
                                            text = if (syncStatus.hasRemoved) {
                                                strings.comboItemRemovedBadge
                                            } else {
                                                strings.comboItemUpdatedBadge
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (syncStatus.hasRemoved) KadaiTheme.colors.chilli else KadaiTheme.colors.filterCoffee,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Switch(
                                    checked = combo.active,
                                    onCheckedChange = { onToggleActive(combo.id, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = KadaiTheme.colors.bananaLeaf,
                                        uncheckedThumbColor = KadaiTheme.colors.filterCoffeeMuted,
                                        uncheckedTrackColor = KadaiTheme.colors.steel
                                    ),
                                    modifier = Modifier.testTag("manage_combo_switch_${combo.id}")
                                )
                                IconButton(
                                    onClick = { deleteConfirmCombo = combo },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("manage_combo_delete_${combo.id}")
                                ) {
                                    Icon(
                                        imageVector = AppIcons.DeleteOutline,
                                        contentDescription = strings.deleteComboCta,
                                        tint = KadaiTheme.colors.chilli
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBuilderDialog) {
        ComboBuilderDialog(
            existingCombo = editingCombo,
            existingCombos = combos,
            categories = categories,
            allItems = allItems,
            strings = strings,
            onDismiss = { showBuilderDialog = false },
            onSave = { name, customPricePaise, active, photoBase64, includedItems ->
                onSaveCombo(
                    editingCombo?.id,
                    name,
                    customPricePaise,
                    active,
                    photoBase64,
                    includedItems
                ) { res ->
                    res.onSuccess { showBuilderDialog = false }
                }
            },
            onDelete = editingCombo?.let { target ->
                {
                    onDeleteCombo(target.id) { res ->
                        res.onSuccess { showBuilderDialog = false }
                    }
                }
            }
        )
    }

    deleteConfirmCombo?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmCombo = null },
            title = { Text(strings.deleteComboCta) },
            text = { Text(strings.deleteComboConfirm) },
            confirmButton = {
                Button(
                    onClick = {
                        val id = target.id
                        deleteConfirmCombo = null
                        onDeleteCombo(id) {}
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.chilli)
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmCombo = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun ComboBuilderDialog(
    existingCombo: MenuCombo?,
    existingCombos: List<MenuCombo>,
    categories: List<MenuCategory>,
    allItems: List<MenuItem>,
    strings: UiStrings,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        customPricePaise: Long,
        active: Boolean,
        photoBase64: String,
        includedItems: List<ComboIncludedItem>
    ) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val selectableCategories = remember(categories) {
        categories.filter { it.id != COMBOS_CATEGORY_ID }
    }
    val itemsById = remember(allItems) {
        allItems.filter { !it.archived }.associateBy { it.id }
    }
    val categoryNamesById = remember(selectableCategories) {
        selectableCategories.associate { it.id to it.name }
    }

    var builderStep by remember(existingCombo?.id) { mutableIntStateOf(1) }
    var selectedCategoryFilter by remember(existingCombo?.id) { mutableStateOf<String?>(null) }
    var itemSearchQuery by remember(existingCombo?.id) { mutableStateOf("") }

    val selectedQtyMap = remember(existingCombo?.id) {
        mutableStateMapOf<String, Int>().apply {
            existingCombo?.includedItems?.forEach { inc ->
                if (itemsById.containsKey(inc.itemId) && inc.quantity > 0) {
                    put(inc.itemId, inc.quantity.coerceAtMost(99))
                }
            }
        }
    }
    val removedSnapshots = remember(existingCombo?.id) {
        mutableStateListOf<ComboIncludedItem>().apply {
            existingCombo?.includedItems?.forEach { inc ->
                if (!itemsById.containsKey(inc.itemId) && inc.quantity > 0) {
                    add(inc)
                }
            }
        }
    }

    var comboName by remember(existingCombo?.id) { mutableStateOf(existingCombo?.name.orEmpty()) }
    var customPriceText by remember(existingCombo?.id) {
        mutableStateOf(
            if (existingCombo != null) {
                BusinessDayUtils.formatPaiseForInput(existingCombo.customPricePaise)
            } else {
                ""
            }
        )
    }
    var comboActive by remember(existingCombo?.id) { mutableStateOf(existingCombo?.active ?: true) }
    var photoBase64 by remember(existingCombo?.id) { mutableStateOf(existingCombo?.photoBase64.orEmpty()) }
    var imageError by remember(existingCombo?.id) { mutableStateOf<String?>(null) }
    var step1Error by remember(existingCombo?.id) { mutableStateOf<String?>(null) }
    var attemptedSave by remember(existingCombo?.id) { mutableStateOf(false) }
    var showDeleteConfirm by remember(existingCombo?.id) { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                imageError = null
                when (val result = ImageUtils.processSquareThumbnail(context, uri)) {
                    is ImageEncodeResult.Success -> photoBase64 = result.base64
                    ImageEncodeResult.TooLarge -> imageError = strings.errImageTooLarge
                    ImageEncodeResult.InvalidImage -> imageError = strings.errImageInvalid
                }
            }
        }
    }

    val liveSelectedSnapshots by remember(itemsById) {
        derivedStateOf {
            val activeEntries = selectedQtyMap.entries
                .filter { it.value > 0 }
                .mapNotNull { (itemId, qty) ->
                    val item = itemsById[itemId] ?: return@mapNotNull null
                    ComboIncludedItem(
                        itemId = item.id,
                        itemName = item.name,
                        quantity = qty,
                        unitPricePaise = item.pricePaise
                    )
                }
                .sortedBy { it.itemName.lowercase() }
            activeEntries + removedSnapshots.toList()
        }
    }

    val totalUnitsSelected by remember {
        derivedStateOf { liveSelectedSnapshots.sumOf { it.quantity } }
    }
    val individualTotalPaise by remember {
        derivedStateOf { liveSelectedSnapshots.sumOf { it.lineSubtotalPaise } }
    }

    val filteredCatalogItems = remember(allItems, selectedCategoryFilter, itemSearchQuery) {
        val trimmed = itemSearchQuery.trim()
        allItems.filter { item ->
            !item.archived &&
                item.categoryId != COMBOS_CATEGORY_ID &&
                (item.active || selectedQtyMap.containsKey(item.id)) &&
                (selectedCategoryFilter == null || item.categoryId == selectedCategoryFilter) &&
                (trimmed.isEmpty() || item.name.contains(trimmed, ignoreCase = true))
        }
    }

    val trimmedName = comboName.trim()
    val parsedPricePaise = BusinessDayUtils.parseRupeesToPaise(customPriceText)
    val isDuplicateName = trimmedName.isNotEmpty() && existingCombos.any {
        it.id != existingCombo?.id && it.name.trim().equals(trimmedName, ignoreCase = true)
    }
    val isNameValid = trimmedName.length in 1..60 && !isDuplicateName
    val isPriceValid = parsedPricePaise != null && parsedPricePaise > 0L

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = KadaiTheme.colors.kolamWhite,
            border = BorderStroke(1.dp, KadaiTheme.colors.steel),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .widthIn(max = 580.dp)
                .heightIn(min = 420.dp, max = 680.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                    color = KadaiTheme.colors.surfaceWhite,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (existingCombo == null) strings.createComboCta else strings.editComboTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = KadaiTheme.colors.filterCoffee
                            )
                            Text(
                                text = "${strings.comboStepIndicator.format(builderStep)} · ${
                                    if (builderStep == 1) strings.comboStep1Title else strings.comboStep2Title
                                }",
                                style = MaterialTheme.typography.bodySmall,
                                color = KadaiTheme.colors.filterCoffeeMuted
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.close)
                        }
                    }
                }
                HorizontalDivider(color = KadaiTheme.colors.steel)

                if (builderStep == 1) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KadaiPillSearchBar(
                            query = itemSearchQuery,
                            onQueryChange = { itemSearchQuery = it },
                            placeholder = strings.searchMenuHint,
                            clearDescription = strings.clearSearchDesc,
                            inputTestTag = "combo_builder_search_input",
                            modifier = Modifier.fillMaxWidth()
                        )

                        val comboCategoryIds = buildList<String?> {
                            add(null)
                            selectableCategories.forEach { add(it.id) }
                        }
                        val comboCategoryOptions = buildList {
                            add(SegmentedTabOption(label = strings.allChip, testTag = "combo_cat_all"))
                            selectableCategories.forEach { cat ->
                                add(SegmentedTabOption(label = cat.name, testTag = "combo_cat_${cat.id}"))
                            }
                        }
                        SlidingSegmentedControl(
                            options = comboCategoryOptions,
                            selectedIndex = comboCategoryIds.indexOf(selectedCategoryFilter).coerceAtLeast(0),
                            onSelect = { idx -> selectedCategoryFilter = comboCategoryIds.getOrNull(idx) },
                            scrollable = true,
                            labelPrefix = "comboCat",
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (removedSnapshots.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                removedSnapshots.toList().forEach { rem ->
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = KadaiTheme.colors.chilliSoft,
                                        border = BorderStroke(1.dp, KadaiTheme.colors.chilli.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${rem.quantity}x ${rem.itemName}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = KadaiTheme.colors.chilli
                                                )
                                                Text(
                                                    text = strings.comboRemovedSnapshotHint,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = KadaiTheme.colors.chilli
                                                )
                                            }
                                            IconButton(
                                                onClick = { removedSnapshots.remove(rem) },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = strings.remove,
                                                    tint = KadaiTheme.colors.chilli
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = filteredCatalogItems,
                                key = { it.id },
                                contentType = { "combo_pick_item" }
                            ) { item ->
                                val qty = selectedQtyMap[item.id] ?: 0
                                val catName = categoryNamesById[item.categoryId].orEmpty()
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (qty > 0) KadaiTheme.colors.bananaLeafSoft.copy(alpha = 0.5f) else KadaiTheme.colors.surfaceWhite,
                                    border = BorderStroke(
                                        width = if (qty > 0) 1.5.dp else 1.dp,
                                        color = if (qty > 0) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.steel
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedQtyMap[item.id] = (qty + 1).coerceAtMost(99)
                                            step1Error = null
                                        }
                                        .testTag("combo_pick_item_${item.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ItemThumbnail(item.name, item.photoBase64, size = 44.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = KadaiTheme.colors.filterCoffee,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val meta = buildList {
                                                if (catName.isNotBlank()) add(catName)
                                                add(BusinessDayUtils.formatRupees(item.pricePaise))
                                            }.joinToString(" · ")
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = KadaiTheme.colors.bananaLeaf,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (qty == 0) {
                                            OutlinedButton(
                                                onClick = {
                                                    selectedQtyMap[item.id] = 1
                                                    step1Error = null
                                                },
                                                shape = CircleShape,
                                                border = BorderStroke(1.2.dp, KadaiTheme.colors.bananaLeaf),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    containerColor = KadaiTheme.colors.surfaceWhite,
                                                    contentColor = KadaiTheme.colors.bananaLeaf
                                                ),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text(
                                                    text = "+ ${strings.addButtonLabel}",
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        } else {
                                            Surface(
                                                shape = CircleShape,
                                                color = KadaiTheme.colors.bananaLeaf,
                                                modifier = Modifier.heightIn(min = 44.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(
                                                        onClick = {
                                                            if (qty <= 1) selectedQtyMap.remove(item.id)
                                                            else selectedQtyMap[item.id] = qty - 1
                                                        },
                                                        modifier = Modifier.size(40.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = AppIcons.Remove,
                                                            contentDescription = "-",
                                                            tint = KadaiTheme.colors.onBananaLeaf,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = qty.toString(),
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = KadaiTheme.colors.onBananaLeaf,
                                                        modifier = Modifier.padding(horizontal = 4.dp)
                                                    )
                                                    IconButton(
                                                        onClick = { selectedQtyMap[item.id] = (qty + 1).coerceAtMost(99) },
                                                        modifier = Modifier.size(40.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Add,
                                                            contentDescription = "+",
                                                            tint = KadaiTheme.colors.onBananaLeaf,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (step1Error != null) {
                            Text(step1Error.orEmpty(), color = KadaiTheme.colors.chilli, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    HorizontalDivider(color = KadaiTheme.colors.steel)
                    Surface(color = KadaiTheme.colors.surfaceWhite, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.comboSelectedSummary.format(
                                        totalUnitsSelected,
                                        BusinessDayUtils.formatRupees(individualTotalPaise)
                                    ),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = KadaiTheme.colors.filterCoffee,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = {
                                    if (liveSelectedSnapshots.isEmpty()) {
                                        step1Error = strings.errComboItemsRequired
                                    } else {
                                        if (customPriceText.isBlank() && individualTotalPaise > 0L) {
                                            customPriceText = BusinessDayUtils.formatPaiseForInput(individualTotalPaise)
                                        }
                                        step1Error = null
                                        builderStep = 2
                                    }
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("combo_builder_next_button")
                            ) {
                                Text(strings.next, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = KadaiTheme.colors.bananaLeafSoft,
                            border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.comboIndividualTotalLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = KadaiTheme.colors.filterCoffee
                                    )
                                    Text(
                                        text = BusinessDayUtils.formatRupees(individualTotalPaise),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = KadaiTheme.colors.bananaLeaf
                                    )
                                }
                                Text(
                                    text = liveSelectedSnapshots.joinToString(" • ") { "${it.quantity}x ${it.itemName}" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KadaiTheme.colors.filterCoffeeMuted
                                )
                                if (parsedPricePaise != null && parsedPricePaise < individualTotalPaise) {
                                    val savings = individualTotalPaise - parsedPricePaise
                                    Text(
                                        text = strings.comboSavingsBadge.format(BusinessDayUtils.formatRupees(savings)),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = KadaiTheme.colors.bananaLeaf
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ItemThumbnail(
                                name = trimmedName.ifEmpty { "C" },
                                photoBase64 = photoBase64,
                                size = 64.dp
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.testTag("pick_combo_photo_button")
                                ) {
                                    Icon(AppIcons.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.pickPhoto)
                                }
                                if (photoBase64.isNotBlank()) {
                                    TextButton(onClick = { photoBase64 = "" }) {
                                        Text(strings.removePhoto, color = KadaiTheme.colors.chilli)
                                    }
                                }
                            }
                        }
                        if (imageError != null) {
                            Text(imageError.orEmpty(), color = KadaiTheme.colors.chilli, style = MaterialTheme.typography.bodySmall)
                        }

                        OutlinedTextField(
                            value = comboName,
                            onValueChange = { if (it.length <= 60) comboName = it },
                            label = { Text(strings.comboNameLabel) },
                            singleLine = true,
                            isError = attemptedSave && !isNameValid,
                            supportingText = if (attemptedSave && !isNameValid) {
                                {
                                    Text(
                                        text = if (isDuplicateName) strings.errComboDuplicate else strings.errComboName,
                                        color = KadaiTheme.colors.chilli
                                    )
                                }
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("combo_name_input")
                        )

                        OutlinedTextField(
                            value = customPriceText,
                            onValueChange = { input ->
                                if (input.length <= 9 && input.all { it.isDigit() || it == '.' }) {
                                    customPriceText = input
                                }
                            },
                            label = { Text(strings.comboCustomPriceLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            isError = attemptedSave && !isPriceValid,
                            supportingText = if (attemptedSave && !isPriceValid) {
                                { Text(strings.errComboPrice, color = KadaiTheme.colors.chilli) }
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("combo_price_input")
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.comboActiveLabel, style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = comboActive,
                                onCheckedChange = { comboActive = it },
                                modifier = Modifier.testTag("combo_active_switch")
                            )
                        }

                        if (existingCombo != null && onDelete != null) {
                            TextButton(
                                onClick = { showDeleteConfirm = true },
                                modifier = Modifier
                                    .align(Alignment.Start)
                                    .testTag("combo_delete_button")
                            ) {
                                Icon(AppIcons.DeleteOutline, contentDescription = null, tint = KadaiTheme.colors.chilli)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.deleteComboCta, color = KadaiTheme.colors.chilli)
                            }
                        }
                    }

                    HorizontalDivider(color = KadaiTheme.colors.steel)
                    Surface(color = KadaiTheme.colors.surfaceWhite, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            OutlinedButton(
                                onClick = { builderStep = 1 },
                                shape = CircleShape,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings.back,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = {
                                    attemptedSave = true
                                    val finalPricePaise = parsedPricePaise
                                    if (isNameValid && finalPricePaise != null && liveSelectedSnapshots.isNotEmpty()) {
                                        onSave(
                                            trimmedName,
                                            finalPricePaise,
                                            comboActive,
                                            photoBase64,
                                            liveSelectedSnapshots
                                        )
                                    }
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("combo_save_button")
                            ) {
                                Text(strings.saveComboCta, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteComboCta) },
            text = { Text(strings.deleteComboConfirm) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.chilli)
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
