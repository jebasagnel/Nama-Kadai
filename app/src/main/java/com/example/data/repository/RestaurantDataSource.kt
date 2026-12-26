package com.example.data.repository

import com.example.data.firebase.OrderReplaySyncEngine
import com.example.data.firebase.ReplaySyncResult
import com.example.data.local.OrderRecordDao
import com.example.data.model.AppLanguage
import com.example.data.model.DietaryType
import com.example.data.model.DiningTable
import com.example.data.model.LinkedSeat
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.data.model.OrderLine
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.model.TableSeatAllocation
import com.example.kds.ShopDeviceBinding
import com.example.kds.ShopKdsPolicy
import com.example.util.ImportMenuBatchItem
import com.example.util.StoreBackupPlan
import com.example.util.StoreBackupRestoreResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow

interface RestaurantDataSource {
    val backgroundSyncErrors: SharedFlow<String>

    fun currentUserEmail(): String?

    fun observeProfile(userId: String): Flow<ObservedProfile>
    fun observeCategories(userId: String): Flow<ObservedCollection<MenuCategory>>
    fun observeItems(userId: String): Flow<ObservedCollection<MenuItem>>
    fun observeTables(userId: String): Flow<ObservedCollection<DiningTable>>
    fun observeOrders(userId: String): Flow<ObservedCollection<RestaurantOrder>>

    suspend fun flushPendingWrites(timeoutMs: Long = 5000L): Result<Unit>
    fun isPermissionDeniedError(error: Throwable?): Boolean
    fun emitBackgroundSyncNotice(message: String)

    suspend fun initializeOrUpdateProfile(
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
        upiId: String = "",
        biometricEnabled: Boolean = true,
        isOnline: Boolean = true
    ): Result<Unit>

    suspend fun refreshAuthSession(forceTokenRefresh: Boolean = false): Result<Unit>
    suspend fun verifyCloudSync(): Result<Unit>
    suspend fun patchProfile(updates: Map<String, Any>, isOnline: Boolean = true): Result<Unit>

    suspend fun addCategory(name: String, sortOrder: Long, isOnline: Boolean = true): Result<String>
    suspend fun updateCategory(categoryId: String, name: String, sortOrder: Long, isOnline: Boolean = true): Result<Unit>
    suspend fun saveCategoryWithAssignments(
        categoryId: String,
        name: String,
        sortOrder: Long,
        itemIdsToAssign: List<String>,
        itemIdsToUnassign: List<String>,
        isOnline: Boolean = true
    ): Result<Unit>
    suspend fun reorderCategories(orderedCategoryIds: List<String>, isOnline: Boolean = true): Result<Unit>
    suspend fun deleteCategory(categoryId: String, isOnline: Boolean = true): Result<Unit>

    suspend fun saveItem(
        itemId: String?,
        categoryId: String,
        name: String,
        pricePaise: Long,
        active: Boolean,
        photoBase64: String,
        isOnline: Boolean = true
    ): Result<String>
    suspend fun toggleItemActive(itemId: String, active: Boolean, isOnline: Boolean = true): Result<Unit>
    suspend fun archiveItem(itemId: String, isOnline: Boolean = true): Result<Unit>
    suspend fun importMenuCatalogBatch(
        items: List<ImportMenuBatchItem>,
        isOnline: Boolean = true
    ): Result<List<Pair<String, DietaryType>>>
    suspend fun bulkMoveItemsCategory(
        itemIds: List<String>,
        targetCategoryId: String,
        isOnline: Boolean = true
    ): Result<Int>

    suspend fun saveTable(tableId: String?, name: String, totalSeats: Long, isOnline: Boolean = true): Result<Unit>
    suspend fun deleteTable(tableId: String, isOnline: Boolean = true): Result<Unit>

    suspend fun createOrder(
        order: RestaurantOrder,
        isOnline: Boolean,
        allowZeroTotal: Boolean = false
    ): Result<Unit>
    suspend fun updateOrderLines(orderId: String, lines: List<OrderLine>, isOnline: Boolean = true): Result<Unit>
    suspend fun updateOrderTotalBeforePayment(
        orderId: String,
        lines: List<OrderLine>,
        updatedTotalPaise: Long,
        isOnline: Boolean = true
    ): Result<Unit>
    suspend fun mergeSeatsIntoOrder(
        order: RestaurantOrder,
        additions: List<TableSeatAllocation>,
        isOnline: Boolean
    ): Result<Unit>
    suspend fun updateLinkedSeats(
        order: RestaurantOrder,
        newLinkedSeats: List<LinkedSeat>,
        isOnline: Boolean
    ): Result<Unit>
    suspend fun completeOrderPayment(
        order: RestaurantOrder,
        method: PaymentMethod,
        amountReceivedPaise: Long,
        paymentRequestId: String,
        isOnline: Boolean,
        cashAmount: Double? = null,
        upiAmount: Double? = null
    ): Result<Unit>
    suspend fun cancelOrder(order: RestaurantOrder, isOnline: Boolean): Result<Unit>

    suspend fun deleteAllAccountData(): Result<Unit>
    suspend fun restoreStoreBackup(plan: StoreBackupPlan, isOnline: Boolean = true): Result<StoreBackupRestoreResult>

    suspend fun confirmOrderSyncedOnServer(orderId: String): Boolean
    suspend fun replayPendingOrders(
        orderRecordDao: OrderRecordDao,
        batchSize: Int = OrderReplaySyncEngine.DEFAULT_BATCH_SIZE,
        targetOrderId: String? = null,
        expectedUid: String? = null
    ): ReplaySyncResult

    fun observeShopKdsPolicy(shopId: String): Flow<ShopKdsPolicy?> =
        kotlinx.coroutines.flow.flowOf(null)

    suspend fun fetchShopKdsSecurityState(
        deviceKey: String
    ): Result<Pair<ShopKdsPolicy?, ShopDeviceBinding?>> = Result.success(null to null)

    suspend fun saveShopKdsPolicy(
        policy: ShopKdsPolicy,
        isOnline: Boolean = true
    ): Result<Unit> = Result.success(Unit)

    suspend fun saveShopDeviceBinding(
        binding: ShopDeviceBinding,
        isOnline: Boolean = true
    ): Result<Unit> = Result.success(Unit)
}
