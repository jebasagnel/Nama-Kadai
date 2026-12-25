package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.COMBOS_CATEGORY_ID
import com.example.i18n.UiStrings
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.DietaryMark
import com.example.ui.components.LocalFloatingBottomBarInset
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import com.example.util.TrackScrollJankState

@Composable
internal fun MenuCatalogHubPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    onOpenItemsAndCategories: () -> Unit,
    onOpenPreferencesAndData: () -> Unit
) {
    val activeItemsCount = remember(snapshot.items) {
        snapshot.items.count { !it.archived && it.categoryId != COMBOS_CATEGORY_ID }
    }
    val categoriesCount = snapshot.categories.size
    val listState = rememberLazyListState()
    TrackScrollJankState("menu_catalog_hub_list", listState)

    val floatingBottomInset = LocalFloatingBottomBarInset.current
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 20.dp + floatingBottomInset),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "hub_items_categories", contentType = "hub_nav_card") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = KadaiTheme.colors.surfaceWhite,
                border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenItemsAndCategories)
                    .testTag("menu_hub_items_categories_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(KadaiTheme.colors.bananaLeafSoft)
                    ) {
                        Icon(
                            imageVector = AppIcons.RestaurantMenu,
                            contentDescription = null,
                            tint = KadaiTheme.colors.bananaLeaf,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = strings.menuHubItemsCategoriesTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = KadaiTheme.colors.filterCoffee,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$activeItemsCount ${strings.itemsTab} · $categoriesCount ${strings.categoriesTab}",
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.filterCoffeeMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = KadaiTheme.colors.filterCoffeeMuted
                    )
                }
            }
        }

        item(key = "hub_prefs_data", contentType = "hub_nav_card") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = KadaiTheme.colors.surfaceWhite,
                border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenPreferencesAndData)
                    .testTag("menu_hub_preferences_data_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(KadaiTheme.colors.turmericSoft)
                    ) {
                        Icon(
                            imageVector = AppIcons.Tune,
                            contentDescription = null,
                            tint = KadaiTheme.colors.filterCoffee,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = strings.menuHubPrefsDataTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = KadaiTheme.colors.filterCoffee,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.menuHubPrefsDataSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.filterCoffeeMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = KadaiTheme.colors.filterCoffeeMuted
                    )
                }
            }
        }
    }
}

@Composable
internal fun CatalogPreferencesDataPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onOpenManageCombos: () -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    var showImportDialog by remember { mutableStateOf(false) }
    var isImportingMenu by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }

    val combosEnabled by viewModel.combosEnabled.collectAsStateWithLifecycle()
    val dietaryBadgesEnabled by viewModel.dietaryBadgesEnabled.collectAsStateWithLifecycle()
    val combos by viewModel.combos.collectAsStateWithLifecycle()

    val exportableCount = remember(snapshot.items) {
        snapshot.items.count { !it.archived }
    }
    val canExport = exportableCount > 0

    val listState = rememberLazyListState()
    TrackScrollJankState("catalog_preferences_data_list", listState)

    val floatingBottomInset = LocalFloatingBottomBarInset.current
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 20.dp + floatingBottomInset),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "catalog_toggles_header", contentType = "section_header") {
            Text(
                text = strings.catalogTogglesSectionHeader,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = KadaiTheme.colors.filterCoffeeMuted,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        item(key = "enable_combos_card", contentType = "toggle_card") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = KadaiTheme.colors.surfaceWhite,
                border = BorderStroke(
                    1.dp,
                    if (combosEnabled) KadaiTheme.colors.bananaLeaf.copy(alpha = 0.45f) else KadaiTheme.colors.steel
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.setCombosEnabled(!combosEnabled) }
                    .testTag("menu_enable_combos_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (combosEnabled) KadaiTheme.colors.bananaLeafSoft else KadaiTheme.colors.turmericSoft)
                    ) {
                        Icon(
                            imageVector = AppIcons.RestaurantMenu,
                            contentDescription = null,
                            tint = if (combosEnabled) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.filterCoffee,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.enableCombosTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = KadaiTheme.colors.filterCoffee
                        )
                        Text(
                            text = if (combosEnabled) strings.enableCombosOnSub else strings.enableCombosOffSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.filterCoffeeMuted
                        )
                    }
                    Switch(
                        checked = combosEnabled,
                        onCheckedChange = { viewModel.setCombosEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = KadaiTheme.colors.bananaLeaf,
                            uncheckedThumbColor = KadaiTheme.colors.filterCoffeeMuted,
                            uncheckedTrackColor = KadaiTheme.colors.steel
                        ),
                        modifier = Modifier.testTag("menu_enable_combos_switch")
                    )
                }
            }
        }

        if (combosEnabled) {
            item(key = "manage_combos_card", contentType = "nav_card") {
                val activeComboCount = remember(combos) { combos.count { it.active } }
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = KadaiTheme.colors.bananaLeafSoft.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenManageCombos)
                        .testTag("menu_manage_combos_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = strings.manageCombosTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = KadaiTheme.colors.bananaLeaf
                            )
                            Text(
                                text = strings.manageCombosSub.format(activeComboCount, combos.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = KadaiTheme.colors.filterCoffeeMuted
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = KadaiTheme.colors.bananaLeaf
                        )
                    }
                }
            }
        }

        item(key = "dietary_badges_card", contentType = "toggle_card") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = KadaiTheme.colors.surfaceWhite,
                border = BorderStroke(
                    1.dp,
                    if (dietaryBadgesEnabled) KadaiTheme.colors.bananaLeaf.copy(alpha = 0.45f) else KadaiTheme.colors.steel
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.setDietaryBadgesEnabled(!dietaryBadgesEnabled) }
                    .testTag("menu_dietary_badges_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (dietaryBadgesEnabled) KadaiTheme.colors.bananaLeafSoft else KadaiTheme.colors.turmericSoft)
                    ) {
                        DietaryMark(isVeg = true, size = 18.dp)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.enableDietaryBadgesTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = KadaiTheme.colors.filterCoffee
                        )
                        Text(
                            text = if (dietaryBadgesEnabled) strings.enableDietaryBadgesOnSub else strings.enableDietaryBadgesOffSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.filterCoffeeMuted
                        )
                    }
                    Switch(
                        checked = dietaryBadgesEnabled,
                        onCheckedChange = { viewModel.setDietaryBadgesEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = KadaiTheme.colors.bananaLeaf,
                            uncheckedThumbColor = KadaiTheme.colors.filterCoffeeMuted,
                            uncheckedTrackColor = KadaiTheme.colors.steel
                        ),
                        modifier = Modifier.testTag("menu_dietary_badges_switch")
                    )
                }
            }
        }

        item(key = "catalog_data_header", contentType = "section_header") {
            Text(
                text = strings.catalogDataSectionHeader,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = KadaiTheme.colors.filterCoffeeMuted,
                modifier = Modifier.padding(top = 6.dp, start = 4.dp)
            )
        }

        item(key = "import_menu_card", contentType = "data_action_card") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = KadaiTheme.colors.surfaceWhite,
                border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showImportDialog = true }
                    .testTag("menu_import_open_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(KadaiTheme.colors.bananaLeafSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = KadaiTheme.colors.bananaLeaf,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = strings.importMenuTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = KadaiTheme.colors.filterCoffee,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.menuImportRowSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.filterCoffeeMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = KadaiTheme.colors.filterCoffeeMuted
                    )
                }
            }
        }

        item(key = "export_menu_card", contentType = "data_action_card") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = KadaiTheme.colors.surfaceWhite,
                border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (canExport) 1f else 0.55f)
                    .clickable(enabled = canExport) { showExportDialog = true }
                    .testTag("menu_export_open_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(KadaiTheme.colors.turmericSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = KadaiTheme.colors.filterCoffee,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = strings.exportMenuTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = KadaiTheme.colors.filterCoffee,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (canExport) {
                                strings.menuExportRowSub.format(exportableCount)
                            } else {
                                strings.menuExportEmptySub
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.filterCoffeeMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = KadaiTheme.colors.filterCoffeeMuted
                    )
                }
            }
        }
    }

    if (showImportDialog) {
        MenuImportDialog(
            existingItems = snapshot.items,
            strings = strings,
            showDietarySelector = dietaryBadgesEnabled,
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
