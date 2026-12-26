package com.example.ui.kds

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.UiStrings
import com.example.kds.KitchenCancelReason
import com.example.kds.KitchenTicket
import com.example.kds.KitchenTicketItem
import com.example.kds.TicketItemStatus
import com.example.kds.TicketStatus
import com.example.security.PinAttemptLimiter
import com.example.ui.components.PasscodeTextField
import com.example.ui.components.rememberKadaiHaptics
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import com.example.util.BusinessDayUtils

internal fun ticketStatusLabel(status: TicketStatus, strings: UiStrings): String = when (status) {
    TicketStatus.NEW -> strings.kdsStatusNew
    TicketStatus.PREPARING -> strings.kdsStatusPreparing
    TicketStatus.READY -> strings.kdsStatusReady
    TicketStatus.SERVED -> strings.kdsStatusServed
    TicketStatus.CANCELLED -> strings.kdsStatusCancelled
}

internal fun itemStatusLabel(status: TicketItemStatus, strings: UiStrings): String = when (status) {
    TicketItemStatus.QUEUED -> strings.kdsItemQueued
    TicketItemStatus.COOKING -> strings.kdsItemCooking
    TicketItemStatus.DONE -> strings.kdsItemDone
    TicketItemStatus.OUT_OF_STOCK -> strings.kdsItemOutOfStock
}

internal fun cancelReasonLabel(reason: KitchenCancelReason, strings: UiStrings): String = when (reason) {
    KitchenCancelReason.OUT_OF_STOCK -> strings.kdsReasonOutOfStock
    KitchenCancelReason.DUPLICATE -> strings.kdsReasonDuplicate
    KitchenCancelReason.CUSTOMER_CHANGE -> strings.kdsReasonCustomerChange
}

@Composable
fun ChefCancelledBanner(
    ticket: KitchenTicket,
    strings: UiStrings,
    onAcknowledge: () -> Unit,
    modifier: Modifier = Modifier,
    unitPriceLookupPaise: (String) -> Long? = { null }
) {
    val colors = KadaiTheme.colors
    val summary = remember(ticket.items, ticket.cancelReason, strings) {
        val cancelled = ticket.unackedCancelledItems
        if (cancelled.isNotEmpty()) {
            cancelled.joinToString(", ") { item ->
                val priceTag = unitPriceLookupPaise(item.itemId)
                    ?.takeIf { it > 0L }
                    ?.let { " -${BusinessDayUtils.formatRupees(it * item.quantity)}" }
                    .orEmpty()
                val reasonText = item.cancelReason?.let { " (${cancelReasonLabel(it, strings)})" }.orEmpty()
                "${item.quantity}x ${item.itemName}$priceTag$reasonText"
            }
        } else {
            ticket.cancelReason?.let { cancelReasonLabel(it, strings) }.orEmpty()
        }
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.chilliSoft,
        border = BorderStroke(1.dp, colors.chilli.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chef_cancelled_banner")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = AppIcons.ErrorOutline,
                    contentDescription = null,
                    tint = colors.chilli,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = strings.kdsChefCancelledTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.chilli
                )
            }
            if (summary.isNotBlank()) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.filterCoffee
                )
            }
            Text(
                text = strings.kdsChefCancelledMsg,
                style = MaterialTheme.typography.bodySmall,
                color = colors.filterCoffeeMuted
            )
            Button(
                onClick = onAcknowledge,
                colors = ButtonDefaults.buttonColors(containerColor = colors.chilli),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("chef_cancelled_ack_button")
            ) {
                Text(
                    text = strings.kdsActionAcknowledge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ChefCancelledAckDialog(
    ticket: KitchenTicket,
    strings: UiStrings,
    onAcknowledge: () -> Unit,
    onDismiss: () -> Unit,
    unitPriceLookupPaise: (String) -> Long? = { null }
) {
    val colors = KadaiTheme.colors
    val summary = remember(ticket.items, ticket.cancelReason, strings) {
        val cancelled = ticket.unackedCancelledItems
        if (cancelled.isNotEmpty()) {
            cancelled.joinToString("\n") { item ->
                val priceTag = unitPriceLookupPaise(item.itemId)
                    ?.takeIf { it > 0L }
                    ?.let { " · -${BusinessDayUtils.formatRupees(it * item.quantity)}" }
                    .orEmpty()
                val reason = item.cancelReason?.let { " · ${cancelReasonLabel(it, strings)}" }.orEmpty()
                "• ${item.quantity}x ${item.itemName}$priceTag$reason"
            }
        } else {
            ticket.cancelReason?.let { "• ${cancelReasonLabel(it, strings)}" }.orEmpty()
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = AppIcons.ErrorOutline,
                contentDescription = null,
                tint = colors.chilli
            )
        },
        title = {
            Text(
                text = strings.kdsChefCancelledTitle,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.kdsChefCancelledMsg,
                    style = MaterialTheme.typography.bodyMedium
                )
                if (summary.isNotBlank()) {
                    Surface(
                        color = colors.chilliSoft,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.chilli,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("chef_cancelled_dialog_dismiss")
            ) {
                Text(strings.cancel, color = colors.filterCoffee)
            }
        },
        confirmButton = {
            Button(
                onClick = onAcknowledge,
                colors = ButtonDefaults.buttonColors(containerColor = colors.chilli),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("chef_cancelled_dialog_ack")
            ) {
                Text(strings.kdsActionAcknowledge, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun ShiftStockoutWarningBanner(
    stockoutItemNames: List<String>,
    strings: UiStrings,
    modifier: Modifier = Modifier
) {
    if (stockoutItemNames.isEmpty()) return
    val colors = KadaiTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.turmericSoft,
        border = BorderStroke(1.dp, colors.turmeric.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("shift_stockout_warning_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = AppIcons.ErrorOutline,
                contentDescription = null,
                tint = colors.filterCoffee,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = strings.kdsShiftStockoutBannerPrefix.format(stockoutItemNames.joinToString(", ")),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.filterCoffee,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KitchenCancelReasonDialog(
    title: String,
    itemLabel: String?,
    strings: UiStrings,
    onConfirm: (KitchenCancelReason) -> Unit,
    onDismiss: () -> Unit,
    hapticsEnabled: Boolean = true
) {
    val colors = KadaiTheme.colors
    val haptics = rememberKadaiHaptics(enabled = hapticsEnabled)
    var selectedReason by remember { mutableStateOf(KitchenCancelReason.OUT_OF_STOCK) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceWhite,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.steel) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.filterCoffee
            )
            if (!itemLabel.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surfaceMuted,
                    border = BorderStroke(1.dp, colors.steel)
                ) {
                    Text(
                        text = itemLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.filterCoffee,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                KitchenCancelReason.entries.forEach { reason ->
                    val isSelected = selectedReason == reason
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) colors.chilliSoft else colors.surfaceMuted,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) colors.chilli.copy(alpha = 0.55f) else colors.steel
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable {
                                haptics.tick()
                                selectedReason = reason
                            }
                            .testTag("kds_cancel_reason_${reason.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    haptics.tick()
                                    selectedReason = reason
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.chilli)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = cancelReasonLabel(reason, strings),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = colors.filterCoffee
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.tick()
                        onDismiss()
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, colors.steel),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("kds_cancel_dialog_dismiss")
                ) {
                    Text(strings.cancel, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        haptics.confirm()
                        onConfirm(selectedReason)
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.chilli),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("kds_cancel_dialog_confirm")
                ) {
                    Text(strings.confirm, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun OwnerPinGuardDialog(
    strings: UiStrings,
    onVerifyPin: (String) -> Boolean,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = KadaiTheme.colors
    val attemptLimiter = remember { PinAttemptLimiter() }
    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = colors.turmeric
            )
        },
        title = {
            Text(
                text = strings.kdsPinPromptTitle,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.kdsPinPromptSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.filterCoffeeMuted
                )
                PasscodeTextField(
                    value = pinInput,
                    onValueChange = {
                        pinInput = it
                        errorMsg = null
                    },
                    label = strings.enterPasscodeLabel,
                    strings = strings,
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { err -> { Text(err) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_pin_guard_input")
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("owner_pin_guard_cancel")
            ) {
                Text(strings.cancel, color = colors.filterCoffee)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (attemptLimiter.isLockedOut()) {
                        errorMsg = "${strings.kdsPinWrongError} (${attemptLimiter.remainingCooldownSeconds()}s)"
                        return@Button
                    }
                    if (onVerifyPin(pinInput.trim())) {
                        attemptLimiter.reset()
                        onSuccess()
                    } else {
                        attemptLimiter.recordFailure()
                        pinInput = ""
                        errorMsg = strings.kdsPinWrongError
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.bananaLeaf),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("owner_pin_guard_confirm")
            ) {
                Text(strings.kdsPinPromptConfirm, fontWeight = FontWeight.Bold)
            }
        }
    )
}

internal fun kitchenProgressSummary(ticket: KitchenTicket, strings: UiStrings): String {
    val base = ticketStatusLabel(ticket.status, strings)
    if (ticket.status != TicketStatus.PREPARING) return base
    val cookable = ticket.items.filter { it.isCookable }
    val doneCount = cookable.count { it.status == TicketItemStatus.DONE }
    return if (cookable.size > 1 && doneCount > 0) {
        "$base · $doneCount/${cookable.size}"
    } else {
        base
    }
}

/**
 * Compact, collapsed-by-default toggle showing the live auto-derived Kitchen status on the Counter
 * Order Detail screen. Zero manual status buttons: everything reflects the chef's real actions.
 */
@Composable
fun KitchenLiveStatusToggleCard(
    ticket: KitchenTicket,
    strings: UiStrings,
    modifier: Modifier = Modifier
) {
    val colors = KadaiTheme.colors
    var expanded by remember(ticket.ticketId) { mutableStateOf(false) }

    val chipBg = when (ticket.status) {
        TicketStatus.READY -> colors.bananaLeafSoft
        TicketStatus.CANCELLED -> colors.chilliSoft
        TicketStatus.SERVED -> colors.surfaceMuted
        else -> colors.turmericSoft
    }
    val chipBorder = when (ticket.status) {
        TicketStatus.READY -> colors.bananaLeaf.copy(alpha = 0.5f)
        TicketStatus.CANCELLED -> colors.chilli.copy(alpha = 0.45f)
        TicketStatus.SERVED -> colors.steel
        else -> colors.turmeric.copy(alpha = 0.5f)
    }
    val chipAccent = when (ticket.status) {
        TicketStatus.READY -> colors.bananaLeaf
        TicketStatus.CANCELLED -> colors.chilli
        TicketStatus.SERVED -> colors.filterCoffeeMuted
        else -> colors.filterCoffee
    }
    val summaryText = remember(ticket.status, ticket.items, strings) {
        kitchenProgressSummary(ticket, strings)
    }
    val stepIndex = when (ticket.status) {
        TicketStatus.NEW -> 0
        TicketStatus.PREPARING -> 1
        TicketStatus.READY, TicketStatus.SERVED -> 2
        TicketStatus.CANCELLED -> -1
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = chipBg,
        border = BorderStroke(1.dp, chipBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("order_detail_kds_status_chip")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("order_detail_kds_status_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            color = when (ticket.status) {
                                TicketStatus.READY -> colors.bananaLeaf
                                TicketStatus.PREPARING -> colors.turmeric
                                TicketStatus.CANCELLED -> colors.chilli
                                else -> colors.filterCoffeeMuted
                            },
                            shape = CircleShape
                        )
                )
                Text(
                    text = "${strings.kdsRoleKitchen}: $summaryText",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = chipAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) strings.kdsRoleKitchen else strings.kdsRoleKitchen,
                    tint = chipAccent,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = chipBorder.copy(alpha = 0.6f))
                    if (stepIndex >= 0) {
                        val steps = listOf(
                            strings.kdsStatusNew,
                            strings.kdsStatusPreparing,
                            strings.kdsStatusReady
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            steps.forEachIndexed { idx, label ->
                                val reached = idx <= stepIndex
                                val activeBg = if (idx == 2 && reached) colors.bananaLeaf else colors.filterCoffee
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (reached) activeBg else colors.surfaceWhite.copy(alpha = 0.65f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        if (reached && idx < stepIndex) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = colors.surfaceWhite,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(Modifier.width(3.dp))
                                        }
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (reached) colors.surfaceWhite else colors.filterCoffeeMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (ticket.items.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ticket.items.forEach { item ->
                                val itemColor = when (item.status) {
                                    TicketItemStatus.DONE -> colors.bananaLeaf
                                    TicketItemStatus.COOKING -> colors.filterCoffee
                                    TicketItemStatus.OUT_OF_STOCK -> colors.chilli
                                    TicketItemStatus.QUEUED -> colors.filterCoffeeMuted
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${item.quantity}x ${item.itemName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.filterCoffee,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = itemStatusLabel(item.status, strings),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = itemColor,
                                        maxLines = 1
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

internal fun nextItemStatus(current: TicketItemStatus): TicketItemStatus =
    nextItemStatus(current = current, ticketStatus = TicketStatus.NEW)

internal fun nextItemStatus(
    current: TicketItemStatus,
    ticketStatus: TicketStatus
): TicketItemStatus = when (current) {
    // Once a ticket is already being prepared, 1 tap finishes a dish directly (and auto-marks
    // the ticket READY when the last cookable dish completes). On a NEW ticket, 1 tap starts
    // cooking that dish (and auto-moves the ticket to PREPARING).
    TicketItemStatus.QUEUED -> if (ticketStatus == TicketStatus.PREPARING) {
        TicketItemStatus.DONE
    } else {
        TicketItemStatus.COOKING
    }
    TicketItemStatus.COOKING -> TicketItemStatus.DONE
    TicketItemStatus.DONE -> TicketItemStatus.COOKING
    TicketItemStatus.OUT_OF_STOCK -> TicketItemStatus.OUT_OF_STOCK
}

internal fun formatTicketItemSummary(item: KitchenTicketItem): String =
    "${item.quantity}x ${item.itemName}"

/**
 * Compact transparency strip on Order Detail listing items removed from the bill due to kitchen
 * stockouts/cancellations so staff always see why the bill total decreased.
 */
@Composable
fun KitchenRemovedItemsCard(
    removedItems: List<KitchenTicketItem>,
    strings: UiStrings,
    unitPriceLookupPaise: (String) -> Long?,
    modifier: Modifier = Modifier
) {
    if (removedItems.isEmpty()) return
    val colors = KadaiTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceMuted,
        border = BorderStroke(1.dp, colors.chilli.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("order_detail_removed_by_kitchen_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = strings.kdsRemovedByKitchenTitle,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = colors.chilli
            )
            removedItems.forEach { item ->
                val reasonText = item.cancelReason?.let { cancelReasonLabel(it, strings) }
                    ?: strings.kdsItemOutOfStock
                val deductedPaise = unitPriceLookupPaise(item.itemId)
                    ?.takeIf { it > 0L }
                    ?.let { it * item.quantity }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${item.quantity}x ${item.itemName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.filterCoffeeMuted,
                            textDecoration = TextDecoration.LineThrough,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = reasonText,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.chilli
                        )
                    }
                    if (deductedPaise != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "-${BusinessDayUtils.formatRupees(deductedPaise)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = colors.chilli
                        )
                    }
                }
            }
        }
    }
}
