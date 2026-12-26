package com.example.ui.kds

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.SystemClock
import com.example.R
import com.example.data.preferences.AppThemeController
import com.example.data.preferences.AppThemeMode
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.sizeIn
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.i18n.UiStrings
import com.example.kds.KdsStateMachine
import com.example.kds.KitchenCancelReason
import com.example.kds.KitchenTicket
import com.example.kds.KitchenTicketItem
import com.example.kds.TicketItemStatus
import com.example.kds.TicketStatus
import com.example.ui.MainViewModel
import com.example.ui.components.SegmentedTabOption
import com.example.ui.components.SlidingSegmentedControl
import com.example.ui.components.kadaiCardBorder
import com.example.ui.components.kadaiCardElevation
import com.example.ui.components.rememberKadaiHaptics
import com.example.ui.components.tactilePressScale
import com.example.ui.components.triggerKitchenOrderVibration
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import com.example.util.BusinessDayUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KitchenQueueScreen(
    shopTitle: String,
    currentBizDate: String,
    strings: UiStrings,
    viewModel: MainViewModel,
    isDedicatedKitchenMode: Boolean,
    syncPillContent: @Composable () -> Unit,
    onExitToCounter: () -> Unit,
    onShowMessage: (String) -> Unit,
    snackbarHostState: SnackbarHostState? = null
) {
    val context = LocalContext.current
    val allTickets by viewModel.kitchenTickets.collectAsStateWithLifecycle()
    val kdsConfig by viewModel.kdsConfig.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var activeStatusFilter by remember { mutableStateOf<TicketStatus?>(null) }
    var cancelTicketTarget by remember { mutableStateOf<KitchenTicket?>(null) }
    var cancelItemTarget by remember { mutableStateOf<Pair<KitchenTicket, KitchenTicketItem>?>(null) }

    BackHandler(onBack = onExitToCounter)

    val activeTickets = remember(allTickets, currentBizDate) {
        KdsStateMachine.filterActiveShiftTickets(allTickets, currentBizDate)
    }
    val historyTickets = remember(allTickets, currentBizDate) {
        KdsStateMachine.filterHistoryTickets(allTickets, currentBizDate)
    }
    val newCount = remember(activeTickets) { activeTickets.count { it.status == TicketStatus.NEW } }
    val preparingCount = remember(activeTickets) { activeTickets.count { it.status == TicketStatus.PREPARING } }
    val readyCount = remember(activeTickets) { activeTickets.count { it.status == TicketStatus.READY } }

    val displayedTickets = remember(selectedTab, activeStatusFilter, activeTickets, historyTickets) {
        if (selectedTab == 1) {
            historyTickets
        } else if (activeStatusFilter == null) {
            activeTickets
        } else {
            activeTickets.filter { it.status == activeStatusFilter }
        }
    }

    // Track ticket count + revisions to trigger optional chime on new tickets or mid-prep deltas.
    val alertSignature = remember(activeTickets) {
        activeTickets.size to activeTickets.sumOf { it.revisionSeq }
    }
    var lastAlertSignature by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    var lastChimeElapsedMs by remember { mutableStateOf(0L) }
    // In dedicated Kitchen mode, AppShell owns foreground chime/vibration via viewModel.kitchenIncomingAlerts
    // to prevent double-ringing. Counter peek mode keeps local lightweight chime + vibration feedback.
    LaunchedEffect(alertSignature, kdsConfig.kitchenChimeEnabled, kdsConfig.kitchenHapticsEnabled, isDedicatedKitchenMode) {
        val prev = lastAlertSignature
        lastAlertSignature = alertSignature
        if (!isDedicatedKitchenMode && prev != null) {
            val hasNewTicket = alertSignature.first > prev.first
            val hasDeltaBump = alertSignature.second > prev.second && activeTickets.any { it.hasUnreadDelta }
            val nowElapsed = SystemClock.elapsedRealtime()
            if ((hasNewTicket || hasDeltaBump) && nowElapsed - lastChimeElapsedMs >= 800L) {
                lastChimeElapsedMs = nowElapsed
                if (kdsConfig.kitchenHapticsEnabled) {
                    triggerKitchenOrderVibration(context.applicationContext)
                }
                if (kdsConfig.kitchenChimeEnabled) {
                    playKitchenChimeSafely(context.applicationContext)
                }
            }
        }
    }

    val colors = KadaiTheme.colors
    val turmericInk = if (colors.isDark) colors.turmeric else colors.filterCoffee
    val topBarScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        containerColor = colors.kolamWhite,
        contentWindowInsets = WindowInsets.systemBars,
        snackbarHost = {
            if (snackbarHostState != null) {
                SnackbarHost(hostState = snackbarHostState)
            }
        },
        modifier = Modifier.nestedScroll(topBarScrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                scrollBehavior = topBarScrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.kolamWhite,
                    scrolledContainerColor = colors.surfaceWhite,
                    titleContentColor = colors.filterCoffee,
                    actionIconContentColor = colors.filterCoffee
                ),
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = shopTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.filterCoffee
                        )
                        Text(
                            text = strings.kdsRoleKitchen.uppercase(),
                            maxLines = 1,
                            softWrap = false,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            color = colors.bananaLeaf
                        )
                    }
                },
                actions = {
                    syncPillContent()
                    IconButton(
                        onClick = {
                            val nextMode = if (colors.isDark) AppThemeMode.LIGHT else AppThemeMode.DARK
                            AppThemeController.setThemeMode(context, nextMode)
                        },
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("kds_theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (colors.isDark) AppIcons.LightMode else AppIcons.DarkMode,
                            contentDescription = if (colors.isDark) {
                                strings.themeModeLight
                            } else {
                                strings.themeModeDark
                            },
                            tint = if (colors.isDark) colors.turmeric else colors.filterCoffeeMuted
                        )
                    }
                    IconButton(
                        onClick = {
                            val next = !kdsConfig.kitchenHapticsEnabled
                            viewModel.setKitchenHapticsEnabled(next)
                            if (next) triggerKitchenOrderVibration(context.applicationContext)
                        },
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("kds_haptics_toggle_button")
                    ) {
                        Icon(
                            imageVector = AppIcons.Vibration,
                            contentDescription = if (kdsConfig.kitchenHapticsEnabled) {
                                strings.kdsHapticsOnBadge
                            } else {
                                strings.kdsHapticsOffBadge
                            },
                            tint = if (kdsConfig.kitchenHapticsEnabled) colors.bananaLeaf else colors.filterCoffeeMuted.copy(alpha = 0.6f)
                        )
                    }
                    val switchInteraction = remember { MutableInteractionSource() }
                    val switchHaptics = rememberKadaiHaptics(enabled = kdsConfig.kitchenHapticsEnabled)
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceMuted,
                        border = BorderStroke(1.dp, colors.steel),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .minimumInteractiveComponentSize()
                            .tactilePressScale(switchInteraction, pressedScale = 0.95f)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = switchInteraction,
                                indication = androidx.compose.foundation.LocalIndication.current,
                                onClick = {
                                    switchHaptics.tick()
                                    onExitToCounter()
                                }
                            )
                            .testTag("kds_switch_to_counter_button")
                    ) {
                        Text(
                            text = if (isDedicatedKitchenMode) strings.kdsActionSwitchToCounter else strings.back,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.filterCoffee,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.kolamWhite)
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            // KadaiOrder-matched segmented tabs (Active / History)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                KitchenSegmentedTabs(
                    activeLabel = "${strings.kdsActiveTab} (${activeTickets.size})",
                    historyLabel = "${strings.kdsHistoryTab} (${historyTickets.size})",
                    selectedIndex = selectedTab,
                    hapticsEnabled = kdsConfig.kitchenHapticsEnabled,
                    onSelect = { tab ->
                        selectedTab = tab
                        if (tab == 1) activeStatusFilter = null
                    }
                )
            }

            KitchenAlertControlsBar(
                isDedicatedKitchenMode = isDedicatedKitchenMode,
                strings = strings,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            // Compact live status filter strip on Active board
            if (selectedTab == 0 && activeTickets.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KitchenStatusFilterPill(
                        label = strings.allChip,
                        count = activeTickets.size,
                        dotColor = colors.bananaLeaf,
                        textColor = colors.filterCoffee,
                        softBg = colors.surfaceMuted,
                        borderColor = colors.steel,
                        selected = activeStatusFilter == null,
                        hapticsEnabled = kdsConfig.kitchenHapticsEnabled,
                        testTag = "kds_filter_all",
                        onClick = { activeStatusFilter = null }
                    )
                    KitchenStatusFilterPill(
                        label = strings.kdsStatusNew,
                        count = newCount,
                        dotColor = colors.filterCoffee,
                        textColor = colors.filterCoffee,
                        softBg = colors.surfaceMuted,
                        borderColor = colors.filterCoffee.copy(alpha = 0.55f),
                        selected = activeStatusFilter == TicketStatus.NEW,
                        hapticsEnabled = kdsConfig.kitchenHapticsEnabled,
                        testTag = "kds_filter_new",
                        onClick = {
                            activeStatusFilter = if (activeStatusFilter == TicketStatus.NEW) null else TicketStatus.NEW
                        }
                    )
                    KitchenStatusFilterPill(
                        label = strings.kdsStatusPreparing,
                        count = preparingCount,
                        dotColor = colors.turmeric,
                        textColor = turmericInk,
                        softBg = colors.turmericSoft,
                        borderColor = colors.turmeric.copy(alpha = 0.7f),
                        selected = activeStatusFilter == TicketStatus.PREPARING,
                        hapticsEnabled = kdsConfig.kitchenHapticsEnabled,
                        testTag = "kds_filter_preparing",
                        onClick = {
                            activeStatusFilter = if (activeStatusFilter == TicketStatus.PREPARING) null else TicketStatus.PREPARING
                        }
                    )
                    KitchenStatusFilterPill(
                        label = strings.kdsStatusReady,
                        count = readyCount,
                        dotColor = colors.bananaLeaf,
                        textColor = colors.bananaLeaf,
                        softBg = colors.bananaLeafSoft,
                        borderColor = colors.bananaLeaf.copy(alpha = 0.65f),
                        selected = activeStatusFilter == TicketStatus.READY,
                        hapticsEnabled = kdsConfig.kitchenHapticsEnabled,
                        testTag = "kds_filter_ready",
                        onClick = {
                            activeStatusFilter = if (activeStatusFilter == TicketStatus.READY) null else TicketStatus.READY
                        }
                    )
                }
                Spacer(Modifier.height(6.dp))
            }

            if (displayedTickets.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colors.surfaceWhite,
                        border = BorderStroke(1.dp, colors.steel)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 32.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(colors.bananaLeafSoft)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Restaurant,
                                    contentDescription = null,
                                    tint = colors.bananaLeaf,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = when {
                                    selectedTab == 1 -> strings.kdsEmptyHistory
                                    activeStatusFilter != null -> "${ticketStatusLabel(activeStatusFilter!!, strings)}: 0"
                                    else -> strings.kdsEmptyActive
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.filterCoffee
                            )
                            if (selectedTab == 0 && activeStatusFilter != null) {
                                val emptyHaptics = rememberKadaiHaptics(enabled = kdsConfig.kitchenHapticsEnabled)
                                OutlinedButton(
                                    onClick = {
                                        emptyHaptics.tick()
                                        activeStatusFilter = null
                                    },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, colors.bananaLeaf.copy(alpha = 0.55f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.bananaLeaf),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(strings.allChip, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                val kdsHaptics = rememberKadaiHaptics(enabled = kdsConfig.kitchenHapticsEnabled)
                val cardRenderer: @Composable (KitchenTicket, Modifier) -> Unit = { ticket, itemModifier ->
                    KitchenTicketCard(
                        ticket = ticket,
                        strings = strings,
                        isHistory = selectedTab == 1,
                        modifier = itemModifier,
                        onAdvanceTicket = { target ->
                            if (target == TicketStatus.READY || target == TicketStatus.SERVED) {
                                kdsHaptics.confirm()
                            } else {
                                kdsHaptics.tick()
                            }
                            viewModel.updateKitchenTicketStatus(ticket.ticketId, target) { res ->
                                res.onFailure { err ->
                                    onShowMessage(err.localizedMessage ?: strings.kdsCancelDialogTitle)
                                }
                            }
                        },
                        onTapItemStatus = { item ->
                            kdsHaptics.tick()
                            val next = nextItemStatus(item.status, ticket.status)
                            viewModel.updateKitchenItemStatus(ticket.ticketId, item.lineKey, next)
                        },
                        onAcknowledgeItemDelta = { item ->
                            kdsHaptics.tick()
                            viewModel.acknowledgeKitchenItemDelta(ticket.ticketId, item.lineKey)
                        },
                        onRequestCancelItem = { item ->
                            kdsHaptics.tick()
                            cancelItemTarget = ticket to item
                        },
                        onRequestCancelTicket = {
                            kdsHaptics.tick()
                            cancelTicketTarget = ticket
                        }
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val columns = when {
                        maxWidth >= 1040.dp -> 3
                        maxWidth >= 600.dp -> 2
                        else -> 1
                    }
                    if (columns > 1) {
                        val gridState = rememberLazyStaggeredGridState()
                        LazyVerticalStaggeredGrid(
                            state = gridState,
                            columns = StaggeredGridCells.Fixed(columns),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalItemSpacing = 14.dp,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            staggeredItems(
                                items = displayedTickets,
                                key = { it.ticketId },
                                contentType = { "kitchen_ticket_card" }
                            ) { ticket ->
                                cardRenderer(ticket, Modifier.animateItem())
                            }
                        }
                    } else {
                        val listState = rememberLazyListState()
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(
                                items = displayedTickets,
                                key = { it.ticketId },
                                contentType = { "kitchen_ticket_card" }
                            ) { ticket ->
                                cardRenderer(ticket, Modifier.animateItem())
                            }
                        }
                    }
                }
            }
        }
    }

    cancelTicketTarget?.let { ticket ->
        KitchenCancelReasonDialog(
            title = strings.kdsCancelDialogTitle,
            itemLabel = ticket.orderNumberLabel,
            strings = strings,
            hapticsEnabled = kdsConfig.kitchenHapticsEnabled,
            onConfirm = { reason ->
                cancelTicketTarget = null
                viewModel.cancelKitchenTicket(ticket.ticketId, reason) { res ->
                    res.onFailure { err -> onShowMessage(err.localizedMessage ?: strings.kdsStatusCancelled) }
                }
            },
            onDismiss = { cancelTicketTarget = null }
        )
    }

    cancelItemTarget?.let { (ticket, item) ->
        KitchenCancelReasonDialog(
            title = strings.kdsCancelItemDialogTitle,
            itemLabel = "${item.quantity}x ${item.itemName}",
            strings = strings,
            hapticsEnabled = kdsConfig.kitchenHapticsEnabled,
            onConfirm = { reason ->
                cancelItemTarget = null
                viewModel.markKitchenItemOutOfStock(
                    ticketId = ticket.ticketId,
                    lineKey = item.lineKey,
                    itemId = item.itemId,
                    reason = reason
                ) { res ->
                    res.onFailure { err -> onShowMessage(err.localizedMessage ?: strings.kdsItemOutOfStock) }
                }
            },
            onDismiss = { cancelItemTarget = null }
        )
    }
}

@Composable
private fun KitchenSegmentedTabs(
    activeLabel: String,
    historyLabel: String,
    selectedIndex: Int,
    hapticsEnabled: Boolean,
    onSelect: (Int) -> Unit
) {
    SlidingSegmentedControl(
        options = listOf(
            SegmentedTabOption(label = activeLabel, testTag = "kds_tab_active"),
            SegmentedTabOption(label = historyLabel, testTag = "kds_tab_history")
        ),
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        segmentTextStyle = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
        labelPrefix = "kdsTab",
        hapticsEnabled = hapticsEnabled,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun KitchenStatusFilterPill(
    label: String,
    count: Int,
    dotColor: Color,
    textColor: Color,
    softBg: Color,
    borderColor: Color,
    selected: Boolean,
    hapticsEnabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = KadaiTheme.colors
    val pillInteraction = remember { MutableInteractionSource() }
    val haptics = rememberKadaiHaptics(enabled = hapticsEnabled)
    Surface(
        shape = CircleShape,
        color = if (selected) softBg else colors.surfaceWhite,
        border = BorderStroke(1.dp, if (selected) borderColor else colors.steel),
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .tactilePressScale(pillInteraction, pressedScale = 0.95f)
            .clip(CircleShape)
            .clickable(
                interactionSource = pillInteraction,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = {
                    haptics.tick()
                    onClick()
                }
            )
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(color = dotColor, shape = CircleShape)
            )
            Text(
                text = "$label · $count",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) textColor else colors.filterCoffeeMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun KitchenTicketCard(
    ticket: KitchenTicket,
    strings: UiStrings,
    isHistory: Boolean,
    modifier: Modifier = Modifier,
    onAdvanceTicket: (TicketStatus) -> Unit,
    onTapItemStatus: (KitchenTicketItem) -> Unit,
    onAcknowledgeItemDelta: (KitchenTicketItem) -> Unit,
    onRequestCancelItem: (KitchenTicketItem) -> Unit,
    onRequestCancelTicket: () -> Unit
) {
    val colors = KadaiTheme.colors
    val turmericInk = if (colors.isDark) colors.turmeric else colors.filterCoffee
    val (badgeBg, railColor, badgeBorder, badgeText) = when (ticket.status) {
        TicketStatus.NEW -> listOf(colors.surfaceMuted, colors.filterCoffee, colors.steel, colors.filterCoffee)
        TicketStatus.PREPARING -> listOf(colors.turmericSoft, colors.turmeric, colors.turmeric.copy(alpha = 0.65f), turmericInk)
        TicketStatus.READY -> listOf(colors.bananaLeafSoft, colors.bananaLeaf, colors.bananaLeaf.copy(alpha = 0.65f), colors.bananaLeaf)
        TicketStatus.SERVED -> listOf(colors.surfaceMuted, colors.steel, colors.steel, colors.filterCoffeeMuted)
        TicketStatus.CANCELLED -> listOf(colors.chilliSoft, colors.chilli, colors.chilli.copy(alpha = 0.55f), colors.chilli)
    }
    val createdMs = remember(ticket.createdAtMillis) {
        ticket.createdAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
    }
    val elapsedMinutes = remember(createdMs) {
        ((System.currentTimeMillis() - createdMs).coerceAtLeast(0L) / 60_000L).toInt()
    }
    val elapsedText = remember(createdMs) {
        BusinessDayUtils.formatElapsedMinutes(createdMs)
    }
    val timerBg = when {
        isHistory || !ticket.status.isActiveBoard -> colors.surfaceMuted
        elapsedMinutes >= 12 -> colors.chilliSoft
        elapsedMinutes >= 5 -> colors.turmericSoft
        else -> colors.surfaceMuted
    }
    val timerFg = when {
        isHistory || !ticket.status.isActiveBoard -> colors.filterCoffeeMuted
        elapsedMinutes >= 12 -> colors.chilli
        elapsedMinutes >= 5 -> turmericInk
        else -> colors.filterCoffeeMuted
    }

    val cookableItems = remember(ticket.items) { ticket.items.filter { it.isCookable } }
    val doneCount = remember(cookableItems) { cookableItems.count { it.status == TicketItemStatus.DONE } }
    val progressTarget = if (cookableItems.isNotEmpty()) doneCount.toFloat() / cookableItems.size.toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(260),
        label = "ticketProgress_${ticket.ticketId}"
    )

    val hasAlertBorder = ticket.hasUnreadDelta || ticket.hasNeedsAckItem
    val cardShape = RoundedCornerShape(20.dp)
    Surface(
        shape = cardShape,
        color = colors.surfaceWhite,
        shadowElevation = kadaiCardElevation(isSelected = hasAlertBorder, isInteractive = !isHistory),
        border = kadaiCardBorder(
            highlightColor = if (hasAlertBorder) colors.turmeric else null,
            highlightWidth = 1.5.dp
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("kitchen_ticket_card_${ticket.ticketId}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Color-coded status rail at the top for instant cross-kitchen scanning
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(railColor)
            )

            Column(
                modifier = Modifier.padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header: bold order number + table/takeaway + urgency timer + status chip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = ticket.orderNumberLabel.ifBlank {
                                    strings.kdsTicketShortLabel.format(ticket.ticketId.takeLast(4))
                                },
                                fontSize = 26.sp,
                                lineHeight = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.filterCoffee,
                                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum")
                            )
                            if (ticket.tableName.isNotBlank()) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.surfaceMuted,
                                    border = BorderStroke(1.dp, colors.steel)
                                ) {
                                    Text(
                                        text = ticket.tableName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.filterCoffee,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = timerBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Schedule,
                                        contentDescription = null,
                                        tint = timerFg,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = elapsedText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = timerFg
                                    )
                                }
                            }
                            if (cookableItems.isNotEmpty() && !isHistory && ticket.status.isActiveBoard) {
                                Text(
                                    text = "$doneCount/${cookableItems.size} ${strings.kdsItemDone.lowercase()}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = colors.filterCoffeeMuted
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = badgeBg,
                        border = BorderStroke(1.dp, badgeBorder)
                    ) {
                        Text(
                            text = ticketStatusLabel(ticket.status, strings).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp,
                            color = badgeText,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                }

                // Live progress track while preparing
                if (ticket.status == TicketStatus.PREPARING && cookableItems.size > 1) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceMuted)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedProgress.coerceIn(0.06f, 1f))
                                .clip(CircleShape)
                                .background(if (doneCount == cookableItems.size) colors.bananaLeaf else colors.turmeric)
                        )
                    }
                }

                // Highlight mid-prep add-ons / deltas
                if (ticket.hasUnreadDelta || ticket.hasNeedsAckItem) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.turmericSoft,
                        border = BorderStroke(1.dp, colors.turmeric.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kitchen_ticket_delta_badge_${ticket.ticketId}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val badgeLabel = when {
                                ticket.totalDeltaQtyHighlight > 0 -> "+${ticket.totalDeltaQtyHighlight}"
                                ticket.hasNeedsAckItem -> strings.kdsNeedsAckBadge.uppercase()
                                else -> strings.kdsDeltaUpdatedBadge.uppercase()
                            }
                            Surface(
                                shape = CircleShape,
                                color = colors.turmeric
                            ) {
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.onTurmeric,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = ticket.deltaBadgeSummary.ifBlank { strings.kdsDeltaUpdatedBadge },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = turmericInk,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Dish rows
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ticket.items.forEach { item ->
                        KitchenTicketItemRow(
                            ticketId = ticket.ticketId,
                            item = item,
                            strings = strings,
                            isInteractive = !isHistory && ticket.status.isActiveBoard,
                            onToggleStatus = { onTapItemStatus(item) },
                            onAcknowledgeDelta = { onAcknowledgeItemDelta(item) },
                            onCancelOrStockout = { onRequestCancelItem(item) }
                        )
                    }
                }

                // Pill action bar
                if (!isHistory && ticket.status.isActiveBoard) {
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onRequestCancelTicket,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, colors.chilli.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.chilli),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("kitchen_cancel_ticket_${ticket.ticketId}")
                        ) {
                            Text(
                                text = strings.kdsStatusCancelled,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        when (ticket.status) {
                            TicketStatus.NEW -> {
                                OutlinedButton(
                                    onClick = { onAdvanceTicket(TicketStatus.PREPARING) },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, colors.turmeric.copy(alpha = 0.85f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = turmericInk),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("kitchen_start_prep_${ticket.ticketId}")
                                ) {
                                    Text(strings.kdsActionStartPrep, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                Button(
                                    onClick = { onAdvanceTicket(TicketStatus.READY) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.bananaLeaf,
                                        contentColor = colors.onBananaLeaf
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("kitchen_mark_ready_${ticket.ticketId}")
                                ) {
                                    Text(strings.kdsActionMarkReady, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                }
                            }
                            TicketStatus.PREPARING -> {
                                Button(
                                    onClick = { onAdvanceTicket(TicketStatus.READY) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.bananaLeaf,
                                        contentColor = colors.onBananaLeaf
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("kitchen_mark_ready_${ticket.ticketId}")
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.kdsActionMarkReady, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                }
                            }
                            TicketStatus.READY -> {
                                OutlinedButton(
                                    onClick = { onAdvanceTicket(TicketStatus.PREPARING) },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, colors.turmeric.copy(alpha = 0.75f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = turmericInk),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("kitchen_recall_${ticket.ticketId}")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.kdsActionRecall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                                Button(
                                    onClick = { onAdvanceTicket(TicketStatus.SERVED) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.bananaLeaf,
                                        contentColor = colors.onBananaLeaf
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("kitchen_mark_served_${ticket.ticketId}")
                                ) {
                                    Text(strings.kdsActionMarkServed, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                }
                            }
                            else -> Unit
                        }
                    }
                } else if (ticket.cancelReason != null) {
                    Text(
                        text = "${strings.kdsStatusCancelled}: ${cancelReasonLabel(ticket.cancelReason, strings)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.chilli
                    )
                }
            }
        }
    }
}

@Composable
private fun KitchenTicketItemRow(
    ticketId: String,
    item: KitchenTicketItem,
    strings: UiStrings,
    isInteractive: Boolean,
    onToggleStatus: () -> Unit,
    onAcknowledgeDelta: () -> Unit,
    onCancelOrStockout: () -> Unit
) {
    val colors = KadaiTheme.colors
    val turmericInk = if (colors.isDark) colors.turmeric else colors.filterCoffee
    val isOut = item.status == TicketItemStatus.OUT_OF_STOCK
    val isDone = item.status == TicketItemStatus.DONE
    val isCooking = item.status == TicketItemStatus.COOKING
    val chipColor = when {
        isOut -> colors.chilliSoft
        isDone -> colors.bananaLeafSoft
        isCooking -> colors.turmericSoft
        else -> colors.surfaceWhite
    }
    val chipTextColor = when {
        isOut -> colors.chilli
        isDone -> colors.bananaLeaf
        isCooking -> turmericInk
        else -> colors.filterCoffee
    }
    val qtyBg = when {
        isOut -> colors.chilliSoft
        isDone -> colors.bananaLeafSoft
        isCooking -> colors.turmericSoft
        else -> colors.surfaceWhite
    }
    val qtyFg = when {
        isOut -> colors.chilli
        isDone -> colors.bananaLeaf
        isCooking -> turmericInk
        else -> colors.filterCoffee
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isDone) colors.kolamWhite else colors.surfaceMuted,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                item.needsAck -> colors.turmeric
                item.deltaPendingQty > 0 -> colors.turmeric.copy(alpha = 0.7f)
                isOut -> colors.chilli.copy(alpha = 0.45f)
                isCooking -> colors.turmeric.copy(alpha = 0.55f)
                isDone -> colors.bananaLeaf.copy(alpha = 0.35f)
                else -> colors.steel
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (isInteractive && !isOut) {
                            Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onToggleStatus)
                        } else {
                            Modifier
                        }
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // High-contrast quantity badge tile for instant scanning
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(qtyBg)
                ) {
                    Text(
                        text = "${item.quantity}x",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = qtyFg,
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum")
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.itemName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isOut || isDone) colors.filterCoffeeMuted else colors.filterCoffee,
                        textDecoration = when {
                            isOut || isDone -> TextDecoration.LineThrough
                            else -> TextDecoration.None
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.note.isNotBlank()) {
                        Text(
                            text = item.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (item.updatedNoteHighlight) turmericInk else colors.filterCoffeeMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isOut && item.cancelReason != null) {
                        Text(
                            text = cancelReasonLabel(item.cancelReason, strings),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.chilli
                        )
                    }
                    if (item.needsAck || item.deltaPendingQty > 0) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (item.deltaPendingQty > 0) {
                                val badgeText = if (item.quantity > item.deltaPendingQty) {
                                    strings.kdsItemAddOnNew.format(item.deltaPendingQty)
                                } else {
                                    "+${item.deltaPendingQty}"
                                }
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = turmericInk
                                )
                            }
                            if (item.needsAck && isInteractive) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.turmeric,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable(onClick = onAcknowledgeDelta)
                                        .testTag("kitchen_ack_item_${ticketId}_${item.lineKey}")
                                ) {
                                    Text(
                                        text = strings.kdsNeedsAckBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.onTurmeric,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isInteractive && !isOut) {
                Surface(
                    shape = CircleShape,
                    color = chipColor,
                    border = if (isCooking || isDone) null else BorderStroke(1.dp, colors.steel),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleStatus)
                        .testTag("kitchen_item_status_${ticketId}_${item.lineKey}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isDone) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = chipTextColor,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = if (isDone) strings.kdsActionUndo else itemStatusLabel(item.status, strings),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = chipTextColor,
                            maxLines = 1
                        )
                    }
                }
                IconButton(
                    onClick = onCancelOrStockout,
                    modifier = Modifier.testTag("kitchen_item_cancel_${ticketId}_${item.lineKey}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.kdsMarkItemCancelDesc,
                        tint = colors.chilli.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = chipColor,
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Text(
                        text = itemStatusLabel(item.status, strings),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = chipTextColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

private const val KITCHEN_CHIME_DEBOUNCE_MS = 1200L
private const val KITCHEN_CHIME_SOFT_VOLUME = 0.85f
private val lastKitchenChimePlayedMs = AtomicLong(0L)
private val activeKitchenChimePlayer = AtomicReference<MediaPlayer?>(null)

internal suspend fun playKitchenChimeSafely(appContext: Context) {
    withContext(Dispatchers.IO) {
        runCatching {
            val audioManager = appContext.getSystemService(AudioManager::class.java) ?: return@runCatching
            if (audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) return@runCatching
            if (audioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION) <= 0) return@runCatching
            val now = SystemClock.elapsedRealtime()
            val prev = lastKitchenChimePlayedMs.get()
            if (prev > 0L && now - prev < KITCHEN_CHIME_DEBOUNCE_MS) return@runCatching
            if (!lastKitchenChimePlayedMs.compareAndSet(prev, now)) return@runCatching

            activeKitchenChimePlayer.getAndSet(null)?.let { old ->
                runCatching {
                    if (old.isPlaying) old.stop()
                    old.release()
                }
            }

            val afd = appContext.resources.openRawResourceFd(R.raw.kitchen_soft_chime) ?: return@runCatching
            val player = MediaPlayer()
            try {
                afd.use { descriptor ->
                    player.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    player.setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
                    player.setVolume(KITCHEN_CHIME_SOFT_VOLUME, KITCHEN_CHIME_SOFT_VOLUME)
                    player.setOnCompletionListener { mp ->
                        activeKitchenChimePlayer.compareAndSet(mp, null)
                        runCatching { mp.release() }
                    }
                    player.setOnErrorListener { mp, _, _ ->
                        activeKitchenChimePlayer.compareAndSet(mp, null)
                        runCatching { mp.release() }
                        true
                    }
                    player.prepare()
                    activeKitchenChimePlayer.set(player)
                    player.start()
                }
            } catch (t: Throwable) {
                activeKitchenChimePlayer.compareAndSet(player, null)
                runCatching { player.release() }
                throw t
            }
        }
    }
}
