package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.KitchenTicketEntity
import com.example.data.local.OrderRecordEntity
import com.example.data.local.OrderSyncErrorCode
import com.example.data.local.OrderSyncState
import com.example.i18n.UiStrings
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import com.example.util.BusinessDayUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingSyncQueueSheet(
    pendingOrders: List<OrderRecordEntity>,
    isRetrying: Boolean,
    retryingOrderId: String?,
    statusMessage: String?,
    strings: UiStrings,
    onRetryItem: (String) -> Unit,
    onRetryAll: () -> Unit,
    onReauthenticate: () -> Unit,
    onDismiss: () -> Unit,
    pendingTickets: List<KitchenTicketEntity> = emptyList(),
    retryingTicketId: String? = null,
    onRetryTicket: (String) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KadaiTheme.colors.surfaceWhite,
        contentColor = KadaiTheme.colors.filterCoffee,
        modifier = Modifier.testTag("pending_sync_queue_sheet")
    ) {
        PendingSyncQueueContent(
            pendingOrders = pendingOrders,
            isRetrying = isRetrying,
            retryingOrderId = retryingOrderId,
            statusMessage = statusMessage,
            strings = strings,
            onRetryItem = onRetryItem,
            onRetryAll = onRetryAll,
            onReauthenticate = onReauthenticate,
            onDismiss = onDismiss,
            pendingTickets = pendingTickets,
            retryingTicketId = retryingTicketId,
            onRetryTicket = onRetryTicket
        )
    }
}

@Composable
internal fun PendingSyncQueueContent(
    pendingOrders: List<OrderRecordEntity>,
    isRetrying: Boolean,
    retryingOrderId: String?,
    statusMessage: String?,
    strings: UiStrings,
    onRetryItem: (String) -> Unit,
    onRetryAll: () -> Unit,
    onReauthenticate: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    pendingTickets: List<KitchenTicketEntity> = emptyList(),
    retryingTicketId: String? = null,
    onRetryTicket: (String) -> Unit = {}
) {
    val totalPendingCount = pendingOrders.size + pendingTickets.size
    val needsReauth = remember(pendingOrders, pendingTickets) {
        pendingOrders.any {
            it.syncErrorCode == OrderSyncErrorCode.UNAUTHENTICATED ||
                it.syncErrorCode == OrderSyncErrorCode.PERMISSION_DENIED
        } || pendingTickets.any {
            it.syncErrorCode == OrderSyncErrorCode.UNAUTHENTICATED ||
                it.syncErrorCode == OrderSyncErrorCode.PERMISSION_DENIED
        }
    }
    val timeFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = strings.pendingSyncQueueTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KadaiTheme.colors.filterCoffee,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (totalPendingCount > 0) {
                    val hasAttention = pendingOrders.any {
                        it.resolvedSyncState == OrderSyncState.NEEDS_ATTENTION ||
                            it.resolvedSyncState == OrderSyncState.NON_TRANSIENT_ERROR
                    } || pendingTickets.any {
                        it.resolvedSyncState == OrderSyncState.NEEDS_ATTENTION ||
                            it.resolvedSyncState == OrderSyncState.NON_TRANSIENT_ERROR
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (hasAttention) KadaiTheme.colors.chilliSoft else KadaiTheme.colors.turmericSoft
                    ) {
                        Text(
                            text = totalPendingCount.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = if (hasAttention) KadaiTheme.colors.chilli else KadaiTheme.colors.filterCoffee,
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                .testTag("sync_queue_count_badge")
                        )
                    }
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("sync_queue_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.close,
                    tint = KadaiTheme.colors.filterCoffee
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .testTag("sync_queue_list"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!statusMessage.isNullOrBlank()) {
                item(key = "feedback_banner") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = KadaiTheme.colors.surfaceMuted,
                        border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_queue_feedback_banner")
                    ) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.filterCoffee,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            if (needsReauth) {
                item(key = "auth_banner") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = KadaiTheme.colors.chilliSoft,
                        border = BorderStroke(1.dp, KadaiTheme.colors.chilli.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_queue_auth_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.ErrorOutline,
                                    contentDescription = strings.syncStatusNeedsAttention,
                                    tint = KadaiTheme.colors.chilli,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = strings.pendingSyncAuthBanner,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KadaiTheme.colors.filterCoffee,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Button(
                                onClick = onReauthenticate,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = KadaiTheme.colors.chilli,
                                    contentColor = KadaiTheme.colors.surfaceWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("sync_queue_reauth_button")
                            ) {
                                Icon(
                                    imageVector = AppIcons.Login,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(strings.pendingSyncSignInAgain, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            if (totalPendingCount == 0) {
                item(key = "empty_state") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = KadaiTheme.colors.bananaLeafSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_queue_empty_state")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.CloudDone,
                                contentDescription = strings.syncedStatusLabel,
                                tint = KadaiTheme.colors.bananaLeaf,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = strings.pendingSyncQueueEmpty,
                                style = MaterialTheme.typography.bodyMedium,
                                color = KadaiTheme.colors.filterCoffee
                            )
                        }
                    }
                }
            } else {
                item(key = "retry_all_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = onRetryAll,
                            enabled = !isRetrying,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KadaiTheme.colors.bananaLeaf,
                                contentColor = KadaiTheme.colors.onBananaLeaf
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("sync_queue_retry_all_button")
                        ) {
                            if (isRetrying && retryingOrderId == null && retryingTicketId == null) {
                                CircularProgressIndicator(
                                    color = KadaiTheme.colors.onBananaLeaf,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = AppIcons.Sync,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(strings.pendingSyncRetryAll, fontWeight = FontWeight.SemiBold)
                        }
                        HorizontalDivider(color = KadaiTheme.colors.steel)
                    }
                }

                items(pendingOrders, key = { it.orderId }) { item ->
                    val state = item.resolvedSyncState
                    val isAttention = state == OrderSyncState.NEEDS_ATTENTION ||
                        state == OrderSyncState.NON_TRANSIENT_ERROR
                    val title = buildString {
                        when {
                            item.tableName.isNotBlank() -> append(item.tableName)
                            item.takeawayCode.isNotBlank() -> append(item.takeawayCode)
                            else -> append("#${item.orderId.takeLast(6)}")
                        }
                        if (item.customerName.isNotBlank()) {
                            append(" · ")
                            append(item.customerName)
                        }
                    }
                    val timestampMs = item.paidAtMillis.takeIf { it > 0L } ?: item.updatedAtMillis
                    val formattedTime = remember(timestampMs) {
                        if (timestampMs > 0L) timeFormatter.format(Date(timestampMs)) else ""
                    }
                    val itemRetrying = isRetrying && retryingOrderId == item.orderId

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = KadaiTheme.colors.surfaceMuted,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isAttention) {
                                KadaiTheme.colors.chilli.copy(alpha = 0.4f)
                            } else {
                                KadaiTheme.colors.steel
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_queue_item_${item.orderId}")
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
                                        text = title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = KadaiTheme.colors.filterCoffee,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            item.paymentMethod.ifBlank { null },
                                            formattedTime.ifBlank { null }
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KadaiTheme.colors.filterCoffeeMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = BusinessDayUtils.formatRupees(item.totalPaise),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = KadaiTheme.colors.filterCoffee
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isAttention) {
                                        KadaiTheme.colors.chilliSoft
                                    } else {
                                        KadaiTheme.colors.turmericSoft
                                    }
                                ) {
                                    Text(
                                        text = if (isAttention) {
                                            strings.syncStatusNeedsAttention
                                        } else {
                                            strings.syncStatusPendingRetry
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isAttention) {
                                            KadaiTheme.colors.chilli
                                        } else {
                                            KadaiTheme.colors.filterCoffee
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (item.syncAttempts > 0) {
                                    Text(
                                        text = String.format(
                                            Locale.getDefault(),
                                            strings.syncAttemptsLabel,
                                            item.syncAttempts
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = KadaiTheme.colors.filterCoffeeMuted
                                    )
                                }
                            }

                            if (item.syncErrorReason.isNotBlank()) {
                                Text(
                                    text = item.syncErrorReason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isAttention) {
                                        KadaiTheme.colors.chilli
                                    } else {
                                        KadaiTheme.colors.filterCoffeeMuted
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = { onRetryItem(item.orderId) },
                                enabled = !isRetrying,
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .heightIn(min = 48.dp)
                                    .testTag("sync_queue_retry_${item.orderId}")
                            ) {
                                if (itemRetrying) {
                                    CircularProgressIndicator(
                                        color = KadaiTheme.colors.bananaLeaf,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = AppIcons.Sync,
                                        contentDescription = null,
                                        tint = KadaiTheme.colors.bananaLeaf,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.pendingSyncRetryItem,
                                    color = KadaiTheme.colors.bananaLeaf,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                items(pendingTickets, key = { "kds_${it.ticketId}" }) { ticket ->
                    val state = ticket.resolvedSyncState
                    val isAttention = state == OrderSyncState.NEEDS_ATTENTION ||
                        state == OrderSyncState.NON_TRANSIENT_ERROR
                    val ticketRetrying = isRetrying && retryingTicketId == ticket.ticketId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = KadaiTheme.colors.surfaceMuted,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isAttention) {
                                KadaiTheme.colors.chilli.copy(alpha = 0.4f)
                            } else {
                                KadaiTheme.colors.turmeric.copy(alpha = 0.45f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_queue_ticket_${ticket.ticketId}")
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
                                        text = "KDS ${ticket.orderNumberLabel}" + if (ticket.tableName.isNotBlank()) " · ${ticket.tableName}" else "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = KadaiTheme.colors.filterCoffee,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${ticket.status} · rev ${ticket.revisionSeq}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KadaiTheme.colors.filterCoffeeMuted
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (isAttention) KadaiTheme.colors.chilliSoft else KadaiTheme.colors.turmericSoft
                                ) {
                                    Text(
                                        text = if (isAttention) strings.syncStatusNeedsAttention else strings.syncStatusPendingRetry,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isAttention) KadaiTheme.colors.chilli else KadaiTheme.colors.filterCoffee,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (ticket.syncErrorReason.isNotBlank()) {
                                Text(
                                    text = ticket.syncErrorReason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isAttention) KadaiTheme.colors.chilli else KadaiTheme.colors.filterCoffeeMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = { onRetryTicket(ticket.ticketId) },
                                enabled = !isRetrying,
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .heightIn(min = 48.dp)
                                    .testTag("sync_queue_retry_ticket_${ticket.ticketId}")
                            ) {
                                if (ticketRetrying) {
                                    CircularProgressIndicator(
                                        color = KadaiTheme.colors.bananaLeaf,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = AppIcons.Sync,
                                        contentDescription = null,
                                        tint = KadaiTheme.colors.bananaLeaf,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.pendingSyncRetryItem,
                                    color = KadaiTheme.colors.bananaLeaf,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}
