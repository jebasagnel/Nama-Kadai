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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.unit.sp
import com.example.data.model.ChairOccupancyStatus
import com.example.data.model.ChairState
import com.example.data.model.DietaryType
import com.example.data.model.DiningTable
import com.example.data.model.LinkedSeat
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.data.model.OrderType
import com.example.data.model.RestaurantOrder
import com.example.data.model.TableSeatAllocation
import com.example.data.model.UNASSIGNED_CATEGORY_ID
import com.example.data.model.buildChairId
import com.example.data.model.buildChairLabel
import com.example.data.model.mergeSeatAllocations
import com.example.i18n.UiStrings
import com.example.ui.theme.KadaiTheme
import com.example.util.BusinessDayUtils
import com.example.util.ImageEncodeResult
import com.example.util.ImageUtils
import kotlinx.coroutines.launch

@Composable
fun DietaryMark(
    isVeg: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 15.dp,
    contentDescription: String? = null
) {
    val markColor = if (isVeg) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.chilli
    val semanticsModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }
    Canvas(modifier = semanticsModifier.size(size)) {
        val strokePx = 1.35.dp.toPx().coerceAtLeast(1.5f)
        val half = strokePx / 2f
        val rectSize = Size(
            width = (this.size.width - strokePx).coerceAtLeast(1f),
            height = (this.size.height - strokePx).coerceAtLeast(1f)
        )
        val corner = 3.dp.toPx().coerceAtMost(rectSize.minDimension * 0.25f)
        drawRoundRect(
            color = markColor,
            topLeft = Offset(half, half),
            size = rectSize,
            cornerRadius = CornerRadius(corner, corner),
            style = Stroke(width = strokePx)
        )
        drawCircle(
            color = markColor,
            radius = this.size.minDimension * 0.24f,
            center = Offset(this.size.width / 2f, this.size.height / 2f)
        )
    }
}

@Composable
fun DietaryTypeSelector(
    selected: DietaryType,
    onSelect: (DietaryType) -> Unit,
    strings: UiStrings,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    enabled: Boolean = true,
    testTagPrefix: String = "dietary"
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val options = listOf(
            DietaryType.VEG to strings.vegLabel,
            DietaryType.NON_VEG to strings.nonVegLabel
        )
        options.forEach { (type, label) ->
            val isSelected = selected == type
            val isVeg = type == DietaryType.VEG
            val accent = if (isVeg) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.chilli
            val softBg = if (isVeg) KadaiTheme.colors.bananaLeafSoft else KadaiTheme.colors.chilliSoft
            Surface(
                shape = RoundedCornerShape(if (compact) 10.dp else 12.dp),
                color = if (isSelected) softBg else KadaiTheme.colors.surfaceWhite,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) accent else KadaiTheme.colors.steel
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = if (compact) 42.dp else 48.dp)
                    .clickable(enabled = enabled) { onSelect(type) }
                    .testTag("${testTagPrefix}_${type.wireValue}")
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = if (compact) 10.dp else 12.dp,
                        vertical = if (compact) 8.dp else 10.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    DietaryMark(isVeg = isVeg, size = if (compact) 13.dp else 15.dp)
                    Spacer(Modifier.width(if (compact) 6.dp else 8.dp))
                    Text(
                        text = label,
                        style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) accent else KadaiTheme.colors.filterCoffee,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun OfflineBanner(text: String) {
    Surface(
        color = KadaiTheme.colors.turmericSoft,
        border = BorderStroke(1.dp, KadaiTheme.colors.turmeric),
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
                tint = KadaiTheme.colors.filterCoffee,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = KadaiTheme.colors.filterCoffee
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
                color = KadaiTheme.colors.surfaceMuted,
                border = BorderStroke(1.dp, KadaiTheme.colors.steel),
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
        color = KadaiTheme.colors.chilliSoft,
        border = BorderStroke(1.dp, KadaiTheme.colors.chilli.copy(alpha = 0.35f)),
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
                tint = KadaiTheme.colors.chilli,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = KadaiTheme.colors.filterCoffee
            )
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                modifier = Modifier.testTag("retry_button")
            ) {
                Text(retryLabel)
            }
            if (secondaryLabel != null && onSecondary != null) {
                OutlinedButton(
                    onClick = onSecondary,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = KadaiTheme.colors.chilli),
                    border = BorderStroke(1.dp, KadaiTheme.colors.chilli.copy(alpha = 0.6f)),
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
    mergedSelectedSeats: Int = 0,
    chairStates: List<ChairState> = emptyList(),
    allowClickWhenFull: Boolean = false
) {
    val isFull = freeSeats <= 0
    val totalSeats = table.totalSeats.toInt().coerceAtLeast(1)
    val takenSeats = remember(chairStates, totalSeats, freeSeats) {
        if (chairStates.isNotEmpty()) {
            chairStates.count { it.status != ChairOccupancyStatus.FREE }.coerceIn(0, totalSeats)
        } else {
            (totalSeats - freeSeats).coerceIn(0, totalSeats)
        }
    }
    val linkedOwnerBadges = remember(chairStates) {
        chairStates
            .filter { it.status == ChairOccupancyStatus.OCCUPIED_LINKED && it.ownerBadge.isNotBlank() }
            .map { it.ownerBadge }
            .distinct()
    }
    val isHighlighted = selected || mergedSelectedSeats > 0

    val borderColor by animateColorAsState(
        targetValue = when {
            isHighlighted -> KadaiTheme.colors.bananaLeaf
            isFull -> KadaiTheme.colors.chilli.copy(alpha = 0.45f)
            else -> KadaiTheme.colors.steel
        },
        animationSpec = tween(180),
        label = "tableBorder"
    )
    val containerColor by animateColorAsState(
        targetValue = when {
            isHighlighted -> KadaiTheme.colors.bananaLeafSoft
            isFull -> KadaiTheme.colors.chilliSoft.copy(alpha = 0.55f)
            else -> KadaiTheme.colors.surfaceWhite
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
                if (onClick != null && (!isFull || allowClickWhenFull)) {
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
                    color = KadaiTheme.colors.filterCoffee,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (mergedSelectedSeats > 0) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = KadaiTheme.colors.bananaLeaf
                    ) {
                        Text(
                            text = strings.linkedSeatsCountLabel.format(mergedSelectedSeats),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = KadaiTheme.colors.onBananaLeaf,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else if (linkedOwnerBadges.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = KadaiTheme.colors.turmericSoft,
                        border = BorderStroke(1.dp, KadaiTheme.colors.turmeric)
                    ) {
                        Text(
                            text = linkedOwnerBadges.joinToString(" "),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = KadaiTheme.colors.filterCoffee,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (chairStates.isNotEmpty()) {
                    chairStates.forEach { state ->
                        ChairDot(
                            isTaken = state.status != ChairOccupancyStatus.FREE,
                            isFullTable = isFull
                        )
                    }
                } else {
                    repeat(totalSeats) { index ->
                        val isTaken = index < takenSeats
                        ChairDot(
                            isTaken = isTaken,
                            isFullTable = isFull
                        )
                    }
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
                    color = if (isFull) KadaiTheme.colors.chilli else KadaiTheme.colors.bananaLeaf
                )
                Text(
                    text = "$takenSeats/$totalSeats",
                    style = MaterialTheme.typography.labelSmall,
                    color = KadaiTheme.colors.filterCoffeeMuted
                )
            }
        }
    }
}

@Composable
private fun ChairDot(isTaken: Boolean, isFullTable: Boolean) {
    val chairTint by animateColorAsState(
        targetValue = when {
            !isTaken -> KadaiTheme.colors.bananaLeaf
            isFullTable -> KadaiTheme.colors.chilli
            else -> KadaiTheme.colors.filterCoffeeMuted.copy(alpha = 0.55f)
        },
        animationSpec = tween(180),
        label = "chairTint"
    )
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (!isTaken) KadaiTheme.colors.turmericSoft else if (isFullTable) KadaiTheme.colors.chilliSoft else KadaiTheme.colors.surfaceMuted,
        border = BorderStroke(1.dp, if (!isTaken) KadaiTheme.colors.turmeric else chairTint.copy(alpha = 0.4f)),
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
    modifier: Modifier = Modifier,
    chairStates: List<ChairState> = emptyList(),
    onTapLinkedChair: ((ChairState) -> Unit)? = null
) {
    val effectiveTakenCount = remember(chairStates, takenSeats) {
        if (chairStates.isNotEmpty()) {
            chairStates.count { it.status != ChairOccupancyStatus.FREE }
        } else {
            takenSeats
        }
    }
    val freeCount = (totalSeats - effectiveTakenCount).coerceAtLeast(0)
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
                color = KadaiTheme.colors.filterCoffee
            )
            Text(
                text = strings.seatSelectedCountMsg.format(selectedIndices.size),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = KadaiTheme.colors.bananaLeaf
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                color = KadaiTheme.colors.bananaLeafSoft,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = strings.availableSeatsCountLabel.format(freeCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = KadaiTheme.colors.bananaLeaf,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Surface(
                color = KadaiTheme.colors.surfaceMuted,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = strings.occupiedSeatsCountLabel.format(effectiveTakenCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = KadaiTheme.colors.filterCoffeeMuted,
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
                val state = chairStates.getOrNull(index)
                val isLinked = state != null && state.status == ChairOccupancyStatus.OCCUPIED_LINKED
                val isOccupied = if (state != null) {
                    state.status != ChairOccupancyStatus.FREE
                } else {
                    index < takenSeats
                }
                val isSelected = !isOccupied && selectedIndices.contains(index)
                val bgColor by animateColorAsState(
                    targetValue = when {
                        isOccupied -> KadaiTheme.colors.surfaceMuted
                        isSelected -> KadaiTheme.colors.bananaLeaf
                        else -> KadaiTheme.colors.turmericSoft
                    },
                    animationSpec = tween(160),
                    label = "chairBg_$index"
                )
                val borderColor by animateColorAsState(
                    targetValue = when {
                        isOccupied -> KadaiTheme.colors.steel
                        isSelected -> KadaiTheme.colors.bananaLeaf
                        else -> KadaiTheme.colors.turmeric
                    },
                    animationSpec = tween(160),
                    label = "chairBorder_$index"
                )
                val iconTint = when {
                    isOccupied -> KadaiTheme.colors.filterCoffeeMuted.copy(alpha = 0.45f)
                    isSelected -> KadaiTheme.colors.onBananaLeaf
                    else -> KadaiTheme.colors.filterCoffee
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bgColor,
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
                    modifier = Modifier
                        .widthIn(min = 52.dp)
                        .heightIn(min = 52.dp)
                        .then(
                            when {
                                !isOccupied -> Modifier.clickable { onToggleSeat(index) }
                                state != null && state.status == ChairOccupancyStatus.OCCUPIED_LINKED && onTapLinkedChair != null -> {
                                    Modifier.clickable { onTapLinkedChair(state) }
                                }
                                else -> Modifier
                            }
                        )
                        .semantics {
                            contentDescription = if (state != null && state.status == ChairOccupancyStatus.OCCUPIED_LINKED && state.ownerBadge.isNotBlank()) {
                                "Seat ${index + 1}, ${state.ownerBadge}"
                            } else {
                                "Seat ${index + 1}"
                            }
                        }
                        .testTag("chair_seat_$index")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.EventSeat,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = iconTint,
                            fontWeight = FontWeight.Bold
                        )
                        if (isLinked && state.ownerBadge.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = KadaiTheme.colors.turmericSoft,
                                border = BorderStroke(0.75.dp, KadaiTheme.colors.turmeric)
                            ) {
                                Text(
                                    text = state.ownerBadge,
                                    fontSize = 9.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KadaiTheme.colors.filterCoffee,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LinkSeatsBottomSheet(
    primaryTableId: String,
    primaryTableName: String,
    primarySeatsCount: Int,
    otherTables: List<DiningTable>,
    chairStatesByTable: Map<String, List<ChairState>>,
    currentOrderId: String?,
    initialLinkedSeats: List<LinkedSeat>,
    strings: UiStrings,
    onDismiss: () -> Unit,
    onApply: (List<LinkedSeat>) -> Unit,
    onTapOtherLinkedChair: ((ChairState) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val candidateTables = remember(otherTables, primaryTableId) {
        otherTables.filter { it.id != primaryTableId }
    }
    val selectedByChairId = remember(initialLinkedSeats, primaryTableId) {
        mutableStateMapOf<String, LinkedSeat>().apply {
            initialLinkedSeats
                .filter { it.tableId.isNotBlank() && it.chairId.isNotBlank() && it.tableId != primaryTableId }
                .forEach { put(it.chairId, it) }
        }
    }

    val selectedCount by remember { derivedStateOf { selectedByChairId.size } }
    val previewSummary by remember(primaryTableId, primaryTableName, primarySeatsCount) {
        derivedStateOf {
            val base = TableSeatAllocation(
                tableId = primaryTableId,
                tableName = primaryTableName,
                seatsCount = primarySeatsCount.coerceAtLeast(1).toLong()
            )
            val linkedAllocs = selectedByChairId.values
                .groupBy { it.tableId }
                .map { (tid, seats) ->
                    TableSeatAllocation(
                        tableId = tid,
                        tableName = seats.first().tableName,
                        seatsCount = seats.size.toLong()
                    )
                }
            mergeSeatAllocations(listOf(base) + linkedAllocs)
        }
    }
    val totalCombinedSeats by remember {
        derivedStateOf { previewSummary.sumOf { it.seatsCount.toInt() } }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KadaiTheme.colors.surfaceWhite,
        contentColor = KadaiTheme.colors.filterCoffee
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = AppIcons.TableRestaurant,
                    contentDescription = null,
                    tint = KadaiTheme.colors.bananaLeaf
                )
                Text(
                    text = strings.linkSeatsTitle.format(primaryTableName.ifBlank { primaryTableId }),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = KadaiTheme.colors.filterCoffee,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = strings.linkSeatsHint,
                style = MaterialTheme.typography.bodyMedium,
                color = KadaiTheme.colors.filterCoffeeMuted
            )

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
                    Text(
                        text = strings.mergedTotalGuestsLabel.format(totalCombinedSeats),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KadaiTheme.colors.bananaLeaf
                    )
                    Text(
                        text = previewSummary.joinToString(" + ") { "${it.tableName} (${it.seatsCount})" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = KadaiTheme.colors.filterCoffee
                    )
                }
            }

            if (candidateTables.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = KadaiTheme.colors.surfaceMuted,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.noOtherTablesToLinkMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = KadaiTheme.colors.filterCoffeeMuted,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(candidateTables, key = { it.id }, contentType = { "link_table_group" }) { tbl ->
                        val states = chairStatesByTable[tbl.id].orEmpty()
                        val effectiveTotal = tbl.totalSeats.toInt().coerceAtLeast(1)
                        val freeOrOwnedCount = remember(states, currentOrderId, selectedCount) {
                            states.count { st ->
                                st.status == ChairOccupancyStatus.FREE ||
                                    (st.status == ChairOccupancyStatus.OCCUPIED_LINKED &&
                                        currentOrderId != null &&
                                        st.ownerOrder?.id == currentOrderId)
                            }
                        }
                        val selectedInTable = remember(states, selectedCount) {
                            states.count { selectedByChairId.containsKey(it.chairId) }
                        }

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (selectedInTable > 0) KadaiTheme.colors.bananaLeafSoft.copy(alpha = 0.45f) else KadaiTheme.colors.surfaceWhite,
                            border = BorderStroke(
                                width = if (selectedInTable > 0) 2.dp else 1.dp,
                                color = if (selectedInTable > 0) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.steel
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("link_table_item_${tbl.id}")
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
                                    Text(
                                        text = tbl.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = KadaiTheme.colors.filterCoffee
                                    )
                                    Text(
                                        text = if (selectedInTable > 0) {
                                            strings.linkedSeatsCountLabel.format(selectedInTable)
                                        } else {
                                            strings.freeLabel.format(freeOrOwnedCount)
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selectedInTable > 0 || freeOrOwnedCount > 0) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.chilli,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val renderedStates = if (states.size == effectiveTotal) {
                                        states
                                    } else {
                                        List(effectiveTotal) { idx ->
                                            states.getOrNull(idx) ?: ChairState(
                                                tableId = tbl.id,
                                                tableName = tbl.name,
                                                chairIndex = idx,
                                                chairId = buildChairId(tbl.id, idx),
                                                chairLabel = buildChairLabel(idx),
                                                status = ChairOccupancyStatus.FREE
                                            )
                                        }
                                    }
                                    renderedStates.forEach { state ->
                                        val isOwnedByCurrentOrder = state.status == ChairOccupancyStatus.OCCUPIED_LINKED &&
                                            currentOrderId != null &&
                                            state.ownerOrder?.id == currentOrderId
                                        val isSelectable = state.status == ChairOccupancyStatus.FREE || isOwnedByCurrentOrder
                                        val isOtherLinked = state.status == ChairOccupancyStatus.OCCUPIED_LINKED && !isOwnedByCurrentOrder
                                        val isSelected = isSelectable && selectedByChairId.containsKey(state.chairId)

                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = when {
                                                !isSelectable -> KadaiTheme.colors.surfaceMuted
                                                isSelected -> KadaiTheme.colors.bananaLeaf
                                                else -> KadaiTheme.colors.turmericSoft
                                            },
                                            border = BorderStroke(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = when {
                                                    !isSelectable -> KadaiTheme.colors.steel
                                                    isSelected -> KadaiTheme.colors.bananaLeaf
                                                    else -> KadaiTheme.colors.turmeric
                                                }
                                            ),
                                            modifier = Modifier
                                                .widthIn(min = 52.dp)
                                                .heightIn(min = 52.dp)
                                                .then(
                                                    when {
                                                        isSelectable -> Modifier.clickable {
                                                            if (selectedByChairId.containsKey(state.chairId)) {
                                                                selectedByChairId.remove(state.chairId)
                                                            } else {
                                                                selectedByChairId[state.chairId] = LinkedSeat(
                                                                    tableId = tbl.id,
                                                                    tableName = tbl.name,
                                                                    chairId = state.chairId,
                                                                    chairLabel = state.chairLabel
                                                                )
                                                            }
                                                        }
                                                        isOtherLinked && onTapOtherLinkedChair != null -> {
                                                            Modifier.clickable { onTapOtherLinkedChair(state) }
                                                        }
                                                        else -> Modifier
                                                    }
                                                )
                                                .semantics {
                                                    contentDescription = "${tbl.name} ${state.chairLabel}"
                                                }
                                                .testTag("link_chair_${state.chairId}")
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = AppIcons.EventSeat,
                                                    contentDescription = null,
                                                    tint = when {
                                                        !isSelectable -> KadaiTheme.colors.filterCoffeeMuted.copy(alpha = 0.45f)
                                                        isSelected -> KadaiTheme.colors.onBananaLeaf
                                                        else -> KadaiTheme.colors.filterCoffee
                                                    },
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "${state.chairIndex + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = when {
                                                        !isSelectable -> KadaiTheme.colors.filterCoffeeMuted.copy(alpha = 0.45f)
                                                        isSelected -> KadaiTheme.colors.onBananaLeaf
                                                        else -> KadaiTheme.colors.filterCoffee
                                                    },
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (isOtherLinked && state.ownerBadge.isNotBlank()) {
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = KadaiTheme.colors.turmericSoft,
                                                        border = BorderStroke(0.75.dp, KadaiTheme.colors.turmeric)
                                                    ) {
                                                        Text(
                                                            text = state.ownerBadge,
                                                            fontSize = 9.sp,
                                                            lineHeight = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = KadaiTheme.colors.filterCoffee,
                                                            maxLines = 1,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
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
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("link_seats_cancel_button")
                ) {
                    Text(
                        text = strings.cancel,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = { onApply(selectedByChairId.values.toList()) },
                    colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("link_seats_apply_button")
                ) {
                    Text(
                        text = strings.applyLinkedSeats,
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

@Composable
fun LinkedChairActionDialog(
    chairState: ChairState,
    strings: UiStrings,
    onDismiss: () -> Unit,
    onOpenPrimaryBill: ((RestaurantOrder) -> Unit)? = null,
    onUnlinkSeat: ((RestaurantOrder, String) -> Unit)? = null
) {
    val ownerOrder = chairState.ownerOrder
    val primaryName = chairState.ownerPrimaryTableName
        .ifBlank { ownerOrder?.primaryTableNameOnly().orEmpty() }
        .ifBlank { "Primary" }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "${chairState.tableName} · ${chairState.chairLabel}",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.linkedChairOwnedByMsg.format(primaryName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = KadaiTheme.colors.filterCoffee
                )
                if (ownerOrder != null && onOpenPrimaryBill != null) {
                    Button(
                        onClick = { onOpenPrimaryBill(ownerOrder) },
                        colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("linked_chair_open_bill")
                    ) {
                        Text(
                            text = strings.openPrimaryBill.format(primaryName),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (ownerOrder != null && onUnlinkSeat != null) {
                    OutlinedButton(
                        onClick = { onUnlinkSeat(ownerOrder, chairState.chairId) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = KadaiTheme.colors.chilli),
                        border = BorderStroke(1.dp, KadaiTheme.colors.chilli),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("linked_chair_unlink_seat")
                    ) {
                        Text(
                            text = strings.unlinkThisSeat,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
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
                    tint = KadaiTheme.colors.bananaLeaf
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
                    color = KadaiTheme.colors.filterCoffeeMuted
                )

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
                        Text(
                            text = strings.mergedTotalGuestsLabel.format(totalSeatsCombined),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = KadaiTheme.colors.bananaLeaf
                        )
                        if (previewCombined.isNotEmpty()) {
                            Text(
                                text = previewCombined.joinToString(" + ") { "${it.tableName} (${it.seatsCount})" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = KadaiTheme.colors.filterCoffee
                            )
                        }
                    }
                }

                if (candidateTables.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = KadaiTheme.colors.surfaceMuted,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.noOtherFreeTablesMsg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = KadaiTheme.colors.filterCoffeeMuted,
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
                                color = if (selectedCount > 0) KadaiTheme.colors.bananaLeafSoft.copy(alpha = 0.45f) else KadaiTheme.colors.surfaceWhite,
                                border = BorderStroke(
                                    width = if (selectedCount > 0) 2.dp else 1.dp,
                                    color = if (selectedCount > 0) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.steel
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
                                                color = KadaiTheme.colors.filterCoffee
                                            )
                                            Text(
                                                text = strings.freeLabel.format(free),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = KadaiTheme.colors.bananaLeaf,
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
                                                    isOccupied -> KadaiTheme.colors.surfaceMuted
                                                    isSelected -> KadaiTheme.colors.bananaLeaf
                                                    else -> KadaiTheme.colors.turmericSoft
                                                },
                                                border = BorderStroke(
                                                    width = if (isSelected) 2.dp else 1.dp,
                                                    color = when {
                                                        isOccupied -> KadaiTheme.colors.steel
                                                        isSelected -> KadaiTheme.colors.bananaLeaf
                                                        else -> KadaiTheme.colors.turmeric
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
                                                            isOccupied -> KadaiTheme.colors.filterCoffeeMuted.copy(alpha = 0.4f)
                                                            isSelected -> KadaiTheme.colors.onBananaLeaf
                                                            else -> KadaiTheme.colors.filterCoffee
                                                        },
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = "${index + 1}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = when {
                                                            isOccupied -> KadaiTheme.colors.filterCoffeeMuted.copy(alpha = 0.4f)
                                                            isSelected -> KadaiTheme.colors.onBananaLeaf
                                                            else -> KadaiTheme.colors.filterCoffee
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
                colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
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
    val currentBitmap = bitmap
    if (currentBitmap != null) {
        Image(
            bitmap = currentBitmap.asImageBitmap(),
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
                .background(KadaiTheme.colors.bananaLeafSoft)
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = KadaiTheme.colors.bananaLeaf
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
            color = KadaiTheme.colors.surfaceMuted,
            border = BorderStroke(1.dp, KadaiTheme.colors.steel)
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
                    tint = if (canDecrement) KadaiTheme.colors.filterCoffee else KadaiTheme.colors.filterCoffeeMuted.copy(alpha = 0.4f)
                )
            }
        }
        Text(
            text = quantity.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = KadaiTheme.colors.filterCoffee,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Surface(
            shape = CircleShape,
            color = KadaiTheme.colors.bananaLeafSoft,
            border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf.copy(alpha = 0.4f))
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
                    tint = if (canIncrement) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.filterCoffeeMuted.copy(alpha = 0.4f)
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
    modifier: Modifier = Modifier,
    isStalePastCutoff: Boolean = false,
    staleBadgeText: String = "",
    settleLabel: String = "",
    onQuickSettle: (() -> Unit)? = null,
    tableManagementEnabled: Boolean = true,
    isCancelled: Boolean = false,
    cancelledBadgeText: String = "",
    kdsBadgeText: String = "",
    kdsBadgeAlert: Boolean = false,
    kdsBadgeReady: Boolean = false
) {
    val isTakeaway = order.typeEnum == OrderType.TAKEAWAY
    val title = order.displayOrderTitle(
        dineInFallback = strings.dineInLabel,
        takeawayFallback = strings.takeawayLabel,
        tableOrderLabel = tableOrderNumber?.let { strings.orderLabel.format(it) },
        includeCustomer = true
    )
    val createdMillis = order.createdAt?.toDate()?.time ?: System.currentTimeMillis()
    val elapsed = BusinessDayUtils.formatElapsedMinutes(createdMillis)

    val haptics = rememberKadaiHaptics()
    val cardInteraction = remember { MutableInteractionSource() }
    val highlightColor = when {
        selected -> KadaiTheme.colors.bananaLeaf
        isCancelled -> KadaiTheme.colors.chilli.copy(alpha = 0.4f)
        isStalePastCutoff -> KadaiTheme.colors.chilli.copy(alpha = 0.45f)
        else -> null
    }

    Surface(
        onClick = {
            haptics.tick()
            onClick()
        },
        interactionSource = cardInteraction,
        shape = MaterialTheme.shapes.large,
        color = if (selected) KadaiTheme.colors.bananaLeafSoft else KadaiTheme.colors.surfaceWhite,
        shadowElevation = kadaiCardElevation(isSelected = selected),
        border = kadaiCardBorder(
            highlightColor = highlightColor,
            highlightWidth = if (selected) 2.dp else 1.dp
        ),
        modifier = modifier
            .fillMaxWidth()
            .tactilePressScale(cardInteraction)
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
                    .background(
                        when {
                            isCancelled || isStalePastCutoff -> KadaiTheme.colors.chilliSoft
                            isTakeaway -> KadaiTheme.colors.turmericSoft
                            else -> KadaiTheme.colors.bananaLeafSoft
                        }
                    )
            ) {
                Icon(
                    imageVector = if (isTakeaway) AppIcons.TakeoutDining else AppIcons.Restaurant,
                    contentDescription = null,
                    tint = when {
                        isCancelled || isStalePastCutoff -> KadaiTheme.colors.chilli
                        isTakeaway -> KadaiTheme.colors.filterCoffee
                        else -> KadaiTheme.colors.bananaLeaf
                    }
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KadaiTheme.colors.filterCoffee,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val metaParts = buildList {
                    if (!tableManagementEnabled || order.tableId.isBlank()) {
                        add(if (isTakeaway) strings.takeawayLabel else strings.dineInLabel)
                    }
                    if (tableManagementEnabled && !isTakeaway && order.peopleCount > 0) {
                        add(strings.peopleCountShort.format(order.peopleCount.toInt()))
                    }
                    if (tableManagementEnabled && !isTakeaway && order.linkedSeats.isNotEmpty()) {
                        add(strings.linkedSeatsCountLabel.format(order.linkedSeats.size))
                    }
                    add(strings.itemsCountShort.format(order.totalItemsCount))
                    add(elapsed)
                }
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = KadaiTheme.colors.filterCoffeeMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val comboLines = remember(order.lines) {
                    order.lines.filter { it.comboBreakdown.isNotBlank() }
                }
                if (comboLines.isNotEmpty()) {
                    val comboSummary = comboLines.joinToString(" · ") {
                        "${it.itemName}: ${it.comboBreakdown}"
                    }
                    Text(
                        text = comboSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = KadaiTheme.colors.filterCoffeeMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (order.isSplitPayment()) {
                    Surface(
                        color = KadaiTheme.colors.bananaLeafSoft,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.testTag("order_split_badge_${order.id}")
                    ) {
                        Text(
                            text = order.splitBreakdownText(),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = KadaiTheme.colors.bananaLeaf,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (isCancelled && cancelledBadgeText.isNotBlank()) {
                    Surface(
                        color = KadaiTheme.colors.chilliSoft,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.testTag("order_cancelled_badge_${order.id}")
                    ) {
                        Text(
                            text = cancelledBadgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = KadaiTheme.colors.chilli,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (kdsBadgeText.isNotBlank()) {
                    Surface(
                        color = when {
                            kdsBadgeAlert -> KadaiTheme.colors.chilliSoft
                            kdsBadgeReady -> KadaiTheme.colors.bananaLeafSoft
                            else -> KadaiTheme.colors.turmericSoft
                        },
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.testTag("order_kds_badge_${order.id}")
                    ) {
                        Text(
                            text = kdsBadgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                kdsBadgeAlert -> KadaiTheme.colors.chilli
                                kdsBadgeReady -> KadaiTheme.colors.bananaLeaf
                                else -> KadaiTheme.colors.filterCoffee
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (isStalePastCutoff && staleBadgeText.isNotBlank()) {
                    Surface(
                        color = KadaiTheme.colors.chilliSoft,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.testTag("order_stale_badge_${order.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Schedule,
                                contentDescription = null,
                                tint = KadaiTheme.colors.chilli,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = staleBadgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = KadaiTheme.colors.chilli,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RollingNumberText(
                    numericValue = order.totalPaise,
                    formattedText = BusinessDayUtils.formatRupees(order.totalPaise),
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = if (isCancelled) KadaiTheme.colors.chilli else KadaiTheme.colors.filterCoffee
                )
                if (isStalePastCutoff && onQuickSettle != null && settleLabel.isNotBlank()) {
                    OutlinedButton(
                        onClick = onQuickSettle,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, KadaiTheme.colors.chilli.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = KadaiTheme.colors.chilliSoft,
                            contentColor = KadaiTheme.colors.chilli
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("order_quick_settle_${order.id}")
                    ) {
                        Text(
                            text = settleLabel,
                            style = MaterialTheme.typography.labelMedium,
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
}

enum class ItemNameError {
    REQUIRED_OR_TOO_LONG,
    DUPLICATE
}

data class ItemEditorFormState(
    val name: String = "",
    val priceText: String = "",
    val selectedCategoryId: String = "",
    val active: Boolean = true,
    val photoBase64: String = "",
    val dietaryType: DietaryType = DietaryType.VEG,
    val attemptedSave: Boolean = false,
    val nameInteracted: Boolean = false,
    val priceInteracted: Boolean = false,
    val categoryInteracted: Boolean = false
) {
    val trimmedName: String get() = name.trim()
    val parsedPaise: Long? get() = BusinessDayUtils.parseRupeesToPaise(priceText)

    fun isDuplicateInCategory(allItems: List<MenuItem>, existingItemId: String?): Boolean {
        return trimmedName.isNotEmpty() && allItems.any {
            it.id != existingItemId &&
                it.categoryId == selectedCategoryId &&
                it.name.trim().equals(trimmedName, ignoreCase = true)
        }
    }

    fun nameErrorType(allItems: List<MenuItem>, existingItemId: String?): ItemNameError? {
        if (trimmedName.length !in 1..60) return ItemNameError.REQUIRED_OR_TOO_LONG
        if (isDuplicateInCategory(allItems, existingItemId)) return ItemNameError.DUPLICATE
        return null
    }

    fun isPriceValid(): Boolean = parsedPaise != null

    fun isCategoryValid(): Boolean = selectedCategoryId.isNotBlank()

    fun shouldShowNameError(allItems: List<MenuItem>, existingItemId: String?): Boolean =
        (nameInteracted || attemptedSave) && nameErrorType(allItems, existingItemId) != null

    fun shouldShowPriceError(): Boolean =
        (priceInteracted || attemptedSave) && !isPriceValid()

    fun shouldShowCategoryError(): Boolean =
        (categoryInteracted || attemptedSave) && !isCategoryValid()

    fun isFormValid(allItems: List<MenuItem>, existingItemId: String?): Boolean =
        nameErrorType(allItems, existingItemId) == null && isPriceValid() && isCategoryValid()

    fun withAttemptedSave(): ItemEditorFormState = copy(attemptedSave = true)

    fun resetValidationFlags(): ItemEditorFormState = copy(
        attemptedSave = false,
        nameInteracted = false,
        priceInteracted = false,
        categoryInteracted = false
    )

    companion object {
        fun initial(
            existingItem: MenuItem?,
            categories: List<MenuCategory>
        ): ItemEditorFormState = ItemEditorFormState(
            name = existingItem?.name.orEmpty(),
            priceText = if (existingItem != null) {
                BusinessDayUtils.formatPaiseForInput(existingItem.pricePaise)
            } else {
                ""
            },
            selectedCategoryId = existingItem?.categoryId ?: categories.firstOrNull()?.id.orEmpty(),
            active = existingItem?.active ?: true,
            photoBase64 = existingItem?.photoBase64.orEmpty(),
            dietaryType = existingItem?.dietaryEnum ?: DietaryType.VEG,
            attemptedSave = false,
            nameInteracted = false,
            priceInteracted = false,
            categoryInteracted = false
        )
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
    onSave: (name: String, pricePaise: Long, categoryId: String, active: Boolean, photoBase64: String, dietaryType: DietaryType) -> Unit,
    onDelete: (() -> Unit)? = null,
    showDietarySelector: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var formState by remember(existingItem?.id) {
        mutableStateOf(ItemEditorFormState.initial(existingItem, categories))
    }
    var nameHadFocus by remember(existingItem?.id) { mutableStateOf(false) }
    var priceHadFocus by remember(existingItem?.id) { mutableStateOf(false) }
    var imageError by remember(existingItem?.id) { mutableStateOf<String?>(null) }
    var categoryExpanded by remember(existingItem?.id) { mutableStateOf(false) }
    var showNewCatRow by remember(existingItem?.id) { mutableStateOf(false) }
    var newCatName by remember(existingItem?.id) { mutableStateOf("") }
    var showDeleteConfirm by remember(existingItem?.id) { mutableStateOf(false) }

    LaunchedEffect(categories, existingItem?.id) {
        if (formState.selectedCategoryId.isBlank() && !formState.categoryInteracted) {
            val defaultCategoryId = existingItem?.categoryId?.takeIf { it.isNotBlank() }
                ?: categories.firstOrNull()?.id.orEmpty()
            if (defaultCategoryId.isNotBlank()) {
                formState = formState.copy(selectedCategoryId = defaultCategoryId)
            }
        }
    }

    DisposableEffect(existingItem?.id) {
        onDispose {
            formState = ItemEditorFormState.initial(existingItem, categories)
        }
    }

    val handleDismiss = {
        formState = ItemEditorFormState.initial(existingItem, categories)
        onDismiss()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                imageError = null
                when (val result = ImageUtils.processSquareThumbnail(context, uri)) {
                    is ImageEncodeResult.Success -> {
                        formState = formState.copy(photoBase64 = result.base64)
                    }
                    ImageEncodeResult.TooLarge -> imageError = strings.errImageTooLarge
                    ImageEncodeResult.InvalidImage -> imageError = strings.errImageInvalid
                }
            }
        }
    }

    val nameErrorType = remember(
        formState.name,
        formState.selectedCategoryId,
        allItems,
        existingItem?.id
    ) {
        formState.nameErrorType(allItems, existingItem?.id)
    }
    val showNameError = formState.shouldShowNameError(allItems, existingItem?.id)
    val showPriceError = formState.shouldShowPriceError()
    val showCategoryError = formState.shouldShowCategoryError()

    AlertDialog(
        onDismissRequest = handleDismiss,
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
                        name = formState.trimmedName.ifEmpty { "A" },
                        photoBase64 = formState.photoBase64,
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
                        if (formState.photoBase64.isNotBlank()) {
                            TextButton(onClick = { formState = formState.copy(photoBase64 = "") }) {
                                Text(strings.removePhoto, color = KadaiTheme.colors.chilli)
                            }
                        }
                    }
                }
                if (imageError != null) {
                    Text(imageError.orEmpty(), color = KadaiTheme.colors.chilli, style = MaterialTheme.typography.bodyMedium)
                }

                OutlinedTextField(
                    value = formState.name,
                    onValueChange = { input ->
                        if (input.length <= 60) {
                            formState = formState.copy(
                                name = input,
                                nameInteracted = true
                            )
                        }
                    },
                    label = { Text(strings.itemNameLabel) },
                    singleLine = true,
                    isError = showNameError,
                    supportingText = if (showNameError) {
                        {
                            Text(
                                text = if (nameErrorType == ItemNameError.DUPLICATE) {
                                    strings.errItemDuplicate
                                } else {
                                    strings.errItemName
                                },
                                color = KadaiTheme.colors.chilli
                            )
                        }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) {
                                nameHadFocus = true
                            } else if (nameHadFocus && !formState.nameInteracted) {
                                formState = formState.copy(nameInteracted = true)
                            }
                        }
                        .testTag("item_name_input")
                )

                OutlinedTextField(
                    value = formState.priceText,
                    onValueChange = { input ->
                        if (input.length <= 9 && input.all { it.isDigit() || it == '.' }) {
                            formState = formState.copy(
                                priceText = input,
                                priceInteracted = true
                            )
                        }
                    },
                    label = { Text(strings.itemPriceLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = showPriceError,
                    supportingText = when {
                        showPriceError -> {
                            { Text(strings.errItemPrice, color = KadaiTheme.colors.chilli) }
                        }
                        existingItem != null -> {
                            { Text(strings.priceChangeNewOrdersNote) }
                        }
                        else -> null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) {
                                priceHadFocus = true
                            } else if (priceHadFocus && !formState.priceInteracted) {
                                formState = formState.copy(priceInteracted = true)
                            }
                        }
                        .testTag("item_price_input")
                )

                val selectedCategoryName = categories.firstOrNull { it.id == formState.selectedCategoryId }?.name
                    ?: if (formState.selectedCategoryId == UNASSIGNED_CATEGORY_ID) {
                        strings.unassignedCategoryLabel
                    } else {
                        ""
                    }
                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { expanded ->
                        if (!expanded && categoryExpanded) {
                            formState = formState.copy(categoryInteracted = true)
                        }
                        categoryExpanded = expanded
                    }
                ) {
                    OutlinedTextField(
                        value = selectedCategoryName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.itemCategoryLabel) },
                        isError = showCategoryError,
                        supportingText = if (showCategoryError) {
                            { Text(strings.errCategoryEmpty, color = KadaiTheme.colors.chilli) }
                        } else null,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth()
                            .testTag("item_category_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = {
                            categoryExpanded = false
                            formState = formState.copy(categoryInteracted = true)
                        }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    formState = formState.copy(
                                        selectedCategoryId = cat.id,
                                        categoryInteracted = true
                                    )
                                    categoryExpanded = false
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(strings.unassignedCategoryLabel, color = KadaiTheme.colors.filterCoffeeMuted) },
                            onClick = {
                                formState = formState.copy(
                                    selectedCategoryId = UNASSIGNED_CATEGORY_ID,
                                    categoryInteracted = true
                                )
                                categoryExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("+ ${strings.addNewCategoryInline}", color = KadaiTheme.colors.bananaLeaf, fontWeight = FontWeight.SemiBold) },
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
                                        formState = formState.copy(
                                            selectedCategoryId = newId,
                                            categoryInteracted = true
                                        )
                                        newCatName = ""
                                        showNewCatRow = false
                                    }
                                }
                            },
                            enabled = newCatName.trim().isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf)
                        ) {
                            Text(strings.add)
                        }
                    }
                }

                if (showDietarySelector) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.dietaryTypeLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = KadaiTheme.colors.filterCoffeeMuted
                        )
                        DietaryTypeSelector(
                            selected = formState.dietaryType,
                            onSelect = { formState = formState.copy(dietaryType = it) },
                            strings = strings,
                            testTagPrefix = "item_editor_dietary"
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.itemActiveLabel, style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = formState.active,
                        onCheckedChange = { formState = formState.copy(active = it) },
                        modifier = Modifier.testTag("item_active_switch")
                    )
                }

                if (existingItem != null && onDelete != null) {
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Icon(AppIcons.DeleteOutline, contentDescription = null, tint = KadaiTheme.colors.chilli)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.deleteItem, color = KadaiTheme.colors.chilli)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val submitted = formState.withAttemptedSave()
                    formState = submitted
                    val paise = submitted.parsedPaise
                    if (submitted.isFormValid(allItems, existingItem?.id) && paise != null) {
                        formState = submitted.resetValidationFlags()
                        onSave(
                            submitted.trimmedName,
                            paise,
                            submitted.selectedCategoryId,
                            submitted.active,
                            submitted.photoBase64,
                            submitted.dietaryType
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                modifier = Modifier.testTag("save_item_button")
            ) {
                Text(strings.saveItem)
            }
        },
        dismissButton = {
            TextButton(onClick = handleDismiss) {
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
