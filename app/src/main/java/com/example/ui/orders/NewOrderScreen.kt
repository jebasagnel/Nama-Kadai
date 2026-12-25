package com.example.ui.orders

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import com.example.ui.theme.AppIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.OngoingOrderDraft
import com.example.data.model.COMBOS_CATEGORY_ID
import com.example.data.model.ChairOccupancyStatus
import com.example.data.model.ChairState
import com.example.data.model.DiningTable
import com.example.data.model.LinkedSeat
import com.example.data.model.MenuCombo
import com.example.data.model.MenuItem
import com.example.data.model.OrderLine
import com.example.data.model.OrderType
import com.example.data.model.RestaurantOrder
import com.example.data.model.TableSeatAllocation
import com.example.i18n.UiStrings
import com.example.kds.KdsStateMachine
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.DietaryMark
import com.example.ui.components.FloatingActionPillClearance
import com.example.ui.components.FloatingOrderActionPill
import com.example.ui.components.InteractiveChairPicker
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.KadaiPillSearchBar
import com.example.ui.components.KadaiSegmentedTabs
import com.example.ui.components.LinkSeatsBottomSheet
import com.example.ui.components.LinkedChairActionDialog
import com.example.ui.components.QuantityStepper
import com.example.ui.components.RollingNumberText
import com.example.ui.components.SegmentedTabOption
import com.example.ui.components.SlidingSegmentedControl
import com.example.ui.components.TableSeatCard
import com.example.ui.components.kadaiCardBorder
import com.example.ui.components.kadaiCardElevation
import com.example.ui.components.rememberKadaiHaptics
import com.example.ui.components.tactilePressScale
import com.example.ui.kds.ShiftStockoutWarningBanner
import com.example.ui.theme.KadaiTheme
import com.example.util.BusinessDayUtils
import com.example.util.TrackGridScrollJankState
import com.example.util.TrackScreenJankState
import com.example.util.TrackScrollJankState

internal enum class NewOrderBackAction {
    GO_TO_STEP_1,
    GO_TO_STEP_2,
    GO_TO_STEP_3,
    SHOW_DISCARD_DIALOG,
    EXIT
}

internal fun initialNewOrderStep(
    tableManagementEnabled: Boolean,
    quickPayNowEnabled: Boolean
): Int = if (!tableManagementEnabled && quickPayNowEnabled) 3 else 1

internal fun initialNewOrderType(
    tableManagementEnabled: Boolean,
    quickPayNowEnabled: Boolean
): OrderType? = if (!tableManagementEnabled && quickPayNowEnabled) OrderType.TAKEAWAY else null

internal fun nextStepAfterOrderTypeSelection(
    tableManagementEnabled: Boolean
): Int = if (tableManagementEnabled) 2 else 3

internal fun resolveNewOrderBackAction(
    step: Int,
    tableManagementEnabled: Boolean,
    quickPayNowEnabled: Boolean,
    hasCartItems: Boolean
): NewOrderBackAction {
    return if (!tableManagementEnabled) {
        if (quickPayNowEnabled) {
            when {
                step == 4 -> NewOrderBackAction.GO_TO_STEP_3
                hasCartItems -> NewOrderBackAction.SHOW_DISCARD_DIALOG
                else -> NewOrderBackAction.EXIT
            }
        } else {
            when (step) {
                4 -> NewOrderBackAction.GO_TO_STEP_3
                3 -> if (hasCartItems) NewOrderBackAction.SHOW_DISCARD_DIALOG else NewOrderBackAction.GO_TO_STEP_1
                2 -> NewOrderBackAction.GO_TO_STEP_1
                else -> NewOrderBackAction.EXIT
            }
        }
    } else {
        when (step) {
            4 -> NewOrderBackAction.GO_TO_STEP_3
            3 -> if (hasCartItems) NewOrderBackAction.SHOW_DISCARD_DIALOG else NewOrderBackAction.GO_TO_STEP_2
            2 -> NewOrderBackAction.GO_TO_STEP_1
            else -> NewOrderBackAction.EXIT
        }
    }
}

internal data class TablePreselectResult(
    val orderType: OrderType,
    val selectedTable: DiningTable,
    val selectedChairIndices: Set<Int>,
    val peopleCount: Int,
    val step: Int
)

internal fun resolveDirectTablePreselect(
    preselectTableId: String,
    tableManagementEnabled: Boolean,
    tables: List<DiningTable>,
    snapshot: RestaurantSnapshot
): TablePreselectResult? {
    if (!tableManagementEnabled || preselectTableId.isBlank()) return null
    val table = tables.firstOrNull { it.id == preselectTableId } ?: return null
    val free = snapshot.freeSeatsForTable(table)
    if (free <= 0) return null
    val chairStates = snapshot.deriveChairStatesForTable(table)
    val firstFreeIndex = chairStates
        .firstOrNull { it.status == ChairOccupancyStatus.FREE }
        ?.chairIndex
        ?: return null
    return TablePreselectResult(
        orderType = OrderType.DINE_IN,
        selectedTable = table,
        selectedChairIndices = setOf(firstFreeIndex),
        peopleCount = 1,
        step = 2
    )
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
    ExperimentalLayoutApi::class
)
@Composable
fun NewOrderScreen(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onOpenSettings: () -> Unit,
    onOrderSaved: () -> Unit,
    onExit: () -> Unit,
    onOpenOrder: ((String) -> Unit)? = null,
    tableManagementEnabled: Boolean = true,
    quickPayNowEnabled: Boolean = true,
    preselectTableId: String = "",
    onQuickCheckout: (List<OrderLine>, String) -> Unit = { _, _ -> }
) {
    val scope = rememberCoroutineScope()
    val combosEnabled by viewModel.combosEnabled.collectAsStateWithLifecycle()
    val dietaryBadgesEnabled by viewModel.dietaryBadgesEnabled.collectAsStateWithLifecycle()
    val allCombos by viewModel.combos.collectAsStateWithLifecycle()
    val currentBizDate by viewModel.currentBusinessDate.collectAsStateWithLifecycle()
    val activeItems = remember(snapshot.items) { snapshot.items.filter { it.active && !it.archived } }
    val kdsConfig by viewModel.kdsConfig.collectAsStateWithLifecycle()
    val kitchenTickets by viewModel.kitchenTickets.collectAsStateWithLifecycle()
    val shiftStockoutNames = remember(kdsConfig.kdsEnabled, kdsConfig.stockoutBannerEnabled, kitchenTickets, currentBizDate) {
        if (kdsConfig.kdsEnabled && kdsConfig.stockoutBannerEnabled) {
            KdsStateMachine.extractShiftStockoutItems(kitchenTickets, currentBizDate)
        } else {
            emptyList()
        }
    }
    val activeCombos = remember(combosEnabled, allCombos) {
        if (combosEnabled) allCombos.filter { it.active } else emptyList()
    }
    val visibleCategories = remember(snapshot.categories) {
        snapshot.categories.filterNot { it.id == COMBOS_CATEGORY_ID }
    }
    val categoryNameById = remember(visibleCategories) {
        visibleCategories.associate { it.id to it.name }
    }
    val hasValidMenu = remember(activeItems, combosEnabled, activeCombos) {
        activeItems.isNotEmpty() || (combosEnabled && activeCombos.isNotEmpty())
    }
    val chairStatesByTable = remember(snapshot.tables, snapshot.orders) {
        snapshot.tables.associate { it.id to snapshot.deriveChairStatesForTable(it) }
    }

    var step by remember {
        mutableIntStateOf(initialNewOrderStep(tableManagementEnabled, quickPayNowEnabled))
    }
    var orderType by remember {
        mutableStateOf(initialNewOrderType(tableManagementEnabled, quickPayNowEnabled))
    }
    var selectedTable by remember { mutableStateOf<DiningTable?>(null) }
    var selectedChairIndices by remember { mutableStateOf(emptySet<Int>()) }
    var peopleCount by remember { mutableIntStateOf(1) }
    var linkedSeats by remember { mutableStateOf<List<LinkedSeat>>(emptyList()) }
    var showLinkSeatsSheet by remember { mutableStateOf(false) }
    var tappedLinkedChair by remember { mutableStateOf<ChairState?>(null) }
    var customerName by remember { mutableStateOf("") }

    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val cartQuantities = remember { mutableStateMapOf<String, Int>() }
    val cartComboQuantities = remember { mutableStateMapOf<String, Int>() }

    var showDiscardDialog by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var isNavigatingToQuickPay by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var conflictOrder by remember { mutableStateOf<RestaurantOrder?>(null) }

    val ongoingDraft by viewModel.ongoingOrderDraft.collectAsStateWithLifecycle()
    val isDraftLoaded by viewModel.isDraftLoaded.collectAsStateWithLifecycle()
    var hasHydratedDraft by remember { mutableStateOf(false) }
    var hasCompletedOrDiscarded by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isNavigatingToQuickPay = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(isNavigatingToQuickPay) {
        if (isNavigatingToQuickPay) {
            delay(500L)
            isNavigatingToQuickPay = false
        }
    }

    val cleanLinkedSeats = remember(linkedSeats, selectedTable?.id, chairStatesByTable) {
        linkedSeats.filter { seat ->
            if (seat.tableId == selectedTable?.id) return@filter false
            val states = chairStatesByTable[seat.tableId].orEmpty()
            val match = states.firstOrNull { it.chairId == seat.chairId }
            match == null || match.status == ChairOccupancyStatus.FREE
        }
    }
    val linkedAllocations = remember(cleanLinkedSeats) {
        cleanLinkedSeats
            .groupBy { it.tableId }
            .map { (tid, seats) ->
                TableSeatAllocation(tableId = tid, tableName = seats.first().tableName, seatsCount = seats.size.toLong())
            }
    }
    val totalGuestsWithLinked = if (orderType == OrderType.DINE_IN) {
        peopleCount + cleanLinkedSeats.size
    } else {
        0
    }

    val hasCartItems by remember {
        derivedStateOf {
            cartQuantities.values.any { it > 0 } || cartComboQuantities.values.any { it > 0 }
        }
    }

    LaunchedEffect(combosEnabled) {
        if (!combosEnabled && selectedCategoryId == COMBOS_CATEGORY_ID) {
            selectedCategoryId = null
        }
    }

    LaunchedEffect(tableManagementEnabled, quickPayNowEnabled) {
        if (!tableManagementEnabled) {
            showLinkSeatsSheet = false
            tappedLinkedChair = null
            linkedSeats = emptyList()
            selectedTable = null
            if (quickPayNowEnabled) {
                orderType = OrderType.TAKEAWAY
                if (step < 3 || step == 4) {
                    step = 3
                }
            } else {
                when {
                    step == 2 -> step = if (orderType != null) 3 else 1
                    step >= 3 && orderType == null -> step = 1
                }
            }
        } else {
            when {
                step >= 2 && orderType == null -> step = 1
                step >= 3 && orderType == OrderType.DINE_IN && selectedTable == null -> step = 2
            }
        }
    }

    LaunchedEffect(isDraftLoaded, preselectTableId) {
        if (!isDraftLoaded || hasHydratedDraft) return@LaunchedEffect
        hasHydratedDraft = true
        val draft = ongoingDraft
        val preselectResult = resolveDirectTablePreselect(
            preselectTableId = preselectTableId,
            tableManagementEnabled = tableManagementEnabled,
            tables = snapshot.tables,
            snapshot = snapshot
        )
        if (preselectResult != null && (draft == null || !draft.hasCartItems)) {
            orderType = preselectResult.orderType
            selectedTable = preselectResult.selectedTable
            selectedChairIndices = preselectResult.selectedChairIndices
            peopleCount = preselectResult.peopleCount
            linkedSeats = emptyList()
            customerName = ""
            cartQuantities.clear()
            cartComboQuantities.clear()
            step = preselectResult.step
            return@LaunchedEffect
        }
        if (draft == null || !draft.hasMeaningfulContent(tableManagementEnabled, quickPayNowEnabled)) {
            return@LaunchedEffect
        }

        customerName = draft.customerName
        val validItemIds = snapshot.items.asSequence()
            .filter { it.active && !it.archived }
            .map { it.id }
            .toHashSet()
        cartQuantities.clear()
        draft.itemQuantities.forEach { (id, qty) ->
            if (qty > 0 && id in validItemIds) {
                cartQuantities[id] = qty.coerceIn(1, 99)
            }
        }
        val validComboIds = activeCombos.asSequence().map { it.id }.toHashSet()
        cartComboQuantities.clear()
        draft.comboQuantities.forEach { (id, qty) ->
            if (qty > 0 && id in validComboIds) {
                cartComboQuantities[id] = qty.coerceIn(1, 99)
            }
        }
        val hasRestoredItems = cartQuantities.values.any { it > 0 } || cartComboQuantities.values.any { it > 0 }

        if (!tableManagementEnabled) {
            selectedTable = null
            selectedChairIndices = emptySet()
            peopleCount = 1
            linkedSeats = emptyList()
            if (quickPayNowEnabled) {
                orderType = OrderType.TAKEAWAY
                step = if (draft.step == 4 && hasRestoredItems) 4 else 3
            } else {
                val restoredType = draft.orderType
                orderType = restoredType
                step = when {
                    restoredType == null -> 1
                    draft.step == 4 && hasRestoredItems -> 4
                    draft.step >= 3 -> 3
                    else -> 1
                }
            }
        } else {
            val restoredType = draft.orderType
            orderType = restoredType
            val matchedTable = if (restoredType == OrderType.DINE_IN && draft.selectedTableId.isNotBlank()) {
                snapshot.tables.firstOrNull { it.id == draft.selectedTableId }
            } else {
                null
            }
            selectedTable = matchedTable
            if (restoredType == OrderType.DINE_IN && matchedTable != null) {
                val tableChairStates = chairStatesByTable[matchedTable.id].orEmpty()
                val freeIndices = tableChairStates
                    .filter { it.status == ChairOccupancyStatus.FREE }
                    .map { it.chairIndex }
                    .toSet()
                val freeCapacity = snapshot.freeSeatsForTable(matchedTable)
                val restoredChairs = draft.selectedChairIndices.filter { it in freeIndices }.toSet()
                selectedChairIndices = if (restoredChairs.isNotEmpty()) {
                    restoredChairs
                } else {
                    freeIndices.take(draft.peopleCount.coerceIn(1, freeCapacity.coerceAtLeast(1))).toSet()
                }
                peopleCount = if (selectedChairIndices.isNotEmpty()) {
                    selectedChairIndices.size
                } else {
                    draft.peopleCount.coerceIn(1, freeCapacity.coerceAtLeast(1))
                }
                linkedSeats = draft.linkedSeats.filter { seat ->
                    if (seat.tableId == matchedTable.id) return@filter false
                    val match = chairStatesByTable[seat.tableId].orEmpty().firstOrNull { it.chairId == seat.chairId }
                    match != null && match.status == ChairOccupancyStatus.FREE
                }
            } else {
                selectedChairIndices = emptySet()
                peopleCount = 1
                linkedSeats = emptyList()
            }
            step = when {
                restoredType == null -> 1
                restoredType == OrderType.DINE_IN && matchedTable == null -> 2
                draft.step == 4 && hasRestoredItems -> 4
                draft.step >= 3 -> 3
                restoredType == OrderType.TAKEAWAY && draft.step >= 2 -> draft.step.coerceIn(2, 3)
                else -> draft.step.coerceIn(1, 3)
            }
        }
    }

    val itemDraftSnapshot = cartQuantities.toMap()
    val comboDraftSnapshot = cartComboQuantities.toMap()
    LaunchedEffect(
        isDraftLoaded,
        hasHydratedDraft,
        hasCompletedOrDiscarded,
        step,
        orderType,
        selectedTable?.id,
        selectedChairIndices,
        peopleCount,
        cleanLinkedSeats,
        customerName,
        itemDraftSnapshot,
        comboDraftSnapshot
    ) {
        if (!isDraftLoaded || !hasHydratedDraft || hasCompletedOrDiscarded) return@LaunchedEffect
        viewModel.saveOngoingOrderDraft(
            OngoingOrderDraft(
                uid = "",
                step = step,
                orderType = orderType,
                selectedTableId = selectedTable?.id.orEmpty(),
                selectedTableName = selectedTable?.name.orEmpty(),
                selectedChairIndices = selectedChairIndices,
                peopleCount = peopleCount,
                linkedSeats = cleanLinkedSeats,
                customerName = customerName,
                itemQuantities = itemDraftSnapshot,
                comboQuantities = comboDraftSnapshot
            )
        )
    }

    val handleBack: () -> Unit = {
        when (resolveNewOrderBackAction(step, tableManagementEnabled, quickPayNowEnabled, hasCartItems)) {
            NewOrderBackAction.GO_TO_STEP_1 -> step = 1
            NewOrderBackAction.GO_TO_STEP_2 -> step = 2
            NewOrderBackAction.GO_TO_STEP_3 -> step = 3
            NewOrderBackAction.SHOW_DISCARD_DIALOG -> showDiscardDialog = true
            NewOrderBackAction.EXIT -> onExit()
        }
    }

    BackHandler(onBack = handleBack)

    val cartLines by remember(visibleCategories, snapshot.items, combosEnabled, allCombos, strings.combosLabel) {
        derivedStateOf {
            val catNames = visibleCategories.associate { it.id to it.name }
            val itemsById = snapshot.items.associateBy { it.id }
            val regularLines = cartQuantities.entries
                .filter { it.value > 0 }
                .mapNotNull { (itemId, qty) ->
                    val item = itemsById[itemId] ?: return@mapNotNull null
                    OrderLine(
                        itemId = item.id,
                        itemName = item.name,
                        categoryId = item.categoryId,
                        categoryName = catNames[item.categoryId].orEmpty(),
                        unitPricePaise = item.pricePaise,
                        quantity = qty.toLong()
                    )
                }
            val combosById = allCombos.associateBy { it.id }
            val comboLines = if (combosEnabled) {
                cartComboQuantities.entries
                    .filter { it.value > 0 }
                    .mapNotNull { (comboId, qty) ->
                        val combo = combosById[comboId] ?: return@mapNotNull null
                        combo.toOrderLine(categoryLabel = strings.combosLabel, quantity = qty)
                    }
            } else {
                emptyList()
            }
            regularLines + comboLines
        }
    }
    val cartTotalPaise by remember { derivedStateOf { cartLines.sumOf { it.lineTotalPaise } } }
    val cartItemCount by remember { derivedStateOf { cartLines.sumOf { it.quantity.toInt() } } }

    TrackScreenJankState("NewOrder", step)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Scaffold(
            containerColor = KadaiTheme.colors.kolamWhite,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = KadaiTheme.colors.bananaLeafHeader,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = handleBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = {
                    Text(
                        text = if (step == 4) strings.reviewOrderTitle else strings.newOrder,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            if (!hasValidMenu) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = KadaiTheme.colors.surfaceWhite,
                        border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                        modifier = Modifier.widthIn(max = 460.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = strings.setupNeedsMenuMsg,
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center,
                                color = KadaiTheme.colors.filterCoffee
                            )
                            Button(
                                onClick = onOpenSettings,
                                colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf)
                            ) {
                                Text(strings.navSettings)
                            }
                        }
                    }
                }
            } else {
                when (step) {
                    1 -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 560.dp)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = strings.chooseOrderType,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = KadaiTheme.colors.filterCoffee
                                )
                                OrderTypeCard(
                                    icon = AppIcons.Restaurant,
                                    title = strings.dineInLabel,
                                    subtitle = if (tableManagementEnabled) strings.dineInSub else strings.eatThenPayReviewSub,
                                    tint = KadaiTheme.colors.bananaLeaf,
                                    bg = KadaiTheme.colors.bananaLeafSoft,
                                    onClick = {
                                        orderType = OrderType.DINE_IN
                                        step = nextStepAfterOrderTypeSelection(tableManagementEnabled)
                                    },
                                    testTag = "order_type_dine_in"
                                )
                                OrderTypeCard(
                                    icon = AppIcons.TakeoutDining,
                                    title = strings.takeawayLabel,
                                    subtitle = strings.takeawaySub,
                                    tint = KadaiTheme.colors.filterCoffee,
                                    bg = KadaiTheme.colors.turmericSoft,
                                    onClick = {
                                        orderType = OrderType.TAKEAWAY
                                        step = nextStepAfterOrderTypeSelection(tableManagementEnabled)
                                    },
                                    testTag = "order_type_takeaway"
                                )
                            }
                        }
                    }

                    2 -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            val typeOptions = remember(strings) {
                                listOf(
                                    SegmentedTabOption(strings.dineInLabel, "step2_switch_dine_in"),
                                    SegmentedTabOption(strings.takeawayLabel, "step2_switch_takeaway")
                                )
                            }
                            Surface(
                                color = KadaiTheme.colors.surfaceWhite,
                                border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                KadaiSegmentedTabs(
                                    options = typeOptions,
                                    selectedIndex = if (orderType == OrderType.TAKEAWAY) 1 else 0,
                                    onSelect = { idx ->
                                        orderType = if (idx == 1) OrderType.TAKEAWAY else OrderType.DINE_IN
                                    },
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                        if (orderType == OrderType.DINE_IN) {
                            if (snapshot.tables.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = MaterialTheme.shapes.large,
                                        color = KadaiTheme.colors.surfaceWhite,
                                        border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                                        modifier = Modifier.widthIn(max = 460.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            Text(
                                                text = strings.addTableInSettingsMsg,
                                                style = MaterialTheme.typography.bodyLarge,
                                                textAlign = TextAlign.Center,
                                                color = KadaiTheme.colors.filterCoffee
                                            )
                                            Button(
                                                onClick = onOpenSettings,
                                                colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf)
                                            ) {
                                                Text(strings.navSettings)
                                            }
                                        }
                                    }
                                }
                            } else {
                                val currentSelected = selectedTable?.let { sel ->
                                    snapshot.tables.firstOrNull { it.id == sel.id }
                                }
                                val currentChairStates = remember(currentSelected?.id, chairStatesByTable) {
                                    currentSelected?.let { chairStatesByTable[it.id] }.orEmpty()
                                }
                                val currentFreeChairIndices = remember(currentChairStates) {
                                    currentChairStates
                                        .filter { it.status == ChairOccupancyStatus.FREE }
                                        .map { it.chairIndex }
                                }
                                val currentTotalSeats = currentSelected?.totalSeats?.toInt()?.coerceAtLeast(1) ?: 0
                                val currentFree = currentSelected?.let { snapshot.freeSeatsForTable(it) } ?: 0
                                val currentTaken = (currentTotalSeats - currentFree).coerceIn(0, currentTotalSeats)
                                val nameBringIntoView = remember { BringIntoViewRequester() }

                                Column(modifier = Modifier.fillMaxSize()) {
                                    Surface(
                                        color = KadaiTheme.colors.surfaceWhite,
                                        border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                color = KadaiTheme.colors.bananaLeafSoft,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = strings.availableSeatsCountLabel.format(snapshot.freeSeats),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = KadaiTheme.colors.bananaLeaf,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                            Surface(
                                                color = KadaiTheme.colors.surfaceMuted,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = strings.occupiedSeatsCountLabel.format(snapshot.occupiedSeats),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = KadaiTheme.colors.filterCoffeeMuted,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }

                                    BoxWithConstraints(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 140.dp)
                                    ) {
                                        val cols = when {
                                            maxWidth >= 900.dp -> 4
                                            maxWidth >= 560.dp -> 3
                                            else -> 2
                                        }
                                        val tableGridState = rememberLazyGridState()
                                        val selectedTableIndex = remember(snapshot.tables, currentSelected?.id) {
                                            val targetId = currentSelected?.id ?: return@remember -1
                                            snapshot.tables.indexOfFirst { it.id == targetId }
                                        }
                                        LaunchedEffect(selectedTableIndex) {
                                            if (selectedTableIndex >= 0) {
                                                tableGridState.animateScrollToItem(selectedTableIndex)
                                            }
                                        }
                                        TrackGridScrollJankState("new_order_tables", tableGridState)
                                        LazyVerticalGrid(
                                            state = tableGridState,
                                            columns = GridCells.Fixed(cols),
                                            contentPadding = PaddingValues(16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            items(snapshot.tables, key = { it.id }, contentType = { "table_card" }) { table ->
                                                val free = snapshot.freeSeatsForTable(table)
                                                val tableChairStates = chairStatesByTable[table.id].orEmpty()
                                                val linkedCount = if (currentSelected?.id != table.id) {
                                                    cleanLinkedSeats.count { it.tableId == table.id }.coerceAtMost(free)
                                                } else {
                                                    0
                                                }
                                                TableSeatCard(
                                                    table = table,
                                                    freeSeats = free,
                                                    selected = currentSelected?.id == table.id,
                                                    strings = strings,
                                                    mergedSelectedSeats = linkedCount,
                                                    chairStates = tableChairStates,
                                                    allowClickWhenFull = true,
                                                    onClick = {
                                                        selectedTable = table
                                                        if (linkedSeats.any { it.tableId == table.id }) {
                                                            linkedSeats = linkedSeats.filterNot { it.tableId == table.id }
                                                        }
                                                        val freeIdx = tableChairStates
                                                            .firstOrNull { it.status == ChairOccupancyStatus.FREE }
                                                            ?.chairIndex
                                                        if (free > 0 && freeIdx != null) {
                                                            selectedChairIndices = setOf(freeIdx)
                                                            peopleCount = 1
                                                        } else {
                                                            selectedChairIndices = emptySet()
                                                            peopleCount = 0
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    Surface(
                                        color = KadaiTheme.colors.surfaceWhite,
                                        border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 400.dp)
                                                .verticalScroll(rememberScrollState())
                                                .padding(16.dp)
                                                .widthIn(max = 600.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            if (currentSelected != null) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("step2_selected_table_header"),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = AppIcons.TableRestaurant,
                                                            contentDescription = null,
                                                            tint = KadaiTheme.colors.bananaLeaf,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Text(
                                                            text = currentSelected.name,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = KadaiTheme.colors.filterCoffee
                                                        )
                                                    }
                                                    Text(
                                                        text = strings.ofTotalSeats.format(currentFree, currentTotalSeats),
                                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (currentFree > 0) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.chilli
                                                    )
                                                }
                                                InteractiveChairPicker(
                                                    totalSeats = currentTotalSeats,
                                                    takenSeats = currentTaken,
                                                    selectedIndices = selectedChairIndices,
                                                    strings = strings,
                                                    chairStates = currentChairStates,
                                                    onToggleSeat = { seatIdx ->
                                                        val isChairFree = currentChairStates.getOrNull(seatIdx)
                                                            ?.let { it.status == ChairOccupancyStatus.FREE }
                                                            ?: (seatIdx in currentTaken until currentTotalSeats)
                                                        if (isChairFree) {
                                                            val nextSet = selectedChairIndices.toMutableSet()
                                                            if (nextSet.contains(seatIdx)) {
                                                                nextSet.remove(seatIdx)
                                                            } else {
                                                                nextSet.add(seatIdx)
                                                            }
                                                            selectedChairIndices = nextSet
                                                            peopleCount = nextSet.size
                                                        }
                                                    },
                                                    onTapLinkedChair = { state ->
                                                        tappedLinkedChair = state
                                                    }
                                                )
                                                if (currentFree > 0) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = strings.howManyPeople,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        QuantityStepper(
                                                            quantity = peopleCount.coerceIn(0, currentFree),
                                                            onDecrement = {
                                                                val nextCount = (peopleCount - 1).coerceAtLeast(1)
                                                                peopleCount = nextCount
                                                                selectedChairIndices = currentFreeChairIndices
                                                                    .take(nextCount)
                                                                    .toSet()
                                                            },
                                                            onIncrement = {
                                                                val nextCount = (peopleCount + 1).coerceAtMost(currentFree)
                                                                peopleCount = nextCount
                                                                selectedChairIndices = currentFreeChairIndices
                                                                    .take(nextCount)
                                                                    .toSet()
                                                            },
                                                            canDecrement = peopleCount > 1,
                                                            canIncrement = peopleCount < currentFree,
                                                            testTagPrefix = "dinein_people"
                                                        )
                                                    }
                                                    val hasOtherTables = remember(snapshot.tables, currentSelected.id) {
                                                        snapshot.tables.any { it.id != currentSelected.id }
                                                    }
                                                    if (tableManagementEnabled && (hasOtherTables || linkedAllocations.isNotEmpty())) {
                                                        OutlinedButton(
                                                            onClick = { showLinkSeatsSheet = true },
                                                            border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf),
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(48.dp)
                                                                .testTag("link_seats_button")
                                                        ) {
                                                            Icon(
                                                                imageVector = AppIcons.TableRestaurant,
                                                                contentDescription = null,
                                                                tint = KadaiTheme.colors.bananaLeaf,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                            Spacer(Modifier.width(8.dp))
                                                            Text(
                                                                text = strings.linkSeatsButton,
                                                                color = KadaiTheme.colors.bananaLeaf,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                        }
                                                    }
                                                    if (tableManagementEnabled && linkedAllocations.isNotEmpty()) {
                                                        val combinedSummary = (listOf(
                                                            TableSeatAllocation(
                                                                currentSelected.id,
                                                                currentSelected.name,
                                                                peopleCount.toLong()
                                                            )
                                                        ) + linkedAllocations).joinToString(" + ") { "${it.tableName} (${it.seatsCount})" }
                                                        Surface(
                                                            shape = MaterialTheme.shapes.small,
                                                            color = KadaiTheme.colors.bananaLeafSoft,
                                                            border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf.copy(alpha = 0.4f)),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.SpaceBetween
                                                            ) {
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Text(
                                                                        text = strings.mergedTotalGuestsLabel.format(totalGuestsWithLinked),
                                                                        style = MaterialTheme.typography.labelLarge,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = KadaiTheme.colors.bananaLeaf
                                                                    )
                                                                    Text(
                                                                        text = combinedSummary,
                                                                        style = MaterialTheme.typography.bodySmall,
                                                                        color = KadaiTheme.colors.filterCoffee
                                                                    )
                                                                }
                                                                TextButton(
                                                                    onClick = { linkedSeats = emptyList() },
                                                                    modifier = Modifier.testTag("clear_merge_button")
                                                                ) {
                                                                    Text(strings.clearMerge, color = KadaiTheme.colors.chilli)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            OutlinedTextField(
                                                value = customerName,
                                                onValueChange = { if (it.length <= 30) customerName = it },
                                                label = { Text(strings.customerNameOptional) },
                                                placeholder = { Text(strings.customerNameHint) },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .bringIntoViewRequester(nameBringIntoView)
                                                    .onFocusEvent { state ->
                                                        if (state.isFocused) {
                                                            scope.launch { nameBringIntoView.bringIntoView() }
                                                        }
                                                    }
                                                    .testTag("dinein_customer_name")
                                            )
                                            Button(
                                                onClick = { step = 3 },
                                                enabled = currentSelected != null && currentFree > 0 && peopleCount in 1..currentFree,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = KadaiTheme.colors.bananaLeaf,
                                                    contentColor = KadaiTheme.colors.onBananaLeaf
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(52.dp)
                                                    .testTag("dinein_continue_button")
                                            ) {
                                                Text(strings.continueLabel)
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            val previewId = remember(snapshot.orders, currentBizDate, customerName) {
                                snapshot.formatTakeawayPreview(currentBizDate, customerName)
                            }
                            val takeawayNameBringIntoView = remember { BringIntoViewRequester() }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 520.dp)
                                        .fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = KadaiTheme.colors.turmericSoft,
                                        border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Text(
                                                text = strings.takeawayPreviewLabel,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = KadaiTheme.colors.filterCoffeeMuted
                                            )
                                            Text(
                                                text = previewId,
                                                style = MaterialTheme.typography.headlineMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = KadaiTheme.colors.filterCoffee
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = customerName,
                                        onValueChange = { if (it.length <= 30) customerName = it },
                                        label = { Text(strings.customerNameOptional) },
                                        placeholder = { Text(strings.customerNameHint) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .bringIntoViewRequester(takeawayNameBringIntoView)
                                            .onFocusEvent { state ->
                                                if (state.isFocused) {
                                                    scope.launch { takeawayNameBringIntoView.bringIntoView() }
                                                }
                                            }
                                            .testTag("takeaway_customer_name")
                                    )
                                    Button(
                                        onClick = { step = 3 },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("takeaway_continue_button")
                                    ) {
                                        Text(strings.continueLabel)
                                    }
                                }
                            }
                        }
                            }
                        }
                    }

                    3 -> {
                        val filteredItems = remember(activeItems, selectedCategoryId, searchQuery) {
                            if (selectedCategoryId == COMBOS_CATEGORY_ID) {
                                emptyList()
                            } else {
                                activeItems.filter { item ->
                                    val matchesCat = selectedCategoryId == null || item.categoryId == selectedCategoryId
                                    val matchesSearch = searchQuery.isBlank() ||
                                        item.name.contains(searchQuery.trim(), ignoreCase = true)
                                    matchesCat && matchesSearch
                                }
                            }
                        }
                        val filteredCombos = remember(combosEnabled, activeCombos, selectedCategoryId, searchQuery) {
                            if (!combosEnabled) {
                                emptyList()
                            } else if (selectedCategoryId == null || selectedCategoryId == COMBOS_CATEGORY_ID) {
                                activeCombos.filter { it.matchesSearch(searchQuery) }
                            } else {
                                emptyList()
                            }
                        }
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (tableManagementEnabled && orderType == OrderType.DINE_IN && selectedTable != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = KadaiTheme.colors.bananaLeafSoft,
                                    border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .padding(start = 16.dp, top = 10.dp, end = 16.dp)
                                        .testTag("menu_selected_table_context")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.TableRestaurant,
                                            contentDescription = null,
                                            tint = KadaiTheme.colors.bananaLeaf,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = strings.directTableSelectedSub.format(selectedTable?.name.orEmpty()),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = KadaiTheme.colors.bananaLeaf,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            KadaiPillSearchBar(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                placeholder = strings.searchMenuHint,
                                clearDescription = strings.clearSearchDesc,
                                inputTestTag = "menu_search_input",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 4.dp)
                            )

                            val menuCategoryIds = buildList<String?> {
                                add(null)
                                if (combosEnabled) add(COMBOS_CATEGORY_ID)
                                visibleCategories.forEach { add(it.id) }
                            }
                            val menuCategoryOptions = buildList {
                                add(SegmentedTabOption(label = strings.allChip, testTag = "menu_chip_all"))
                                if (combosEnabled) {
                                    add(SegmentedTabOption(label = strings.combosLabel, testTag = "menu_chip_combos"))
                                }
                                visibleCategories.forEach { cat ->
                                    add(SegmentedTabOption(label = cat.name))
                                }
                            }
                            SlidingSegmentedControl(
                                options = menuCategoryOptions,
                                selectedIndex = menuCategoryIds.indexOf(selectedCategoryId).coerceAtLeast(0),
                                onSelect = { idx -> selectedCategoryId = menuCategoryIds.getOrNull(idx) },
                                scrollable = true,
                                labelPrefix = "menuCat",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                            if (shiftStockoutNames.isNotEmpty()) {
                                ShiftStockoutWarningBanner(
                                    stockoutItemNames = shiftStockoutNames,
                                    strings = strings,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                )
                            }

                            val menuListState = rememberLazyListState()
                            TrackScrollJankState("new_order_menu", menuListState)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                LazyColumn(
                                    state = menuListState,
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 10.dp,
                                        bottom = FloatingActionPillClearance
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .widthIn(max = 700.dp)
                                        .fillMaxSize()
                                ) {
                                    items(
                                        items = filteredItems,
                                        key = { it.id },
                                        contentType = { "menu_list_card" }
                                    ) { item ->
                                        val qty = cartQuantities[item.id] ?: 0
                                            val haptics = rememberKadaiHaptics()
                                            MenuListCard(
                                                item = item,
                                                categoryName = categoryNameById[item.categoryId].orEmpty(),
                                                quantity = qty,
                                                addLabel = strings.addButtonLabel,
                                                showDietaryMark = dietaryBadgesEnabled,
                                                modifier = Modifier.animateItem(),
                                                onAdd = {
                                                    haptics.tick()
                                                    cartQuantities[item.id] = (qty + 1).coerceAtMost(99)
                                                },
                                                onDecrement = {
                                                    haptics.tick()
                                                    if (qty <= 1) cartQuantities.remove(item.id)
                                                    else cartQuantities[item.id] = qty - 1
                                                },
                                                onIncrement = {
                                                    haptics.tick()
                                                    cartQuantities[item.id] = (qty + 1).coerceAtMost(99)
                                                }
                                            )
                                        }
                                        if (filteredCombos.isNotEmpty()) {
                                            items(
                                                items = filteredCombos,
                                                key = { "combo_${it.id}" },
                                                contentType = { "combo_list_card" }
                                            ) { combo ->
                                                val qty = cartComboQuantities[combo.id] ?: 0
                                                val haptics = rememberKadaiHaptics()
                                                ComboListCard(
                                                    combo = combo,
                                                    savingsLabel = if (combo.savingsPaise > 0L) {
                                                        strings.comboSavingsBadge.format(BusinessDayUtils.formatRupees(combo.savingsPaise))
                                                    } else {
                                                        ""
                                                    },
                                                    quantity = qty,
                                                    addLabel = strings.addButtonLabel,
                                                    modifier = Modifier.animateItem(),
                                                    onAdd = {
                                                        haptics.tick()
                                                        cartComboQuantities[combo.id] = (qty + 1).coerceAtMost(99)
                                                    },
                                                    onDecrement = {
                                                        haptics.tick()
                                                        if (qty <= 1) cartComboQuantities.remove(combo.id)
                                                        else cartComboQuantities[combo.id] = qty - 1
                                                    },
                                                    onIncrement = {
                                                        haptics.tick()
                                                        cartComboQuantities[combo.id] = (qty + 1).coerceAtMost(99)
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    FloatingOrderActionPill(
                                        containerColor = KadaiTheme.colors.bananaLeafHeader.copy(alpha = 0.96f),
                                        borderColor = Color.White.copy(alpha = 0.14f),
                                        surfaceModifier = Modifier.testTag("sticky_cart_summary_bar"),
                                        modifier = Modifier.align(Alignment.BottomCenter)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 20.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(1.dp)
                                            ) {
                                                RollingNumberText(
                                                    numericValue = cartTotalPaise + cartItemCount,
                                                    formattedText = "${strings.itemsCountShort.format(cartItemCount)}  |  ${BusinessDayUtils.formatRupees(cartTotalPaise)}",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontFeatureSettings = "tnum",
                                                        lineHeight = 20.sp
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            Text(
                                                text = when {
                                                    tableManagementEnabled -> strings.tableQueueBarSub
                                                    quickPayNowEnabled -> strings.quickCheckoutBarSub
                                                    else -> strings.eatThenPayQueueBarSub
                                                },
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    lineHeight = 16.sp
                                                ),
                                                color = Color.White.copy(alpha = 0.86f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                if (tableManagementEnabled || !quickPayNowEnabled) {
                                                    if (orderType == null) {
                                                        orderType = OrderType.TAKEAWAY
                                                    }
                                                    step = 4
                                                } else if (!isNavigatingToQuickPay && cartLines.isNotEmpty()) {
                                                    isNavigatingToQuickPay = true
                                                    onQuickCheckout(cartLines, customerName)
                                                }
                                            },
                                            enabled = cartItemCount > 0 && !isNavigatingToQuickPay,
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = KadaiTheme.colors.turmeric,
                                                contentColor = KadaiTheme.colors.onTurmeric,
                                                disabledContainerColor = KadaiTheme.colors.turmeric.copy(alpha = 0.45f),
                                                disabledContentColor = KadaiTheme.colors.onTurmeric.copy(alpha = 0.55f)
                                            ),
                                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("menu_review_button")
                                        ) {
                                            Text(
                                                text = if (tableManagementEnabled || !quickPayNowEnabled) {
                                                    strings.reviewOrder
                                                } else {
                                                    strings.placeOrderCta
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    4 -> {
                        val reviewListState = rememberLazyListState()
                        val itemPhotoById = remember(snapshot.items) {
                            snapshot.items.associate { it.id to it.photoBase64 }
                        }
                        val comboPhotoById = remember(allCombos) {
                            allCombos.associate { it.id to it.photoBase64 }
                        }
                        val isDineInReview = orderType == OrderType.DINE_IN
                        val hasAssignedTable = tableManagementEnabled && isDineInReview
                        val orderContextTitle = remember(
                            isDineInReview,
                            hasAssignedTable,
                            selectedTable?.name,
                            snapshot.orders,
                            currentBizDate,
                            customerName,
                            strings
                        ) {
                            if (isDineInReview) {
                                val dineToken = snapshot.formatDineInPreview(currentBizDate)
                                if (hasAssignedTable) {
                                    val tbl = selectedTable?.name?.trim().orEmpty()
                                    if (tbl.isNotEmpty()) "$tbl · $dineToken" else dineToken
                                } else {
                                    dineToken
                                }
                            } else {
                                snapshot.formatTakeawayPreview(currentBizDate, customerName)
                            }
                        }
                        val orderContextSub = remember(
                            isDineInReview,
                            hasAssignedTable,
                            tableManagementEnabled,
                            totalGuestsWithLinked,
                            customerName,
                            strings
                        ) {
                            buildList {
                                add(if (isDineInReview) strings.dineInLabel else strings.takeawayLabel)
                                if (!tableManagementEnabled) {
                                    add(strings.eatThenPayReviewSub)
                                }
                                if (hasAssignedTable && totalGuestsWithLinked > 0) {
                                    add(strings.peopleCountShort.format(totalGuestsWithLinked))
                                }
                                if (customerName.isNotBlank()) {
                                    add(customerName.trim())
                                }
                            }.joinToString(" · ")
                        }

                        TrackScrollJankState("new_order_review", reviewListState)
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                LazyColumn(
                                    state = reviewListState,
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 12.dp,
                                        bottom = FloatingActionPillClearance + if (errorMessage != null) 32.dp else 0.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .widthIn(max = 700.dp)
                                        .fillMaxSize()
                                ) {
                                    item(key = "review_order_header_card", contentType = "review_header") {
                                        Surface(
                                            shape = MaterialTheme.shapes.large,
                                            color = KadaiTheme.colors.surfaceWhite,
                                            border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("review_order_header_card")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.Top,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .size(44.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(if (isDineInReview) KadaiTheme.colors.bananaLeafSoft else KadaiTheme.colors.turmericSoft)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isDineInReview) AppIcons.Restaurant else AppIcons.TakeoutDining,
                                                            contentDescription = null,
                                                            tint = if (isDineInReview) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.filterCoffee,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    }
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            Text(
                                                                text = orderContextTitle,
                                                                style = MaterialTheme.typography.titleMedium.copy(
                                                                    lineHeight = 22.sp
                                                                ),
                                                                fontWeight = FontWeight.Bold,
                                                                color = KadaiTheme.colors.filterCoffee,
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            Surface(
                                                                shape = CircleShape,
                                                                color = KadaiTheme.colors.bananaLeafSoft
                                                            ) {
                                                                Text(
                                                                    text = strings.itemsCountShort.format(cartItemCount),
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = KadaiTheme.colors.bananaLeaf,
                                                                    maxLines = 1,
                                                                    softWrap = false,
                                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = orderContextSub,
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                lineHeight = 19.sp
                                                            ),
                                                            color = KadaiTheme.colors.filterCoffeeMuted,
                                                            softWrap = true,
                                                            modifier = Modifier.fillMaxWidth()
                                                        )
                                                    }
                                                }
                                                if (tableManagementEnabled && isDineInReview && cleanLinkedSeats.isNotEmpty()) {
                                                    FlowRow(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        cleanLinkedSeats.forEach { seat ->
                                                            Surface(
                                                                shape = RoundedCornerShape(8.dp),
                                                                color = KadaiTheme.colors.turmericSoft,
                                                                border = BorderStroke(1.dp, KadaiTheme.colors.turmeric)
                                                            ) {
                                                                Text(
                                                                    text = "${seat.tableName} · ${seat.chairLabel}",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = KadaiTheme.colors.filterCoffee,
                                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                if (!tableManagementEnabled) {
                                                    OutlinedTextField(
                                                        value = customerName,
                                                        onValueChange = { if (it.length <= 30) customerName = it },
                                                        label = {
                                                            Text(
                                                                text = strings.customerNameOptional,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        },
                                                        placeholder = {
                                                            Text(
                                                                text = strings.customerNameHint,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        },
                                                        singleLine = true,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("review_takeaway_customer_name")
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (cartLines.isEmpty()) {
                                        item(key = "review_empty_cart", contentType = "review_empty") {
                                            Surface(
                                                shape = MaterialTheme.shapes.large,
                                                color = KadaiTheme.colors.surfaceWhite,
                                                border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(24.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Text(
                                                        text = strings.noOrdersFound,
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        color = KadaiTheme.colors.filterCoffeeMuted,
                                                        textAlign = TextAlign.Center
                                                    )
                                                    OutlinedButton(
                                                        onClick = { step = 3 },
                                                        shape = CircleShape,
                                                        border = BorderStroke(1.2.dp, KadaiTheme.colors.bananaLeaf),
                                                        modifier = Modifier.heightIn(min = 48.dp)
                                                    ) {
                                                        Text(strings.addItems, color = KadaiTheme.colors.bananaLeaf, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        items(
                                            items = cartLines,
                                            key = { "${it.categoryId}_${it.itemId}" },
                                            contentType = { "review_item_card" }
                                        ) { line ->
                                            val isComboLine = line.categoryId == COMBOS_CATEGORY_ID
                                            val photo = if (isComboLine) {
                                                comboPhotoById[line.itemId].orEmpty()
                                            } else {
                                                itemPhotoById[line.itemId].orEmpty()
                                            }
                                            val haptics = rememberKadaiHaptics()
                                            val targetMap = if (isComboLine) cartComboQuantities else cartQuantities
                                            ReviewOrderItemCard(
                                                line = line,
                                                photoBase64 = photo,
                                                removeDesc = strings.remove,
                                                modifier = Modifier.animateItem(),
                                                onDecrement = {
                                                    haptics.tick()
                                                    val q = line.quantity.toInt()
                                                    if (q <= 1) targetMap.remove(line.itemId)
                                                    else targetMap[line.itemId] = q - 1
                                                },
                                                onIncrement = {
                                                    haptics.tick()
                                                    val q = line.quantity.toInt()
                                                    targetMap[line.itemId] = (q + 1).coerceAtMost(99)
                                                },
                                                onRemove = {
                                                    haptics.tick()
                                                    targetMap.remove(line.itemId)
                                                }
                                            )
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (errorMessage != null) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = KadaiTheme.colors.chilliSoft,
                                            border = BorderStroke(1.dp, KadaiTheme.colors.chilli.copy(alpha = 0.4f)),
                                            modifier = Modifier
                                                .padding(horizontal = 16.dp, vertical = 2.dp)
                                                .widthIn(max = 700.dp)
                                        ) {
                                            Text(
                                                text = errorMessage.orEmpty(),
                                                color = KadaiTheme.colors.chilli,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    val reviewHaptics = rememberKadaiHaptics()
                                    FloatingOrderActionPill(
                                        containerColor = KadaiTheme.colors.bananaLeafHeader.copy(alpha = 0.96f),
                                        borderColor = Color.White.copy(alpha = 0.14f),
                                        surfaceModifier = Modifier.testTag("review_sticky_summary_bar")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 20.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(1.dp)
                                            ) {
                                                RollingNumberText(
                                                    numericValue = cartTotalPaise + cartItemCount,
                                                    formattedText = "${strings.itemsCountShort.format(cartItemCount)}  |  ${BusinessDayUtils.formatRupees(cartTotalPaise)}",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontFeatureSettings = "tnum",
                                                        lineHeight = 20.sp
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${strings.totalLabel} · $orderContextTitle",
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        lineHeight = 16.sp
                                                    ),
                                                    color = Color.White.copy(alpha = 0.86f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    if (isSubmitting || cartLines.isEmpty()) return@Button
                                                    isSubmitting = true
                                                    errorMessage = null
                                                    val isDineIn = orderType == OrderType.DINE_IN
                                                    val useTableAllocation = tableManagementEnabled && isDineIn
                                                    viewModel.placeOrder(
                                                        snapshot = snapshot,
                                                        orderType = if (isDineIn) OrderType.DINE_IN else OrderType.TAKEAWAY,
                                                        table = if (useTableAllocation) selectedTable else null,
                                                        peopleCount = if (useTableAllocation) peopleCount else 0,
                                                        customerName = customerName,
                                                        lines = cartLines,
                                                        mergedAllocations = if (useTableAllocation) linkedAllocations else emptyList(),
                                                        linkedSeats = if (useTableAllocation) cleanLinkedSeats else emptyList(),
                                                        onSuccess = {
                                                            reviewHaptics.confirm()
                                                            hasCompletedOrDiscarded = true
                                                            isSubmitting = false
                                                            onOrderSaved()
                                                        },
                                                        onSeatConflict = { pending ->
                                                            isSubmitting = false
                                                            conflictOrder = pending
                                                        },
                                                        onError = { err ->
                                                            isSubmitting = false
                                                            errorMessage = err
                                                        }
                                                    )
                                                },
                                                enabled = cartLines.isNotEmpty() && !isSubmitting,
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = KadaiTheme.colors.turmeric,
                                                    contentColor = KadaiTheme.colors.onTurmeric,
                                                    disabledContainerColor = KadaiTheme.colors.turmeric.copy(alpha = 0.45f),
                                                    disabledContentColor = KadaiTheme.colors.onTurmeric.copy(alpha = 0.55f)
                                                ),
                                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("confirm_order_button")
                                            ) {
                                                if (isSubmitting) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(18.dp),
                                                        strokeWidth = 2.dp,
                                                        color = KadaiTheme.colors.onTurmeric
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                }
                                                Text(
                                                    text = if (kdsConfig.kdsEnabled) strings.kdsSendToKitchenCta else strings.confirmOrder,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (!isSubmitting) {
                                                    Spacer(Modifier.width(6.dp))
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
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
    }
    }

    val linkSheetTable = selectedTable
    if (showLinkSeatsSheet && tableManagementEnabled && linkSheetTable != null) {
        val currentPrimary = snapshot.tables.firstOrNull { it.id == linkSheetTable.id } ?: linkSheetTable
        LinkSeatsBottomSheet(
            primaryTableId = currentPrimary.id,
            primaryTableName = currentPrimary.name,
            primarySeatsCount = peopleCount.coerceAtLeast(1),
            otherTables = snapshot.tables,
            chairStatesByTable = chairStatesByTable,
            currentOrderId = null,
            initialLinkedSeats = cleanLinkedSeats,
            strings = strings,
            onDismiss = { showLinkSeatsSheet = false },
            onApply = { selected ->
                linkedSeats = selected
                showLinkSeatsSheet = false
            },
            onTapOtherLinkedChair = { state ->
                showLinkSeatsSheet = false
                tappedLinkedChair = state
            }
        )
    }

    if (tableManagementEnabled) {
        tappedLinkedChair?.let { chairState ->
            LinkedChairActionDialog(
                chairState = chairState,
                strings = strings,
                onDismiss = { tappedLinkedChair = null },
                onOpenPrimaryBill = if (onOpenOrder != null) {
                    { ownerOrder ->
                        tappedLinkedChair = null
                        onOpenOrder(ownerOrder.id)
                    }
                } else {
                    null
                },
                onUnlinkSeat = { ownerOrder, chairId ->
                    tappedLinkedChair = null
                    viewModel.unlinkSingleSeat(ownerOrder, chairId) { res ->
                        res.onFailure { errorMessage = it.localizedMessage }
                    }
                }
            )
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(strings.discardOrderTitle) },
            text = { Text(strings.discardOrderMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        hasCompletedOrDiscarded = true
                        showDiscardDialog = false
                        cartQuantities.clear()
                        cartComboQuantities.clear()
                        customerName = ""
                        selectedTable = null
                        selectedChairIndices = emptySet()
                        linkedSeats = emptyList()
                        viewModel.clearOngoingOrderDraft()
                        onExit()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.chilli)
                ) {
                    Text(strings.discard)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(strings.stay)
                }
            }
        )
    }

    conflictOrder?.let { pending ->
        val candidateTables = remember(snapshot.tables, snapshot.orders, pending.peopleCount) {
            snapshot.tables.filter {
                snapshot.freeSeatsForTable(it) >= pending.peopleCount.toInt()
            }
        }
        AlertDialog(
            onDismissRequest = { conflictOrder = null },
            title = { Text(strings.seatConflictMsg, color = KadaiTheme.colors.chilli) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.pickAnotherTable, style = MaterialTheme.typography.bodyLarge)
                    candidateTables.forEach { table ->
                        key(table.id) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.resolveConflictWithTable(
                                        pendingOrder = pending,
                                        newTable = table,
                                        onSuccess = {
                                            hasCompletedOrDiscarded = true
                                            conflictOrder = null
                                            onOrderSaved()
                                        },
                                        onSeatConflict = { errorMessage = strings.seatConflictMsg },
                                        onError = {
                                            conflictOrder = null
                                            errorMessage = it
                                        }
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${table.name} · ${strings.freeLabel.format(snapshot.freeSeatsForTable(table))}")
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            conflictOrder = null
                            step = 2
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.pickTablesAgain)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { conflictOrder = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun OrderTypeCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = KadaiTheme.colors.surfaceWhite,
        border = BorderStroke(1.dp, KadaiTheme.colors.steel),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bg,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
                }
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = KadaiTheme.colors.filterCoffee)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = KadaiTheme.colors.filterCoffeeMuted)
            }
        }
    }
}

@Composable
fun MenuListCard(
    item: MenuItem,
    categoryName: String,
    quantity: Int,
    addLabel: String,
    onAdd: () -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    showDietaryMark: Boolean = true,
    modifier: Modifier = Modifier
) {
    MenuCatalogRowCard(
        cardId = item.id,
        title = item.name,
        subtitle = categoryName,
        priceText = BusinessDayUtils.formatRupees(item.pricePaise),
        badgeText = "",
        photoBase64 = item.photoBase64,
        quantity = quantity,
        addLabel = addLabel,
        isVeg = if (showDietaryMark) item.isVeg else null,
        onAdd = onAdd,
        onDecrement = onDecrement,
        onIncrement = onIncrement,
        modifier = modifier
    )
}

@Composable
fun ComboListCard(
    combo: MenuCombo,
    savingsLabel: String,
    quantity: Int,
    addLabel: String,
    onAdd: () -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    MenuCatalogRowCard(
        cardId = combo.id,
        title = combo.name,
        subtitle = combo.formattedBreakdown(),
        priceText = BusinessDayUtils.formatRupees(combo.customPricePaise),
        badgeText = savingsLabel,
        photoBase64 = combo.photoBase64,
        quantity = quantity,
        addLabel = addLabel,
        isVeg = null,
        onAdd = onAdd,
        onDecrement = onDecrement,
        onIncrement = onIncrement,
        modifier = modifier
    )
}

@Composable
private fun MenuCatalogRowCard(
    cardId: String,
    title: String,
    subtitle: String,
    priceText: String,
    badgeText: String,
    photoBase64: String,
    quantity: Int,
    addLabel: String,
    isVeg: Boolean?,
    onAdd: () -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardInteraction = remember { MutableInteractionSource() }
    Surface(
        onClick = if (quantity == 0) onAdd else onIncrement,
        interactionSource = cardInteraction,
        shape = MaterialTheme.shapes.large,
        color = if (quantity > 0) KadaiTheme.colors.bananaLeafSoft.copy(alpha = 0.55f) else KadaiTheme.colors.surfaceWhite,
        shadowElevation = kadaiCardElevation(isSelected = quantity > 0),
        border = kadaiCardBorder(
            highlightColor = if (quantity > 0) KadaiTheme.colors.bananaLeaf else null,
            highlightWidth = 1.5.dp
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 92.dp)
            .tactilePressScale(cardInteraction, pressedScale = 0.985f)
            .testTag("menu_tile_$cardId")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ItemThumbnail(title, photoBase64, size = 56.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isVeg != null) {
                        DietaryMark(
                            isVeg = isVeg,
                            size = 15.dp,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KadaiTheme.colors.filterCoffee,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = KadaiTheme.colors.filterCoffeeMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = priceText,
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = KadaiTheme.colors.bananaLeaf
                    )
                    if (badgeText.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = KadaiTheme.colors.turmericSoft
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = KadaiTheme.colors.filterCoffee,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier.widthIn(min = 114.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (quantity == 0) {
                    OutlinedButton(
                        onClick = onAdd,
                        shape = CircleShape,
                        border = BorderStroke(1.2.dp, KadaiTheme.colors.bananaLeaf),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = KadaiTheme.colors.surfaceWhite,
                            contentColor = KadaiTheme.colors.bananaLeaf
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .widthIn(min = 104.dp)
                            .testTag("menu_add_$cardId")
                    ) {
                        Text(
                            text = "+ $addLabel",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = KadaiTheme.colors.bananaLeaf,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = KadaiTheme.colors.bananaLeaf,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            IconButton(
                                onClick = onDecrement,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("tile_${cardId}_dec")
                            ) {
                                Icon(
                                    imageVector = AppIcons.Remove,
                                    contentDescription = "-",
                                    tint = KadaiTheme.colors.onBananaLeaf,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            RollingNumberText(
                                numericValue = quantity.toLong(),
                                formattedText = quantity.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = KadaiTheme.colors.onBananaLeaf,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(min = 24.dp)
                            )
                            IconButton(
                                onClick = onIncrement,
                                enabled = quantity < 99,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("tile_${cardId}_inc")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "+",
                                    tint = KadaiTheme.colors.onBananaLeaf,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewOrderItemCard(
    line: OrderLine,
    photoBase64: String,
    removeDesc: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = KadaiTheme.colors.surfaceWhite,
        shadowElevation = kadaiCardElevation(isInteractive = false),
        border = kadaiCardBorder(),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 92.dp)
            .testTag("review_card_${line.itemId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ItemThumbnail(line.itemName, photoBase64, size = 52.dp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = line.itemName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            lineHeight = 21.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = KadaiTheme.colors.filterCoffee,
                        softWrap = true,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (line.comboBreakdown.isNotBlank()) {
                        Text(
                            text = line.comboBreakdown,
                            style = MaterialTheme.typography.bodySmall.copy(
                                lineHeight = 18.sp
                            ),
                            color = KadaiTheme.colors.filterCoffeeMuted,
                            softWrap = true,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val unitMeta = buildList {
                        if (line.categoryName.isNotBlank()) add(line.categoryName)
                        add("${BusinessDayUtils.formatRupees(line.unitPricePaise)} × ${line.quantity}")
                    }.joinToString(" · ")
                    Text(
                        text = unitMeta,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum",
                            lineHeight = 18.sp
                        ),
                        color = KadaiTheme.colors.filterCoffeeMuted,
                        softWrap = true,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = BusinessDayUtils.formatRupees(line.lineTotalPaise),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = KadaiTheme.colors.bananaLeaf,
                    maxLines = 1,
                    softWrap = false
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = KadaiTheme.colors.bananaLeaf,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            IconButton(
                                onClick = onDecrement,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("review_${line.itemId}_dec")
                            ) {
                                Icon(
                                    imageVector = AppIcons.Remove,
                                    contentDescription = "-",
                                    tint = KadaiTheme.colors.onBananaLeaf,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = line.quantity.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = KadaiTheme.colors.onBananaLeaf,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.widthIn(min = 24.dp)
                            )
                            IconButton(
                                onClick = onIncrement,
                                enabled = line.quantity < 99,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("review_${line.itemId}_inc")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "+",
                                    tint = KadaiTheme.colors.onBananaLeaf,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("review_${line.itemId}_remove")
                    ) {
                        Icon(
                            imageVector = AppIcons.DeleteOutline,
                            contentDescription = removeDesc,
                            tint = KadaiTheme.colors.chilli
                        )
                    }
                }
            }
        }
    }
}

