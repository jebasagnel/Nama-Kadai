package com.example.data.repository

import com.example.data.firebase.ReplaySyncResult
import com.example.data.local.OrderRecordDao
import com.example.data.model.AppLanguage
import com.example.data.model.DietaryType
import com.example.data.model.DiningTable
import com.example.data.model.LinkedSeat
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.model.RestaurantProfile
import com.example.data.model.TableSeatAllocation
import com.example.data.model.UNASSIGNED_CATEGORY_ID
import com.example.data.model.buildCombinedTableName
import com.example.data.model.mergeSeatAllocations
import com.example.security.AuthEnvironmentGuard
import com.example.security.InputSanitizer
import com.example.security.NoOpPreviewAuditTracker
import com.example.security.PreviewAuditTracker
import com.example.util.BusinessDayUtils
import com.example.util.ImportMenuBatchItem
import com.example.util.MenuImportParser
import com.example.util.StoreBackupPlan
import com.example.util.StoreBackupRestoreResult
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * In-memory sandbox repository used ONLY when [AuthEnvironmentGuard.isCurrentBuildSandboxEnabled]
 * is compile-time `true` (`debug` AI Studio preview). Never touches live `/users/{uid}/orders`
 * or `sales` in Firestore, while recording audit events under `preview_audits/{sessionId}`.
 */
class PreviewSandboxRepository(
    private val sandboxUid: String = AuthEnvironmentGuard.PREVIEW_SANDBOX_UID,
    private val auditTracker: PreviewAuditTracker = NoOpPreviewAuditTracker,
    isAllowed: Boolean = AuthEnvironmentGuard.isCurrentBuildSandboxEnabled()
) : RestaurantDataSource {

    init {
        require(isAllowed) {
            "PreviewSandboxRepository cannot be constructed in release builds."
        }
    }

    private val mutex = Mutex()
    private val _backgroundSyncErrors = MutableSharedFlow<String>(extraBufferCapacity = 4)
    override val backgroundSyncErrors: SharedFlow<String> = _backgroundSyncErrors.asSharedFlow()

    private val profileFlow = MutableStateFlow(seedProfile(sandboxUid))
    private val categoriesFlow = MutableStateFlow(seedCategories())
    private val itemsFlow = MutableStateFlow(seedItems())
    private val tablesFlow = MutableStateFlow(seedTables())
    private val ordersFlow = MutableStateFlow(seedOrders())

    override fun currentUserEmail(): String = AuthEnvironmentGuard.PREVIEW_SANDBOX_EMAIL

    override fun observeProfile(userId: String): Flow<ObservedProfile> =
        profileFlow.map { profile ->
            ObservedProfile(
                profile = profile,
                isFromCache = false,
                hasPendingWrites = false
            )
        }

    override fun observeCategories(userId: String): Flow<ObservedCollection<MenuCategory>> =
        categoriesFlow.map { list ->
            ObservedCollection(items = list.sortedBy { it.sortOrder }, hasPendingWrites = false)
        }

    override fun observeItems(userId: String): Flow<ObservedCollection<MenuItem>> =
        itemsFlow.map { list ->
            ObservedCollection(
                items = list.filter { !it.archived }.sortedBy { it.name.lowercase() },
                hasPendingWrites = false
            )
        }

    override fun observeTables(userId: String): Flow<ObservedCollection<DiningTable>> =
        tablesFlow.map { list ->
            ObservedCollection(items = list.sortedBy { it.name.lowercase() }, hasPendingWrites = false)
        }

    override fun observeOrders(userId: String): Flow<ObservedCollection<RestaurantOrder>> =
        ordersFlow.map { list ->
            ObservedCollection(
                items = list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) },
                hasPendingWrites = false
            )
        }

    override suspend fun flushPendingWrites(timeoutMs: Long): Result<Unit> = Result.success(Unit)

    override fun isPermissionDeniedError(error: Throwable?): Boolean = false

    override fun emitBackgroundSyncNotice(message: String) {
        if (message.isNotBlank()) _backgroundSyncErrors.tryEmit(message)
    }

    override suspend fun initializeOrUpdateProfile(
        ownerName: String,
        restaurantName: String,
        mobileNumber: String,
        language: AppLanguage,
        businessDayEndMinutes: Long,
        pendingBusinessDayEndMinutes: Long,
        pendingBusinessDayEffectiveDate: String,
        setupCompleted: Boolean,
        settingsPinHash: String,
        upiQrBase64: String,
        upiId: String,
        biometricEnabled: Boolean,
        isOnline: Boolean
    ): Result<Unit> = mutex.withLock {
        val nowTs = Timestamp.now()
        val prev = profileFlow.value
        profileFlow.value = (prev ?: RestaurantProfile(userId = sandboxUid, createdAt = nowTs)).copy(
            id = sandboxUid,
            userId = sandboxUid,
            ownerName = InputSanitizer.sanitizeText(ownerName, 60).ifEmpty { "Owner" },
            restaurantName = InputSanitizer.sanitizeText(restaurantName, 80),
            mobileNumber = InputSanitizer.sanitizeText(mobileNumber, 20),
            language = language.name,
            businessDayEndMinutes = businessDayEndMinutes.coerceIn(0L, 1439L),
            pendingBusinessDayEndMinutes = pendingBusinessDayEndMinutes.coerceIn(0L, 1439L),
            pendingBusinessDayEffectiveDate = InputSanitizer.sanitizeText(pendingBusinessDayEffectiveDate, 16),
            setupCompleted = setupCompleted,
            settingsPinHash = settingsPinHash,
            upiQrBase64 = upiQrBase64,
            upiId = InputSanitizer.sanitizeText(upiId, 100),
            biometricEnabled = biometricEnabled,
            updatedAt = nowTs
        )
        auditTracker.recordAction("PREVIEW_PROFILE_SAVE", "setupCompleted=$setupCompleted")
        Result.success(Unit)
    }

    override suspend fun refreshAuthSession(forceTokenRefresh: Boolean): Result<Unit> = Result.success(Unit)

    override suspend fun verifyCloudSync(): Result<Unit> {
        auditTracker.recordAction("PREVIEW_VERIFY_SYNC")
        return Result.success(Unit)
    }

    override suspend fun patchProfile(updates: Map<String, Any>, isOnline: Boolean): Result<Unit> = mutex.withLock {
        val prev = profileFlow.value ?: seedProfile(sandboxUid)!!
        val nowTs = Timestamp.now()
        val next = prev.copy(
            ownerName = (updates["ownerName"] as? String)?.let { InputSanitizer.sanitizeText(it, 60) } ?: prev.ownerName,
            restaurantName = (updates["restaurantName"] as? String)?.let { InputSanitizer.sanitizeText(it, 80) } ?: prev.restaurantName,
            language = (updates["language"] as? String) ?: prev.language,
            businessDayEndMinutes = (updates["businessDayEndMinutes"] as? Number)?.toLong()?.coerceIn(0L, 1439L) ?: prev.businessDayEndMinutes,
            pendingBusinessDayEndMinutes = (updates["pendingBusinessDayEndMinutes"] as? Number)?.toLong()?.coerceIn(0L, 1439L) ?: prev.pendingBusinessDayEndMinutes,
            pendingBusinessDayEffectiveDate = (updates["pendingBusinessDayEffectiveDate"] as? String)?.let { InputSanitizer.sanitizeText(it, 16) } ?: prev.pendingBusinessDayEffectiveDate,
            setupCompleted = (updates["setupCompleted"] as? Boolean) ?: prev.setupCompleted,
            settingsPinHash = (updates["settingsPinHash"] as? String) ?: prev.settingsPinHash,
            upiQrBase64 = (updates["upiQrBase64"] as? String) ?: prev.upiQrBase64,
            upiId = (updates["upiId"] as? String)?.let { InputSanitizer.sanitizeText(it, 100) } ?: prev.upiId,
            biometricEnabled = (updates["biometricEnabled"] as? Boolean) ?: prev.biometricEnabled,
            updatedAt = nowTs
        )
        profileFlow.value = next
        auditTracker.recordAction("PREVIEW_PROFILE_PATCH", updates.keys.joinToString(","))
        Result.success(Unit)
    }

    override suspend fun addCategory(name: String, sortOrder: Long, isOnline: Boolean): Result<String> = mutex.withLock {
        val cleanName = InputSanitizer.sanitizeText(name, 40)
        if (cleanName.isEmpty()) return@withLock Result.failure(IllegalArgumentException("Category name required"))
        val id = "cat_${UUID.randomUUID().toString().take(8)}"
        val nowTs = Timestamp.now()
        categoriesFlow.value = categoriesFlow.value + MenuCategory(
            id = id,
            name = cleanName,
            sortOrder = sortOrder.coerceIn(0L, 10_000L),
            createdAt = nowTs,
            updatedAt = nowTs
        )
        auditTracker.recordAction("PREVIEW_ADD_CATEGORY", cleanName)
        Result.success(id)
    }

    override suspend fun updateCategory(categoryId: String, name: String, sortOrder: Long, isOnline: Boolean): Result<Unit> = mutex.withLock {
        val cleanName = InputSanitizer.sanitizeText(name, 40)
        if (cleanName.isEmpty()) return@withLock Result.failure(IllegalArgumentException("Category name required"))
        val nowTs = Timestamp.now()
        categoriesFlow.value = categoriesFlow.value.map { cat ->
            if (cat.id == categoryId) cat.copy(name = cleanName, sortOrder = sortOrder.coerceIn(0L, 10_000L), updatedAt = nowTs)
            else cat
        }
        auditTracker.recordAction("PREVIEW_UPDATE_CATEGORY", categoryId)
        Result.success(Unit)
    }

    override suspend fun saveCategoryWithAssignments(
        categoryId: String,
        name: String,
        sortOrder: Long,
        itemIdsToAssign: List<String>,
        itemIdsToUnassign: List<String>,
        isOnline: Boolean
    ): Result<Unit> = mutex.withLock {
        val cleanName = InputSanitizer.sanitizeText(name, 40)
        if (cleanName.isEmpty()) return@withLock Result.failure(IllegalArgumentException("Category name required"))
        val nowTs = Timestamp.now()
        categoriesFlow.value = categoriesFlow.value.map { cat ->
            if (cat.id == categoryId) cat.copy(name = cleanName, sortOrder = sortOrder.coerceIn(0L, 10_000L), updatedAt = nowTs)
            else cat
        }
        val assignSet = itemIdsToAssign.toHashSet()
        val unassignSet = itemIdsToUnassign.toHashSet() - assignSet
        itemsFlow.value = itemsFlow.value.map { item ->
            when (item.id) {
                in assignSet -> item.copy(categoryId = categoryId, updatedAt = nowTs)
                in unassignSet -> item.copy(categoryId = UNASSIGNED_CATEGORY_ID, updatedAt = nowTs)
                else -> item
            }
        }
        auditTracker.recordAction("PREVIEW_SAVE_CATEGORY_ASSIGN", categoryId)
        Result.success(Unit)
    }

    override suspend fun reorderCategories(orderedCategoryIds: List<String>, isOnline: Boolean): Result<Unit> = mutex.withLock {
        val rank = orderedCategoryIds.withIndex().associate { it.value to it.index.toLong() }
        val nowTs = Timestamp.now()
        categoriesFlow.value = categoriesFlow.value.map { cat ->
            rank[cat.id]?.let { cat.copy(sortOrder = it, updatedAt = nowTs) } ?: cat
        }
        auditTracker.recordAction("PREVIEW_REORDER_CATEGORIES")
        Result.success(Unit)
    }

    override suspend fun deleteCategory(categoryId: String, isOnline: Boolean): Result<Unit> = mutex.withLock {
        categoriesFlow.value = categoriesFlow.value.filterNot { it.id == categoryId }
        auditTracker.recordAction("PREVIEW_DELETE_CATEGORY", categoryId)
        Result.success(Unit)
    }

    override suspend fun saveItem(
        itemId: String?,
        categoryId: String,
        name: String,
        pricePaise: Long,
        active: Boolean,
        photoBase64: String,
        isOnline: Boolean
    ): Result<String> = mutex.withLock {
        val cleanName = InputSanitizer.sanitizeText(name, 60)
        if (cleanName.isEmpty()) return@withLock Result.failure(IllegalArgumentException("Item name required"))
        val nowTs = Timestamp.now()
        val id = itemId?.takeIf { it.isNotBlank() } ?: "item_${UUID.randomUUID().toString().take(8)}"
        val existingIdx = itemsFlow.value.indexOfFirst { it.id == id }
        val safePrice = pricePaise.coerceIn(1L, 9_999_999L)
        if (existingIdx >= 0) {
            itemsFlow.value = itemsFlow.value.map { item ->
                if (item.id == id) {
                    item.copy(
                        categoryId = categoryId,
                        name = cleanName,
                        pricePaise = safePrice,
                        active = active,
                        archived = false,
                        photoBase64 = photoBase64,
                        updatedAt = nowTs
                    )
                } else {
                    item
                }
            }
        } else {
            itemsFlow.value = itemsFlow.value + MenuItem(
                id = id,
                categoryId = categoryId,
                name = cleanName,
                pricePaise = safePrice,
                active = active,
                archived = false,
                photoBase64 = photoBase64,
                createdAt = nowTs,
                updatedAt = nowTs
            )
        }
        auditTracker.recordAction("PREVIEW_SAVE_ITEM", cleanName)
        Result.success(id)
    }

    override suspend fun toggleItemActive(itemId: String, active: Boolean, isOnline: Boolean): Result<Unit> = mutex.withLock {
        val nowTs = Timestamp.now()
        itemsFlow.value = itemsFlow.value.map {
            if (it.id == itemId) it.copy(active = active, updatedAt = nowTs) else it
        }
        auditTracker.recordAction("PREVIEW_TOGGLE_ITEM", "$itemId=$active")
        Result.success(Unit)
    }

    override suspend fun archiveItem(itemId: String, isOnline: Boolean): Result<Unit> = mutex.withLock {
        val nowTs = Timestamp.now()
        itemsFlow.value = itemsFlow.value.map {
            if (it.id == itemId) it.copy(archived = true, active = false, updatedAt = nowTs) else it
        }
        auditTracker.recordAction("PREVIEW_ARCHIVE_ITEM", itemId)
        Result.success(Unit)
    }

    override suspend fun importMenuCatalogBatch(
        items: List<ImportMenuBatchItem>,
        isOnline: Boolean
    ): Result<List<Pair<String, DietaryType>>> = mutex.withLock {
        val nowTs = Timestamp.now()
        val addedItems = ArrayList<MenuItem>()
        val resultPairs = ArrayList<Pair<String, DietaryType>>()
        items.forEach { entry ->
            val cleanName = MenuImportParser.sanitizeMenuItemName(entry.name)
            if (cleanName.isNotEmpty()) {
                val id = "item_${UUID.randomUUID().toString().take(8)}"
                addedItems.add(
                    MenuItem(
                        id = id,
                        categoryId = UNASSIGNED_CATEGORY_ID,
                        name = cleanName,
                        pricePaise = entry.pricePaise.coerceIn(1L, 9_999_999L),
                        active = true,
                        archived = false,
                        createdAt = nowTs,
                        updatedAt = nowTs
                    )
                )
                resultPairs.add(id to entry.dietaryType)
            }
        }
        itemsFlow.value = itemsFlow.value + addedItems
        auditTracker.recordAction("PREVIEW_IMPORT_MENU", "count=${addedItems.size}")
        Result.success(resultPairs)
    }

    override suspend fun bulkMoveItemsCategory(
        itemIds: List<String>,
        targetCategoryId: String,
        isOnline: Boolean
    ): Result<Int> = mutex.withLock {
        val set = itemIds.toHashSet()
        val nowTs = Timestamp.now()
        var moved = 0
        itemsFlow.value = itemsFlow.value.map { item ->
            if (item.id in set) {
                moved++
                item.copy(categoryId = targetCategoryId, updatedAt = nowTs)
            } else {
                item
            }
        }
        auditTracker.recordAction("PREVIEW_BULK_MOVE", "moved=$moved")
        Result.success(moved)
    }

    override suspend fun saveTable(tableId: String?, name: String, totalSeats: Long, isOnline: Boolean): Result<Unit> = mutex.withLock {
        val cleanName = InputSanitizer.sanitizeText(name, 20)
        if (cleanName.isEmpty()) return@withLock Result.failure(IllegalArgumentException("Table name required"))
        val nowTs = Timestamp.now()
        val id = tableId?.takeIf { it.isNotBlank() } ?: "table_${UUID.randomUUID().toString().take(8)}"
        val existingIdx = tablesFlow.value.indexOfFirst { it.id == id }
        val seats = totalSeats.coerceIn(1L, 20L)
        if (existingIdx >= 0) {
            tablesFlow.value = tablesFlow.value.map { table ->
                if (table.id == id) {
                    table.copy(
                        name = cleanName,
                        totalSeats = seats,
                        occupiedSeats = table.occupiedSeats.coerceAtMost(seats),
                        updatedAt = nowTs
                    )
                } else {
                    table
                }
            }
        } else {
            tablesFlow.value = tablesFlow.value + DiningTable(
                id = id,
                name = cleanName,
                totalSeats = seats,
                occupiedSeats = 0L,
                createdAt = nowTs,
                updatedAt = nowTs
            )
        }
        auditTracker.recordAction("PREVIEW_SAVE_TABLE", cleanName)
        Result.success(Unit)
    }

    override suspend fun deleteTable(tableId: String, isOnline: Boolean): Result<Unit> = mutex.withLock {
        tablesFlow.value = tablesFlow.value.filterNot { it.id == tableId }
        auditTracker.recordAction("PREVIEW_DELETE_TABLE", tableId)
        Result.success(Unit)
    }

    override suspend fun createOrder(
        order: RestaurantOrder,
        isOnline: Boolean,
        allowZeroTotal: Boolean
    ): Result<Unit> = mutex.withLock {
        val nowTs = Timestamp.now()
        val boundedLines = order.lines.take(100)
        if (boundedLines.isEmpty()) {
            return@withLock Result.failure(IllegalArgumentException("Order must contain at least one item"))
        }
        if (ordersFlow.value.any { it.id == order.requestId }) {
            return@withLock Result.success(Unit)
        }
        val allocations = if (order.typeEnum == OrderType.DINE_IN) order.effectiveAllocations() else emptyList()
        if (allocations.isNotEmpty()) {
            val tableById = tablesFlow.value.associateBy { it.id }
            for (alloc in allocations) {
                val tbl = tableById[alloc.tableId]
                if (tbl != null && tbl.freeSeats < alloc.seatsCount) {
                    return@withLock Result.failure(SeatConflictException())
                }
            }
            val deltaMap = allocations.associate { it.tableId to it.seatsCount }
            tablesFlow.value = tablesFlow.value.map { tbl ->
                val add = deltaMap[tbl.id] ?: 0L
                if (add > 0L) tbl.copy(occupiedSeats = tbl.occupiedSeats + add, updatedAt = nowTs) else tbl
            }
        }
        val storedOrder = order.copy(
            id = order.requestId,
            status = OrderStatus.ORDERED.name,
            lines = boundedLines,
            createdAt = order.createdAt ?: nowTs,
            updatedAt = nowTs
        )
        ordersFlow.value = listOf(storedOrder) + ordersFlow.value
        auditTracker.recordAction("PREVIEW_CREATE_ORDER", "${order.orderType}:${order.requestId.take(12)}")
        Result.success(Unit)
    }

    override suspend fun updateOrderLines(orderId: String, lines: List<OrderLine>, isOnline: Boolean): Result<Unit> = mutex.withLock {
        val nowTs = Timestamp.now()
        val boundedLines = lines.take(100)
        val safeTotal = boundedLines.sumOf { it.lineTotalPaise }.coerceIn(0L, 99_999_999L)
        ordersFlow.value = ordersFlow.value.map { ord ->
            if (ord.id == orderId) ord.copy(lines = boundedLines, totalPaise = safeTotal, updatedAt = nowTs) else ord
        }
        auditTracker.recordAction("PREVIEW_UPDATE_ORDER_LINES", orderId.take(12))
        Result.success(Unit)
    }

    override suspend fun updateOrderTotalBeforePayment(
        orderId: String,
        lines: List<OrderLine>,
        updatedTotalPaise: Long,
        isOnline: Boolean
    ): Result<Unit> = mutex.withLock {
        val nowTs = Timestamp.now()
        val boundedLines = lines.take(100)
        ordersFlow.value = ordersFlow.value.map { ord ->
            if (ord.id == orderId) {
                ord.copy(
                    lines = boundedLines,
                    totalPaise = updatedTotalPaise.coerceIn(0L, 99_999_999L),
                    updatedAt = nowTs
                )
            } else {
                ord
            }
        }
        auditTracker.recordAction("PREVIEW_ADJUST_ORDER_TOTAL", orderId.take(12))
        Result.success(Unit)
    }

    override suspend fun mergeSeatsIntoOrder(
        order: RestaurantOrder,
        additions: List<TableSeatAllocation>,
        isOnline: Boolean
    ): Result<Unit> = mutex.withLock {
        val cleanAdditions = mergeSeatAllocations(additions)
        if (cleanAdditions.isEmpty() || order.typeEnum != OrderType.DINE_IN) return@withLock Result.success(Unit)
        val nowTs = Timestamp.now()
        val tableById = tablesFlow.value.associateBy { it.id }
        for (alloc in cleanAdditions) {
            val tbl = tableById[alloc.tableId]
            if (tbl != null && tbl.freeSeats < alloc.seatsCount) {
                return@withLock Result.failure(SeatConflictException())
            }
        }
        val addByTable = cleanAdditions.associate { it.tableId to it.seatsCount }
        tablesFlow.value = tablesFlow.value.map { tbl ->
            val add = addByTable[tbl.id] ?: 0L
            if (add > 0L) tbl.copy(occupiedSeats = tbl.occupiedSeats + add, updatedAt = nowTs) else tbl
        }
        val mergedAllocations = mergeSeatAllocations(order.effectiveAllocations() + cleanAdditions)
        ordersFlow.value = ordersFlow.value.map { ord ->
            if (ord.id == order.id) {
                ord.copy(
                    tableId = mergedAllocations.firstOrNull()?.tableId ?: ord.tableId,
                    tableName = buildCombinedTableName(mergedAllocations).ifBlank { ord.tableName },
                    peopleCount = mergedAllocations.sumOf { it.seatsCount },
                    seatAllocations = mergedAllocations,
                    updatedAt = nowTs
                )
            } else {
                ord
            }
        }
        auditTracker.recordAction("PREVIEW_MERGE_SEATS", order.id.take(12))
        Result.success(Unit)
    }

    override suspend fun updateLinkedSeats(
        order: RestaurantOrder,
        newLinkedSeats: List<LinkedSeat>,
        isOnline: Boolean
    ): Result<Unit> = mutex.withLock {
        val nowTs = Timestamp.now()
        val cleanNewLinked = newLinkedSeats
            .filter { it.tableId.isNotBlank() && it.chairId.isNotBlank() && it.tableId != order.tableId }
            .distinctBy { it.chairId }
        val primaryName = order.primaryTableNameOnly().ifBlank { order.tableName }
        val primaryAlloc = TableSeatAllocation(
            tableId = order.tableId,
            tableName = primaryName,
            seatsCount = order.primarySeatsCount()
        )
        val linkedAllocs = cleanNewLinked
            .groupBy { it.tableId }
            .map { (tid, seats) ->
                TableSeatAllocation(tid, seats.first().tableName, seats.size.toLong())
            }
        val newPerTableList = mergeSeatAllocations(listOf(primaryAlloc) + linkedAllocs)
        val oldCounts = order.effectiveAllocations().groupBy { it.tableId }.mapValues { (_, l) -> l.sumOf { it.seatsCount } }
        val newCounts = newPerTableList.groupBy { it.tableId }.mapValues { (_, l) -> l.sumOf { it.seatsCount } }
        val deltaByTable = (oldCounts.keys + newCounts.keys).associateWith { tid ->
            (newCounts[tid] ?: 0L) - (oldCounts[tid] ?: 0L)
        }
        tablesFlow.value = tablesFlow.value.map { tbl ->
            val delta = deltaByTable[tbl.id] ?: 0L
            if (delta != 0L) {
                tbl.copy(occupiedSeats = (tbl.occupiedSeats + delta).coerceIn(0L, tbl.totalSeats), updatedAt = nowTs)
            } else {
                tbl
            }
        }
        ordersFlow.value = ordersFlow.value.map { ord ->
            if (ord.id == order.id) {
                ord.copy(
                    tableName = primaryName,
                    peopleCount = newPerTableList.sumOf { it.seatsCount },
                    seatAllocations = if (newPerTableList.size > 1) newPerTableList else emptyList(),
                    linkedSeats = cleanNewLinked,
                    updatedAt = nowTs
                )
            } else {
                ord
            }
        }
        auditTracker.recordAction("PREVIEW_UPDATE_LINKED_SEATS", order.id.take(12))
        Result.success(Unit)
    }

    override suspend fun completeOrderPayment(
        order: RestaurantOrder,
        method: PaymentMethod,
        amountReceivedPaise: Long,
        paymentRequestId: String,
        isOnline: Boolean,
        cashAmount: Double?,
        upiAmount: Double?
    ): Result<Unit> = mutex.withLock {
        val nowTs = Timestamp.now()
        val existing = ordersFlow.value.firstOrNull { it.id == order.id } ?: order
        val allocations = if (existing.typeEnum == OrderType.DINE_IN) existing.effectiveAllocations() else emptyList()
        if (allocations.isNotEmpty()) {
            val releaseMap = allocations.groupBy { it.tableId }.mapValues { (_, list) -> list.sumOf { it.seatsCount } }
            tablesFlow.value = tablesFlow.value.map { tbl ->
                val dec = releaseMap[tbl.id] ?: 0L
                if (dec > 0L) tbl.copy(occupiedSeats = (tbl.occupiedSeats - dec).coerceAtLeast(0L), updatedAt = nowTs)
                else tbl
            }
        }
        val safeTotalRupees = existing.totalPaise.coerceIn(0L, 99_999_999L) / 100.0
        val resolvedCash = cashAmount ?: if (method == PaymentMethod.CASH) safeTotalRupees else 0.0
        val resolvedUpi = upiAmount ?: if (method == PaymentMethod.UPI) safeTotalRupees else 0.0
        ordersFlow.value = ordersFlow.value.map { ord ->
            if (ord.id == order.id) {
                ord.copy(
                    status = OrderStatus.COMPLETED.name,
                    paymentMethod = method.wireValue,
                    cashAmount = resolvedCash,
                    upiAmount = resolvedUpi,
                    amountReceivedPaise = amountReceivedPaise.coerceIn(0L, 99_999_999L),
                    paymentRequestId = paymentRequestId,
                    collected = true,
                    paidAt = nowTs,
                    updatedAt = nowTs
                )
            } else {
                ord
            }
        }
        auditTracker.recordAction("PREVIEW_COMPLETE_PAYMENT", "${method.wireValue}:${order.id.take(12)}")
        Result.success(Unit)
    }

    override suspend fun cancelOrder(order: RestaurantOrder, isOnline: Boolean): Result<Unit> = mutex.withLock {
        val nowTs = Timestamp.now()
        val existing = ordersFlow.value.firstOrNull { it.id == order.id } ?: order
        val allocations = if (existing.typeEnum == OrderType.DINE_IN) existing.effectiveAllocations() else emptyList()
        if (allocations.isNotEmpty()) {
            val releaseMap = allocations.groupBy { it.tableId }.mapValues { (_, list) -> list.sumOf { it.seatsCount } }
            tablesFlow.value = tablesFlow.value.map { tbl ->
                val dec = releaseMap[tbl.id] ?: 0L
                if (dec > 0L) tbl.copy(occupiedSeats = (tbl.occupiedSeats - dec).coerceAtLeast(0L), updatedAt = nowTs)
                else tbl
            }
        }
        ordersFlow.value = ordersFlow.value.map { ord ->
            if (ord.id == order.id) ord.copy(status = OrderStatus.CANCELLED.name, updatedAt = nowTs) else ord
        }
        auditTracker.recordAction("PREVIEW_CANCEL_ORDER", order.id.take(12))
        Result.success(Unit)
    }

    override suspend fun deleteAllAccountData(): Result<Unit> = mutex.withLock {
        categoriesFlow.value = seedCategories()
        itemsFlow.value = seedItems()
        tablesFlow.value = seedTables()
        ordersFlow.value = seedOrders()
        profileFlow.value = seedProfile(sandboxUid)
        auditTracker.recordAction("PREVIEW_RESET_SANDBOX_DATA")
        Result.success(Unit)
    }

    override suspend fun restoreStoreBackup(plan: StoreBackupPlan, isOnline: Boolean): Result<StoreBackupRestoreResult> = mutex.withLock {
        categoriesFlow.value = categoriesFlow.value + plan.categoriesToCreate
        itemsFlow.value = itemsFlow.value + plan.itemsToCreate
        tablesFlow.value = tablesFlow.value + plan.tablesToCreate
        ordersFlow.value = plan.ordersToCreate + ordersFlow.value
        auditTracker.recordAction("PREVIEW_RESTORE_BACKUP", "orders=${plan.ordersToCreate.size}")
        Result.success(
            StoreBackupRestoreResult(
                categoriesRestored = plan.categoriesToCreate.size,
                itemsRestored = plan.itemsToCreate.size,
                tablesRestored = plan.tablesToCreate.size,
                combosRestored = plan.combosToAdd.size,
                dietaryTagsRestored = plan.dietaryTagsToAdd.size,
                ordersRestored = plan.ordersToCreate.size
            )
        )
    }

    override suspend fun confirmOrderSyncedOnServer(orderId: String): Boolean = true

    override suspend fun replayPendingOrders(
        orderRecordDao: OrderRecordDao,
        batchSize: Int,
        targetOrderId: String?,
        expectedUid: String?
    ): ReplaySyncResult = ReplaySyncResult(
        attemptedCount = 0,
        syncedCount = 0,
        transientFailureCount = 0,
        remainingPendingCount = 0
    )

    companion object {
        private fun seedProfile(uid: String): RestaurantProfile? {
            val nowTs = Timestamp.now()
            return RestaurantProfile(
                id = uid,
                userId = uid,
                ownerName = AuthEnvironmentGuard.PREVIEW_SANDBOX_DISPLAY_NAME,
                restaurantName = "Mylapore Tiffin (Preview)",
                mobileNumber = "9840012345",
                language = AppLanguage.ENGLISH.name,
                businessDayEndMinutes = 0L,
                pendingBusinessDayEndMinutes = 0L,
                pendingBusinessDayEffectiveDate = "",
                setupCompleted = true,
                settingsPinHash = "",
                upiQrBase64 = "",
                upiId = "kadaiorder@okaxis",
                biometricEnabled = false,
                createdAt = nowTs,
                updatedAt = nowTs
            )
        }

        private fun seedCategories(): List<MenuCategory> {
            val nowTs = Timestamp.now()
            return listOf(
                MenuCategory(id = "cat_tiffin", name = "Tiffin", sortOrder = 0L, createdAt = nowTs, updatedAt = nowTs),
                MenuCategory(id = "cat_beverages", name = "Beverages", sortOrder = 1L, createdAt = nowTs, updatedAt = nowTs),
                MenuCategory(id = "cat_meals", name = "Meals", sortOrder = 2L, createdAt = nowTs, updatedAt = nowTs),
                MenuCategory(id = "cat_snacks", name = "Snacks", sortOrder = 3L, createdAt = nowTs, updatedAt = nowTs)
            )
        }

        private fun seedItems(): List<MenuItem> {
            val nowTs = Timestamp.now()
            return listOf(
                MenuItem(id = "item_dosa", categoryId = "cat_tiffin", name = "Ghee Masala Dosa", pricePaise = 9500L, active = true, dietaryType = DietaryType.VEG.wireValue, createdAt = nowTs, updatedAt = nowTs),
                MenuItem(id = "item_idli", categoryId = "cat_tiffin", name = "Idli (2 pcs)", pricePaise = 4500L, active = true, dietaryType = DietaryType.VEG.wireValue, createdAt = nowTs, updatedAt = nowTs),
                MenuItem(id = "item_pongal", categoryId = "cat_tiffin", name = "Ven Pongal", pricePaise = 7500L, active = true, dietaryType = DietaryType.VEG.wireValue, createdAt = nowTs, updatedAt = nowTs),
                MenuItem(id = "item_coffee", categoryId = "cat_beverages", name = "Filter Coffee", pricePaise = 3000L, active = true, dietaryType = DietaryType.VEG.wireValue, createdAt = nowTs, updatedAt = nowTs),
                MenuItem(id = "item_tea", categoryId = "cat_beverages", name = "Masala Chai", pricePaise = 2500L, active = true, dietaryType = DietaryType.VEG.wireValue, createdAt = nowTs, updatedAt = nowTs),
                MenuItem(id = "item_meals", categoryId = "cat_meals", name = "Mini South Meals", pricePaise = 14000L, active = true, dietaryType = DietaryType.VEG.wireValue, createdAt = nowTs, updatedAt = nowTs),
                MenuItem(id = "item_biryani", categoryId = "cat_meals", name = "Chicken 65 Biryani", pricePaise = 22000L, active = true, dietaryType = DietaryType.NON_VEG.wireValue, createdAt = nowTs, updatedAt = nowTs),
                MenuItem(id = "item_vada", categoryId = "cat_snacks", name = "Medu Vada", pricePaise = 3000L, active = true, dietaryType = DietaryType.VEG.wireValue, createdAt = nowTs, updatedAt = nowTs)
            )
        }

        private fun seedTables(): List<DiningTable> {
            val nowTs = Timestamp.now()
            return listOf(
                DiningTable(id = "table_1", name = "Table 1", totalSeats = 4L, occupiedSeats = 2L, createdAt = nowTs, updatedAt = nowTs),
                DiningTable(id = "table_2", name = "Table 2", totalSeats = 4L, occupiedSeats = 0L, createdAt = nowTs, updatedAt = nowTs),
                DiningTable(id = "table_3", name = "Table 3", totalSeats = 6L, occupiedSeats = 0L, createdAt = nowTs, updatedAt = nowTs),
                DiningTable(id = "table_4", name = "Table 4", totalSeats = 2L, occupiedSeats = 0L, createdAt = nowTs, updatedAt = nowTs)
            )
        }

        private fun seedOrders(): List<RestaurantOrder> {
            val nowMs = System.currentTimeMillis()
            val todayBiz = BusinessDayUtils.computeBusinessDate(nowMs, 0)
            val tOpen = Timestamp(nowMs / 1000L - 420L, 0)
            val tPaid1 = Timestamp(nowMs / 1000L - 3600L, 0)
            val tPaid2 = Timestamp(nowMs / 1000L - 2200L, 0)
            val tPaid3 = Timestamp(nowMs / 1000L - 1100L, 0)
            return listOf(
                RestaurantOrder(
                    id = "preview_open_t1",
                    requestId = "preview_open_t1",
                    orderType = OrderType.DINE_IN.name,
                    status = OrderStatus.ORDERED.name,
                    tableId = "table_1",
                    tableName = "Table 1",
                    peopleCount = 2L,
                    takeawayCode = "D-001",
                    takeawayNumber = 1L,
                    businessDate = todayBiz,
                    lines = listOf(
                        OrderLine("item_dosa", "Ghee Masala Dosa", "cat_tiffin", "Tiffin", 9500L, 2L),
                        OrderLine("item_coffee", "Filter Coffee", "cat_beverages", "Beverages", 3000L, 2L)
                    ),
                    totalPaise = 25000L,
                    createdAt = tOpen,
                    updatedAt = tOpen
                ),
                RestaurantOrder(
                    id = "preview_open_takeaway",
                    requestId = "preview_open_takeaway",
                    orderType = OrderType.TAKEAWAY.name,
                    status = OrderStatus.ORDERED.name,
                    takeawayCode = "T-003 Karthik",
                    takeawayNumber = 3L,
                    customerName = "Karthik",
                    businessDate = todayBiz,
                    lines = listOf(
                        OrderLine("item_meals", "Mini South Meals", "cat_meals", "Meals", 14000L, 1L),
                        OrderLine("item_vada", "Medu Vada", "cat_snacks", "Snacks", 3000L, 2L)
                    ),
                    totalPaise = 20000L,
                    createdAt = tOpen,
                    updatedAt = tOpen
                ),
                RestaurantOrder(
                    id = "preview_paid_1",
                    requestId = "preview_paid_1",
                    orderType = OrderType.TAKEAWAY.name,
                    status = OrderStatus.COMPLETED.name,
                    takeawayCode = "T-001",
                    takeawayNumber = 1L,
                    businessDate = todayBiz,
                    lines = listOf(
                        OrderLine("item_idli", "Idli (2 pcs)", "cat_tiffin", "Tiffin", 4500L, 2L),
                        OrderLine("item_coffee", "Filter Coffee", "cat_beverages", "Beverages", 3000L, 2L)
                    ),
                    totalPaise = 15000L,
                    paymentMethod = PaymentMethod.UPI.wireValue,
                    upiAmount = 150.0,
                    amountReceivedPaise = 15000L,
                    paymentRequestId = "pay_prev_1",
                    collected = true,
                    paidAt = tPaid1,
                    createdAt = tPaid1,
                    updatedAt = tPaid1
                ),
                RestaurantOrder(
                    id = "preview_paid_2",
                    requestId = "preview_paid_2",
                    orderType = OrderType.DINE_IN.name,
                    status = OrderStatus.COMPLETED.name,
                    tableId = "table_2",
                    tableName = "Table 2",
                    peopleCount = 3L,
                    takeawayCode = "D-002",
                    takeawayNumber = 2L,
                    businessDate = todayBiz,
                    lines = listOf(
                        OrderLine("item_biryani", "Chicken 65 Biryani", "cat_meals", "Meals", 22000L, 2L),
                        OrderLine("item_tea", "Masala Chai", "cat_beverages", "Beverages", 2500L, 2L)
                    ),
                    totalPaise = 49000L,
                    paymentMethod = PaymentMethod.CASH.wireValue,
                    cashAmount = 490.0,
                    amountReceivedPaise = 50000L,
                    paymentRequestId = "pay_prev_2",
                    collected = true,
                    paidAt = tPaid2,
                    createdAt = tPaid2,
                    updatedAt = tPaid2
                ),
                RestaurantOrder(
                    id = "preview_paid_3",
                    requestId = "preview_paid_3",
                    orderType = OrderType.TAKEAWAY.name,
                    status = OrderStatus.COMPLETED.name,
                    takeawayCode = "T-002 Priya",
                    takeawayNumber = 2L,
                    customerName = "Priya",
                    businessDate = todayBiz,
                    lines = listOf(
                        OrderLine("item_pongal", "Ven Pongal", "cat_tiffin", "Tiffin", 7500L, 2L),
                        OrderLine("item_vada", "Medu Vada", "cat_snacks", "Snacks", 3000L, 2L)
                    ),
                    totalPaise = 21000L,
                    paymentMethod = PaymentMethod.UPI.wireValue,
                    upiAmount = 210.0,
                    amountReceivedPaise = 21000L,
                    paymentRequestId = "pay_prev_3",
                    collected = true,
                    paidAt = tPaid3,
                    createdAt = tPaid3,
                    updatedAt = tPaid3
                )
            )
        }
    }

    private val sandboxKdsPolicy = MutableStateFlow<com.example.kds.ShopKdsPolicy?>(null)
    private val sandboxDeviceBindings = mutableMapOf<String, com.example.kds.ShopDeviceBinding>()

    override fun observeShopKdsPolicy(shopId: String): Flow<com.example.kds.ShopKdsPolicy?> =
        sandboxKdsPolicy

    override suspend fun fetchShopKdsSecurityState(
        deviceKey: String
    ): Result<Pair<com.example.kds.ShopKdsPolicy?, com.example.kds.ShopDeviceBinding?>> = mutex.withLock {
        Result.success(sandboxKdsPolicy.value to sandboxDeviceBindings[deviceKey])
    }

    override suspend fun saveShopKdsPolicy(
        policy: com.example.kds.ShopKdsPolicy,
        isOnline: Boolean
    ): Result<Unit> = mutex.withLock {
        sandboxKdsPolicy.value = policy
        auditTracker.recordAction("PREVIEW_SAVE_KDS_POLICY", "kds=${policy.kdsEnabled}")
        Result.success(Unit)
    }

    override suspend fun saveShopDeviceBinding(
        binding: com.example.kds.ShopDeviceBinding,
        isOnline: Boolean
    ): Result<Unit> = mutex.withLock {
        sandboxDeviceBindings[binding.deviceKey] = binding
        auditTracker.recordAction("PREVIEW_SAVE_KDS_DEVICE", "role=${binding.role}")
        Result.success(Unit)
    }
}
