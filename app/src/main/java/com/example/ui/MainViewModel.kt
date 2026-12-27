package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.SyncFreshnessPolicy
import com.example.data.firebase.SyncTrigger
import com.example.data.model.AppLanguage
import com.example.data.model.CategorySalesStat
import com.example.data.model.ChairOccupancyStatus
import com.example.data.model.ChairState
import com.example.data.model.DailyAnalytics
import com.example.data.model.DayBarStat
import com.example.data.model.DietaryType
import com.example.data.model.DiningTable
import com.example.data.model.ItemSalesStat
import com.example.data.model.LinkedSeat
import com.example.data.model.ComboIncludedItem
import com.example.data.model.MenuCategory
import com.example.data.model.MenuCombo
import com.example.data.model.MenuItem
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.model.RestaurantProfile
import com.example.data.model.TableSeatAllocation
import com.example.data.model.buildChairId
import com.example.data.model.buildChairLabel
import com.example.data.model.buildCombinedTableName
import com.example.data.model.mergeSeatAllocations
import com.example.data.model.parseChairIndex
import com.example.data.model.shortTableBadge
import com.example.data.preferences.AppUpdatePrefs
import com.example.data.preferences.AppUpdateTrackingState
import com.example.data.preferences.BillAdjustmentMode
import com.example.data.preferences.BillAdjustmentPrefs
import com.example.data.preferences.ComboStore
import com.example.data.preferences.CombosPrefs
import com.example.data.preferences.DietaryDisplayPrefs
import com.example.data.preferences.DietaryStore
import com.example.data.preferences.SmartAlertConfig
import com.example.data.preferences.SmartAlertPrefs
import com.example.data.preferences.SmartAlertShopMetrics
import com.example.data.preferences.TableManagementPrefs
import com.example.data.repository.ObservedCollection
import com.example.data.repository.ObservedProfile
import com.example.data.repository.RestaurantDataSource
import com.example.data.repository.SeatConflictException
import com.example.i18n.AppStrings
import com.example.util.StoreBackupPlan
import com.example.util.StoreBackupRestoreResult
import com.example.security.AppSettingsSessionManager
import com.example.security.InputSanitizer
import com.example.security.NoOpPreviewAuditTracker
import com.example.security.PinSecurity
import com.example.security.PreviewAuditTracker
import com.example.security.SettingsSessionManager
import com.example.BuildConfig
import com.example.data.firebase.KitchenTicketRemoteGateway
import com.example.data.local.KitchenTicketDao
import com.example.data.local.KitchenTicketEntity
import com.example.data.local.LocalOrderMergePolicy
import com.example.data.local.OngoingOrderDraft
import com.example.data.local.OrderDraftRepository
import com.example.data.local.OrderRecordDao
import com.example.data.local.OrderRecordEntity
import com.example.data.preferences.KdsConfig
import com.example.data.preferences.KdsPrefs
import com.example.kds.DeviceRole
import com.example.kds.KdsCoordinator
import com.example.kds.KdsStateMachine
import com.example.kds.KitchenAlertKind
import com.example.kds.KitchenCancelReason
import com.example.kds.KitchenDeviceSecurityPolicy
import com.example.kds.KitchenOrderAlert
import com.example.kds.KitchenOrderAlertTracker
import com.example.kds.KitchenTicket
import com.example.kds.SettlementGuardResult
import com.example.kds.ShopDeviceBinding
import com.example.kds.ShopKdsPolicy
import com.example.kds.TicketItemStatus
import com.example.kds.TicketStatus
import com.example.util.ActiveOrderWorkflowState
import com.example.util.AppUpdateEscalationPolicy
import com.example.util.AppUpdateInstaller
import com.example.util.AppUpdateRepository
import com.example.util.AppUpdateUiState
import com.example.util.BusinessDayUtils
import com.example.util.ConnectivityObserver
import com.example.util.ImportMenuBatchItem
import com.example.util.ReleaseManifest
import com.example.util.UpdateCheckOutcome
import com.example.util.UpdateInterruptionPolicy
import com.example.util.UpdateUrgencyStage
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface AppUiState<out T> {
    data object Loading : AppUiState<Nothing>
    data class Success<T>(val data: T) : AppUiState<T>
    data class Error(val message: String) : AppUiState<Nothing>
}

data class KitchenNotificationDispatch(
    val notificationId: Int,
    val title: String,
    val body: String,
    val soundEnabled: Boolean,
    val hapticsEnabled: Boolean,
    val isAppInForeground: Boolean
)

data class KitchenIncomingAlertSignal(
    val soundEnabled: Boolean,
    val hapticsEnabled: Boolean,
    val count: Int
)

data class QuickCheckoutDraft(
    val lines: List<OrderLine>,
    val customerName: String = ""
) {
    val calculatedTotalPaise: Long
        get() = lines.sumOf { it.lineTotalPaise }

    val totalItemsCount: Int
        get() = lines.sumOf { it.quantity.toInt() }
}

data class RestaurantSnapshot(
    val profile: RestaurantProfile?,
    val categories: List<MenuCategory>,
    val items: List<MenuItem>,
    val tables: List<DiningTable>,
    val orders: List<RestaurantOrder>,
    val isProfileFromCache: Boolean = false,
    val hasPendingWrites: Boolean = false
) {
    val activeOrders: List<RestaurantOrder>
        get() = orders.filter { it.statusEnum == OrderStatus.ORDERED }

    val completedOrders: List<RestaurantOrder>
        get() = orders.filter { it.statusEnum == OrderStatus.COMPLETED }

    val cancelledOrders: List<RestaurantOrder>
        get() = orders.filter { it.statusEnum == OrderStatus.CANCELLED }

    val totalSeats: Int
        get() = tables.sumOf { it.totalSeats.toInt() }

    val occupiedSeats: Int
        get() = activeOrders
            .filter { it.typeEnum == OrderType.DINE_IN }
            .sumOf { it.peopleCount.toInt() }
            .coerceAtMost(totalSeats)

    val freeSeats: Int
        get() = (totalSeats - occupiedSeats).coerceAtLeast(0)

    fun freeSeatsForTable(table: DiningTable): Int {
        val activeForTable = activeOrders
            .filter { it.typeEnum == OrderType.DINE_IN }
            .sumOf { order ->
                order.effectiveAllocations()
                    .filter { it.tableId == table.id }
                    .sumOf { it.seatsCount.toInt() }
            }
        val used = maxOf(activeForTable, table.occupiedSeats.toInt())
        return (table.totalSeats.toInt() - used).coerceAtLeast(0)
    }

    fun deriveChairStatesForTable(table: DiningTable): List<ChairState> {
        val total = table.totalSeats.toInt().coerceAtLeast(1)
        val dineInActive = activeOrders.filter { it.typeEnum == OrderType.DINE_IN }

        val linkedByIndex = HashMap<Int, Pair<RestaurantOrder, LinkedSeat>>()
        val unindexedLinked = mutableListOf<Pair<RestaurantOrder, LinkedSeat>>()

        for (ord in dineInActive) {
            for (seat in ord.linkedSeats) {
                if (seat.tableId != table.id) continue
                val idx = parseChairIndex(seat.chairId)
                if (idx != null && idx in 0 until total && !linkedByIndex.containsKey(idx)) {
                    linkedByIndex[idx] = ord to seat
                } else {
                    unindexedLinked.add(ord to seat)
                }
            }
        }
        if (unindexedLinked.isNotEmpty()) {
            var nextSlot = 0
            for (pair in unindexedLinked) {
                while (nextSlot < total && linkedByIndex.containsKey(nextSlot)) {
                    nextSlot++
                }
                if (nextSlot < total) {
                    linkedByIndex[nextSlot] = pair
                    nextSlot++
                }
            }
        }

        val activeForTable = dineInActive.sumOf { ord ->
            ord.effectiveAllocations()
                .filter { it.tableId == table.id }
                .sumOf { it.seatsCount.toInt() }
        }
        val totalOccupied = maxOf(activeForTable, table.occupiedSeats.toInt(), linkedByIndex.size)
            .coerceIn(0, total)
        val directOccupiedCount = (totalOccupied - linkedByIndex.size).coerceAtLeast(0)

        val directIndices = HashSet<Int>(directOccupiedCount)
        for (idx in 0 until total) {
            if (directIndices.size >= directOccupiedCount) break
            if (!linkedByIndex.containsKey(idx)) {
                directIndices.add(idx)
            }
        }

        val primaryOrderOnTable = dineInActive.firstOrNull { it.tableId == table.id }

        return List(total) { index ->
            val linkedOwner = linkedByIndex[index]
            if (linkedOwner != null) {
                val (ownerOrder, seat) = linkedOwner
                val primaryName = tables.firstOrNull { it.id == ownerOrder.tableId }?.name
                    ?: ownerOrder.primaryTableNameOnly()
                val shortBadge = shortTableBadge(primaryName).ifBlank { "T?" }
                ChairState(
                    tableId = table.id,
                    tableName = table.name,
                    chairIndex = index,
                    chairId = seat.chairId.ifBlank { buildChairId(table.id, index) },
                    chairLabel = seat.chairLabel.ifBlank { buildChairLabel(index) },
                    status = ChairOccupancyStatus.OCCUPIED_LINKED,
                    ownerOrder = ownerOrder,
                    ownerPrimaryTableName = primaryName,
                    ownerBadge = "→ $shortBadge",
                    linkedSeat = seat
                )
            } else if (directIndices.contains(index)) {
                ChairState(
                    tableId = table.id,
                    tableName = table.name,
                    chairIndex = index,
                    chairId = buildChairId(table.id, index),
                    chairLabel = buildChairLabel(index),
                    status = ChairOccupancyStatus.OCCUPIED_PRIMARY,
                    ownerOrder = primaryOrderOnTable
                )
            } else {
                ChairState(
                    tableId = table.id,
                    tableName = table.name,
                    chairIndex = index,
                    chairId = buildChairId(table.id, index),
                    chairLabel = buildChairLabel(index),
                    status = ChairOccupancyStatus.FREE
                )
            }
        }
    }

    fun activeOrderLabelsForTable(tableId: String): Map<String, Int> {
        val tableOrders = activeOrders
            .filter { order ->
                order.typeEnum == OrderType.DINE_IN &&
                    order.effectiveAllocations().any { it.tableId == tableId }
            }
            .sortedBy { it.createdAt ?: Timestamp(0, 0) }
        if (tableOrders.size <= 1) return emptyMap()
        return tableOrders.mapIndexed { idx, order -> order.id to (idx + 1) }.toMap()
    }

    fun nextTakeawayNumber(businessDate: String): Long {
        val maxNum = orders
            .filter { it.typeEnum == OrderType.TAKEAWAY && it.businessDate == businessDate }
            .maxOfOrNull { it.takeawayNumber } ?: 0L
        return (maxNum + 1L).coerceAtMost(9999L)
    }

    fun formatTakeawayPreview(businessDate: String, customerName: String): String {
        val num = nextTakeawayNumber(businessDate)
        val base = "T-%03d".format(java.util.Locale.US, num)
        val trimmed = customerName.trim()
        return if (trimmed.isEmpty()) base else "$base $trimmed"
    }

    fun nextDineInNumber(businessDate: String): Long {
        val maxNum = orders
            .filter { it.typeEnum == OrderType.DINE_IN && it.businessDate == businessDate }
            .maxOfOrNull { it.takeawayNumber } ?: 0L
        return (maxNum + 1L).coerceAtMost(9999L)
    }

    fun formatDineInPreview(businessDate: String, customerName: String = ""): String {
        val num = nextDineInNumber(businessDate)
        val base = "D-%03d".format(java.util.Locale.US, num)
        val trimmed = customerName.trim()
        return if (trimmed.isEmpty()) base else "$base · $trimmed"
    }
}

class MainViewModel(
    private val repository: RestaurantDataSource,
    connectivityObserver: ConnectivityObserver,
    private val currentUserId: String,
    private val settingsSessionManager: SettingsSessionManager = AppSettingsSessionManager,
    private val syncPolicy: SyncFreshnessPolicy = SyncFreshnessPolicy(),
    private val tableManagementPrefs: TableManagementPrefs? = null,
    private val combosPrefs: CombosPrefs? = null,
    private val comboStore: ComboStore? = null,
    private val dietaryStore: DietaryStore? = null,
    private val dietaryDisplayPrefs: DietaryDisplayPrefs? = null,
    private val billAdjustmentPrefs: BillAdjustmentPrefs? = null,
    private val appUpdateRepository: AppUpdateRepository? = null,
    private val smartAlertPrefs: SmartAlertPrefs? = null,
    private val onScheduleSmartAlerts: (() -> Unit)? = null,
    private val onCancelSmartAlerts: (() -> Unit)? = null,
    private val appUpdatePrefs: AppUpdatePrefs? = null,
    private val onShowUpdateReminderNotification: ((title: String, body: String) -> Unit)? = null,
    private val onCanRequestPackageInstalls: (() -> Boolean)? = null,
    private val onLaunchUpdateInstaller: ((java.io.File) -> Result<Unit>)? = null,
    private val orderDraftRepository: OrderDraftRepository? = null,
    private val orderRecordDao: OrderRecordDao? = null,
    private val kdsPrefs: KdsPrefs? = null,
    private val kitchenTicketDao: KitchenTicketDao? = null,
    private val kitchenRemoteGateway: KitchenTicketRemoteGateway? = null,
    private val onEnqueuePendingOrderSync: (() -> Unit)? = null,
    private val onNotifyKitchenOrder: ((KitchenNotificationDispatch) -> Unit)? = null,
    private val onSyncWidgetSnapshot: (suspend (RestaurantSnapshot, String) -> Unit)? = null,
    private val onRefreshWidgets: (() -> Unit)? = null,
    private val isPreviewSandbox: Boolean = false,
    private val previewAuditTracker: PreviewAuditTracker = NoOpPreviewAuditTracker
) : ViewModel() {

    private val _sessionActive = MutableStateFlow(true)
    private val _retryTrigger = MutableStateFlow(0)
    private val _clockRefreshTrigger = MutableStateFlow(System.currentTimeMillis())
    private val _isSettingsUnlocked = MutableStateFlow(settingsSessionManager.isAuthorized(currentUserId))
    val isSettingsUnlocked: StateFlow<Boolean> = _isSettingsUnlocked.asStateFlow()

    private val _tableManagementEnabled = MutableStateFlow(
        tableManagementPrefs?.isEnabled(currentUserId) ?: true
    )
    val tableManagementEnabled: StateFlow<Boolean> = _tableManagementEnabled.asStateFlow()

    private val _quickPayNowEnabled = MutableStateFlow(
        tableManagementPrefs?.isQuickPayNowEnabled(currentUserId) ?: true
    )
    val quickPayNowEnabled: StateFlow<Boolean> = _quickPayNowEnabled.asStateFlow()

    private val _combosEnabled = MutableStateFlow(
        combosPrefs?.isEnabled(currentUserId) ?: false
    )
    val combosEnabled: StateFlow<Boolean> = _combosEnabled.asStateFlow()

    private val _dietaryBadgesEnabled = MutableStateFlow(
        dietaryDisplayPrefs?.isEnabled(currentUserId) ?: DietaryDisplayPrefs.DEFAULT_ENABLED
    )
    val dietaryBadgesEnabled: StateFlow<Boolean> = _dietaryBadgesEnabled.asStateFlow()

    private val _billAdjustmentMode = MutableStateFlow(
        billAdjustmentPrefs?.getMode(currentUserId) ?: BillAdjustmentMode.AMOUNT
    )
    val billAdjustmentMode: StateFlow<BillAdjustmentMode> = _billAdjustmentMode.asStateFlow()

    private val _smartAlertConfig = MutableStateFlow(
        smartAlertPrefs?.getConfig(currentUserId) ?: SmartAlertConfig()
    )
    val smartAlertConfig: StateFlow<SmartAlertConfig> = _smartAlertConfig.asStateFlow()

    private val _combos = MutableStateFlow<List<MenuCombo>>(emptyList())
    val combos: StateFlow<List<MenuCombo>> = _combos.asStateFlow()

    private val _dietaryByItemId = MutableStateFlow<Map<String, DietaryType>>(emptyMap())
    val dietaryByItemId: StateFlow<Map<String, DietaryType>> = _dietaryByItemId.asStateFlow()

    private val _quickCheckoutDraft = MutableStateFlow<QuickCheckoutDraft?>(null)
    val quickCheckoutDraft: StateFlow<QuickCheckoutDraft?> = _quickCheckoutDraft.asStateFlow()

    private val _isCloudSyncing = MutableStateFlow(false)
    val isCloudSyncing: StateFlow<Boolean> = _isCloudSyncing.asStateFlow()

    private val _hasPendingWrites = MutableStateFlow(false)
    val hasPendingWrites: StateFlow<Boolean> = _hasPendingWrites.asStateFlow()

    val pendingSyncOrders: StateFlow<List<OrderRecordEntity>> =
        orderRecordDao?.observePendingSyncOrders(currentUserId)
            ?.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )
            ?: MutableStateFlow(emptyList())

    private val _isRetryingSync = MutableStateFlow(false)
    val isRetryingSync: StateFlow<Boolean> = _isRetryingSync.asStateFlow()

    private val _retryingOrderId = MutableStateFlow<String?>(null)
    val retryingOrderId: StateFlow<String?> = _retryingOrderId.asStateFlow()

    private val _syncQueueMessage = MutableStateFlow<String?>(null)
    val syncQueueMessage: StateFlow<String?> = _syncQueueMessage.asStateFlow()

    private val _kdsConfig = MutableStateFlow(
        kdsPrefs?.getConfig(currentUserId) ?: KdsConfig()
    )
    val kdsConfig: StateFlow<KdsConfig> = _kdsConfig.asStateFlow()

    private val _cloudKdsPolicy = MutableStateFlow<ShopKdsPolicy?>(null)
    private val _cloudDeviceBinding = MutableStateFlow<ShopDeviceBinding?>(null)
    private val _isDeviceKitchenLocked = MutableStateFlow(
        _kdsConfig.value.let { it.kdsEnabled && it.deviceRole == DeviceRole.KITCHEN }
    )
    val isDeviceKitchenLocked: StateFlow<Boolean> = _isDeviceKitchenLocked.asStateFlow()

    private val _allowBiometricOnThisDevice = MutableStateFlow(!_isDeviceKitchenLocked.value)
    val allowBiometricOnThisDevice: StateFlow<Boolean> = _allowBiometricOnThisDevice.asStateFlow()

    private val _allowForgotPinOnThisDevice = MutableStateFlow(!_isDeviceKitchenLocked.value)
    val allowForgotPinOnThisDevice: StateFlow<Boolean> = _allowForgotPinOnThisDevice.asStateFlow()

    private val _retryingTicketId = MutableStateFlow<String?>(null)
    val retryingTicketId: StateFlow<String?> = _retryingTicketId.asStateFlow()

    private val kdsCoordinator: KdsCoordinator? = kitchenTicketDao?.let { dao ->
        KdsCoordinator(
            shopId = currentUserId,
            dao = dao,
            remoteGateway = kitchenRemoteGateway,
            deviceIdProvider = { currentDeviceKey() },
            isOnlineProvider = { isOnline.value },
            onEnqueueBackgroundSync = { onEnqueuePendingOrderSync?.invoke() }
        )
    }

    val kitchenTickets: StateFlow<List<KitchenTicket>> =
        kitchenTicketDao?.observeTicketsForShop(currentUserId)
            ?.map { rows -> KdsStateMachine.sortQueue(rows.map { it.toDomain() }) }
            ?.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )
            ?: MutableStateFlow(emptyList())

    val pendingSyncTickets: StateFlow<List<KitchenTicketEntity>> =
        kitchenTicketDao?.observePendingSyncTickets(currentUserId)
            ?.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )
            ?: MutableStateFlow(emptyList())

    private val _kitchenIncomingAlerts = MutableSharedFlow<KitchenIncomingAlertSignal>(extraBufferCapacity = 8)
    val kitchenIncomingAlerts: SharedFlow<KitchenIncomingAlertSignal> = _kitchenIncomingAlerts.asSharedFlow()

    private val kitchenAlertTracker = KitchenOrderAlertTracker()
    private var isAppInForeground = true
    private var hasReconciledRemoteKitchenBaseline = false
    private var lastLocalChimeWriteMs = 0L
    private var lastLocalChimeValue: Boolean? = null

    private var kdsRemoteObserverJob: Job? = null
    private var kdsOrderReconcilerJob: Job? = null
    private var kdsPolicyObserverJob: Job? = null
    private var kdsAlertObserverJob: Job? = null
    private val kdsReconciliationMutex = Mutex()

    private val _isProfileFromCache = MutableStateFlow(false)
    val isProfileFromCache: StateFlow<Boolean> = _isProfileFromCache.asStateFlow()

    private val _lastCloudVerifiedAtMs = MutableStateFlow<Long?>(null)
    val lastCloudVerifiedAtMs: StateFlow<Long?> = _lastCloudVerifiedAtMs.asStateFlow()

    private val _localLanguageOverride = MutableStateFlow<AppLanguage?>(null)
    val localLanguageOverride: StateFlow<AppLanguage?> = _localLanguageOverride.asStateFlow()

    private val _seatConflictOrder = MutableStateFlow<RestaurantOrder?>(null)
    val seatConflictOrder: StateFlow<RestaurantOrder?> = _seatConflictOrder.asStateFlow()

    private val _appUpdateState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val appUpdateState: StateFlow<AppUpdateUiState> = _appUpdateState.asStateFlow()

    private val _isUpdateBannerDismissed = MutableStateFlow(false)
    val isUpdateBannerDismissed: StateFlow<Boolean> = _isUpdateBannerDismissed.asStateFlow()

    private val _showGraceUpdateDialog = MutableStateFlow(false)
    val showGraceUpdateDialog: StateFlow<Boolean> = _showGraceUpdateDialog.asStateFlow()

    private val draftSaveMutex = Mutex()
    private val _ongoingOrderDraft = MutableStateFlow<OngoingOrderDraft?>(null)
    val ongoingOrderDraft: StateFlow<OngoingOrderDraft?> = _ongoingOrderDraft.asStateFlow()

    private val _isDraftLoaded = MutableStateFlow(orderDraftRepository == null)
    val isDraftLoaded: StateFlow<Boolean> = _isDraftLoaded.asStateFlow()

    private val _activeOrderWorkflow = MutableStateFlow(ActiveOrderWorkflowState())
    val activeOrderWorkflow: StateFlow<ActiveOrderWorkflowState> = _activeOrderWorkflow.asStateFlow()

    val isUpdateInterruptionBlocked: StateFlow<Boolean> = _activeOrderWorkflow
        .map { UpdateInterruptionPolicy.shouldDeferInstallPrompt(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = false
        )

    private val _hasQueuedUpdatePrompt = MutableStateFlow(false)
    val hasQueuedUpdatePrompt: StateFlow<Boolean> = _hasQueuedUpdatePrompt.asStateFlow()

    private val _localSettledOrders = MutableStateFlow<Map<String, RestaurantOrder>>(emptyMap())

    private var activeSyncJob: Job? = null
    private var pendingReplayJob: Job? = null
    private var activeUpdateJob: Job? = null
    private var hasAutoCheckedUpdateThisSession = false
    private var hasDismissedGraceDialogThisSession = false
    private var hasAutoLaunchedMandatoryInstallerThisSession = false
    private var hasEmittedPaymentPermissionNoticeThisSession = false
    private var queuedMandatoryApkFile: java.io.File? = null
    private var queuedGracePromptWaiting = false
    private var localDraftModifiedBeforeLoad = false
    private var activeBillingMutationCount = 0
    private var lastObservedOnline: Boolean? = null
    private var lastScheduledMetricsSignature: String = ""
    private var lastWidgetSyncSignature: String = ""

    val backgroundSyncErrors: SharedFlow<String> = repository.backgroundSyncErrors

    val isOnline: StateFlow<Boolean> = connectivityObserver.observeIsOnline()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = connectivityObserver.isCurrentlyOnline()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<AppUiState<RestaurantSnapshot>> =
        combine(_sessionActive, _retryTrigger) { active, retryCount -> active to retryCount }
            .flatMapLatest { (active, _) ->
                if (!active) {
                    flowOf(AppUiState.Loading)
                } else {
                    val snapshotFlow = combine(
                        repository.observeProfile(currentUserId),
                        repository.observeCategories(currentUserId),
                        repository.observeItems(currentUserId),
                        repository.observeTables(currentUserId),
                        repository.observeOrders(currentUserId)
                    ) { obsProfile, obsCats, obsItems, obsTables, obsOrders ->
                        val pending = obsProfile.hasPendingWrites ||
                            obsCats.hasPendingWrites ||
                            obsItems.hasPendingWrites ||
                            obsTables.hasPendingWrites ||
                            obsOrders.hasPendingWrites
                        _hasPendingWrites.value = pending
                        _isProfileFromCache.value = obsProfile.isFromCache
                        RestaurantSnapshot(
                            profile = obsProfile.profile,
                            categories = obsCats.items,
                            items = obsItems.items,
                            tables = obsTables.items,
                            orders = obsOrders.items
                        )
                    }
                    combine(snapshotFlow, _dietaryByItemId, _localSettledOrders) { baseSnap, dietaryMap, localSettled ->
                        val decoratedItems = if (dietaryMap.isEmpty()) {
                            baseSnap.items
                        } else {
                            baseSnap.items.map { item ->
                                val storedType = dietaryMap[item.id]
                                if (storedType != null && storedType != item.dietaryEnum) {
                                    item.copy(dietaryType = storedType.wireValue)
                                } else {
                                    item
                                }
                            }
                        }
                        val mergedSnap = LocalOrderMergePolicy.merge(
                            snapshot = baseSnap.copy(items = decoratedItems),
                            localSettledOrders = localSettled
                        )
                        AppUiState.Success(mergedSnap) as AppUiState<RestaurantSnapshot>
                    }.catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        val message = if (firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                            val email = repository.currentUserEmail()?.trim().orEmpty()
                            if (email.isNotBlank()) {
                                "Access denied for $email. Verify this email is listed in lowercase in Firestore Rules allowedEmails() and tap Try again."
                            } else {
                                "Access denied by Firestore security rules. Verify this Google email is in allowedEmails() and tap Try again."
                            }
                        } else {
                            rootError.localizedMessage ?: "Failed to load restaurant data"
                        }
                        emit(AppUiState.Error(message))
                    }
                }
            }
            .distinctUntilChanged()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = AppUiState.Loading
            )

    val currentBusinessDate: StateFlow<String> =
        combine(uiState, _clockRefreshTrigger) { state, nowMs ->
            val profile = (state as? AppUiState.Success)?.data?.profile
            BusinessDayUtils.currentBusinessDate(profile, nowMs)
        }
            .distinctUntilChanged()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = BusinessDayUtils.currentBusinessDate(null)
            )

    init {
        viewModelScope.launch {
            isOnline.collect { online ->
                val prev = lastObservedOnline
                lastObservedOnline = online
                if (!online) {
                    syncPolicy.markDirty()
                } else if (prev == false && _sessionActive.value) {
                    if (uiState.value is AppUiState.Error) {
                        retry()
                    }
                    triggerSyncAndAuthRefresh(SyncTrigger.NETWORK_RECONNECT)
                    replayPendingOrdersNonBlocking()
                }
            }
        }
        viewModelScope.launch {
            if (comboStore != null) {
                val loaded = withContext(Dispatchers.IO) {
                    comboStore.loadCombos(currentUserId).sortedBy { it.name.lowercase() }
                }
                _combos.value = loaded
            }
            if (dietaryStore != null) {
                val loadedDietary = withContext(Dispatchers.IO) {
                    dietaryStore.loadDietaryMap(currentUserId)
                }
                _dietaryByItemId.value = loadedDietary
            }
            val draftRepo = orderDraftRepository
            if (draftRepo != null) {
                val loadedDraft = runCatching {
                    withContext(Dispatchers.IO) {
                        draftRepo.getDraft(currentUserId)
                    }
                }.getOrNull()
                if (!localDraftModifiedBeforeLoad) {
                    _ongoingOrderDraft.value = loadedDraft
                }
            }
            _isDraftLoaded.value = true
        }
        if (orderRecordDao != null) {
            viewModelScope.launch {
                orderRecordDao.observeForUser(currentUserId).collect { entities ->
                    val diskOrders = entities
                        .asSequence()
                        .filter { it.status == OrderStatus.COMPLETED.name && it.orderId.isNotBlank() }
                        .associate { entity -> entity.orderId to entity.toRestaurantOrder() }
                    val existing = _localSettledOrders.value
                    _localSettledOrders.value = diskOrders + existing.filterKeys { it !in diskOrders }
                }
            }
        }
        viewModelScope.launch {
            combine(
                uiState,
                _combos,
                _localLanguageOverride,
                _smartAlertConfig
            ) { state, comboList, langOverride, alertConfig ->
                if (state is AppUiState.Success) {
                    syncSmartAlertMetrics(
                        snapshot = state.data,
                        combosList = comboList,
                        languageOverride = langOverride,
                        alertConfig = alertConfig
                    )
                }
                if (state is AppUiState.Success) {
                    if (!isOnline.value && (_hasPendingWrites.value || _isProfileFromCache.value)) {
                        syncPolicy.markDirty()
                    }
                } else if (state is AppUiState.Error) {
                    syncPolicy.markDirty()
                }
            }.collect {}
        }
    }

    fun retry() {
        _sessionActive.value = true
        viewModelScope.launch {
            if (isOnline.value) {
                repository.refreshAuthSession(forceTokenRefresh = true)
            }
            _retryTrigger.value += 1
            triggerSyncAndAuthRefresh(SyncTrigger.MANUAL)
        }
    }

    fun refreshBusinessDateClock() {
        _clockRefreshTrigger.value = System.currentTimeMillis()
    }

    fun onSessionStarted() {
        refreshBusinessDateClock()
        refreshSettingsAuthState()
        smartAlertPrefs?.setActiveUid(currentUserId)
        onScheduleSmartAlerts?.invoke()
        if (!_sessionActive.value) {
            _sessionActive.value = true
            _retryTrigger.value += 1
        }
        if (isPreviewSandbox) {
            previewAuditTracker.recordAction("PREVIEW_APP_READY", currentUserId)
        }
        triggerSyncAndAuthRefresh(SyncTrigger.APP_OPEN)
        refreshCloudKdsSecurityPolicyAsync()
        replayPendingOrdersNonBlocking()
        onRefreshWidgets?.invoke()
        if (!hasAutoCheckedUpdateThisSession) {
            hasAutoCheckedUpdateThisSession = true
            checkForAppUpdate(silent = true)
        }
    }

    fun onAppForegrounded() {
        isAppInForeground = true
        refreshBusinessDateClock()
        refreshSettingsAuthState()
        if (_sessionActive.value) {
            triggerSyncAndAuthRefresh(SyncTrigger.FOREGROUND_RESUME)
            refreshCloudKdsSecurityPolicyAsync()
            replayPendingOrdersNonBlocking()
        }
    }

    fun onAppBackgrounded() {
        isAppInForeground = false
    }

    fun unlockSettings() {
        settingsSessionManager.grant(currentUserId)
        _isSettingsUnlocked.value = settingsSessionManager.isAuthorized(currentUserId)
    }

    fun lockSettings() {
        settingsSessionManager.invalidate()
        _isSettingsUnlocked.value = false
    }

    fun refreshSettingsAuthState(): Boolean {
        val authorized = settingsSessionManager.isAuthorized(currentUserId)
        if (_isSettingsUnlocked.value != authorized) {
            _isSettingsUnlocked.value = authorized
        }
        return authorized
    }

    fun remainingSettingsAuthMillis(): Long =
        settingsSessionManager.remainingMillis(currentUserId)

    fun verifySettingsPin(pin: String, storedHash: String): Boolean {
        val matches = PinSecurity.verifyPin(pin, storedHash)
        if (matches && PinSecurity.needsUpgrade(storedHash)) {
            val upgradedHash = PinSecurity.hashPin(pin)
            viewModelScope.launch {
                repository.patchProfile(mapOf("settingsPinHash" to upgradedHash), isOnline = isOnline.value)
            }
        }
        return matches
    }

    fun onUserLoggedOut() {
        _sessionActive.value = false
        activeSyncJob?.cancel()
        activeSyncJob = null
        pendingReplayJob?.cancel()
        pendingReplayJob = null
        kdsRemoteObserverJob?.cancel()
        kdsRemoteObserverJob = null
        kdsOrderReconcilerJob?.cancel()
        kdsOrderReconcilerJob = null
        kdsPolicyObserverJob?.cancel()
        kdsPolicyObserverJob = null
        kdsAlertObserverJob?.cancel()
        kdsAlertObserverJob = null
        kitchenAlertTracker.reset()
        hasReconciledRemoteKitchenBaseline = false
        lastLocalChimeWriteMs = 0L
        lastLocalChimeValue = null
        activeUpdateJob?.cancel()
        activeUpdateJob = null
        hasAutoCheckedUpdateThisSession = false
        hasDismissedGraceDialogThisSession = false
        hasAutoLaunchedMandatoryInstallerThisSession = false
        hasEmittedPaymentPermissionNoticeThisSession = false
        queuedMandatoryApkFile = null
        queuedGracePromptWaiting = false
        activeBillingMutationCount = 0
        syncPolicy.reset()
        _isCloudSyncing.value = false
        _hasPendingWrites.value = false
        _isProfileFromCache.value = false
        _lastCloudVerifiedAtMs.value = null
        settingsSessionManager.invalidate()
        _isSettingsUnlocked.value = false
        _localLanguageOverride.value = null
        _seatConflictOrder.value = null
        _quickCheckoutDraft.value = null
        _ongoingOrderDraft.value = null
        _localSettledOrders.value = emptyMap()
        _activeOrderWorkflow.value = ActiveOrderWorkflowState()
        _hasQueuedUpdatePrompt.value = false
        _showGraceUpdateDialog.value = false
        _appUpdateState.value = AppUpdateUiState.Idle
        _isUpdateBannerDismissed.value = false
        lastScheduledMetricsSignature = ""
        lastWidgetSyncSignature = ""
        smartAlertPrefs?.setActiveUid("")
        onCancelSmartAlerts?.invoke()
        onRefreshWidgets?.invoke()
    }

    override fun onCleared() {
        _sessionActive.value = false
        activeSyncJob?.cancel()
        pendingReplayJob?.cancel()
        activeUpdateJob?.cancel()
        syncPolicy.reset()
        settingsSessionManager.invalidate()
        _quickCheckoutDraft.value = null
        super.onCleared()
    }

    fun setTableManagementEnabled(enabled: Boolean) {
        tableManagementPrefs?.setEnabled(currentUserId, enabled)
        _tableManagementEnabled.value = enabled
        _quickCheckoutDraft.value = null
        onRefreshWidgets?.invoke()
    }

    fun setQuickPayNowEnabled(enabled: Boolean) {
        tableManagementPrefs?.setQuickPayNowEnabled(currentUserId, enabled)
        _quickPayNowEnabled.value = enabled
        _quickCheckoutDraft.value = null
    }

    private fun currentDeviceKey(): String =
        kdsPrefs?.getDeviceKey(currentUserId) ?: _kdsConfig.value.deviceId.ifBlank { "dev_local" }

    private fun hasConfiguredProfilePin(): Boolean =
        !(uiState.value as? AppUiState.Success)?.data?.profile?.settingsPinHash.isNullOrBlank()

    private fun applyResolvedDeviceSecurityState(
        cloudPolicy: ShopKdsPolicy?,
        cloudDevice: ShopDeviceBinding?
    ) {
        _cloudKdsPolicy.value = cloudPolicy
        _cloudDeviceBinding.value = cloudDevice
        val current = _kdsConfig.value
        val resolution = KitchenDeviceSecurityPolicy.resolvePostAuthDeviceState(
            localConfig = current,
            localTrustedCounterUid = kdsPrefs?.getTrustedCounterUid(),
            currentUid = currentUserId,
            cloudPolicy = cloudPolicy,
            cloudDevice = cloudDevice,
            hasConfiguredPin = hasConfiguredProfilePin()
        )
        val prevLocked = _isDeviceKitchenLocked.value
        val prevKdsEnabled = _kdsConfig.value.kdsEnabled
        val prevRole = _kdsConfig.value.deviceRole
        if (resolution.forceOpenKitchenQueue) {
            kdsPrefs?.clearCounterTrust(currentUserId)
            val effectiveChime = resolveCloudChimeValue(cloudPolicy, current.kitchenChimeEnabled)
            if (current.kdsEnabled != resolution.effectiveKdsEnabled ||
                current.deviceRole != DeviceRole.KITCHEN ||
                current.ownerPinGuardEnabled != resolution.effectiveOwnerPinGuard ||
                current.kitchenChimeEnabled != effectiveChime
            ) {
                kdsPrefs?.setKdsEnabled(currentUserId, resolution.effectiveKdsEnabled)
                kdsPrefs?.setDeviceRole(currentUserId, DeviceRole.KITCHEN)
                kdsPrefs?.setOwnerPinGuardEnabled(currentUserId, resolution.effectiveOwnerPinGuard)
                kdsPrefs?.setKitchenChimeEnabled(currentUserId, effectiveChime)
                _kdsConfig.value = current.copy(
                    kdsEnabled = resolution.effectiveKdsEnabled,
                    deviceRole = DeviceRole.KITCHEN,
                    ownerPinGuardEnabled = resolution.effectiveOwnerPinGuard,
                    kitchenChimeEnabled = effectiveChime,
                    deviceId = currentDeviceKey()
                )
            }
            lockSettings()
            syncKdsRemoteListenerState(true)
        } else if (cloudPolicy != null) {
            applyCloudChimePolicyUpdate(cloudPolicy)
        }
        _isDeviceKitchenLocked.value = resolution.isRestrictedKitchenLock
        _allowBiometricOnThisDevice.value = resolution.allowBiometricUnlock
        _allowForgotPinOnThisDevice.value = resolution.allowForgotPinReset
        if (prevLocked != _isDeviceKitchenLocked.value ||
            prevKdsEnabled != _kdsConfig.value.kdsEnabled ||
            prevRole != _kdsConfig.value.deviceRole
        ) {
            onRefreshWidgets?.invoke()
        }
    }

    private fun resolveCloudChimeValue(cloudPolicy: ShopKdsPolicy?, fallback: Boolean): Boolean {
        if (cloudPolicy == null) return fallback
        val pendingLocal = lastLocalChimeValue
        val isEchoOfStaleWrite = pendingLocal != null &&
            cloudPolicy.kitchenChimeEnabled != pendingLocal &&
            (cloudPolicy.updatedAtMillis < lastLocalChimeWriteMs ||
                (cloudPolicy.updatedByDeviceKey == currentDeviceKey() &&
                    System.currentTimeMillis() - lastLocalChimeWriteMs < 2500L))
        return if (isEchoOfStaleWrite) fallback else cloudPolicy.kitchenChimeEnabled
    }

    private fun applyCloudChimePolicyUpdate(cloudPolicy: ShopKdsPolicy) {
        val current = _kdsConfig.value
        val nextChime = resolveCloudChimeValue(cloudPolicy, current.kitchenChimeEnabled)
        if (lastLocalChimeValue != null && cloudPolicy.kitchenChimeEnabled == lastLocalChimeValue) {
            lastLocalChimeValue = null
        }
        if (nextChime != current.kitchenChimeEnabled) {
            kdsPrefs?.setKitchenChimeEnabled(currentUserId, nextChime)
            _kdsConfig.value = current.copy(kitchenChimeEnabled = nextChime)
        }
    }

    private fun refreshCloudKdsSecurityPolicyAsync() {
        if (isPreviewSandbox || currentUserId.isBlank()) return
        val deviceKey = currentDeviceKey()
        viewModelScope.launch {
            repository.fetchShopKdsSecurityState(deviceKey).onSuccess { (policy, device) ->
                applyResolvedDeviceSecurityState(policy, device)
            }
        }
    }

    private fun persistCloudKdsSecurityStateAsync(
        config: KdsConfig,
        markCounterTrusted: Boolean
    ) {
        if (currentUserId.isBlank()) return
        val deviceKey = currentDeviceKey()
        val nowMs = System.currentTimeMillis()
        val deviceLabel = android.os.Build.MODEL.orEmpty().take(60)
        val policy = ShopKdsPolicy(
            shopId = currentUserId,
            kdsEnabled = config.kdsEnabled,
            ownerPinGuardEnabled = config.ownerPinGuardEnabled,
            lockUnknownDevicesToKitchen = true,
            kitchenChimeEnabled = config.kitchenChimeEnabled,
            updatedAtMillis = nowMs,
            updatedByDeviceKey = deviceKey
        )
        val binding = ShopDeviceBinding(
            deviceKey = deviceKey,
            shopId = currentUserId,
            role = config.deviceRole.name,
            trustedCounter = markCounterTrusted && config.deviceRole == DeviceRole.COUNTER,
            deviceLabel = deviceLabel,
            updatedAtMillis = nowMs
        )
        _cloudKdsPolicy.value = policy
        _cloudDeviceBinding.value = binding
        viewModelScope.launch {
            repository.saveShopKdsPolicy(policy, isOnline = isOnline.value)
            repository.saveShopDeviceBinding(binding, isOnline = isOnline.value)
        }
    }

    fun setKdsEnabled(enabled: Boolean) {
        val deviceKey = currentDeviceKey()
        val nextRole = if (!enabled) DeviceRole.COUNTER else _kdsConfig.value.deviceRole
        kdsPrefs?.setKdsEnabled(currentUserId, enabled)
        if (!enabled) {
            kdsPrefs?.setDeviceRole(currentUserId, DeviceRole.COUNTER)
            kdsPrefs?.markCounterTrusted(currentUserId, deviceKey)
        } else if (nextRole == DeviceRole.COUNTER) {
            kdsPrefs?.markCounterTrusted(currentUserId, deviceKey)
        }
        val next = _kdsConfig.value.copy(
            kdsEnabled = enabled,
            deviceRole = nextRole,
            deviceId = deviceKey
        )
        _kdsConfig.value = next
        _isDeviceKitchenLocked.value = enabled && nextRole == DeviceRole.KITCHEN
        _allowBiometricOnThisDevice.value = !_isDeviceKitchenLocked.value
        _allowForgotPinOnThisDevice.value = !_isDeviceKitchenLocked.value
        persistCloudKdsSecurityStateAsync(next, markCounterTrusted = nextRole == DeviceRole.COUNTER)
        syncKdsRemoteListenerState(enabled)
        onRefreshWidgets?.invoke()
    }

    fun setDeviceRole(role: DeviceRole) {
        if (role == DeviceRole.KITCHEN && !_kdsConfig.value.kdsEnabled) return
        val deviceKey = currentDeviceKey()
        val currentPinGuard = _kdsConfig.value.ownerPinGuardEnabled
        val nextPinGuard = if (role == DeviceRole.KITCHEN && hasConfiguredProfilePin()) {
            true
        } else {
            currentPinGuard
        }
        kdsPrefs?.setDeviceRole(currentUserId, role)
        if (role == DeviceRole.KITCHEN) {
            kdsPrefs?.clearCounterTrust(currentUserId)
            kdsPrefs?.setOwnerPinGuardEnabled(currentUserId, nextPinGuard)
            lockSettings()
        } else {
            kdsPrefs?.markCounterTrusted(currentUserId, deviceKey)
        }
        val next = _kdsConfig.value.copy(
            deviceRole = role,
            ownerPinGuardEnabled = nextPinGuard,
            deviceId = deviceKey
        )
        _kdsConfig.value = next
        _isDeviceKitchenLocked.value = next.kdsEnabled && role == DeviceRole.KITCHEN
        _allowBiometricOnThisDevice.value = !_isDeviceKitchenLocked.value
        _allowForgotPinOnThisDevice.value = !_isDeviceKitchenLocked.value
        persistCloudKdsSecurityStateAsync(next, markCounterTrusted = role == DeviceRole.COUNTER)
        onRefreshWidgets?.invoke()
    }

    fun authorizeCounterRoleAfterPinVerified() {
        val deviceKey = currentDeviceKey()
        kdsPrefs?.setDeviceRole(currentUserId, DeviceRole.COUNTER)
        kdsPrefs?.markCounterTrusted(currentUserId, deviceKey)
        val next = _kdsConfig.value.copy(
            deviceRole = DeviceRole.COUNTER,
            deviceId = deviceKey
        )
        _kdsConfig.value = next
        _isDeviceKitchenLocked.value = false
        _allowBiometricOnThisDevice.value = true
        _allowForgotPinOnThisDevice.value = true
        persistCloudKdsSecurityStateAsync(next, markCounterTrusted = true)
        onRefreshWidgets?.invoke()
    }

    fun setOwnerPinGuardEnabled(enabled: Boolean) {
        if (enabled && !hasConfiguredProfilePin()) return
        val deviceKey = currentDeviceKey()
        kdsPrefs?.setOwnerPinGuardEnabled(currentUserId, enabled)
        if (_kdsConfig.value.deviceRole == DeviceRole.COUNTER) {
            kdsPrefs?.markCounterTrusted(currentUserId, deviceKey)
        }
        val next = _kdsConfig.value.copy(
            ownerPinGuardEnabled = enabled,
            deviceId = deviceKey
        )
        _kdsConfig.value = next
        persistCloudKdsSecurityStateAsync(
            next,
            markCounterTrusted = _kdsConfig.value.deviceRole == DeviceRole.COUNTER
        )
    }

    fun setKitchenChimeEnabled(enabled: Boolean): Boolean {
        val current = _kdsConfig.value
        if (!KitchenOrderAlertTracker.isSoundToggleAllowed(current.deviceRole)) {
            return false
        }
        val deviceKey = currentDeviceKey()
        lastLocalChimeWriteMs = System.currentTimeMillis()
        lastLocalChimeValue = enabled
        kdsPrefs?.setKitchenChimeEnabled(currentUserId, enabled)
        val next = current.copy(kitchenChimeEnabled = enabled, deviceId = deviceKey)
        _kdsConfig.value = next
        persistCloudKdsSecurityStateAsync(
            next,
            markCounterTrusted = _cloudDeviceBinding.value?.trustedCounter == true
        )
        return true
    }

    fun setKitchenHapticsEnabled(enabled: Boolean) {
        kdsPrefs?.setKitchenHapticsEnabled(currentUserId, enabled)
        _kdsConfig.value = _kdsConfig.value.copy(kitchenHapticsEnabled = enabled)
    }

    fun setStockoutBannerEnabled(enabled: Boolean) {
        kdsPrefs?.setStockoutBannerEnabled(currentUserId, enabled)
        _kdsConfig.value = _kdsConfig.value.copy(stockoutBannerEnabled = enabled)
    }

    fun setStockoutMutatesMenuActive(enabled: Boolean) {
        kdsPrefs?.setStockoutMutatesMenuActive(currentUserId, enabled)
        _kdsConfig.value = _kdsConfig.value.copy(stockoutMutatesMenuActive = enabled)
    }

    fun startKdsSyncIfEnabled() {
        syncKdsRemoteListenerState(_kdsConfig.value.kdsEnabled)
    }

    private fun startCloudKdsPolicyObserver() {
        kdsPolicyObserverJob?.cancel()
        kdsPolicyObserverJob = null
        if (currentUserId.isBlank() || !_sessionActive.value) return
        kdsPolicyObserverJob = viewModelScope.launch {
            repository.observeShopKdsPolicy(currentUserId)
                .catch { /* Local prefs remain active when offline */ }
                .collect { policy ->
                    if (policy != null) {
                        _cloudKdsPolicy.value = policy
                        applyCloudChimePolicyUpdate(policy)
                    }
                }
        }
    }

    private fun dispatchKitchenAlerts(alerts: List<KitchenOrderAlert>, cfg: KdsConfig) {
        val activeLang = (uiState.value as? AppUiState.Success)?.data?.profile?.appLanguage
            ?: _localLanguageOverride.value
            ?: AppLanguage.ENGLISH
        val strings = AppStrings.get(activeLang)
        if (isAppInForeground) {
            _kitchenIncomingAlerts.tryEmit(
                KitchenIncomingAlertSignal(
                    soundEnabled = cfg.kitchenChimeEnabled,
                    hapticsEnabled = cfg.kitchenHapticsEnabled,
                    count = alerts.size
                )
            )
        }
        val dispatch = if (alerts.size == 1) {
            val alert = alerts.first()
            val title = when (alert.kind) {
                KitchenAlertKind.NEW_ORDER -> strings.kdsNotifNewOrderTitle.format(alert.orderNumberLabel)
                KitchenAlertKind.ADD_ON -> strings.kdsNotifAddOnTitle.format(alert.orderNumberLabel)
            }
            val body = strings.kdsNotifOrderBody.format(alert.tableOrTypeLabel, alert.summaryText)
            KitchenNotificationDispatch(
                notificationId = KitchenOrderAlertTracker.notificationIdForTicket(alert.ticketId),
                title = title,
                body = body,
                soundEnabled = cfg.kitchenChimeEnabled,
                hapticsEnabled = cfg.kitchenHapticsEnabled,
                isAppInForeground = isAppInForeground
            )
        } else {
            val title = strings.kdsNotifMultipleOrdersTitle.format(alerts.size)
            val body = alerts.joinToString(", ") { it.orderNumberLabel }
            KitchenNotificationDispatch(
                notificationId = 5199,
                title = title,
                body = body,
                soundEnabled = cfg.kitchenChimeEnabled,
                hapticsEnabled = cfg.kitchenHapticsEnabled,
                isAppInForeground = isAppInForeground
            )
        }
        onNotifyKitchenOrder?.invoke(dispatch)
    }

    private fun syncKdsRemoteListenerState(enabled: Boolean) {
        kdsRemoteObserverJob?.cancel()
        kdsRemoteObserverJob = null
        kdsOrderReconcilerJob?.cancel()
        kdsOrderReconcilerJob = null
        kdsPolicyObserverJob?.cancel()
        kdsPolicyObserverJob = null
        kdsAlertObserverJob?.cancel()
        kdsAlertObserverJob = null
        hasReconciledRemoteKitchenBaseline = false
        kitchenAlertTracker.reset()
        if (!enabled || !_sessionActive.value || currentUserId.isBlank()) return
        startCloudKdsPolicyObserver()
        val coordinator = kdsCoordinator ?: return
        val gateway = kitchenRemoteGateway
        if (gateway != null) {
            kdsRemoteObserverJob = viewModelScope.launch {
                gateway.observeShopTickets(currentUserId)
                    .catch { /* Room cache remains authoritative while offline or awaiting rules deploy */ }
                    .collect { remoteTickets ->
                        // Absorb the very first remote snapshot before merging into Room so fresh/reinstalled
                        // Kitchen phones never spam notifications for existing backlog tickets.
                        if (!hasReconciledRemoteKitchenBaseline) {
                            hasReconciledRemoteKitchenBaseline = true
                            kitchenAlertTracker.reconcileInitialRemoteBatch(remoteTickets)
                        }
                        coordinator.mergeRemoteSnapshot(remoteTickets)
                    }
            }
        }
        kdsAlertObserverJob = viewModelScope.launch {
            var lastTicketWidgetSig: String? = null
            kitchenTickets.collect { tickets ->
                val cfg = _kdsConfig.value
                val allowAlerts = cfg.kdsEnabled &&
                    cfg.deviceRole == DeviceRole.KITCHEN &&
                    _sessionActive.value
                val alerts = kitchenAlertTracker.evaluate(
                    tickets = tickets,
                    todayBusinessDate = currentBusinessDate.value,
                    currentDeviceKey = currentDeviceKey(),
                    allowAlerts = allowAlerts
                )
                if (alerts.isNotEmpty() && allowAlerts) {
                    dispatchKitchenAlerts(alerts, cfg)
                }
                val ticketWidgetSig = tickets.joinToString("|") {
                    "${it.ticketId}:${it.status.name}:${it.receiptSeq}:${it.businessDate}"
                }
                if (lastTicketWidgetSig != ticketWidgetSig) {
                    lastTicketWidgetSig = ticketWidgetSig
                    onRefreshWidgets?.invoke()
                }
            }
        }
        kdsOrderReconcilerJob = viewModelScope.launch {
            combine(
                kitchenTickets,
                uiState.map { (it as? AppUiState.Success)?.data?.orders.orEmpty() }.distinctUntilChanged()
            ) { tickets, orders ->
                tickets to orders
            }.collect { (tickets, orders) ->
                if (!_kdsConfig.value.kdsEnabled || orders.isEmpty() || tickets.isEmpty()) return@collect
                val activeOrdersById = orders
                    .asSequence()
                    .filter { it.statusEnum == OrderStatus.ORDERED }
                    .associateBy { it.id }
                for (ticket in tickets) {
                    val order = activeOrdersById[ticket.orderId] ?: continue
                    if (needsKdsBillingReconciliation(order, ticket)) {
                        reconcileOrderWithKitchenTicket(ticket)
                    }
                }
            }
        }
    }

    private fun needsKdsBillingReconciliation(order: RestaurantOrder, ticket: KitchenTicket): Boolean {
        if (order.statusEnum != OrderStatus.ORDERED) return false
        val remainingLines = KdsStateMachine.reconcileOrderLinesWithTicket(order.lines, ticket)
        if (ticket.status == TicketStatus.CANCELLED || remainingLines.isEmpty()) return true
        if (remainingLines != order.lines) return true
        val hasCancelledItems = ticket.items.any { it.status == TicketItemStatus.OUT_OF_STOCK }
        if (!hasCancelledItems) return false
        val expectedTotal = remainingLines.sumOf { it.lineTotalPaise }.coerceIn(0L, 99_999_999L)
        return order.totalPaise != expectedTotal
    }

    private suspend fun reconcileOrderWithKitchenTicket(ticket: KitchenTicket) {
        if (!_kdsConfig.value.kdsEnabled || ticket.orderId.isBlank()) return
        kdsReconciliationMutex.withLock {
            val snapshot = (uiState.value as? AppUiState.Success)?.data ?: return@withLock
            val order = snapshot.orders.firstOrNull { it.id == ticket.orderId } ?: return@withLock
            if (order.statusEnum != OrderStatus.ORDERED) return@withLock

            val latestTicket = kdsCoordinator?.getTicketByOrderId(ticket.orderId)
                ?: kitchenTickets.value.firstOrNull { it.orderId == ticket.orderId }
                ?: return@withLock
            if (latestTicket.revisionSeq < ticket.revisionSeq) return@withLock

            val remainingLines = KdsStateMachine.reconcileOrderLinesWithTicket(order.lines, latestTicket)
            if (latestTicket.status == TicketStatus.CANCELLED || remainingLines.isEmpty()) {
                beginBillingMutation()
                try {
                    repository.cancelOrder(order, isOnline = isOnline.value)
                } finally {
                    endBillingMutation()
                }
            } else {
                val expectedTotal = remainingLines.sumOf { it.lineTotalPaise }.coerceIn(0L, 99_999_999L)
                val hasCancelledItems = latestTicket.items.any { it.status == TicketItemStatus.OUT_OF_STOCK }
                if (remainingLines != order.lines || (hasCancelledItems && order.totalPaise != expectedTotal)) {
                    beginBillingMutation()
                    try {
                        repository.updateOrderLines(order.id, remainingLines, isOnline = isOnline.value)
                    } finally {
                        endBillingMutation()
                    }
                }
            }
        }
    }

    fun checkSettlementGuardForOrder(orderId: String): SettlementGuardResult {
        if (!_kdsConfig.value.kdsEnabled || !_tableManagementEnabled.value) return SettlementGuardResult.Allowed
        val ticket = kitchenTickets.value.firstOrNull { it.orderId == orderId }
        return KdsStateMachine.checkSettlementGuard(ticket)
    }

    fun updateKitchenTicketStatus(ticketId: String, targetStatus: TicketStatus, onResult: (Result<KitchenTicket>) -> Unit = {}) {
        val coordinator = kdsCoordinator ?: return
        viewModelScope.launch {
            onResult(coordinator.updateTicketStatus(ticketId, targetStatus))
        }
    }

    fun updateKitchenItemStatus(
        ticketId: String,
        lineKey: String,
        targetStatus: TicketItemStatus,
        onResult: (Result<KitchenTicket>) -> Unit = {}
    ) {
        val coordinator = kdsCoordinator ?: return
        viewModelScope.launch {
            onResult(coordinator.updateItemStatus(ticketId, lineKey, targetStatus))
        }
    }

    fun markKitchenItemOutOfStock(
        ticketId: String,
        lineKey: String,
        itemId: String,
        reason: KitchenCancelReason,
        onResult: (Result<KitchenTicket>) -> Unit = {}
    ) {
        val coordinator = kdsCoordinator ?: return
        viewModelScope.launch {
            val res = coordinator.markItemOutOfStock(ticketId, lineKey, reason)
            res.onSuccess { updatedTicket ->
                reconcileOrderWithKitchenTicket(updatedTicket)
                if (reason == KitchenCancelReason.OUT_OF_STOCK &&
                    _kdsConfig.value.stockoutMutatesMenuActive &&
                    itemId.isNotBlank()
                ) {
                    repository.toggleItemActive(itemId, active = false, isOnline = isOnline.value)
                }
            }
            onResult(res)
        }
    }

    fun cancelKitchenTicket(
        ticketId: String,
        reason: KitchenCancelReason,
        onResult: (Result<KitchenTicket>) -> Unit = {}
    ) {
        val coordinator = kdsCoordinator ?: return
        viewModelScope.launch {
            val res = coordinator.cancelTicket(ticketId, reason)
            res.onSuccess { updatedTicket ->
                reconcileOrderWithKitchenTicket(updatedTicket)
            }
            onResult(res)
        }
    }

    fun acknowledgeKitchenItemDelta(ticketId: String, lineKey: String) {
        val coordinator = kdsCoordinator ?: return
        viewModelScope.launch {
            coordinator.acknowledgeItemDelta(ticketId, lineKey)
        }
    }

    fun acknowledgeChefCancellation(ticketId: String, onDone: () -> Unit = {}) {
        val coordinator = kdsCoordinator ?: run {
            onDone()
            return
        }
        viewModelScope.launch {
            val currentTicket = kitchenTickets.value.firstOrNull { it.ticketId == ticketId }
            if (currentTicket != null) {
                reconcileOrderWithKitchenTicket(currentTicket)
            }
            val updated = coordinator.acknowledgeChefCancellation(ticketId)
            if (updated != null) {
                reconcileOrderWithKitchenTicket(updated)
            }
            onDone()
        }
    }

    fun retryPendingKitchenTicket(ticketId: String) {
        val coordinator = kdsCoordinator ?: return
        if (!_sessionActive.value || currentUserId.isBlank() || ticketId.isBlank()) return
        if (_isRetryingSync.value) return
        _isRetryingSync.value = true
        _retryingTicketId.value = ticketId
        _syncQueueMessage.value = null
        viewModelScope.launch {
            try {
                val res = coordinator.replayPending(targetTicketId = ticketId)
                _syncQueueMessage.value = when {
                    res.unauthenticated -> res.lastErrorReason.ifBlank { "Sign in again to sync" }
                    res.permissionDenied -> res.lastErrorReason.ifBlank { "Permission denied. Sign in again" }
                    res.syncedCount > 0 -> "Kitchen ticket synced"
                    res.lastErrorReason.isNotBlank() -> res.lastErrorReason
                    else -> "No pending ticket to retry"
                }
            } finally {
                _retryingTicketId.value = null
                _isRetryingSync.value = false
            }
        }
    }

    fun setCombosEnabled(enabled: Boolean) {
        combosPrefs?.setEnabled(currentUserId, enabled)
        _combosEnabled.value = enabled
    }

    fun setDietaryBadgesEnabled(enabled: Boolean) {
        dietaryDisplayPrefs?.setEnabled(currentUserId, enabled)
        _dietaryBadgesEnabled.value = enabled
    }

    fun setBillAdjustmentMode(mode: BillAdjustmentMode) {
        billAdjustmentPrefs?.setMode(currentUserId, mode)
        _billAdjustmentMode.value = mode
    }

    fun saveCombo(
        comboId: String?,
        name: String,
        customPricePaise: Long,
        active: Boolean,
        photoBase64: String,
        includedItems: List<ComboIncludedItem>,
        onResult: (Result<MenuCombo>) -> Unit
    ) {
        val trimmedName = InputSanitizer.sanitizeText(name, 60)
        val cleanItems = includedItems
            .filter { InputSanitizer.isValidDocumentId(it.itemId) && it.quantity > 0 }
            .take(100)
            .map { inc ->
                inc.copy(
                    itemName = InputSanitizer.sanitizeText(inc.itemName, 60),
                    quantity = inc.quantity.coerceIn(1, 99),
                    unitPricePaise = inc.unitPricePaise.coerceIn(0L, 9_999_999L)
                )
            }
        if (comboId != null && !InputSanitizer.isValidDocumentId(comboId)) {
            onResult(Result.failure(IllegalArgumentException("Invalid combo identifier")))
            return
        }
        if (trimmedName.isEmpty() || customPricePaise <= 0L || cleanItems.isEmpty()) {
            onResult(Result.failure(IllegalArgumentException("Invalid combo parameters")))
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val currentList = _combos.value.toMutableList()
            val existingIdx = comboId?.let { id -> currentList.indexOfFirst { it.id == id } } ?: -1
            val savedCombo = if (existingIdx >= 0) {
                val prev = currentList[existingIdx]
                prev.copy(
                    name = trimmedName,
                    customPricePaise = customPricePaise.coerceIn(1L, 9_999_999L),
                    active = active,
                    photoBase64 = photoBase64,
                    includedItems = cleanItems,
                    updatedAtMillis = now
                ).also { currentList[existingIdx] = it }
            } else {
                MenuCombo(
                    id = "combo_${UUID.randomUUID()}",
                    name = trimmedName,
                    customPricePaise = customPricePaise.coerceIn(1L, 9_999_999L),
                    active = active,
                    photoBase64 = photoBase64,
                    includedItems = cleanItems,
                    createdAtMillis = now,
                    updatedAtMillis = now
                ).also { currentList.add(it) }
            }
            val sorted = currentList.sortedBy { it.name.lowercase() }
            withContext(Dispatchers.IO) {
                comboStore?.saveCombos(currentUserId, sorted)
            }
            _combos.value = sorted
            onResult(Result.success(savedCombo))
        }
    }

    fun toggleComboActive(comboId: String, active: Boolean) {
        viewModelScope.launch {
            val currentList = _combos.value
            val updated = currentList.map { combo ->
                if (combo.id == comboId) {
                    combo.copy(active = active, updatedAtMillis = System.currentTimeMillis())
                } else {
                    combo
                }
            }
            withContext(Dispatchers.IO) {
                comboStore?.saveCombos(currentUserId, updated)
            }
            _combos.value = updated
        }
    }

    fun deleteCombo(comboId: String, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val updated = _combos.value.filterNot { it.id == comboId }
            withContext(Dispatchers.IO) {
                comboStore?.saveCombos(currentUserId, updated)
            }
            _combos.value = updated
            onResult(Result.success(Unit))
        }
    }

    fun setQuickCheckoutDraft(lines: List<OrderLine>, customerName: String = "") {
        val cleanLines = lines.take(100)
        _quickCheckoutDraft.value = if (cleanLines.isNotEmpty()) {
            QuickCheckoutDraft(
                lines = cleanLines,
                customerName = InputSanitizer.sanitizeText(customerName, 30)
            )
        } else {
            null
        }
    }

    fun clearQuickCheckoutDraft() {
        _quickCheckoutDraft.value = null
    }

    fun saveOngoingOrderDraft(draft: OngoingOrderDraft) {
        localDraftModifiedBeforeLoad = true
        val normalized = draft.copy(
            uid = currentUserId,
            step = draft.step.coerceIn(1, 4),
            customerName = InputSanitizer.sanitizeText(draft.customerName, 30),
            updatedAtMillis = System.currentTimeMillis()
        )
        if (!normalized.hasMeaningfulContent(
                tableManagementEnabled = _tableManagementEnabled.value,
                quickPayNowEnabled = _quickPayNowEnabled.value
            )
        ) {
            clearOngoingOrderDraft()
            return
        }
        _ongoingOrderDraft.value = normalized
        val repo = orderDraftRepository ?: return
        viewModelScope.launch {
            draftSaveMutex.withLock {
                withContext(Dispatchers.IO + NonCancellable) {
                    runCatching { repo.saveDraft(normalized) }
                }
            }
        }
    }

    fun clearOngoingOrderDraft() {
        localDraftModifiedBeforeLoad = true
        _ongoingOrderDraft.value = null
        val repo = orderDraftRepository ?: return
        viewModelScope.launch {
            draftSaveMutex.withLock {
                withContext(Dispatchers.IO + NonCancellable) {
                    runCatching { repo.clearDraft(currentUserId) }
                }
            }
        }
    }

    private fun updateActiveWorkflow(transform: (ActiveOrderWorkflowState) -> ActiveOrderWorkflowState) {
        val prev = _activeOrderWorkflow.value
        val next = transform(prev)
        if (next != prev) {
            _activeOrderWorkflow.value = next
            if (prev.isBusy && !next.isBusy) {
                flushQueuedUpdatePromptIfIdle()
            }
        }
    }

    fun setRouteActiveOrderState(isEditingCart: Boolean, isViewingPaymentOrUpi: Boolean) {
        updateActiveWorkflow {
            it.copy(
                isEditingCart = isEditingCart,
                isViewingPaymentOrUpi = isViewingPaymentOrUpi
            )
        }
    }

    fun setOrderEditDialogActive(active: Boolean) {
        updateActiveWorkflow { it.copy(isEditingOrderDialog = active) }
    }

    fun setPaymentSettling(settling: Boolean) {
        updateActiveWorkflow {
            it.copy(isSettlingBill = settling || activeBillingMutationCount > 0)
        }
    }

    private fun beginBillingMutation() {
        activeBillingMutationCount += 1
        updateActiveWorkflow { it.copy(isSettlingBill = true) }
    }

    private fun endBillingMutation() {
        activeBillingMutationCount = (activeBillingMutationCount - 1).coerceAtLeast(0)
        if (activeBillingMutationCount == 0) {
            updateActiveWorkflow { it.copy(isSettlingBill = false) }
        }
    }

    fun setLocalLanguage(language: AppLanguage) {
        _localLanguageOverride.value = language
    }

    fun dismissSeatConflict() {
        _seatConflictOrder.value = null
    }

    fun saveLanguage(profile: RestaurantProfile?, language: AppLanguage, onDone: (Result<Unit>) -> Unit = {}) {
        _localLanguageOverride.value = language
        if (profile == null) {
            onDone(Result.success(Unit))
            return
        }
        viewModelScope.launch {
            onDone(repository.patchProfile(mapOf("language" to language.name), isOnline = isOnline.value))
        }
    }

    fun saveAccountAndSetupProfile(
        existing: RestaurantProfile?,
        ownerName: String,
        restaurantName: String,
        mobileNumber: String,
        language: AppLanguage,
        businessDayEndMinutes: Long,
        settingsPinHash: String,
        setupCompleted: Boolean,
        upiId: String = existing?.upiId.orEmpty(),
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.initializeOrUpdateProfile(
                ownerName = ownerName,
                restaurantName = restaurantName,
                mobileNumber = mobileNumber,
                language = language,
                businessDayEndMinutes = businessDayEndMinutes,
                pendingBusinessDayEndMinutes = businessDayEndMinutes,
                pendingBusinessDayEffectiveDate = "",
                setupCompleted = setupCompleted,
                settingsPinHash = settingsPinHash.ifBlank { existing?.settingsPinHash.orEmpty() },
                upiQrBase64 = existing?.upiQrBase64.orEmpty(),
                upiId = upiId,
                biometricEnabled = existing?.biometricEnabled ?: true,
                isOnline = isOnline.value
            )
            onResult(result)
        }
    }

    fun updateAccountDetails(ownerName: String, restaurantName: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(
                repository.patchProfile(
                    mapOf(
                        "ownerName" to InputSanitizer.sanitizeText(ownerName, 60),
                        "restaurantName" to InputSanitizer.sanitizeText(restaurantName, 80)
                    ),
                    isOnline = isOnline.value
                )
            )
        }
    }

    fun updateSettingsPasscode(newPinHash: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.patchProfile(mapOf("settingsPinHash" to newPinHash), isOnline = isOnline.value))
        }
    }

    fun updateSecurityPreferences(
        biometricEnabled: Boolean,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(repository.patchProfile(mapOf("biometricEnabled" to biometricEnabled), isOnline = isOnline.value))
        }
    }

    fun scheduleBusinessDayEndTime(
        endMinutes: Long,
        applyImmediately: Boolean = false,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val clamped = endMinutes.coerceIn(0L, 1439L)
            val updates = if (applyImmediately) {
                mapOf(
                    "businessDayEndMinutes" to clamped,
                    "pendingBusinessDayEndMinutes" to clamped,
                    "pendingBusinessDayEffectiveDate" to ""
                )
            } else {
                val tomorrow = BusinessDayUtils.nextCalendarDate()
                mapOf(
                    "pendingBusinessDayEndMinutes" to clamped,
                    "pendingBusinessDayEffectiveDate" to tomorrow
                )
            }
            onResult(
                repository.patchProfile(
                    updates,
                    isOnline = isOnline.value
                )
            )
        }
    }

    fun updateUpiQr(qrBase64: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.patchProfile(mapOf("upiQrBase64" to qrBase64), isOnline = isOnline.value))
        }
    }

    fun updateUpiId(upiId: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(
                repository.patchProfile(
                    mapOf("upiId" to InputSanitizer.sanitizeText(upiId, 100)),
                    isOnline = isOnline.value
                )
            )
        }
    }

    fun verifyCloudSync(onResult: (Result<Unit>) -> Unit) {
        triggerSyncAndAuthRefresh(SyncTrigger.MANUAL, onResult)
    }

    private fun triggerSyncAndAuthRefresh(
        trigger: SyncTrigger,
        onResult: ((Result<Unit>) -> Unit)? = null
    ) {
        if (!_sessionActive.value) {
            onResult?.invoke(Result.failure(IllegalStateException("Session inactive")))
            return
        }
        val snap = (uiState.value as? AppUiState.Success)?.data
        val hasPendingOrCached = _hasPendingWrites.value || _isProfileFromCache.value

        if (!syncPolicy.tryBegin(trigger, isOnline = isOnline.value, hasLocalPendingOrCached = hasPendingOrCached)) {
            if (trigger == SyncTrigger.MANUAL) {
                val existingJob = activeSyncJob
                if (existingJob?.isActive == true) {
                    viewModelScope.launch {
                        existingJob.join()
                        triggerSyncAndAuthRefresh(SyncTrigger.MANUAL, onResult)
                    }
                } else {
                    onResult?.invoke(Result.success(Unit))
                }
            }
            return
        }

        activeSyncJob = viewModelScope.launch {
            _isCloudSyncing.value = true
            var success = false
            try {
                val forceToken = trigger == SyncTrigger.NETWORK_RECONNECT || trigger == SyncTrigger.MANUAL
                val authRes = repository.refreshAuthSession(forceTokenRefresh = forceToken)
                if (authRes.isFailure && !isPreviewSandbox && Firebase.auth.currentUser == null) {
                    onResult?.invoke(authRes)
                    return@launch
                }
                val syncRes = repository.verifyCloudSync()
                success = syncRes.isSuccess
                if (success) {
                    _lastCloudVerifiedAtMs.value = System.currentTimeMillis()
                    if (snap != null && snap.profile == null && _isProfileFromCache.value) {
                        _retryTrigger.value += 1
                    }
                }
                onResult?.invoke(syncRes)
            } finally {
                syncPolicy.finish(success)
                _isCloudSyncing.value = false
            }
        }
    }

    suspend fun flushPendingWrites(): Result<Unit> = repository.flushPendingWrites()

    fun clearSyncQueueMessage() {
        _syncQueueMessage.value = null
    }

    fun retryPendingOrder(orderId: String) {
        val dao = orderRecordDao ?: return
        if (!_sessionActive.value || currentUserId.isBlank() || orderId.isBlank()) return
        if (_isRetryingSync.value) return
        _isRetryingSync.value = true
        _retryingOrderId.value = orderId
        _syncQueueMessage.value = null
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    repository.replayPendingOrders(
                        orderRecordDao = dao,
                        targetOrderId = orderId,
                        expectedUid = currentUserId
                    )
                }
                if (result.syncedCount > 0) {
                    onRefreshWidgets?.invoke()
                }
                _syncQueueMessage.value = when {
                    result.unauthenticated -> result.lastErrorReason.ifBlank { "Sign in again to sync" }
                    result.permissionDenied -> result.lastErrorReason.ifBlank { "Permission denied. Sign in again" }
                    result.syncedCount > 0 -> "Bill synced to cloud"
                    result.transientFailureCount > 0 -> result.lastErrorReason.ifBlank { "Still offline. Will retry" }
                    result.lastErrorReason.isNotBlank() -> result.lastErrorReason
                    else -> "No pending bill to retry"
                }
            } finally {
                _retryingOrderId.value = null
                _isRetryingSync.value = false
            }
        }
    }

    fun retryAllPendingOrders() {
        val dao = orderRecordDao
        val coordinator = kdsCoordinator
        if (dao == null && coordinator == null) return
        if (!_sessionActive.value || currentUserId.isBlank()) return
        if (_isRetryingSync.value) return
        _isRetryingSync.value = true
        _retryingOrderId.value = null
        _retryingTicketId.value = null
        _syncQueueMessage.value = null
        viewModelScope.launch {
            try {
                val orderRes = if (dao != null) {
                    withContext(Dispatchers.IO) {
                        repository.replayPendingOrders(
                            orderRecordDao = dao,
                            expectedUid = currentUserId
                        )
                    }
                } else {
                    null
                }
                val ticketRes = if (coordinator != null) {
                    coordinator.replayPending(targetTicketId = null)
                } else {
                    null
                }
                if ((orderRes?.syncedCount ?: 0) > 0) {
                    onRefreshWidgets?.invoke()
                }
                val anyTransient = (orderRes?.transientFailureCount ?: 0) > 0 || (ticketRes?.transientFailureCount ?: 0) > 0
                val anyPermDenied = orderRes?.permissionDenied == true || ticketRes?.permissionDenied == true
                val anyUnauth = orderRes?.unauthenticated == true || ticketRes?.unauthenticated == true
                if (anyTransient && !anyPermDenied && !anyUnauth) {
                    onEnqueuePendingOrderSync?.invoke()
                }
                val totalSynced = (orderRes?.syncedCount ?: 0) + (ticketRes?.syncedCount ?: 0)
                val totalRemaining = (orderRes?.remainingPendingCount ?: 0) + (ticketRes?.remainingPendingCount ?: 0)
                _syncQueueMessage.value = when {
                    anyUnauth -> orderRes?.lastErrorReason?.ifBlank { null }
                        ?: ticketRes?.lastErrorReason?.ifBlank { null }
                        ?: "Sign in again to sync"
                    anyPermDenied -> orderRes?.lastErrorReason?.ifBlank { null }
                        ?: ticketRes?.lastErrorReason?.ifBlank { null }
                        ?: "Permission denied. Sign in again"
                    totalRemaining == 0 -> "All pending items synced"
                    totalSynced > 0 && totalRemaining > 0 ->
                        "Synced $totalSynced; $totalRemaining still pending"
                    else -> orderRes?.lastErrorReason?.ifBlank { null }
                        ?: ticketRes?.lastErrorReason?.ifBlank { null }
                        ?: "$totalRemaining item(s) still pending"
                }
            } finally {
                _isRetryingSync.value = false
            }
        }
    }

    fun replayPendingOrdersNonBlocking() {
        val dao = orderRecordDao
        val ticketDao = kitchenTicketDao
        val coordinator = kdsCoordinator
        if (dao == null && (ticketDao == null || coordinator == null)) return
        if (!_sessionActive.value || currentUserId.isBlank()) return
        if (pendingReplayJob?.isActive == true) return
        pendingReplayJob = viewModelScope.launch {
            var markedSyncing = false
            try {
                val pendingOrderCount = if (dao != null) {
                    withContext(Dispatchers.IO) { dao.countPendingSyncOrders(currentUserId) }
                } else {
                    0
                }
                val pendingTicketCount = if (ticketDao != null && coordinator != null) {
                    withContext(Dispatchers.IO) { ticketDao.countPendingSyncTickets(currentUserId) }
                } else {
                    0
                }
                if (pendingOrderCount <= 0 && pendingTicketCount <= 0) return@launch
                if (!isOnline.value) {
                    onEnqueuePendingOrderSync?.invoke()
                    return@launch
                }
                _isCloudSyncing.value = true
                markedSyncing = true
                val orderRes = if (dao != null && pendingOrderCount > 0) {
                    withContext(Dispatchers.IO) {
                        repository.replayPendingOrders(
                            orderRecordDao = dao,
                            expectedUid = currentUserId
                        )
                    }
                } else {
                    null
                }
                val ticketRes = if (coordinator != null && pendingTicketCount > 0) {
                    coordinator.replayPending(targetTicketId = null)
                } else {
                    null
                }
                if ((orderRes?.syncedCount ?: 0) > 0) {
                    onRefreshWidgets?.invoke()
                }
                val orderRetryable = orderRes != null && (
                    orderRes.transientFailureCount > 0 ||
                        (
                            orderRes.remainingPendingCount > 0 &&
                                orderRes.syncedCount > 0 &&
                                !orderRes.permissionDenied &&
                                !orderRes.unauthenticated &&
                                orderRes.nonTransientFailureCount == 0
                            )
                    )
                val ticketRetryable = ticketRes != null && (
                    ticketRes.transientFailureCount > 0 ||
                        (
                            ticketRes.remainingPendingCount > 0 &&
                                ticketRes.syncedCount > 0 &&
                                !ticketRes.permissionDenied &&
                                !ticketRes.unauthenticated
                            )
                    )
                if (orderRetryable || ticketRetryable) {
                    onEnqueuePendingOrderSync?.invoke()
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                onEnqueuePendingOrderSync?.invoke()
            } finally {
                if (markedSyncing && activeSyncJob?.isActive != true) {
                    _isCloudSyncing.value = false
                }
            }
        }
    }

    fun finishGuidedSetup(
        existing: RestaurantProfile?,
        defaultOwnerName: String,
        language: AppLanguage,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            if (existing == null) {
                onResult(
                    repository.initializeOrUpdateProfile(
                        ownerName = defaultOwnerName.ifBlank { "Owner" },
                        restaurantName = "My Restaurant",
                        mobileNumber = "",
                        language = language,
                        businessDayEndMinutes = 0L,
                        pendingBusinessDayEndMinutes = 0L,
                        pendingBusinessDayEffectiveDate = "",
                        setupCompleted = true,
                        settingsPinHash = "",
                        upiQrBase64 = "",
                        isOnline = isOnline.value
                    )
                )
            } else {
                onResult(repository.patchProfile(mapOf("setupCompleted" to true), isOnline = isOnline.value))
            }
        }
    }

    fun addCategory(name: String, nextSortOrder: Long, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.addCategory(name, nextSortOrder, isOnline = isOnline.value))
        }
    }

    fun renameCategory(categoryId: String, name: String, sortOrder: Long, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.updateCategory(categoryId, name, sortOrder, isOnline = isOnline.value))
        }
    }

    fun saveCategoryWithAssignments(
        categoryId: String,
        name: String,
        sortOrder: Long,
        itemIdsToAssign: List<String>,
        itemIdsToUnassign: List<String>,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(
                repository.saveCategoryWithAssignments(
                    categoryId = categoryId,
                    name = name,
                    sortOrder = sortOrder,
                    itemIdsToAssign = itemIdsToAssign,
                    itemIdsToUnassign = itemIdsToUnassign,
                    isOnline = isOnline.value
                )
            )
        }
    }

    fun reorderCategories(orderedIds: List<String>, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(repository.reorderCategories(orderedIds, isOnline = isOnline.value))
        }
    }

    fun deleteCategory(categoryId: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.deleteCategory(categoryId, isOnline = isOnline.value))
        }
    }

    fun saveItem(
        itemId: String?,
        categoryId: String,
        name: String,
        pricePaise: Long,
        active: Boolean,
        photoBase64: String,
        dietaryType: DietaryType = DietaryType.VEG,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.saveItem(itemId, categoryId, name, pricePaise, active, photoBase64, isOnline = isOnline.value)
            val savedId = res.getOrNull()
            if (savedId != null) {
                val nextMap = _dietaryByItemId.value.toMutableMap().apply {
                    put(savedId, dietaryType)
                }
                _dietaryByItemId.value = nextMap
                if (dietaryStore != null) {
                    withContext(Dispatchers.IO) {
                        dietaryStore.saveDietaryMap(currentUserId, nextMap)
                    }
                }
            }
            onResult(res.map { })
        }
    }

    fun toggleItemActive(itemId: String, active: Boolean) {
        viewModelScope.launch {
            repository.toggleItemActive(itemId, active, isOnline = isOnline.value)
        }
    }

    fun archiveItem(itemId: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.archiveItem(itemId, isOnline = isOnline.value))
        }
    }

    fun importMenuCatalog(
        items: List<ImportMenuBatchItem>,
        onResult: (Result<Int>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.importMenuCatalogBatch(
                items = items,
                isOnline = isOnline.value
            )
            val createdPairs = res.getOrNull()
            if (createdPairs != null && createdPairs.isNotEmpty()) {
                val nextMap = _dietaryByItemId.value.toMutableMap()
                createdPairs.forEach { (id, dietary) ->
                    nextMap[id] = dietary
                }
                _dietaryByItemId.value = nextMap
                if (dietaryStore != null) {
                    withContext(Dispatchers.IO) {
                        dietaryStore.saveDietaryMap(currentUserId, nextMap)
                    }
                }
            }
            onResult(res.map { it.size })
        }
    }

    fun bulkMoveItemsCategory(
        itemIds: List<String>,
        targetCategoryId: String,
        onResult: (Result<Int>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(
                repository.bulkMoveItemsCategory(
                    itemIds = itemIds,
                    targetCategoryId = targetCategoryId,
                    isOnline = isOnline.value
                )
            )
        }
    }

    fun saveTable(tableId: String?, name: String, totalSeats: Long, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.saveTable(tableId, name, totalSeats, isOnline = isOnline.value))
        }
    }

    fun deleteTable(tableId: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.deleteTable(tableId, isOnline = isOnline.value))
        }
    }

    fun placeOrder(
        snapshot: RestaurantSnapshot,
        orderType: OrderType,
        table: DiningTable?,
        peopleCount: Int,
        customerName: String,
        lines: List<OrderLine>,
        mergedAllocations: List<TableSeatAllocation> = emptyList(),
        linkedSeats: List<LinkedSeat> = emptyList(),
        onSuccess: () -> Unit,
        onSeatConflict: (RestaurantOrder) -> Unit,
        onError: (String) -> Unit
    ) {
        beginBillingMutation()
        viewModelScope.launch {
            try {
                val bizDate = BusinessDayUtils.currentBusinessDate(snapshot.profile)
                val requestId = UUID.randomUUID().toString()
                val takeawayNum = if (orderType == OrderType.TAKEAWAY) {
                    snapshot.nextTakeawayNumber(bizDate)
                } else {
                    snapshot.nextDineInNumber(bizDate)
                }
                val cleanCustomerName = InputSanitizer.sanitizeText(customerName, 30)
                val takeawayCode = if (orderType == OrderType.TAKEAWAY) {
                    val base = "T-%03d".format(java.util.Locale.US, takeawayNum)
                    if (cleanCustomerName.isEmpty()) base else "$base $cleanCustomerName"
                } else {
                    "D-%03d".format(java.util.Locale.US, takeawayNum)
                }
                val cleanLinked = if (orderType == OrderType.DINE_IN) {
                    linkedSeats
                        .filter { it.tableId.isNotBlank() && it.chairId.isNotBlank() && it.tableId != table?.id }
                        .distinctBy { it.chairId }
                } else {
                    emptyList()
                }
                val linkedAllocs = cleanLinked
                    .groupBy { it.tableId }
                    .map { (tid, seats) ->
                        TableSeatAllocation(
                            tableId = tid,
                            tableName = seats.first().tableName,
                            seatsCount = seats.size.toLong()
                        )
                    }
                val combinedAllocations = if (orderType == OrderType.DINE_IN) {
                    val primary = if (table != null && peopleCount > 0) {
                        listOf(TableSeatAllocation(table.id, table.name, peopleCount.toLong()))
                    } else {
                        emptyList()
                    }
                    val extraAllocs = if (linkedAllocs.isNotEmpty()) linkedAllocs else mergedAllocations
                    mergeSeatAllocations(primary + extraAllocs)
                } else {
                    emptyList()
                }
                val effectivePeopleCount = if (orderType == OrderType.DINE_IN) {
                    combinedAllocations.sumOf { it.seatsCount }
                } else {
                    0L
                }
                val primaryAlloc = combinedAllocations.firstOrNull()
                val combinedTableName = if (orderType == OrderType.DINE_IN) {
                    if (cleanLinked.isNotEmpty()) {
                        table?.name ?: primaryAlloc?.tableName.orEmpty()
                    } else {
                        buildCombinedTableName(combinedAllocations).ifBlank { table?.name.orEmpty() }
                    }
                } else {
                    ""
                }
                val order = RestaurantOrder(
                    id = requestId,
                    requestId = requestId,
                    orderType = orderType.name,
                    status = OrderStatus.ORDERED.name,
                    tableId = if (orderType == OrderType.DINE_IN) (primaryAlloc?.tableId ?: table?.id.orEmpty()) else "",
                    tableName = combinedTableName,
                    peopleCount = effectivePeopleCount,
                    seatAllocations = if (combinedAllocations.size > 1) combinedAllocations else emptyList(),
                    linkedSeats = cleanLinked,
                    takeawayCode = takeawayCode,
                    takeawayNumber = takeawayNum,
                    customerName = cleanCustomerName,
                    businessDate = bizDate,
                    lines = lines.take(100),
                    totalPaise = lines.take(100).sumOf { it.lineTotalPaise }
                )
                val result = repository.createOrder(order, isOnline = isOnline.value)
                if (result.isSuccess && _kdsConfig.value.kdsEnabled && _tableManagementEnabled.value) {
                    kdsReconciliationMutex.withLock {
                        kdsCoordinator?.emitTicketForOrder(
                            order = order,
                            kdsEnabled = true,
                            isQuickCheckout = false
                        )
                    }
                }
                result.fold(
                    onSuccess = {
                        clearOngoingOrderDraft()
                        onRefreshWidgets?.invoke()
                        onSuccess()
                    },
                    onFailure = { err ->
                        if (err is SeatConflictException) {
                            _seatConflictOrder.value = order
                            onSeatConflict(order)
                        } else {
                            onError(err.localizedMessage ?: "Failed to save order")
                        }
                    }
                )
            } finally {
                endBillingMutation()
            }
        }
    }

    fun resolveConflictWithTable(
        pendingOrder: RestaurantOrder,
        newTable: DiningTable,
        onSuccess: () -> Unit,
        onSeatConflict: () -> Unit,
        onError: (String) -> Unit
    ) {
        beginBillingMutation()
        viewModelScope.launch {
            try {
                val updatedOrder = pendingOrder.copy(
                    tableId = newTable.id,
                    tableName = newTable.name,
                    seatAllocations = emptyList(),
                    linkedSeats = emptyList()
                )
                val result = repository.createOrder(updatedOrder, isOnline = isOnline.value)
                if (result.isSuccess && _kdsConfig.value.kdsEnabled && _tableManagementEnabled.value) {
                    kdsReconciliationMutex.withLock {
                        kdsCoordinator?.emitTicketForOrder(
                            order = updatedOrder,
                            kdsEnabled = true,
                            isQuickCheckout = false
                        )
                    }
                }
                result.fold(
                    onSuccess = {
                        _seatConflictOrder.value = null
                        clearOngoingOrderDraft()
                        onRefreshWidgets?.invoke()
                        onSuccess()
                    },
                    onFailure = { err ->
                        if (err is SeatConflictException) {
                            onSeatConflict()
                        } else {
                            onError(err.localizedMessage ?: "Failed to save order")
                        }
                    }
                )
            } finally {
                endBillingMutation()
            }
        }
    }

    fun mergeSeatsIntoOrder(
        order: RestaurantOrder,
        additions: List<TableSeatAllocation>,
        onResult: (Result<Unit>) -> Unit
    ) {
        beginBillingMutation()
        viewModelScope.launch {
            try {
                onResult(repository.mergeSeatsIntoOrder(order, additions, isOnline = isOnline.value))
            } finally {
                endBillingMutation()
            }
        }
    }

    fun updateLinkedSeats(
        order: RestaurantOrder,
        linkedSeats: List<LinkedSeat>,
        onResult: (Result<Unit>) -> Unit
    ) {
        beginBillingMutation()
        viewModelScope.launch {
            try {
                onResult(repository.updateLinkedSeats(order, linkedSeats, isOnline = isOnline.value))
            } finally {
                endBillingMutation()
            }
        }
    }

    fun unlinkSingleSeat(
        order: RestaurantOrder,
        chairId: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        val nextLinked = order.linkedSeats.filterNot { it.chairId == chairId }
        updateLinkedSeats(order, nextLinked, onResult)
    }

    fun updateOrderLines(orderId: String, lines: List<OrderLine>, onResult: (Result<Unit>) -> Unit) {
        beginBillingMutation()
        viewModelScope.launch {
            try {
                val res = kdsReconciliationMutex.withLock {
                    val updateRes = repository.updateOrderLines(orderId, lines, isOnline = isOnline.value)
                    if (updateRes.isSuccess && _kdsConfig.value.kdsEnabled && _tableManagementEnabled.value) {
                        val coordinator = kdsCoordinator
                        if (coordinator != null) {
                            val updatedTicket = coordinator.emitOrderLineDelta(
                                orderId = orderId,
                                nextLines = lines,
                                kdsEnabled = true
                            )
                            if (updatedTicket == null && lines.isNotEmpty()) {
                                val orderSnapshot = (uiState.value as? AppUiState.Success)
                                    ?.data?.orders?.firstOrNull { it.id == orderId }
                                if (orderSnapshot != null && orderSnapshot.statusEnum == OrderStatus.ORDERED) {
                                    coordinator.emitTicketForOrder(
                                        order = orderSnapshot.copy(lines = lines),
                                        kdsEnabled = true,
                                        isQuickCheckout = false
                                    )
                                }
                            }
                        }
                    }
                    updateRes
                }
                if (res.isSuccess) {
                    onRefreshWidgets?.invoke()
                }
                onResult(res)
            } finally {
                endBillingMutation()
            }
        }
    }

    private val inFlightPaymentOrderIds = mutableSetOf<String>()
    private var isQuickCheckoutInFlight = false

    fun completePayment(
        order: RestaurantOrder,
        method: PaymentMethod,
        amountReceivedPaise: Long,
        editedTotalPaise: Long? = null,
        cashAmount: Double? = null,
        upiAmount: Double? = null,
        onResult: (Result<Unit>) -> Unit
    ) {
        if (!inFlightPaymentOrderIds.add(order.id)) return
        val latestOrder = (uiState.value as? AppUiState.Success)
            ?.data
            ?.orders
            ?.firstOrNull { it.id == order.id }
            ?: order
        if (latestOrder.statusEnum != OrderStatus.ORDERED) {
            inFlightPaymentOrderIds.remove(order.id)
            onResult(Result.failure(IllegalStateException("Order is already finalized")))
            return
        }
        val linkedTicket = if (_kdsConfig.value.kdsEnabled && _tableManagementEnabled.value) {
            kitchenTickets.value.firstOrNull { it.orderId == order.id }
        } else {
            null
        }
        if (linkedTicket != null && linkedTicket.status == TicketStatus.CANCELLED) {
            inFlightPaymentOrderIds.remove(order.id)
            onResult(Result.failure(IllegalStateException("Order was cancelled by kitchen")))
            return
        }
        val guard = checkSettlementGuardForOrder(order.id)
        if (guard is SettlementGuardResult.BlockedChefCancellation) {
            inFlightPaymentOrderIds.remove(order.id)
            onResult(
                Result.failure(
                    IllegalStateException("Acknowledge chef-cancelled items before settling ${guard.orderNumberLabel}")
                )
            )
            return
        }
        val reconciledLines = if (linkedTicket != null) {
            KdsStateMachine.reconcileOrderLinesWithTicket(latestOrder.lines, linkedTicket)
        } else {
            latestOrder.lines
        }
        if (linkedTicket != null && reconciledLines.isEmpty()) {
            inFlightPaymentOrderIds.remove(order.id)
            onResult(Result.failure(IllegalStateException("All items in this order were cancelled by kitchen")))
            return
        }
        val linesWereReconciled = reconciledLines != latestOrder.lines
        val baseTotalPaise = if (linesWereReconciled) {
            reconciledLines.sumOf { it.lineTotalPaise }.coerceIn(0L, 99_999_999L)
        } else {
            latestOrder.totalPaise.coerceIn(0L, 99_999_999L)
        }
        val targetTotal = if (linesWereReconciled) null else editedTotalPaise?.coerceIn(0L, 99_999_999L)
        val finalTotalPaise = targetTotal ?: baseTotalPaise
        val safeTotalRupees = finalTotalPaise / 100.0
        val resolvedCash = when {
            cashAmount != null -> kotlin.math.round(cashAmount.coerceIn(0.0, 999_999.99) * 100.0) / 100.0
            method == PaymentMethod.CASH -> safeTotalRupees
            else -> 0.0
        }
        val resolvedUpi = when {
            upiAmount != null -> kotlin.math.round(upiAmount.coerceIn(0.0, 999_999.99) * 100.0) / 100.0
            method == PaymentMethod.UPI -> safeTotalRupees
            else -> 0.0
        }
        val paymentRequestId = UUID.randomUUID().toString()
        val nowMs = System.currentTimeMillis()
        val nowTs = Timestamp(nowMs / 1000L, ((nowMs % 1000L) * 1_000_000L).toInt())
        val effectiveOrder = latestOrder.copy(
            lines = reconciledLines,
            totalPaise = finalTotalPaise
        )
        val settledOrder = effectiveOrder.copy(
            status = OrderStatus.COMPLETED.name,
            totalPaise = finalTotalPaise,
            paymentMethod = method.wireValue,
            cashAmount = if (method == PaymentMethod.SPLIT) resolvedCash else if (method == PaymentMethod.CASH) safeTotalRupees else 0.0,
            upiAmount = if (method == PaymentMethod.SPLIT) resolvedUpi else if (method == PaymentMethod.UPI) safeTotalRupees else 0.0,
            amountReceivedPaise = amountReceivedPaise.coerceIn(0L, 99_999_999L),
            paymentRequestId = paymentRequestId,
            collected = true,
            paidAt = effectiveOrder.paidAt ?: nowTs,
            updatedAt = nowTs
        )

        // 1. Commit locally immediately so Home tables, Orders, and Sales reflect payment before navigation
        _localSettledOrders.value = _localSettledOrders.value + (settledOrder.id to settledOrder)
        val persistJob = persistLocalSettledOrderAsync(settledOrder)

        // 2. Return success immediately so PaymentScreen navigates back to Home cleanly
        onResult(Result.success(Unit))

        // 3. Sync to Firestore asynchronously in the background without blocking UI or settlement
        beginBillingMutation()
        viewModelScope.launch(NonCancellable) {
            try {
                suspend fun attemptRemoteSync(): Result<Unit> {
                    if (linesWereReconciled || (targetTotal != null && targetTotal != latestOrder.totalPaise)) {
                        val preUpdate = repository.updateOrderTotalBeforePayment(
                            orderId = order.id,
                            lines = reconciledLines,
                            updatedTotalPaise = finalTotalPaise,
                            isOnline = isOnline.value
                        )
                        if (preUpdate.isFailure) {
                            return preUpdate
                        }
                    }
                    return repository.completeOrderPayment(
                        order = effectiveOrder,
                        method = method,
                        amountReceivedPaise = amountReceivedPaise,
                        paymentRequestId = paymentRequestId,
                        isOnline = isOnline.value,
                        cashAmount = resolvedCash,
                        upiAmount = resolvedUpi
                    )
                }

                var res = attemptRemoteSync()
                if (res.isFailure && isOnline.value && repository.isPermissionDeniedError(res.exceptionOrNull())) {
                    val refreshed = repository.refreshAuthSession(forceTokenRefresh = true)
                    if (refreshed.isSuccess) {
                        res = attemptRemoteSync()
                    }
                }
                persistJob?.join()
                val confirmedOnServer = res.isSuccess &&
                    isOnline.value &&
                    repository.confirmOrderSyncedOnServer(settledOrder.id)
                if (confirmedOnServer) {
                    markLocalOrderSyncedAsync(settledOrder.id)
                } else {
                    if (res.isFailure) {
                        handleBackgroundPaymentSyncFailure(res.exceptionOrNull())
                    }
                    onEnqueuePendingOrderSync?.invoke()
                }
            } finally {
                inFlightPaymentOrderIds.remove(order.id)
                endBillingMutation()
            }
        }
    }

    fun completeQuickCheckoutPayment(
        snapshot: RestaurantSnapshot,
        lines: List<OrderLine>,
        customerName: String,
        finalTotalPaise: Long,
        method: PaymentMethod,
        amountReceivedPaise: Long,
        cashAmount: Double? = null,
        upiAmount: Double? = null,
        onResult: (Result<Unit>) -> Unit
    ) {
        if (isQuickCheckoutInFlight) return
        val boundedLines = lines.take(100)
        if (boundedLines.isEmpty()) {
            onResult(Result.failure(IllegalStateException("Cart is empty")))
            return
        }
        isQuickCheckoutInFlight = true

        val bizDate = BusinessDayUtils.currentBusinessDate(snapshot.profile)
        val requestId = UUID.randomUUID().toString()
        val takeawayNum = snapshot.nextTakeawayNumber(bizDate)
        val baseCode = "T-%03d".format(java.util.Locale.US, takeawayNum)
        val cleanCustomer = InputSanitizer.sanitizeText(customerName, 30)
        val takeawayCode = if (cleanCustomer.isEmpty()) baseCode else "$baseCode $cleanCustomer"
        val safeTotal = finalTotalPaise.coerceIn(0L, 99_999_999L)
        val safeTotalRupees = safeTotal / 100.0
        val resolvedCash = when {
            cashAmount != null -> kotlin.math.round(cashAmount.coerceIn(0.0, 999_999.99) * 100.0) / 100.0
            method == PaymentMethod.CASH -> safeTotalRupees
            else -> 0.0
        }
        val resolvedUpi = when {
            upiAmount != null -> kotlin.math.round(upiAmount.coerceIn(0.0, 999_999.99) * 100.0) / 100.0
            method == PaymentMethod.UPI -> safeTotalRupees
            else -> 0.0
        }
        val paymentRequestId = UUID.randomUUID().toString()
        val nowMs = System.currentTimeMillis()
        val nowTs = Timestamp(nowMs / 1000L, ((nowMs % 1000L) * 1_000_000L).toInt())

        val orderForRemote = RestaurantOrder(
            id = requestId,
            requestId = requestId,
            orderType = OrderType.TAKEAWAY.name,
            status = OrderStatus.ORDERED.name,
            tableId = "",
            tableName = "",
            peopleCount = 0L,
            seatAllocations = emptyList(),
            linkedSeats = emptyList(),
            takeawayCode = takeawayCode,
            takeawayNumber = takeawayNum,
            customerName = cleanCustomer,
            businessDate = bizDate,
            lines = boundedLines,
            totalPaise = safeTotal
        )
        val settledOrder = orderForRemote.copy(
            status = OrderStatus.COMPLETED.name,
            paymentMethod = method.wireValue,
            cashAmount = if (method == PaymentMethod.SPLIT) resolvedCash else if (method == PaymentMethod.CASH) safeTotalRupees else 0.0,
            upiAmount = if (method == PaymentMethod.SPLIT) resolvedUpi else if (method == PaymentMethod.UPI) safeTotalRupees else 0.0,
            amountReceivedPaise = amountReceivedPaise.coerceIn(0L, 99_999_999L),
            paymentRequestId = paymentRequestId,
            collected = true,
            paidAt = nowTs,
            createdAt = nowTs,
            updatedAt = nowTs
        )

        // 1. Commit locally immediately so Sales, Completed Orders, and token numbering update right away
        _localSettledOrders.value = _localSettledOrders.value + (settledOrder.id to settledOrder)
        clearOngoingOrderDraft()
        clearQuickCheckoutDraft()
        val persistJob = persistLocalSettledOrderAsync(settledOrder)

        // 2. Return success immediately so PaymentScreen navigates back to Home cleanly
        onResult(Result.success(Unit))

        // 3. Sync create + settle asynchronously in the background
        beginBillingMutation()
        viewModelScope.launch(NonCancellable) {
            try {
                suspend fun attemptQuickSync(): Result<Unit> {
                    val createRes = repository.createOrder(
                        order = orderForRemote,
                        isOnline = isOnline.value,
                        allowZeroTotal = true
                    )
                    if (createRes.isFailure) return createRes
                    return repository.completeOrderPayment(
                        order = orderForRemote,
                        method = method,
                        amountReceivedPaise = amountReceivedPaise,
                        paymentRequestId = paymentRequestId,
                        isOnline = isOnline.value,
                        cashAmount = resolvedCash,
                        upiAmount = resolvedUpi
                    )
                }

                var payRes = attemptQuickSync()
                if (payRes.isFailure && isOnline.value && repository.isPermissionDeniedError(payRes.exceptionOrNull())) {
                    val refreshed = repository.refreshAuthSession(forceTokenRefresh = true)
                    if (refreshed.isSuccess) {
                        payRes = attemptQuickSync()
                    }
                }
                persistJob?.join()
                val confirmedOnServer = payRes.isSuccess &&
                    isOnline.value &&
                    repository.confirmOrderSyncedOnServer(settledOrder.id)
                if (confirmedOnServer) {
                    markLocalOrderSyncedAsync(settledOrder.id)
                } else {
                    if (payRes.isFailure) {
                        handleBackgroundPaymentSyncFailure(payRes.exceptionOrNull())
                    }
                    onEnqueuePendingOrderSync?.invoke()
                }
            } finally {
                isQuickCheckoutInFlight = false
                endBillingMutation()
            }
        }
    }

    private fun persistLocalSettledOrderAsync(settledOrder: RestaurantOrder): Job? {
        val dao = orderRecordDao ?: return null
        return viewModelScope.launch(Dispatchers.IO + NonCancellable) {
            runCatching {
                dao.upsert(
                    OrderRecordEntity.fromDomain(
                        uid = currentUserId,
                        order = settledOrder,
                        syncPending = true
                    )
                )
            }
            onRefreshWidgets?.invoke()
        }
    }

    private fun markLocalOrderSyncedAsync(orderId: String) {
        val dao = orderRecordDao ?: return
        viewModelScope.launch(Dispatchers.IO + NonCancellable) {
            runCatching { dao.markSynced(orderId) }
            onRefreshWidgets?.invoke()
        }
    }

    private fun handleBackgroundPaymentSyncFailure(error: Throwable?) {
        if (error == null) return
        if (repository.isPermissionDeniedError(error) && !hasEmittedPaymentPermissionNoticeThisSession) {
            hasEmittedPaymentPermissionNoticeThisSession = true
            repository.emitBackgroundSyncNotice(
                "Payment saved locally. Cloud sync paused — publish updated Firestore rules when ready."
            )
        }
    }

    fun cancelOrder(order: RestaurantOrder, onResult: (Result<Unit>) -> Unit) {
        beginBillingMutation()
        viewModelScope.launch {
            try {
                val res = repository.cancelOrder(order, isOnline = isOnline.value)
                if (res.isSuccess && _kdsConfig.value.kdsEnabled && _tableManagementEnabled.value) {
                    kdsCoordinator?.cancelTicketForOrder(order.id, KitchenCancelReason.CUSTOMER_CHANGE)
                }
                if (res.isSuccess) {
                    onRefreshWidgets?.invoke()
                }
                onResult(res)
            } finally {
                endBillingMutation()
            }
        }
    }

    fun deleteAllData(onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.deleteAllAccountData()
            if (res.isSuccess) {
                withContext(Dispatchers.IO) {
                    comboStore?.clearForUser(currentUserId)
                    dietaryStore?.clearForUser(currentUserId)
                    combosPrefs?.clearForUser(currentUserId)
                    dietaryDisplayPrefs?.clearForUser(currentUserId)
                    billAdjustmentPrefs?.clearForUser(currentUserId)
                    orderDraftRepository?.clearDraft(currentUserId)
                    orderRecordDao?.clearAll()
                }
                _combos.value = emptyList()
                _dietaryByItemId.value = emptyMap()
                _combosEnabled.value = false
                _dietaryBadgesEnabled.value = DietaryDisplayPrefs.DEFAULT_ENABLED
                _billAdjustmentMode.value = BillAdjustmentMode.AMOUNT
                onUserLoggedOut()
            }
            onResult(res)
        }
    }

    fun computeAnalytics(
        orders: List<RestaurantOrder>,
        selectedDate: String,
        profile: RestaurantProfile? = null
    ): DailyAnalytics {
        return computeAnalyticsForRange(orders, selectedDate, selectedDate, profile)
    }

    fun computeAnalyticsForRange(
        orders: List<RestaurantOrder>,
        startDate: String,
        endDate: String,
        profile: RestaurantProfile? = null
    ): DailyAnalytics {
        return com.example.util.SalesReportExporter.computeAnalyticsForRange(
            orders = orders,
            startDate = startDate,
            endDate = endDate,
            profile = profile
        )
    }

    private var isBackupRestoreInFlight = false

    fun restoreFromBackup(
        plan: StoreBackupPlan,
        onResult: (Result<StoreBackupRestoreResult>) -> Unit
    ) {
        if (isBackupRestoreInFlight) return
        isBackupRestoreInFlight = true
        viewModelScope.launch {
            try {
                val result = repository.restoreStoreBackup(plan, isOnline = isOnline.value)
                result.onSuccess {
                    if (plan.combosToAdd.isNotEmpty() || plan.dietaryTagsToAdd.isNotEmpty()) {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            if (plan.combosToAdd.isNotEmpty()) {
                                val existingIds = _combos.value.map { it.id }.toHashSet()
                                val mergedCombos = _combos.value + plan.combosToAdd.filter { it.id !in existingIds }
                                comboStore?.saveCombos(currentUserId, mergedCombos)
                                _combos.value = mergedCombos
                            }
                            if (plan.dietaryTagsToAdd.isNotEmpty()) {
                                val mergedDiet = LinkedHashMap(_dietaryByItemId.value)
                                for ((itemId, diet) in plan.dietaryTagsToAdd) {
                                    if (itemId !in mergedDiet) {
                                        mergedDiet[itemId] = diet
                                    }
                                }
                                dietaryStore?.saveDietaryMap(currentUserId, mergedDiet)
                                _dietaryByItemId.value = mergedDiet
                            }
                        }
                    }
                }
                onResult(result)
            } finally {
                isBackupRestoreInFlight = false
            }
        }
    }

    fun checkForAppUpdate(silent: Boolean = false) {
        val repo = appUpdateRepository ?: run {
            if (!silent) {
                _appUpdateState.value = AppUpdateUiState.Unconfigured
            }
            return
        }
        val current = _appUpdateState.value
        if (current is AppUpdateUiState.Downloading || current is AppUpdateUiState.ReadyToInstall) {
            return
        }
        if (silent && !isOnline.value) {
            return
        }
        activeUpdateJob?.cancel()
        if (!silent) {
            _appUpdateState.value = AppUpdateUiState.Checking
        }
        activeUpdateJob = viewModelScope.launch {
            try {
                when (val outcome = repo.checkLatestRelease()) {
                    UpdateCheckOutcome.Unconfigured -> {
                        if (!silent) {
                            _appUpdateState.value = AppUpdateUiState.Unconfigured
                        }
                    }
                    is UpdateCheckOutcome.UpToDate -> {
                        appUpdatePrefs?.clearTrackingState()
                        _showGraceUpdateDialog.value = false
                        if (!silent) {
                            _appUpdateState.value = AppUpdateUiState.UpToDate(
                                installedVersionName = outcome.installedVersionName,
                                installedVersionCode = outcome.installedVersionCode
                            )
                        }
                    }
                    is UpdateCheckOutcome.Available -> {
                        handleAvailableUpdate(
                            repo = repo,
                            release = outcome.release,
                            nowMillis = System.currentTimeMillis()
                        )
                    }
                    is UpdateCheckOutcome.Failed -> {
                        if (!silent) {
                            _appUpdateState.value = AppUpdateUiState.Error(
                                message = outcome.message,
                                isMandatory = isCurrentUpdateMandatory()
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!silent) {
                    _appUpdateState.value = AppUpdateUiState.Error(
                        message = e.localizedMessage ?: "Unable to check for updates.",
                        isMandatory = isCurrentUpdateMandatory()
                    )
                }
            }
        }
    }

    private suspend fun handleAvailableUpdate(
        repo: AppUpdateRepository,
        release: ReleaseManifest,
        nowMillis: Long
    ) {
        val prior = appUpdatePrefs?.getTrackingState() ?: AppUpdateTrackingState()
        val eval = AppUpdateEscalationPolicy.evaluate(
            installedVersionCode = BuildConfig.VERSION_CODE,
            remoteVersionCode = release.latestVersionCode,
            remoteVersionName = release.latestVersionName,
            priorTracking = prior,
            nowMillis = nowMillis
        )
        appUpdatePrefs?.saveTrackingState(eval.updatedTracking)

        val cachedFile = withContext(Dispatchers.IO) {
            repo.findAlreadyDownloadedApk(release)
        }
        val isMandatory = eval.stage == UpdateUrgencyStage.MANDATORY_INSTALL
        _isUpdateBannerDismissed.value = false

        if (!isMandatory) {
            _appUpdateState.value = AppUpdateUiState.UpdateAvailable(
                release = release,
                downloadedApkPath = cachedFile?.absolutePath,
                isMandatory = false,
                daysRemainingInGrace = eval.daysRemainingInGrace
            )
            if (!hasDismissedGraceDialogThisSession && eval.shouldShowGracePrompt) {
                if (UpdateInterruptionPolicy.canPresentGraceDialog(
                        workflow = _activeOrderWorkflow.value,
                        hasGraceRelease = true,
                        shouldShowGracePrompt = true
                    )
                ) {
                    _showGraceUpdateDialog.value = true
                    queuedGracePromptWaiting = false
                } else {
                    queuedGracePromptWaiting = true
                    _hasQueuedUpdatePrompt.value = true
                }
            }
            if (eval.shouldSendDailyReminder) {
                val activeLanguage = _localLanguageOverride.value
                    ?: (uiState.value as? AppUiState.Success)?.data?.profile?.appLanguage
                    ?: AppLanguage.ENGLISH
                val strings = AppStrings.get(activeLanguage)
                val title = strings.notifUpdateReminderTitle.format(strings.appTitle, release.latestVersionName)
                val body = strings.notifUpdateReminderBody.format(eval.daysRemainingInGrace)
                onShowUpdateReminderNotification?.invoke(title, body)
                appUpdatePrefs?.saveTrackingState(
                    eval.updatedTracking.copy(lastReminderNotifiedAtMs = nowMillis)
                )
            }
            return
        }

        // Day 6+: auto-prepare / auto-download and prompt installer only when idle
        queuedGracePromptWaiting = false
        _showGraceUpdateDialog.value = false
        if (cachedFile != null) {
            val canInstall = onCanRequestPackageInstalls?.invoke() ?: true
            _appUpdateState.value = AppUpdateUiState.ReadyToInstall(
                release = release,
                apkFilePath = cachedFile.absolutePath,
                needsInstallPermission = !canInstall,
                isMandatory = true
            )
            if (UpdateInterruptionPolicy.canLaunchInstallerAutomatically(
                    workflow = _activeOrderWorkflow.value,
                    canRequestPackageInstalls = canInstall
                )
            ) {
                if (!hasAutoLaunchedMandatoryInstallerThisSession) {
                    hasAutoLaunchedMandatoryInstallerThisSession = true
                    queuedMandatoryApkFile = null
                    _hasQueuedUpdatePrompt.value = false
                    onLaunchUpdateInstaller?.invoke(cachedFile)
                }
            } else {
                queuedMandatoryApkFile = cachedFile
                _hasQueuedUpdatePrompt.value = UpdateInterruptionPolicy.shouldDeferInstallPrompt(_activeOrderWorkflow.value)
            }
        } else {
            _appUpdateState.value = AppUpdateUiState.UpdateAvailable(
                release = release,
                downloadedApkPath = null,
                isMandatory = true,
                daysRemainingInGrace = 0
            )
            if (isOnline.value) {
                launchDownloadFlow(
                    repo = repo,
                    release = release,
                    isMandatory = true,
                    canInstallCheck = { onCanRequestPackageInstalls?.invoke() ?: true },
                    installerLauncher = { file ->
                        hasAutoLaunchedMandatoryInstallerThisSession = true
                        onLaunchUpdateInstaller?.invoke(file) ?: Result.success(Unit)
                    }
                )
            }
        }
    }

    private fun flushQueuedUpdatePromptIfIdle() {
        val workflow = _activeOrderWorkflow.value
        if (UpdateInterruptionPolicy.shouldDeferInstallPrompt(workflow)) return

        val currentState = _appUpdateState.value
        val pendingFile = queuedMandatoryApkFile ?: (currentState as? AppUpdateUiState.ReadyToInstall)
            ?.takeIf { it.isMandatory }
            ?.let { java.io.File(it.apkFilePath) }
            ?.takeIf { it.exists() }

        if (currentState is AppUpdateUiState.ReadyToInstall && currentState.isMandatory) {
            _hasQueuedUpdatePrompt.value = false
            queuedGracePromptWaiting = false
            val canInstall = onCanRequestPackageInstalls?.invoke() ?: true
            if (UpdateInterruptionPolicy.canLaunchInstallerAutomatically(workflow, canInstall) &&
                pendingFile != null &&
                !hasAutoLaunchedMandatoryInstallerThisSession
            ) {
                hasAutoLaunchedMandatoryInstallerThisSession = true
                queuedMandatoryApkFile = null
                onLaunchUpdateInstaller?.invoke(pendingFile)
            }
            return
        }

        if (isCurrentUpdateMandatory()) {
            _hasQueuedUpdatePrompt.value = false
            queuedGracePromptWaiting = false
            return
        }

        if (queuedGracePromptWaiting &&
            !hasDismissedGraceDialogThisSession &&
            currentState is AppUpdateUiState.UpdateAvailable
        ) {
            queuedGracePromptWaiting = false
            _hasQueuedUpdatePrompt.value = false
            _showGraceUpdateDialog.value = true
            return
        }

        _hasQueuedUpdatePrompt.value = false
    }

    private fun isCurrentUpdateMandatory(): Boolean = when (val s = _appUpdateState.value) {
        is AppUpdateUiState.UpdateAvailable -> s.isMandatory
        is AppUpdateUiState.Downloading -> s.isMandatory
        is AppUpdateUiState.ReadyToInstall -> s.isMandatory
        is AppUpdateUiState.Error -> s.isMandatory
        else -> false
    }

    fun dismissUpdateBanner() {
        _isUpdateBannerDismissed.value = true
    }

    fun dismissGraceUpdateDialog() {
        _showGraceUpdateDialog.value = false
        queuedGracePromptWaiting = false
        _hasQueuedUpdatePrompt.value = false
        hasDismissedGraceDialogThisSession = true
        val prefs = appUpdatePrefs ?: return
        val existing = prefs.getTrackingState()
        if (existing.targetVersionCode > BuildConfig.VERSION_CODE) {
            prefs.saveTrackingState(existing.copy(lastSnoozedAtMs = System.currentTimeMillis()))
        }
    }

    fun startUpdateDownloadAndInstall(
        context: android.content.Context,
        release: ReleaseManifest
    ) {
        val repo = appUpdateRepository ?: return
        val current = _appUpdateState.value
        if (current is AppUpdateUiState.Downloading && current.release.latestVersionCode == release.latestVersionCode) {
            return
        }
        val mandatory = isCurrentUpdateMandatory()
        _showGraceUpdateDialog.value = false
        queuedGracePromptWaiting = false
        activeUpdateJob?.cancel()
        activeUpdateJob = launchDownloadFlow(
            repo = repo,
            release = release,
            isMandatory = mandatory,
            canInstallCheck = { AppUpdateInstaller.canRequestPackageInstalls(context) },
            installerLauncher = { file -> AppUpdateInstaller.launchPackageInstaller(context, file) }
        )
    }

    private fun launchDownloadFlow(
        repo: AppUpdateRepository,
        release: ReleaseManifest,
        isMandatory: Boolean,
        canInstallCheck: () -> Boolean,
        installerLauncher: (java.io.File) -> Result<Unit>
    ): Job {
        _appUpdateState.value = AppUpdateUiState.Downloading(
            release = release,
            progressPercent = 0,
            bytesDownloaded = 0L,
            totalBytes = release.apkSizeBytes,
            isMandatory = isMandatory
        )
        return viewModelScope.launch {
            try {
                val downloadResult = repo.downloadApk(release) { pct, bytes, total ->
                    _appUpdateState.value = AppUpdateUiState.Downloading(
                        release = release,
                        progressPercent = pct,
                        bytesDownloaded = bytes,
                        totalBytes = total,
                        isMandatory = isMandatory
                    )
                }
                downloadResult.onSuccess { apkFile ->
                    val canInstall = canInstallCheck()
                    _appUpdateState.value = AppUpdateUiState.ReadyToInstall(
                        release = release,
                        apkFilePath = apkFile.absolutePath,
                        needsInstallPermission = !canInstall,
                        isMandatory = isMandatory
                    )
                    if (UpdateInterruptionPolicy.canLaunchInstallerAutomatically(
                            workflow = _activeOrderWorkflow.value,
                            canRequestPackageInstalls = canInstall
                        )
                    ) {
                        queuedMandatoryApkFile = null
                        _hasQueuedUpdatePrompt.value = false
                        installerLauncher(apkFile).onFailure { err ->
                            _appUpdateState.value = AppUpdateUiState.Error(
                                message = err.localizedMessage ?: "Unable to launch package installer.",
                                release = release,
                                isMandatory = isMandatory
                            )
                        }
                    } else if (UpdateInterruptionPolicy.shouldDeferInstallPrompt(_activeOrderWorkflow.value)) {
                        queuedMandatoryApkFile = apkFile
                        _hasQueuedUpdatePrompt.value = true
                    }
                }.onFailure { err ->
                    _appUpdateState.value = AppUpdateUiState.Error(
                        message = err.localizedMessage ?: "Update download failed.",
                        release = release,
                        isMandatory = isMandatory
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _appUpdateState.value = AppUpdateUiState.Error(
                    message = e.localizedMessage ?: "Update download failed.",
                    release = release,
                    isMandatory = isMandatory
                )
            }
        }
    }

    fun requestInstallPermissionAndResume(context: android.content.Context) {
        val state = _appUpdateState.value as? AppUpdateUiState.ReadyToInstall ?: return
        if (AppUpdateInstaller.canRequestPackageInstalls(context)) {
            _appUpdateState.value = state.copy(needsInstallPermission = false)
            AppUpdateInstaller.launchPackageInstaller(context, java.io.File(state.apkFilePath)).onFailure { err ->
                _appUpdateState.value = AppUpdateUiState.Error(
                    message = err.localizedMessage ?: "Unable to launch package installer.",
                    release = state.release,
                    isMandatory = state.isMandatory
                )
            }
        } else {
            AppUpdateInstaller.openUnknownAppSourcesSettings(context).onFailure { err ->
                _appUpdateState.value = AppUpdateUiState.Error(
                    message = err.localizedMessage ?: "Open Android Settings to allow app installs.",
                    release = state.release,
                    isMandatory = state.isMandatory
                )
            }
        }
    }

    fun refreshPendingInstallPermission(context: android.content.Context) {
        val state = _appUpdateState.value as? AppUpdateUiState.ReadyToInstall ?: return
        if (!state.needsInstallPermission) return
        if (AppUpdateInstaller.canRequestPackageInstalls(context)) {
            _appUpdateState.value = state.copy(needsInstallPermission = false)
            AppUpdateInstaller.launchPackageInstaller(context, java.io.File(state.apkFilePath)).onFailure { err ->
                _appUpdateState.value = AppUpdateUiState.Error(
                    message = err.localizedMessage ?: "Unable to launch package installer.",
                    release = state.release,
                    isMandatory = state.isMandatory
                )
            }
        }
    }

    fun updateSmartAlertConfig(
        enabled: Boolean = _smartAlertConfig.value.enabled,
        openingMinutes: Int = _smartAlertConfig.value.openingMinutes,
        closingMinutes: Int = _smartAlertConfig.value.closingMinutes
    ) {
        val next = SmartAlertConfig(
            enabled = enabled,
            openingMinutes = openingMinutes.coerceIn(0, 1439),
            closingMinutes = closingMinutes.coerceIn(0, 1439)
        )
        _smartAlertConfig.value = next
        smartAlertPrefs?.setConfig(currentUserId, next)
        if (next.enabled) {
            smartAlertPrefs?.setActiveUid(currentUserId)
            onScheduleSmartAlerts?.invoke()
        } else {
            onCancelSmartAlerts?.invoke()
        }
    }

    private fun syncSmartAlertMetrics(
        snapshot: RestaurantSnapshot,
        combosList: List<MenuCombo>,
        languageOverride: AppLanguage?,
        alertConfig: SmartAlertConfig
    ) {
        val prefs = smartAlertPrefs ?: return
        val profile = snapshot.profile ?: return
        val nowMs = System.currentTimeMillis()
        val bizDate = BusinessDayUtils.currentBusinessDate(profile, nowMs)
        val cutoffMins = BusinessDayUtils.effectiveBusinessDayEndMinutes(profile, nowMs)
        val todayOrders = snapshot.orders.filter {
            it.statusEnum != OrderStatus.CANCELLED &&
                BusinessDayUtils.effectiveOrderBusinessDate(it, profile) == bizDate
        }
        val activeOpenBills = snapshot.activeOrders
        val tokensSummary = activeOpenBills
            .take(3)
            .joinToString(", ") { order -> order.displayOrderTitle("Dine-In", "Takeaway") }
            .take(120)

        val metrics = SmartAlertShopMetrics(
            shopName = profile.restaurantName.trim(),
            ownerName = profile.ownerName.trim(),
            language = languageOverride ?: profile.appLanguage,
            businessDate = bizDate,
            businessDayEndMinutes = cutoffMins,
            todayOrdersCount = todayOrders.size,
            openBillsCount = activeOpenBills.size,
            activeTokensSummary = tokensSummary,
            menuItemsCount = snapshot.items.count { !it.archived && it.active },
            activeCombosCount = combosList.count { it.active },
            updatedAtMs = nowMs
        )
        prefs.saveMetrics(currentUserId, metrics)

        val sig = "${alertConfig.enabled}|${alertConfig.openingMinutes}|${alertConfig.closingMinutes}|" +
            "${metrics.language.name}|$bizDate|${activeOpenBills.size}"
        if (sig != lastScheduledMetricsSignature) {
            lastScheduledMetricsSignature = sig
            if (alertConfig.enabled) {
                onScheduleSmartAlerts?.invoke()
            } else {
                onCancelSmartAlerts?.invoke()
            }
        }

        val activeDigest = activeOpenBills.joinToString(",") {
            "${it.id}:${it.totalPaise}:${it.tableName}:${it.takeawayCode}:${it.lines.size}"
        }
        val completedDigest = snapshot.completedOrders
            .asSequence()
            .filter { BusinessDayUtils.effectiveOrderBusinessDate(it, profile) == bizDate }
            .joinToString(",") {
                "${it.id}:${it.totalPaise}:${it.paymentMethod}:${it.cashAmount}:${it.upiAmount}"
            }
        val widgetSig = "${metrics.shopName}|${metrics.language.name}|$bizDate|$cutoffMins|" +
            "${_tableManagementEnabled.value}|$activeDigest|$completedDigest"
        if (widgetSig != lastWidgetSyncSignature) {
            lastWidgetSyncSignature = widgetSig
            viewModelScope.launch(Dispatchers.IO) {
                onSyncWidgetSnapshot?.invoke(snapshot, bizDate)
                onRefreshWidgets?.invoke()
            }
        }
    }
}
