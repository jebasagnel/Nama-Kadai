package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppLanguage
import com.example.data.model.CategorySalesStat
import com.example.data.model.DailyAnalytics
import com.example.data.model.DayBarStat
import com.example.data.model.DiningTable
import com.example.data.model.ItemSalesStat
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.model.RestaurantProfile
import com.example.data.repository.RestaurantRepository
import com.example.data.repository.SeatConflictException
import com.example.util.BackgroundLockGuard
import com.example.util.BusinessDayUtils
import com.example.util.ConnectivityObserver
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppUiState<out T> {
    data object Loading : AppUiState<Nothing>
    data class Success<T>(val data: T) : AppUiState<T>
    data class Error(val message: String) : AppUiState<Nothing>
}

data class RestaurantSnapshot(
    val profile: RestaurantProfile?,
    val categories: List<MenuCategory>,
    val items: List<MenuItem>,
    val tables: List<DiningTable>,
    val orders: List<RestaurantOrder>
) {
    val activeOrders: List<RestaurantOrder>
        get() = orders.filter { it.statusEnum == OrderStatus.ORDERED }

    val completedOrders: List<RestaurantOrder>
        get() = orders.filter { it.statusEnum == OrderStatus.COMPLETED }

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
            .filter { it.typeEnum == OrderType.DINE_IN && it.tableId == table.id }
            .sumOf { it.peopleCount.toInt() }
        val used = maxOf(activeForTable, table.occupiedSeats.toInt())
        return (table.totalSeats.toInt() - used).coerceAtLeast(0)
    }

    fun activeOrderLabelsForTable(tableId: String): Map<String, Int> {
        val tableOrders = activeOrders
            .filter { it.typeEnum == OrderType.DINE_IN && it.tableId == tableId }
            .sortedBy { it.createdAt ?: Timestamp(0, 0) }
        if (tableOrders.size <= 1) return emptyMap()
        return tableOrders.mapIndexed { idx, order -> order.id to (idx + 1) }.toMap()
    }

    fun nextTakeawayNumber(businessDate: String): Long {
        val maxNum = orders
            .filter { it.typeEnum == OrderType.TAKEAWAY && it.businessDate == businessDate }
            .maxOfOrNull { it.takeawayNumber } ?: 0L
        return maxNum + 1L
    }

    fun formatTakeawayPreview(businessDate: String, customerName: String): String {
        val num = nextTakeawayNumber(businessDate)
        val base = "T-%03d".format(num)
        val trimmed = customerName.trim()
        return if (trimmed.isEmpty()) base else "$base $trimmed"
    }
}

class MainViewModel(
    private val repository: RestaurantRepository,
    connectivityObserver: ConnectivityObserver,
    private val currentUserId: String
) : ViewModel() {

    private val _retryTrigger = MutableStateFlow(0)
    private val _isSettingsUnlocked = MutableStateFlow(false)
    val isSettingsUnlocked: StateFlow<Boolean> = _isSettingsUnlocked.asStateFlow()

    private val _isAppLocked = MutableStateFlow(false)
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()
    private var appLockInitialized = false

    private val _localLanguageOverride = MutableStateFlow<AppLanguage?>(null)
    val localLanguageOverride: StateFlow<AppLanguage?> = _localLanguageOverride.asStateFlow()

    private val _seatConflictOrder = MutableStateFlow<RestaurantOrder?>(null)
    val seatConflictOrder: StateFlow<RestaurantOrder?> = _seatConflictOrder.asStateFlow()

    val isOnline: StateFlow<Boolean> = connectivityObserver.observeIsOnline()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = connectivityObserver.isCurrentlyOnline()
        )

    val uiState: StateFlow<AppUiState<RestaurantSnapshot>> = combine(
        repository.observeProfile(currentUserId),
        repository.observeCategories(currentUserId),
        repository.observeItems(currentUserId),
        repository.observeTables(currentUserId),
        repository.observeOrders(currentUserId),
        _retryTrigger
    ) { values ->
        val profile = values[0] as RestaurantProfile?
        @Suppress("UNCHECKED_CAST")
        val categories = values[1] as List<MenuCategory>
        @Suppress("UNCHECKED_CAST")
        val items = values[2] as List<MenuItem>
        @Suppress("UNCHECKED_CAST")
        val tables = values[3] as List<DiningTable>
        @Suppress("UNCHECKED_CAST")
        val orders = values[4] as List<RestaurantOrder>
        AppUiState.Success(
            RestaurantSnapshot(
                profile = profile,
                categories = categories,
                items = items,
                tables = tables,
                orders = orders
            )
        ) as AppUiState<RestaurantSnapshot>
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(AppUiState.Error(rootError.localizedMessage ?: "Failed to load restaurant data"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppUiState.Loading
        )

    fun retry() {
        _retryTrigger.value += 1
    }

    fun lockSettings() {
        _isSettingsUnlocked.value = false
    }

    fun unlockSettings() {
        _isSettingsUnlocked.value = true
    }

    fun initializeAppLockIfNeeded(profile: RestaurantProfile?) {
        if (!appLockInitialized && profile != null) {
            appLockInitialized = true
            if (profile.effectiveAppLockEnabled && profile.setupCompleted) {
                _isAppLocked.value = true
            }
        }
    }

    fun onAppBackgrounded() {
        if (BackgroundLockGuard.suppressNextStopLock) {
            BackgroundLockGuard.suppressNextStopLock = false
            return
        }
        _isSettingsUnlocked.value = false
        val profile = (uiState.value as? AppUiState.Success)?.data?.profile
        if (profile?.effectiveAppLockEnabled == true && profile.setupCompleted) {
            _isAppLocked.value = true
        }
    }

    fun unlockApp() {
        _isAppLocked.value = false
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
            onDone(repository.patchProfile(mapOf("language" to language.name)))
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
                pendingBusinessDayEndMinutes = existing?.pendingBusinessDayEndMinutes ?: businessDayEndMinutes,
                pendingBusinessDayEffectiveDate = existing?.pendingBusinessDayEffectiveDate ?: "",
                setupCompleted = setupCompleted,
                settingsPinHash = settingsPinHash.ifBlank { existing?.settingsPinHash.orEmpty() },
                upiQrBase64 = existing?.upiQrBase64.orEmpty(),
                upiId = upiId,
                biometricEnabled = existing?.biometricEnabled ?: true,
                appLockEnabled = existing?.appLockEnabled ?: true
            )
            onResult(result)
        }
    }

    fun updateAccountDetails(ownerName: String, restaurantName: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(
                repository.patchProfile(
                    mapOf(
                        "ownerName" to ownerName.trim().take(60),
                        "restaurantName" to restaurantName.trim().take(80)
                    )
                )
            )
        }
    }

    fun updateSettingsPasscode(newPinHash: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.patchProfile(mapOf("settingsPinHash" to newPinHash)))
        }
    }

    fun updateSecurityPreferences(
        biometricEnabled: Boolean,
        appLockEnabled: Boolean,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(
                repository.patchProfile(
                    mapOf(
                        "biometricEnabled" to biometricEnabled,
                        "appLockEnabled" to appLockEnabled,
                        "appLockConfigured" to true
                    )
                )
            )
        }
    }

    fun scheduleBusinessDayEndTime(endMinutes: Long, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val tomorrow = BusinessDayUtils.nextCalendarDate()
            onResult(
                repository.patchProfile(
                    mapOf(
                        "pendingBusinessDayEndMinutes" to endMinutes.coerceIn(0L, 1439L),
                        "pendingBusinessDayEffectiveDate" to tomorrow
                    )
                )
            )
        }
    }

    fun updateUpiQr(qrBase64: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.patchProfile(mapOf("upiQrBase64" to qrBase64)))
        }
    }

    fun updateUpiId(upiId: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.patchProfile(mapOf("upiId" to upiId.trim().take(100))))
        }
    }

    fun verifyCloudSync(onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.verifyCloudSync())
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
                        upiQrBase64 = ""
                    )
                )
            } else {
                onResult(repository.patchProfile(mapOf("setupCompleted" to true)))
            }
        }
    }

    fun addCategory(name: String, nextSortOrder: Long, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.addCategory(name, nextSortOrder))
        }
    }

    fun renameCategory(categoryId: String, name: String, sortOrder: Long, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.updateCategory(categoryId, name, sortOrder))
        }
    }

    fun reorderCategories(orderedIds: List<String>, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(repository.reorderCategories(orderedIds))
        }
    }

    fun deleteCategory(categoryId: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.deleteCategory(categoryId))
        }
    }

    fun saveItem(
        itemId: String?,
        categoryId: String,
        name: String,
        pricePaise: Long,
        active: Boolean,
        photoBase64: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(repository.saveItem(itemId, categoryId, name, pricePaise, active, photoBase64))
        }
    }

    fun toggleItemActive(itemId: String, active: Boolean) {
        viewModelScope.launch {
            repository.toggleItemActive(itemId, active)
        }
    }

    fun archiveItem(itemId: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.archiveItem(itemId))
        }
    }

    fun saveTable(tableId: String?, name: String, totalSeats: Long, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.saveTable(tableId, name, totalSeats))
        }
    }

    fun deleteTable(tableId: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.deleteTable(tableId))
        }
    }

    fun placeOrder(
        snapshot: RestaurantSnapshot,
        orderType: OrderType,
        table: DiningTable?,
        peopleCount: Int,
        customerName: String,
        lines: List<OrderLine>,
        onSuccess: () -> Unit,
        onSeatConflict: (RestaurantOrder) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val bizDate = BusinessDayUtils.currentBusinessDate(snapshot.profile)
            val requestId = UUID.randomUUID().toString()
            val takeawayNum = if (orderType == OrderType.TAKEAWAY) {
                snapshot.nextTakeawayNumber(bizDate)
            } else {
                0L
            }
            val takeawayCode = if (orderType == OrderType.TAKEAWAY) {
                val base = "T-%03d".format(takeawayNum)
                val trimmed = customerName.trim()
                if (trimmed.isEmpty()) base else "$base $trimmed"
            } else {
                ""
            }
            val order = RestaurantOrder(
                id = requestId,
                requestId = requestId,
                orderType = orderType.name,
                status = OrderStatus.ORDERED.name,
                tableId = table?.id.orEmpty(),
                tableName = table?.name.orEmpty(),
                peopleCount = if (orderType == OrderType.DINE_IN) peopleCount.toLong() else 0L,
                takeawayCode = takeawayCode,
                takeawayNumber = takeawayNum,
                customerName = customerName.trim().take(30),
                businessDate = bizDate,
                lines = lines,
                totalPaise = lines.sumOf { it.lineTotalPaise }
            )
            val result = repository.createOrder(order, isOnline = isOnline.value)
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { err ->
                    if (err is SeatConflictException) {
                        _seatConflictOrder.value = order
                        onSeatConflict(order)
                    } else {
                        onError(err.localizedMessage ?: "Failed to save order")
                    }
                }
            )
        }
    }

    fun resolveConflictWithTable(
        pendingOrder: RestaurantOrder,
        newTable: DiningTable,
        onSuccess: () -> Unit,
        onSeatConflict: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val updatedOrder = pendingOrder.copy(
                tableId = newTable.id,
                tableName = newTable.name
            )
            val result = repository.createOrder(updatedOrder, isOnline = isOnline.value)
            result.fold(
                onSuccess = {
                    _seatConflictOrder.value = null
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
        }
    }

    fun updateOrderLines(orderId: String, lines: List<OrderLine>, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.updateOrderLines(orderId, lines))
        }
    }

    fun completePayment(
        order: RestaurantOrder,
        method: PaymentMethod,
        amountReceivedPaise: Long,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val paymentRequestId = UUID.randomUUID().toString()
            onResult(
                repository.completeOrderPayment(
                    order = order,
                    method = method,
                    amountReceivedPaise = amountReceivedPaise,
                    paymentRequestId = paymentRequestId,
                    isOnline = isOnline.value
                )
            )
        }
    }

    fun cancelOrder(order: RestaurantOrder, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.cancelOrder(order, isOnline = isOnline.value))
        }
    }

    fun deleteAllData(onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.deleteAllAccountData())
        }
    }

    fun computeAnalytics(orders: List<RestaurantOrder>, selectedDate: String): DailyAnalytics {
        return computeAnalyticsForRange(orders, selectedDate, selectedDate)
    }

    fun computeAnalyticsForRange(
        orders: List<RestaurantOrder>,
        startDate: String,
        endDate: String
    ): DailyAnalytics {
        val normStart = if (startDate <= endDate) startDate else endDate
        val normEnd = if (startDate <= endDate) endDate else startDate
        val isSingleDay = normStart == normEnd

        val completed = orders.filter { it.statusEnum == OrderStatus.COMPLETED }
        val rangeOrders = completed.filter { it.businessDate in normStart..normEnd }

        val chartDates = if (isSingleDay) {
            BusinessDayUtils.lastNDatesEndingAt(normEnd, 7)
        } else {
            BusinessDayUtils.datesBetween(normStart, normEnd, maxDays = 31)
        }
        val spanDays = if (isSingleDay) 1 else BusinessDayUtils.daysCountInclusive(normStart, normEnd)
        val prevEnd = BusinessDayUtils.shiftBusinessDate(normStart, -1)
        val prevStart = BusinessDayUtils.shiftBusinessDate(normStart, -spanDays)
        val prevOrders = completed.filter { it.businessDate in prevStart..prevEnd }

        val totalSales = rangeOrders.sumOf { it.totalPaise }
        val prevSales = prevOrders.sumOf { it.totalPaise }
        val count = rangeOrders.size
        val prevCount = prevOrders.size
        val guests = rangeOrders.filter { it.typeEnum == OrderType.DINE_IN }.sumOf { it.peopleCount.toInt() }
        val prevGuests = prevOrders.filter { it.typeEnum == OrderType.DINE_IN }.sumOf { it.peopleCount.toInt() }
        val avgBill = if (count > 0) totalSales / count else 0L
        val prevAvgBill = if (prevCount > 0) prevSales / prevCount else 0L

        val cashOrders = rangeOrders.filter { it.paymentEnum == PaymentMethod.CASH }
        val upiOrders = rangeOrders.filter { it.paymentEnum == PaymentMethod.UPI }
        val dineInOrders = rangeOrders.filter { it.typeEnum == OrderType.DINE_IN }
        val takeawayOrders = rangeOrders.filter { it.typeEnum == OrderType.TAKEAWAY }

        val byDate = completed.groupBy { it.businessDate }
        val chartBars = chartDates.map { d ->
            val list = byDate[d].orEmpty()
            DayBarStat(
                businessDate = d,
                label = BusinessDayUtils.formatShortDayLabel(d),
                totalSalesPaise = list.sumOf { it.totalPaise },
                ordersCount = list.size
            )
        }

        val catMap = linkedMapOf<String, Pair<Int, Long>>()
        val itemMap = linkedMapOf<String, Pair<Int, Long>>()
        for (ord in rangeOrders) {
            for (line in ord.lines) {
                val catKey = line.categoryName.ifBlank { "Other" }
                val prevCat = catMap[catKey] ?: (0 to 0L)
                catMap[catKey] = (prevCat.first + line.quantity.toInt()) to (prevCat.second + line.lineTotalPaise)

                val itemKey = line.itemName
                val prevItem = itemMap[itemKey] ?: (0 to 0L)
                itemMap[itemKey] = (prevItem.first + line.quantity.toInt()) to (prevItem.second + line.lineTotalPaise)
            }
        }

        val categoryStats = catMap.entries
            .map { CategorySalesStat(it.key, it.value.first, it.value.second) }
            .sortedByDescending { it.totalPaise }
        val itemStats = itemMap.entries
            .map { ItemSalesStat(it.key, it.value.first, it.value.second) }
            .sortedByDescending { it.totalPaise }

        return DailyAnalytics(
            businessDate = normEnd,
            totalSalesPaise = totalSales,
            previousSalesPaise = prevSales,
            ordersCompleted = count,
            previousOrdersCompleted = prevCount,
            guestsServed = guests,
            previousGuestsServed = prevGuests,
            averageBillPaise = avgBill,
            previousAverageBillPaise = prevAvgBill,
            cashSalesPaise = cashOrders.sumOf { it.totalPaise },
            cashOrdersCount = cashOrders.size,
            upiSalesPaise = upiOrders.sumOf { it.totalPaise },
            upiOrdersCount = upiOrders.size,
            dineInSalesPaise = dineInOrders.sumOf { it.totalPaise },
            dineInOrdersCount = dineInOrders.size,
            takeawaySalesPaise = takeawayOrders.sumOf { it.totalPaise },
            takeawayOrdersCount = takeawayOrders.size,
            last7Days = chartBars,
            categorySales = categoryStats,
            itemSales = itemStats
        )
    }
}
