package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import com.example.ui.theme.AppIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.DiningTable
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.data.model.OrderType
import com.example.data.model.RestaurantOrder
import com.example.data.model.TableSeatAllocation
import com.example.i18n.UiStrings
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.BananaLeafSoft
import com.example.ui.theme.Chilli
import com.example.ui.theme.ChilliSoft
import com.example.ui.theme.FilterCoffee
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Turmeric
import com.example.ui.theme.TurmericSoft
import com.example.util.BusinessDayUtils
import com.example.util.ImageEncodeResult
import com.example.util.ImageUtils
import kotlinx.coroutines.launch

@Composable
fun OfflineBanner(text: String) {
    Surface(
        color = TurmericSoft,
        border = BorderStroke(1.dp, Turmeric),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = AppIcons.CloudOff,
                contentDescription = null,
                tint = FilterCoffee,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = FilterCoffee
            )
        }
    }
}

@Composable
fun SkeletonLoadingCards() {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        repeat(3) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = SurfaceMuted,
                border = BorderStroke(1.dp, Steel),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
            ) {}
        }
    }
}

@Composable
fun ErrorStateView(
    message: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = ChilliSoft,
        border = BorderStroke(1.dp, Chilli.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = AppIcons.ErrorOutline,
                contentDescription = null,
                tint = Chilli,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = FilterCoffee
            )
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                modifier = Modifier.testTag("retry_button")
            ) {
                Text(retryLabel)
            }
            if (secondaryLabel != null && onSecondary != null) {
                OutlinedButton(
                    onClick = onSecondary,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Chilli),
                    border = BorderStroke(1.dp, Chilli.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("error_logout_button")
                ) {
                    Text(secondaryLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TableSeatCard(
    table: DiningTable,
    freeSeats: Int,
    selected: Boolean,
    strings: UiStrings,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    mergedSelectedSeats: Int = 0
) {
    val isFull = freeSeats <= 0
    val totalSeats = table.totalSeats.toInt().coerceAtLeast(1)
    val takenSeats = (totalSeats - freeSeats).coerceIn(0, totalSeats)
    val isHighlighted = selected || mergedSelectedSeats > 0

    val borderColor by animateColorAsState(
        targetValue = when {
            isHighlighted -> BananaLeaf
            isFull -> Chilli.copy(alpha = 0.45f)
            else -> Steel
        },
        animationSpec = tween(180),
        label = "tableBorder"
    )
    val containerColor by animateColorAsState(
        targetValue = when {
            isHighlighted -> BananaLeafSoft
            isFull -> ChilliSoft.copy(alpha = 0.55f)
            else -> SurfaceWhite
        },
        animationSpec = tween(180),
        label = "tableBg"
    )

    val statusText = if (isFull) strings.fullLabel else strings.freeLabel.format(freeSeats)

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(if (isHighlighted) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null && !isFull) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .semantics(mergeDescendants = true) {
                contentDescription = "${table.name}, $statusText"
            }
            .testTag("table_card_${table.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = table.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = FilterCoffee,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (mergedSelectedSeats > 0) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = BananaLeaf
                    ) {
                        Text(
                            text = strings.mergedBadgeLabel.format(mergedSelectedSeats),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(totalSeats) { index ->
                    val isTaken = index < takenSeats
                    ChairDot(
                        isTaken = isTaken,
                        isFullTable = isFull
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isFull) Chilli else BananaLeaf
                )
                Text(
                    text = "$takenSeats/$totalSeats",
                    style = MaterialTheme.typography.labelSmall,
                    color = FilterCoffeeMuted
                )
            }
        }
    }
}

@Composable
private fun ChairDot(isTaken: Boolean, isFullTable: Boolean) {
    val chairTint by animateColorAsState(
        targetValue = when {
            !isTaken -> BananaLeaf
            isFullTable -> Chilli
            else -> FilterCoffeeMuted.copy(alpha = 0.55f)
        },
        animationSpec = tween(180),
        label = "chairTint"
    )
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (!isTaken) TurmericSoft else if (isFullTable) ChilliSoft else SurfaceMuted,
        border = BorderStroke(1.dp, if (!isTaken) Turmeric else chairTint.copy(alpha = 0.4f)),
        modifier = Modifier.size(22.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = AppIcons.EventSeat,
                contentDescription = null,
                tint = chairTint,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveChairPicker(
    totalSeats: Int,
    takenSeats: Int,
    selectedIndices: Set<Int>,
    strings: UiStrings,
    onToggleSeat: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val freeCount = (totalSeats - takenSeats).coerceAtLeast(0)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.tapChairsToSelect,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = FilterCoffee
            )
            Text(
                text = strings.seatSelectedCountMsg.format(selectedIndices.size),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = BananaLeaf
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                color = BananaLeafSoft,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = strings.availableSeatsCountLabel.format(freeCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = BananaLeaf,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Surface(
                color = SurfaceMuted,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = strings.occupiedSeatsCountLabel.format(takenSeats),
                    style = MaterialTheme.typography.labelMedium,
                    color = FilterCoffeeMuted,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            repeat(totalSeats) { index ->
                val isOccupied = index < takenSeats
                val isSelected = !isOccupied && selectedIndices.contains(index)
                val bgColor by animateColorAsState(
                    targetValue = when {
                        isOccupied -> SurfaceMuted
                        isSelected -> BananaLeaf
                        else -> TurmericSoft
                    },
                    animationSpec = tween(160),
                    label = "chairBg_$index"
                )
                val borderColor by animateColorAsState(
                    targetValue = when {
                        isOccupied -> Steel
                        isSelected -> BananaLeaf
                        else -> Turmeric
                    },
                    animationSpec = tween(160),
                    label = "chairBorder_$index"
                )
                val iconTint = when {
                    isOccupied -> FilterCoffeeMuted.copy(alpha = 0.45f)
                    isSelected -> Color.White
                    else -> FilterCoffee
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bgColor,
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
                    modifier = Modifier
                        .size(48.dp)
                        .then(
                            if (!isOccupied) {
                                Modifier.clickable { onToggleSeat(index) }
                            } else {
                                Modifier
                            }
                        )
                        .semantics {
                            contentDescription = "Seat ${index + 1}"
                        }
                        .testTag("chair_seat_$index")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.EventSeat,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = iconTint,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MergeTablesDialog(
    tables: List<DiningTable>,
    freeSeatsForTable: (DiningTable) -> Int,
    baseAllocations: List<TableSeatAllocation>,
    initialExtraSeatsByTable: Map<String, Set<Int>>,
    excludedTableIds: Set<String>,
    strings: UiStrings,
    onDismiss: () -> Unit,
    onApply: (Map<String, Set<Int>>) -> Unit
) {
    val candidateTables = remember(tables, excludedTableIds) {
        tables.filter { tbl -> tbl.id !in excludedTableIds && freeSeatsForTable(tbl) > 0 }
    }
    val selectedByTable = remember(tables, initialExtraSeatsByTable) {
        mutableStateMapOf<String, Set<Int>>().apply {
            candidateTables.forEach { tbl ->
                val free = freeSeatsForTable(tbl)
                val total = tbl.totalSeats.toInt().coerceAtLeast(1)
                val taken = (total - free).coerceIn(0, total)
                val valid = initialExtraSeatsByTable[tbl.id]
                    .orEmpty()
                    .filter { it in taken until total }
                    .toSet()
                if (valid.isNotEmpty()) put(tbl.id, valid)
            }
        }
    }

    val addedAllocations by remember(candidateTables) {
        derivedStateOf {
            candidateTables.mapNotNull { tbl ->
                val count = selectedByTable[tbl.id]?.size ?: 0
                if (count > 0) TableSeatAllocation(tbl.id, tbl.name, count.toLong()) else null
            }
        }
    }
    val previewCombined by remember(baseAllocations) {
        derivedStateOf {
            com.example.data.model.mergeSeatAllocations(baseAllocations + addedAllocations)
        }
    }
    val totalSeatsCombined by remember {
        derivedStateOf {
            previewCombined.sumOf { it.seatsCount.toInt() }
        }
    }
    val totalAddedCount by remember {
        derivedStateOf {
            addedAllocations.sumOf { it.seatsCount.toInt() }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = AppIcons.TableRestaurant,
                    contentDescription = null,
                    tint = BananaLeaf
                )
                Text(strings.mergeTablesTitle, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.mergeTablesHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = FilterCoffeeMuted
                )

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = BananaLeafSoft,
                    border = BorderStroke(1.dp, BananaLeaf.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = strings.mergedTotalGuestsLabel.format(totalSeatsCombined),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = BananaLeaf
                        )
                        if (previewCombined.isNotEmpty()) {
                            Text(
                                text = previewCombined.joinToString(" + ") { "${it.tableName} (${it.seatsCount})" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = FilterCoffee
                            )
                        }
                    }
                }

                if (candidateTables.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = SurfaceMuted,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.noOtherFreeTablesMsg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = FilterCoffeeMuted,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(candidateTables, key = { it.id }) { tbl ->
                            val free = freeSeatsForTable(tbl)
                            val total = tbl.totalSeats.toInt().coerceAtLeast(1)
                            val taken = (total - free).coerceIn(0, total)
                            val selectedSet = selectedByTable[tbl.id].orEmpty()
                            val selectedCount = selectedSet.size

                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (selectedCount > 0) BananaLeafSoft.copy(alpha = 0.45f) else SurfaceWhite,
                                border = BorderStroke(
                                    width = if (selectedCount > 0) 2.dp else 1.dp,
                                    color = if (selectedCount > 0) BananaLeaf else Steel
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("merge_table_item_${tbl.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = tbl.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = FilterCoffee
                                            )
                                            Text(
                                                text = strings.freeLabel.format(free),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = BananaLeaf,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        QuantityStepper(
                                            quantity = selectedCount,
                                            onDecrement = {
                                                val nextCount = (selectedCount - 1).coerceAtLeast(0)
                                                if (nextCount == 0) {
                                                    selectedByTable.remove(tbl.id)
                                                } else {
                                                    selectedByTable[tbl.id] = (taken until total).take(nextCount).toSet()
                                                }
                                            },
                                            onIncrement = {
                                                val nextCount = (selectedCount + 1).coerceAtMost(free)
                                                selectedByTable[tbl.id] = (taken until total).take(nextCount).toSet()
                                            },
                                            canDecrement = selectedCount > 0,
                                            canIncrement = selectedCount < free,
                                            testTagPrefix = "merge_${tbl.id}"
                                        )
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        repeat(total) { index ->
                                            val isOccupied = index < taken
                                            val isSelected = !isOccupied && selectedSet.contains(index)
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = when {
                                                    isOccupied -> SurfaceMuted
                                                    isSelected -> BananaLeaf
                                                    else -> TurmericSoft
                                                },
                                                border = BorderStroke(
                                                    width = if (isSelected) 2.dp else 1.dp,
                                                    color = when {
                                                        isOccupied -> Steel
                                                        isSelected -> BananaLeaf
                                                        else -> Turmeric
                                                    }
                                                ),
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .then(
                                                        if (!isOccupied) {
                                                            Modifier.clickable {
                                                                val next = selectedSet.toMutableSet()
                                                                if (next.contains(index)) next.remove(index) else next.add(index)
                                                                if (next.isEmpty()) selectedByTable.remove(tbl.id)
                                                                else selectedByTable[tbl.id] = next
                                                            }
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                                    .semantics {
                                                        contentDescription = "${tbl.name} Seat ${index + 1}"
                                                    }
                                                    .testTag("merge_chair_${tbl.id}_$index")
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Icon(
                                                        imageVector = AppIcons.EventSeat,
                                                        contentDescription = null,
                                                        tint = when {
                                                            isOccupied -> FilterCoffeeMuted.copy(alpha = 0.4f)
                                                            isSelected -> Color.White
                                                            else -> FilterCoffee
                                                        },
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = "${index + 1}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = when {
                                                            isOccupied -> FilterCoffeeMuted.copy(alpha = 0.4f)
                                                            isSelected -> Color.White
                                                            else -> FilterCoffee
                                                        },
                                                        fontWeight = FontWeight.Bold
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
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(selectedByTable.toMap()) },
                enabled = excludedTableIds.isNotEmpty() || totalAddedCount > 0,
                colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                modifier = Modifier.testTag("merge_tables_apply_button")
            ) {
                Text(strings.applyMerge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PasscodeTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    strings: UiStrings,
    modifier: Modifier = Modifier,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false
) {
    var visible by remember { mutableStateOf(false) }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()

    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= 20) onValueChange(it) },
        label = { Text(label) },
        supportingText = supportingText,
        isError = isError,
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(
                onClick = { visible = !visible },
                modifier = Modifier.testTag("toggle_passcode_visibility")
            ) {
                Icon(
                    imageVector = if (visible) AppIcons.VisibilityOff else AppIcons.Visibility,
                    contentDescription = if (visible) strings.hidePasswordDesc else strings.showPasswordDesc
                )
            }
        },
        modifier = modifier
            .bringIntoViewRequester(bringIntoViewRequester)
            .onFocusEvent { state ->
                if (state.isFocused) {
                    scope.launch { bringIntoViewRequester.bringIntoView() }
                }
            }
    )
}

@Composable
fun ItemThumbnail(
    name: String,
    photoBase64: String,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val cachedBitmap = remember(photoBase64) { ImageUtils.getCachedBitmapIfPresent(photoBase64) }
    val bitmap by produceState(initialValue = cachedBitmap, key1 = photoBase64) {
        value = if (photoBase64.isBlank()) {
            null
        } else {
            ImageUtils.getCachedBitmapIfPresent(photoBase64) ?: ImageUtils.decodeCachedBitmapAsync(photoBase64)
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
        )
    } else {
        val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
                .background(BananaLeafSoft)
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = BananaLeaf
            )
        }
    }
}

@Composable
fun QuantityStepper(
    quantity: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    canDecrement: Boolean = quantity > 0,
    canIncrement: Boolean = quantity < 99,
    testTagPrefix: String = "qty"
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = SurfaceMuted,
            border = BorderStroke(1.dp, Steel)
        ) {
            IconButton(
                onClick = onDecrement,
                enabled = canDecrement,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${testTagPrefix}_dec")
            ) {
                Icon(
                    imageVector = AppIcons.Remove,
                    contentDescription = "Decrease quantity",
                    tint = if (canDecrement) FilterCoffee else FilterCoffeeMuted.copy(alpha = 0.4f)
                )
            }
        }
        Text(
            text = quantity.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = FilterCoffee,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Surface(
            shape = CircleShape,
            color = BananaLeafSoft,
            border = BorderStroke(1.dp, BananaLeaf.copy(alpha = 0.4f))
        ) {
            IconButton(
                onClick = onIncrement,
                enabled = canIncrement,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${testTagPrefix}_inc")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Increase quantity",
                    tint = if (canIncrement) BananaLeaf else FilterCoffeeMuted.copy(alpha = 0.4f)
                )
            }
        }
    }
}

@Composable
fun OrderSummaryCard(
    order: RestaurantOrder,
    tableOrderNumber: Int?,
    strings: UiStrings,
    onClick: () -> Unit,
    selected: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isTakeaway = order.typeEnum == OrderType.TAKEAWAY
    val title = if (isTakeaway) {
        order.takeawayCode.ifBlank { strings.takeawayLabel }
    } else {
        val base = order.tableName.ifBlank { strings.dineInLabel }
        if (tableOrderNumber != null) {
            "$base · ${strings.orderLabel.format(tableOrderNumber)}"
        } else if (order.customerName.isNotBlank()) {
            "$base · ${order.customerName}"
        } else {
            base
        }
    }
    val createdMillis = order.createdAt?.toDate()?.time ?: System.currentTimeMillis()
    val elapsed = BusinessDayUtils.formatElapsedMinutes(createdMillis)

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (selected) BananaLeafSoft else SurfaceWhite,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) BananaLeaf else Steel),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("order_card_${order.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isTakeaway) TurmericSoft else BananaLeafSoft)
            ) {
                Icon(
                    imageVector = if (isTakeaway) AppIcons.TakeoutDining else AppIcons.Restaurant,
                    contentDescription = null,
                    tint = if (isTakeaway) FilterCoffee else BananaLeaf
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = FilterCoffee,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val metaParts = buildList {
                    if (!isTakeaway && order.peopleCount > 0) {
                        add(strings.peopleCountShort.format(order.peopleCount.toInt()))
                    }
                    add(strings.itemsCountShort.format(order.totalItemsCount))
                    add(elapsed)
                }
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = FilterCoffeeMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = BusinessDayUtils.formatRupees(order.totalPaise),
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = FilterCoffee
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemEditorDialog(
    existingItem: MenuItem?,
    categories: List<MenuCategory>,
    allItems: List<MenuItem>,
    strings: UiStrings,
    onAddInlineCategory: (name: String, onCreated: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (name: String, pricePaise: Long, categoryId: String, active: Boolean, photoBase64: String) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember(existingItem) { mutableStateOf(existingItem?.name.orEmpty()) }
    var priceText by remember(existingItem) {
        mutableStateOf(if (existingItem != null) BusinessDayUtils.formatPaiseForInput(existingItem.pricePaise) else "")
    }
    var selectedCategoryId by remember(existingItem, categories) {
        mutableStateOf(existingItem?.categoryId ?: categories.firstOrNull()?.id.orEmpty())
    }
    var active by remember(existingItem) { mutableStateOf(existingItem?.active ?: true) }
    var photoBase64 by remember(existingItem) { mutableStateOf(existingItem?.photoBase64.orEmpty()) }
    var imageError by remember { mutableStateOf<String?>(null) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var showNewCatRow by remember { mutableStateOf(false) }
    var newCatName by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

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

    val trimmedName = name.trim()
    val parsedPaise = BusinessDayUtils.parseRupeesToPaise(priceText)
    val isDuplicateInCategory = remember(trimmedName, selectedCategoryId, allItems, existingItem?.id) {
        trimmedName.isNotEmpty() && allItems.any {
            it.id != existingItem?.id &&
                it.categoryId == selectedCategoryId &&
                it.name.trim().equals(trimmedName, ignoreCase = true)
        }
    }
    val nameValid = trimmedName.length in 1..60 && !isDuplicateInCategory
    val priceValid = parsedPaise != null
    val categoryValid = selectedCategoryId.isNotBlank()
    val formValid = nameValid && priceValid && categoryValid

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingItem == null) strings.addItem else strings.edit,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ItemThumbnail(
                        name = trimmedName.ifEmpty { "A" },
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
                            modifier = Modifier.testTag("pick_item_photo_button")
                        ) {
                            Icon(AppIcons.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.pickPhoto)
                        }
                        if (photoBase64.isNotBlank()) {
                            TextButton(onClick = { photoBase64 = "" }) {
                                Text(strings.removePhoto, color = Chilli)
                            }
                        }
                    }
                }
                if (imageError != null) {
                    Text(imageError.orEmpty(), color = Chilli, style = MaterialTheme.typography.bodyMedium)
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 60) name = it },
                    label = { Text(strings.itemNameLabel) },
                    singleLine = true,
                    isError = name.isNotEmpty() && !nameValid,
                    supportingText = {
                        when {
                            isDuplicateInCategory -> Text(strings.errItemDuplicate, color = Chilli)
                            name.isNotEmpty() && trimmedName.isEmpty() -> Text(strings.errItemName, color = Chilli)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("item_name_input")
                )

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { input ->
                        if (input.length <= 9 && input.all { it.isDigit() || it == '.' }) {
                            priceText = input
                        }
                    },
                    label = { Text(strings.itemPriceLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = priceText.isNotEmpty() && !priceValid,
                    supportingText = {
                        if (priceText.isNotEmpty() && !priceValid) {
                            Text(strings.errItemPrice, color = Chilli)
                        } else if (existingItem != null) {
                            Text(strings.priceChangeNewOrdersNote)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("item_price_input")
                )

                val selectedCategoryName = categories.firstOrNull { it.id == selectedCategoryId }?.name.orEmpty()
                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedCategoryName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.itemCategoryLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                            .testTag("item_category_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    selectedCategoryId = cat.id
                                    categoryExpanded = false
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("+ ${strings.addNewCategoryInline}", color = BananaLeaf, fontWeight = FontWeight.SemiBold) },
                            onClick = {
                                categoryExpanded = false
                                showNewCatRow = true
                            }
                        )
                    }
                }

                if (showNewCatRow || categories.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = newCatName,
                            onValueChange = { if (it.length <= 40) newCatName = it },
                            label = { Text(strings.categoryNameLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val trimmed = newCatName.trim()
                                if (trimmed.isNotEmpty()) {
                                    onAddInlineCategory(trimmed) { newId ->
                                        selectedCategoryId = newId
                                        newCatName = ""
                                        showNewCatRow = false
                                    }
                                }
                            },
                            enabled = newCatName.trim().isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf)
                        ) {
                            Text(strings.add)
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.itemActiveLabel, style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = active,
                        onCheckedChange = { active = it },
                        modifier = Modifier.testTag("item_active_switch")
                    )
                }

                if (existingItem != null && onDelete != null) {
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Icon(AppIcons.DeleteOutline, contentDescription = null, tint = Chilli)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.deleteItem, color = Chilli)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedPaise != null) {
                        onSave(trimmedName, parsedPaise, selectedCategoryId, active, photoBase64)
                    }
                },
                enabled = formValid,
                colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                modifier = Modifier.testTag("save_item_button")
            ) {
                Text(strings.saveItem)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )

    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteItem) },
            text = { Text(strings.deleteItemConfirm) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Chilli)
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
