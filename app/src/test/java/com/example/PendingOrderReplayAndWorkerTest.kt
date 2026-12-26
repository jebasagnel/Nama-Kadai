package com.example

import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import com.example.data.firebase.OrderReplaySyncEngine
import com.example.data.firebase.PendingOrderRemoteGateway
import com.example.data.firebase.PendingOrderSyncExecution
import com.example.data.firebase.PendingOrderSyncScheduler
import com.example.data.firebase.PendingOrderSyncWorker
import com.example.data.firebase.PendingOrderUpsertOutcome
import com.example.data.firebase.ReplaySyncResult
import com.example.data.firebase.WorkerSyncOutcome
import com.example.data.local.KadaiLocalDatabase
import com.example.data.local.LocalOrderMergePolicy
import com.example.data.local.OrderRecordDao
import com.example.data.local.OrderRecordEntity
import com.example.data.local.OrderSyncErrorCode
import com.example.data.local.OrderSyncState
import com.example.data.model.DiningTable
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.model.TableSeatAllocation
import com.example.ui.RestaurantSnapshot
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PendingOrderReplayAndWorkerTest {

    private class FakeInMemoryOrderRecordDao : OrderRecordDao {
        private val store = LinkedHashMap<String, OrderRecordEntity>()
        private val stream = MutableStateFlow<List<OrderRecordEntity>>(emptyList())

        private fun publish() {
            stream.value = store.values.sortedByDescending { it.updatedAtMillis }
        }

        override fun observeAll(): Flow<List<OrderRecordEntity>> = stream

        override fun observeForUser(uid: String): Flow<List<OrderRecordEntity>> =
            stream.map { list -> list.filter { it.uid == uid || it.uid.isEmpty() } }

        override suspend fun getById(orderId: String): OrderRecordEntity? = store[orderId]

        override suspend fun upsert(entity: OrderRecordEntity) {
            store[entity.orderId] = entity
            publish()
        }

        override suspend fun upsertAll(entities: List<OrderRecordEntity>) {
            entities.forEach { store[it.orderId] = it }
            publish()
        }

        override suspend fun markSynced(orderId: String) {
            val existing = store[orderId] ?: return
            store[orderId] = existing.copy(
                syncPending = false,
                syncState = OrderSyncState.SYNCED,
                syncErrorReason = "",
                syncErrorCode = ""
            )
            publish()
        }

        override suspend fun markSyncFailure(
            orderId: String,
            syncState: String,
            errorCode: String,
            errorReason: String,
            attemptedAtMillis: Long
        ) {
            val existing = store[orderId] ?: return
            store[orderId] = existing.copy(
                syncPending = true,
                syncState = syncState,
                syncErrorCode = errorCode,
                syncErrorReason = errorReason,
                syncAttempts = existing.syncAttempts + 1,
                lastSyncAttemptMillis = attemptedAtMillis
            )
            publish()
        }

        override suspend fun markUserPendingOrdersFailure(
            uid: String,
            syncState: String,
            errorCode: String,
            errorReason: String,
            attemptedAtMillis: Long
        ) {
            store.entries.filter { it.value.uid == uid && it.value.syncPending }.forEach { (key, value) ->
                store[key] = value.copy(
                    syncState = syncState,
                    syncErrorCode = errorCode,
                    syncErrorReason = errorReason,
                    lastSyncAttemptMillis = attemptedAtMillis
                )
            }
            publish()
        }

        override fun observePendingSyncOrders(uid: String): Flow<List<OrderRecordEntity>> =
            stream.map { list ->
                list.filter { it.uid == uid && it.syncPending }
                    .sortedWith(compareBy<OrderRecordEntity> { it.paidAtMillis }.thenBy { it.updatedAtMillis })
            }

        override suspend fun getPendingSyncOrders(uid: String, limit: Int): List<OrderRecordEntity> {
            return store.values
                .asSequence()
                .filter { it.uid == uid && it.syncPending }
                .sortedWith(compareBy<OrderRecordEntity> { it.paidAtMillis }.thenBy { it.updatedAtMillis })
                .take(limit)
                .toList()
        }

        override suspend fun countPendingSyncOrders(uid: String): Int {
            return store.values.count { it.uid == uid && it.syncPending }
        }

        override suspend fun getOrdersForUser(uid: String): List<OrderRecordEntity> {
            return store.values
                .filter { it.uid == uid }
                .sortedWith(compareByDescending<OrderRecordEntity> { it.paidAtMillis }.thenByDescending { it.updatedAtMillis })
        }

        override suspend fun getWidgetRelevantOrders(
            uid: String,
            todayBizDate: String,
            limit: Int
        ): List<OrderRecordEntity> {
            return store.values
                .asSequence()
                .filter {
                    it.uid == uid && (
                        it.status == OrderStatus.ORDERED.name ||
                            it.syncPending ||
                            it.businessDate == todayBizDate ||
                            it.businessDate.isEmpty()
                        )
                }
                .sortedWith(compareByDescending<OrderRecordEntity> { it.paidAtMillis }.thenByDescending { it.updatedAtMillis })
                .take(limit)
                .toList()
        }

        override suspend fun clearCachedActiveOrdersForUser(uid: String) {
            val keysToRemove = store.values
                .filter { it.uid == uid && it.status == OrderStatus.ORDERED.name && !it.syncPending }
                .map { it.orderId }
            keysToRemove.forEach { store.remove(it) }
            publish()
        }

        override suspend fun clearAll() {
            store.clear()
            publish()
        }
    }

    private lateinit var dao: OrderRecordDao

    @Before
    fun setUp() {
        dao = FakeInMemoryOrderRecordDao()
    }

    private fun sampleSettledOrder(
        id: String,
        type: OrderType = OrderType.TAKEAWAY,
        method: PaymentMethod = PaymentMethod.CASH,
        totalPaise: Long = 12_000L,
        cashAmount: Double = 120.0,
        upiAmount: Double = 0.0,
        tableId: String = ""
    ): RestaurantOrder = RestaurantOrder(
        id = id,
        requestId = id,
        orderType = type.name,
        status = OrderStatus.COMPLETED.name,
        tableId = tableId,
        tableName = if (tableId.isNotBlank()) "Table 1" else "",
        peopleCount = if (type == OrderType.DINE_IN) 2L else 0L,
        seatAllocations = if (type == OrderType.DINE_IN && tableId.isNotBlank()) {
            listOf(TableSeatAllocation(tableId = tableId, tableName = "Table 1", seatsCount = 2L))
        } else {
            emptyList()
        },
        takeawayCode = if (type == OrderType.TAKEAWAY) "T-001" else "",
        takeawayNumber = if (type == OrderType.TAKEAWAY) 1L else 0L,
        businessDate = "2026-12-15",
        lines = listOf(OrderLine("i1", "Dosa", "c1", "Tiffin", 6_000L, 2L)),
        totalPaise = totalPaise,
        paymentMethod = method.wireValue,
        cashAmount = cashAmount,
        upiAmount = upiAmount,
        amountReceivedPaise = totalPaise,
        paymentRequestId = "pay_$id",
        collected = true
    )

    private fun permissionDeniedException(): Throwable =
        IllegalStateException("PERMISSION_DENIED: Missing or insufficient permissions")

    private fun unavailableException(): Throwable =
        IOException("UNAVAILABLE: Network offline")

    @Test
    fun `offline to online replay preserves syncPending on failure then marks synced cleanly`() = runBlocking {
        val ord1 = sampleSettledOrder(
            id = "ord_dine_split",
            type = OrderType.DINE_IN,
            method = PaymentMethod.SPLIT,
            totalPaise = 12_000L,
            cashAmount = 50.0,
            upiAmount = 70.0,
            tableId = "table_1"
        )
        val ord2 = sampleSettledOrder(
            id = "ord_quick_cash",
            type = OrderType.TAKEAWAY,
            method = PaymentMethod.CASH,
            totalPaise = 8_000L,
            cashAmount = 80.0,
            upiAmount = 0.0
        )
        val otherUserOrder = sampleSettledOrder(id = "ord_other_uid")

        dao.upsertAll(
            listOf(
                OrderRecordEntity.fromDomain("uid_1", ord1, syncPending = true),
                OrderRecordEntity.fromDomain("uid_1", ord2, syncPending = true),
                OrderRecordEntity.fromDomain("uid_2", otherUserOrder, syncPending = true)
            )
        )
        assertEquals(2, dao.countPendingSyncOrders("uid_1"))
        assertEquals(1, dao.countPendingSyncOrders("uid_2"))

        var online = false
        val syncedIds = mutableListOf<String>()
        val gateway = object : PendingOrderRemoteGateway {
            override fun currentUserId(): String = "uid_1"
            override suspend fun refreshAuthSession(forceTokenRefresh: Boolean): Result<Unit> =
                Result.success(Unit)

            override suspend fun upsertCompletedOrderIdempotently(
                uid: String,
                order: RestaurantOrder
            ): PendingOrderUpsertOutcome {
                return if (!online) {
                    PendingOrderUpsertOutcome.TransientFailure(unavailableException())
                } else {
                    syncedIds.add(order.id)
                    PendingOrderUpsertOutcome.Synced
                }
            }
        }

        // Pass 1: offline -> transient failure leaves syncPending = 1 intact without losing data
        val offlineRes = OrderReplaySyncEngine.replayPendingOrders(dao, gateway)
        assertEquals(1, offlineRes.transientFailureCount)
        assertEquals(0, offlineRes.syncedCount)
        assertEquals(2, offlineRes.remainingPendingCount)
        assertTrue(syncedIds.isEmpty())
        val failedOrd1 = dao.getById(ord1.id)!!
        assertTrue(failedOrd1.syncPending)
        assertEquals(OrderSyncState.PENDING_RETRY, failedOrd1.syncState)
        assertEquals(OrderSyncErrorCode.TRANSIENT, failedOrd1.syncErrorCode)
        assertEquals(1, failedOrd1.syncAttempts)
        assertTrue(failedOrd1.syncErrorReason.contains("UNAVAILABLE"))
        assertTrue(dao.getById(ord2.id)!!.syncPending)

        // Pass 2: connectivity restored -> both uid_1 orders replay and clear syncPending = 0
        online = true
        val onlineRes = OrderReplaySyncEngine.replayPendingOrders(dao, gateway)
        assertTrue(onlineRes.isCaughtUp)
        assertEquals(2, onlineRes.attemptedCount)
        assertEquals(2, onlineRes.syncedCount)
        assertEquals(0, onlineRes.remainingPendingCount)
        assertEquals(setOf(ord1.id, ord2.id), syncedIds.toSet())
        assertFalse(dao.getById(ord1.id)!!.syncPending)
        assertFalse(dao.getById(ord2.id)!!.syncPending)
        // Other account's pending row remains untouched
        assertEquals(1, dao.countPendingSyncOrders("uid_2"))
    }

    @Test
    fun `PERMISSION_DENIED triggers at most one forceTokenRefresh retry per pass and preserves syncPending if still denied`() =
        runBlocking {
            val ord1 = sampleSettledOrder(id = "ord_p1")
            val ord2 = sampleSettledOrder(id = "ord_p2")
            dao.upsertAll(
                listOf(
                    OrderRecordEntity.fromDomain("uid_1", ord1, syncPending = true),
                    OrderRecordEntity.fromDomain("uid_1", ord2, syncPending = true)
                )
            )

            // Scenario A: first order gets PERMISSION_DENIED -> single refresh succeeds -> first succeeds,
            // second order still gets PERMISSION_DENIED -> MUST NOT call refresh a second time in same pass!
            var refreshCalls = 0
            val attemptsByOrder = mutableMapOf<String, Int>()
            val partialRecoveryGateway = object : PendingOrderRemoteGateway {
                override fun currentUserId(): String = "uid_1"
                override suspend fun refreshAuthSession(forceTokenRefresh: Boolean): Result<Unit> {
                    assertTrue(forceTokenRefresh)
                    refreshCalls++
                    return Result.success(Unit)
                }

                override suspend fun upsertCompletedOrderIdempotently(
                    uid: String,
                    order: RestaurantOrder
                ): PendingOrderUpsertOutcome {
                    val count = (attemptsByOrder[order.id] ?: 0) + 1
                    attemptsByOrder[order.id] = count
                    return when {
                        order.id == ord1.id && count == 1 ->
                            PendingOrderUpsertOutcome.PermissionDenied(permissionDeniedException())
                        order.id == ord1.id ->
                            PendingOrderUpsertOutcome.Synced
                        else ->
                            PendingOrderUpsertOutcome.PermissionDenied(permissionDeniedException())
                    }
                }
            }

            val partialRes = OrderReplaySyncEngine.replayPendingOrders(dao, partialRecoveryGateway)
            assertEquals(1, refreshCalls)
            assertEquals(1, partialRes.syncedCount)
            assertTrue(partialRes.permissionDenied)
            assertEquals(1, partialRes.remainingPendingCount)
            assertFalse(dao.getById(ord1.id)!!.syncPending)
            val preservedOrd2 = dao.getById(ord2.id)!!
            assertTrue(preservedOrd2.syncPending)
            assertEquals(OrderSyncState.NEEDS_ATTENTION, preservedOrd2.syncState)
            assertEquals(OrderSyncErrorCode.PERMISSION_DENIED, preservedOrd2.syncErrorCode)
            assertEquals(ord2.totalPaise, preservedOrd2.totalPaise)

            // Scenario B: still unauthorized after refresh -> stays syncPending = 1 with local data intact
            var secondPassRefreshCalls = 0
            val alwaysDeniedGateway = object : PendingOrderRemoteGateway {
                override fun currentUserId(): String = "uid_1"
                override suspend fun refreshAuthSession(forceTokenRefresh: Boolean): Result<Unit> {
                    secondPassRefreshCalls++
                    return Result.success(Unit)
                }

                override suspend fun upsertCompletedOrderIdempotently(
                    uid: String,
                    order: RestaurantOrder
                ): PendingOrderUpsertOutcome =
                    PendingOrderUpsertOutcome.PermissionDenied(permissionDeniedException())
            }

            val deniedRes = OrderReplaySyncEngine.replayPendingOrders(dao, alwaysDeniedGateway)
            assertEquals(1, secondPassRefreshCalls)
            assertEquals(0, deniedRes.syncedCount)
            assertTrue(deniedRes.permissionDenied)
            assertEquals(1, deniedRes.remainingPendingCount)
            assertTrue(dao.getById(ord2.id)!!.syncPending)
            assertEquals(OrderStatus.COMPLETED.name, dao.getById(ord2.id)!!.status)
        }

    @Test
    fun `idempotent replay of already completed remote order avoids duplicates and keeps LocalOrderMergePolicy authoritative`() =
        runBlocking {
            val localSplitOrder = sampleSettledOrder(
                id = "ord_split_1",
                type = OrderType.DINE_IN,
                method = PaymentMethod.SPLIT,
                totalPaise = 12_000L,
                cashAmount = 40.0,
                upiAmount = 80.0,
                tableId = "table_1"
            )
            dao.upsert(OrderRecordEntity.fromDomain("uid_1", localSplitOrder, syncPending = true))

            // Remote Firestore already has the order marked COMPLETED (without split breakdown)
            // and table already has 0 occupiedSeats
            val remoteCompletedNonSplit = localSplitOrder.copy(
                paymentMethod = PaymentMethod.CASH.wireValue,
                cashAmount = 120.0,
                upiAmount = 0.0
            )
            val remoteCalls = mutableListOf<String>()
            val idempotentGateway = object : PendingOrderRemoteGateway {
                override fun currentUserId(): String = "uid_1"
                override suspend fun refreshAuthSession(forceTokenRefresh: Boolean): Result<Unit> =
                    Result.success(Unit)

                override suspend fun upsertCompletedOrderIdempotently(
                    uid: String,
                    order: RestaurantOrder
                ): PendingOrderUpsertOutcome {
                    remoteCalls.add(order.id)
                    return PendingOrderUpsertOutcome.Synced
                }
            }

            val res = OrderReplaySyncEngine.replayPendingOrders(dao, idempotentGateway)
            assertTrue(res.isCaughtUp)
            assertEquals(1, res.syncedCount)
            assertEquals(listOf("ord_split_1"), remoteCalls)

            // Local Room record keeps its richer SPLIT breakdown while clearing syncPending
            val persisted = dao.getById("ord_split_1")!!
            assertFalse(persisted.syncPending)
            val localMap = mapOf(persisted.orderId to persisted.toRestaurantOrder())

            val remoteSnapshot = RestaurantSnapshot(
                profile = null,
                categories = emptyList(),
                items = emptyList(),
                tables = listOf(DiningTable(id = "table_1", name = "Table 1", totalSeats = 4L, occupiedSeats = 0L)),
                orders = listOf(remoteCompletedNonSplit)
            )
            val merged = LocalOrderMergePolicy.merge(remoteSnapshot, localMap)
            assertEquals(1, merged.orders.size)
            assertEquals(PaymentMethod.SPLIT, merged.orders.first().paymentEnum)
            assertEquals(40.0, merged.orders.first().cashAmount, 0.001)
            assertEquals(80.0, merged.orders.first().upiAmount, 0.001)
            assertEquals(0L, merged.tables.first().occupiedSeats)
        }

    @Test
    fun `PendingOrderSyncExecution maps caught-up, deferred, bounded-batch, and transient outcomes accurately`() =
        runBlocking {
            // Transient failure -> RETRY
            assertEquals(
                WorkerSyncOutcome.RETRY,
                PendingOrderSyncExecution.runBoundedReplay {
                    ReplaySyncResult(attemptedCount = 1, transientFailureCount = 1, remainingPendingCount = 2)
                }
            )

            // Caught up -> SUCCESS
            assertEquals(
                WorkerSyncOutcome.SUCCESS,
                PendingOrderSyncExecution.runBoundedReplay {
                    ReplaySyncResult(attemptedCount = 2, syncedCount = 2, remainingPendingCount = 0)
                }
            )

            // Unauthenticated, PermissionDenied, or syncedCount == 0 with pending > 0 MUST return NEEDS_ATTENTION (never SUCCESS)
            assertEquals(
                WorkerSyncOutcome.NEEDS_ATTENTION,
                PendingOrderSyncExecution.runBoundedReplay {
                    ReplaySyncResult(unauthenticated = true, remainingPendingCount = 1)
                }
            )
            assertEquals(
                WorkerSyncOutcome.NEEDS_ATTENTION,
                PendingOrderSyncExecution.runBoundedReplay {
                    ReplaySyncResult(attemptedCount = 1, permissionDenied = true, remainingPendingCount = 1)
                }
            )
            assertEquals(
                WorkerSyncOutcome.NEEDS_ATTENTION,
                PendingOrderSyncExecution.runBoundedReplay {
                    ReplaySyncResult(attemptedCount = 1, syncedCount = 0, nonTransientFailureCount = 1, remainingPendingCount = 1)
                }
            )
            assertEquals(
                WorkerSyncOutcome.NEEDS_ATTENTION,
                PendingOrderSyncExecution.runBoundedReplay {
                    ReplaySyncResult(attemptedCount = 0, syncedCount = 0, remainingPendingCount = 2)
                }
            )

            // Bounded batches drain multi-batch queue cleanly within MAX_BATCHES_PER_RUN
            var calls = 0
            val multiBatchResult = PendingOrderSyncExecution.runBoundedReplay { batchSize ->
                assertEquals(PendingOrderSyncWorker.DEFAULT_BATCH_SIZE, batchSize)
                calls++
                if (calls == 1) {
                    ReplaySyncResult(attemptedCount = 20, syncedCount = 20, remainingPendingCount = 5)
                } else {
                    ReplaySyncResult(attemptedCount = 5, syncedCount = 5, remainingPendingCount = 0)
                }
            }
            assertEquals(WorkerSyncOutcome.SUCCESS, multiBatchResult)
            assertEquals(2, calls)

            // Exceeding MAX_BATCHES_PER_RUN yields RETRY for subsequent WorkManager run
            var cappedCalls = 0
            val cappedResult = PendingOrderSyncExecution.runBoundedReplay(maxBatches = 2) {
                cappedCalls++
                ReplaySyncResult(attemptedCount = 20, syncedCount = 20, remainingPendingCount = 15)
            }
            assertEquals(WorkerSyncOutcome.RETRY, cappedResult)
            assertEquals(2, cappedCalls)
        }

    @Test
    fun `PendingOrderSyncScheduler configures NetworkType CONNECTED, EXPONENTIAL backoff, KEEP policy, and preserves versions`() {
        assertEquals("kadai_pending_order_sync", PendingOrderSyncScheduler.UNIQUE_WORK_NAME)
        assertEquals(ExistingWorkPolicy.KEEP, PendingOrderSyncScheduler.WORK_POLICY)
        assertEquals(NetworkType.CONNECTED, PendingOrderSyncScheduler.REQUIRED_NETWORK_TYPE)
        assertEquals(BackoffPolicy.EXPONENTIAL, PendingOrderSyncScheduler.BACKOFF_POLICY)

        val request = PendingOrderSyncScheduler.buildWorkRequest()
        assertEquals(NetworkType.CONNECTED, request.workSpec.constraints.requiredNetworkType)
        assertEquals(BackoffPolicy.EXPONENTIAL, request.workSpec.backoffPolicy)

        // Verify no Room schema version or app version/ID regressions
        assertFalse(KadaiLocalDatabase.DESTRUCTIVE_MIGRATION_ENABLED)
        assertEquals(15, BuildConfig.VERSION_CODE)
        assertEquals("1.4.2", BuildConfig.VERSION_NAME)
        assertEquals("com.aistudio.kadaiorder.rkmpxq", BuildConfig.APPLICATION_ID)
    }

    @Test
    fun `unauthenticated replay persists NEEDS_ATTENTION on expectedUid rows and single-order retry targets only chosen order`() =
        runBlocking {
            val ord1 = sampleSettledOrder(id = "ord_retry_a")
            val ord2 = sampleSettledOrder(id = "ord_retry_b")
            dao.upsertAll(
                listOf(
                    OrderRecordEntity.fromDomain("uid_1", ord1, syncPending = true),
                    OrderRecordEntity.fromDomain("uid_1", ord2, syncPending = true)
                )
            )

            val signedOutGateway = object : PendingOrderRemoteGateway {
                override fun currentUserId(): String? = null
                override suspend fun refreshAuthSession(forceTokenRefresh: Boolean): Result<Unit> =
                    Result.failure(IllegalStateException("Signed out"))
                override suspend fun upsertCompletedOrderIdempotently(
                    uid: String,
                    order: RestaurantOrder
                ): PendingOrderUpsertOutcome = error("Must not write while unauthenticated")
            }

            val unauthRes = OrderReplaySyncEngine.replayPendingOrders(
                dao = dao,
                gateway = signedOutGateway,
                expectedUid = "uid_1"
            )
            assertTrue(unauthRes.unauthenticated)
            assertEquals(2, unauthRes.remainingPendingCount)
            assertEquals(OrderSyncState.NEEDS_ATTENTION, dao.getById(ord1.id)!!.syncState)
            assertEquals(OrderSyncErrorCode.UNAUTHENTICATED, dao.getById(ord1.id)!!.syncErrorCode)
            assertEquals(OrderSyncState.NEEDS_ATTENTION, dao.getById(ord2.id)!!.syncState)

            // Re-authenticated single-order retry syncs ONLY ord1 while leaving ord2 untouched
            val syncedIds = mutableListOf<String>()
            val onlineGateway = object : PendingOrderRemoteGateway {
                override fun currentUserId(): String = "uid_1"
                override suspend fun refreshAuthSession(forceTokenRefresh: Boolean): Result<Unit> = Result.success(Unit)
                override suspend fun upsertCompletedOrderIdempotently(
                    uid: String,
                    order: RestaurantOrder
                ): PendingOrderUpsertOutcome {
                    syncedIds.add(order.id)
                    return PendingOrderUpsertOutcome.Synced
                }
            }

            val singleRes = OrderReplaySyncEngine.replayPendingOrders(
                dao = dao,
                gateway = onlineGateway,
                targetOrderId = ord1.id,
                expectedUid = "uid_1"
            )
            assertEquals(listOf(ord1.id), syncedIds)
            assertEquals(1, singleRes.syncedCount)
            assertEquals(1, singleRes.remainingPendingCount)
            assertFalse(dao.getById(ord1.id)!!.syncPending)
            assertEquals(OrderSyncState.SYNCED, dao.getById(ord1.id)!!.syncState)
            assertTrue(dao.getById(ord2.id)!!.syncPending)
        }
}
