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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DiningTable
import com.example.data.model.OrderType
import com.example.i18n.UiStrings
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.LocalFloatingBottomBarInset
import com.example.ui.components.QuantityStepper
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import com.example.util.TrackScrollJankState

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
    var tablesExpanded by remember(tableManagementEnabled) { mutableStateOf(tableManagementEnabled) }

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

    val floatingBottomInset = LocalFloatingBottomBarInset.current
    LazyColumn(
        state = tablesListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 20.dp + floatingBottomInset),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "tables_toggle_card", contentType = "toggle_card") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (tableManagementEnabled) KadaiTheme.colors.surfaceWhite else KadaiTheme.colors.turmericSoft.copy(alpha = 0.45f),
                border = BorderStroke(
                    1.dp,
                    if (tableManagementEnabled) KadaiTheme.colors.steel else KadaiTheme.colors.bananaLeaf.copy(alpha = 0.35f)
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
                            .background(if (tableManagementEnabled) KadaiTheme.colors.bananaLeafSoft else KadaiTheme.colors.turmericSoft)
                    ) {
                        Icon(
                            imageVector = AppIcons.TableRestaurant,
                            contentDescription = null,
                            tint = if (tableManagementEnabled) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.filterCoffee,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.settingsTableManagementTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = KadaiTheme.colors.filterCoffee
                        )
                        Text(
                            text = if (tableManagementEnabled) {
                                strings.settingsTableManagementOnSub
                            } else {
                                strings.settingsTableManagementOffSub
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.filterCoffeeMuted
                        )
                    }
                    Switch(
                        checked = tableManagementEnabled,
                        onCheckedChange = { viewModel.setTableManagementEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = KadaiTheme.colors.bananaLeaf,
                            uncheckedThumbColor = KadaiTheme.colors.filterCoffeeMuted,
                            uncheckedTrackColor = KadaiTheme.colors.steel
                        ),
                        modifier = Modifier.testTag("tables_pane_table_management_switch")
                    )
                }
            }
        }

        if (!tableManagementEnabled) {
            item(key = "quick_order_flow_header", contentType = "section_header") {
                Text(
                    text = strings.settingsQuickOrderFlowHeader,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = KadaiTheme.colors.bananaLeaf,
                    modifier = Modifier.padding(top = 2.dp, start = 4.dp)
                )
            }
        }

        item(key = "quick_pay_now_card", contentType = "toggle_card") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (!tableManagementEnabled) {
                    if (quickPayNowEnabled) KadaiTheme.colors.bananaLeafSoft.copy(alpha = 0.55f) else KadaiTheme.colors.turmericSoft.copy(alpha = 0.6f)
                } else {
                    KadaiTheme.colors.surfaceWhite.copy(alpha = 0.85f)
                },
                border = BorderStroke(
                    1.dp,
                    if (!tableManagementEnabled) KadaiTheme.colors.bananaLeaf.copy(alpha = 0.35f) else KadaiTheme.colors.steel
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
                            .background(if (quickPayNowEnabled) KadaiTheme.colors.bananaLeafSoft else KadaiTheme.colors.turmericSoft)
                    ) {
                        Icon(
                            imageVector = if (quickPayNowEnabled) AppIcons.TakeoutDining else AppIcons.ReceiptLong,
                            contentDescription = null,
                            tint = if (quickPayNowEnabled) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.filterCoffee,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = strings.settingsQuickPayNowTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = KadaiTheme.colors.filterCoffee
                        )
                        Text(
                            text = if (quickPayNowEnabled) {
                                strings.settingsQuickPayNowOnSub
                            } else {
                                strings.settingsQuickPayNowOffSub
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.filterCoffeeMuted
                        )
                        if (tableManagementEnabled) {
                            Text(
                                text = strings.settingsQuickPayNowAppliesNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = KadaiTheme.colors.filterCoffeeMuted
                            )
                        }
                    }
                    Switch(
                        checked = quickPayNowEnabled,
                        onCheckedChange = { viewModel.setQuickPayNowEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = KadaiTheme.colors.bananaLeaf,
                            uncheckedThumbColor = KadaiTheme.colors.filterCoffeeMuted,
                            uncheckedTrackColor = KadaiTheme.colors.steel
                        ),
                        modifier = Modifier.testTag("tables_pane_quick_pay_switch")
                    )
                }
            }
        }

        item(key = "tables_section_header", contentType = "collapsible_header") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = KadaiTheme.colors.surfaceWhite,
                border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { tablesExpanded = !tablesExpanded }
                    .testTag("tables_collapsed_header")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.settingsSavedTablesHeader.format(snapshot.tables.size),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = KadaiTheme.colors.filterCoffee
                        )
                        if (!tableManagementEnabled && !tablesExpanded) {
                            Text(
                                text = strings.settingsTablesCollapsedHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = KadaiTheme.colors.filterCoffeeMuted
                            )
                        }
                    }
                    Icon(
                        imageVector = if (tablesExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = KadaiTheme.colors.filterCoffeeMuted
                    )
                }
            }
        }

        if (tablesExpanded) {
            item(key = "tables_creator_card", contentType = "creator_card") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = KadaiTheme.colors.surfaceWhite,
                    border = BorderStroke(1.dp, KadaiTheme.colors.steel),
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
                        if (errorMsg != null) Text(errorMsg.orEmpty(), color = KadaiTheme.colors.chilli)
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
                            colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(strings.addTable)
                        }
                    }
                }
            }

            items(
                items = snapshot.tables,
                key = { it.id },
                contentType = { "table_row" }
            ) { table ->
                val (freeSeats, _, tableInUse) = tableUsageById[table.id]
                    ?: Triple(snapshot.freeSeatsForTable(table), 0, false)
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = KadaiTheme.colors.surfaceWhite,
                    border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(table.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${table.totalSeats} ${strings.seatsLabel} · ${strings.freeLabel.format(freeSeats)}", color = KadaiTheme.colors.filterCoffeeMuted)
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
                            Icon(AppIcons.DeleteOutline, contentDescription = strings.delete, tint = KadaiTheme.colors.chilli)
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
                    if (dialogError != null) Text(dialogError.orEmpty(), color = KadaiTheme.colors.chilli)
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
                    colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf)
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
