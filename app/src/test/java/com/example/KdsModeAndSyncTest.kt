package com.example

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.firebase.KitchenTicketRemoteGateway
import com.example.data.firebase.KitchenTicketRemoteOutcome
import com.example.data.firebase.KitchenTicketSyncEngine
import com.example.data.local.KadaiLocalDatabase
import com.example.data.local.KitchenDeltaEntity
import com.example.data.local.KitchenTicketDao
import com.example.data.local.KitchenTicketEntity
import com.example.data.local.OrderSyncErrorCode
import com.example.data.local.OrderSyncState
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.RestaurantOrder
import com.example.kds.Capability
import com.example.kds.CapabilityGate
import com.example.kds.DeviceRole
import com.example.kds.KdsCoordinator
import com.example.kds.KdsStateMachine
import com.example.kds.KitchenCancelReason
import com.example.kds.KitchenDelta
import com.example.kds.KitchenDeltaType
import com.example.kds.KitchenTicket
import com.example.kds.PinProtectedTarget
import com.example.kds.SettlementGuardResult
import com.example.kds.TicketItemStatus
import com.example.kds.TicketStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KdsModeAndSyncTest {

    private fun sampleOrder(
        id: String = "ord_104",
        takeawayCode: String = "#104",
        lines: List<OrderLine> = listOf(
            OrderLine(itemId = "idli", itemName = "Idli", categoryId = "c1", categoryName = "Tiffin", unitPricePaise = 4000L, quantity = 2L),
            OrderLine(itemId = "dosa", itemName = "Plain Dosa", categoryId = "c1", categoryName = "Tiffin", unitPricePaise = 6000L, quantity = 1L)
        ),
        businessDate: String = "2026-12-23"
    ) = RestaurantOrder(
        id = id,
        orderType = OrderType.DINE_IN.name,
        status = OrderStatus.ORDERED.name,
        tableId = "t1",
        tableName = "Table 1",
        takeawayCode = takeawayCode,
        businessDate = businessDate,
        lines = lines,
        totalPaise = lines.sumOf { it.lineTotalPaise }
    )

    @Test
    fun `Quick-Pay and disabled KDS emit zero tickets and never block settlement on READY`() {
        val order = sampleOrder()
        assertNull(
            KdsStateMachine.createTicketForOrder(
                shopId = "shop_1",
                order = order,
                kdsEnabled = false,
                isQuickCheckout = false,
                receiptSeq = 1L,
                deviceId = "dev_counter"
            )
        )
        assertNull(
            KdsStateMachine.createTicketForOrder(
                shopId = "shop_1",
                order = order,
                kdsEnabled = true,
                isQuickCheckout = true,
                receiptSeq = 1L,
                deviceId = "dev_counter"
            )
        )
        // Draft isolation: empty lines never emit a ticket
        assertNull(
            KdsStateMachine.createTicketForOrder(
                shopId = "shop_1",
                order = sampleOrder(lines = emptyList()),
                kdsEnabled = true,
                isQuickCheckout = false,
                receiptSeq = 1L,
                deviceId = "dev_counter"
            )
        )
        val created = KdsStateMachine.createTicketForOrder(
            shopId = "shop_1",
            order = order,
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 1L,
            deviceId = "dev_counter"
        )!!
        assertEquals(SettlementGuardResult.Allowed, KdsStateMachine.checkSettlementGuard(created.ticket))
        assertEquals(SettlementGuardResult.Allowed, KdsStateMachine.checkSettlementGuard(null))
    }

    @Test
    fun `standard Dine-In lifecycle supports NEW to PREPARING to READY to SERVED, recall, and item undo`() {
        val created = KdsStateMachine.createTicketForOrder(
            shopId = "shop_1",
            order = sampleOrder(),
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 104L,
            deviceId = "dev_counter"
        )!!.ticket
        assertEquals("#104", created.orderNumberLabel)
        assertEquals(TicketStatus.NEW, created.status)

        val prep = KdsStateMachine.advanceTicketStatus(created, TicketStatus.PREPARING, "dev_kitchen").getOrThrow().ticket
        assertEquals(TicketStatus.PREPARING, prep.status)
        assertTrue(prep.items.all { it.status == TicketItemStatus.COOKING })

        val idliKey = prep.items.first { it.itemId == "idli" }.lineKey
        val oneDone = KdsStateMachine.advanceItemStatus(prep, idliKey, TicketItemStatus.DONE, "dev_kitchen").getOrThrow().ticket
        assertEquals(TicketItemStatus.DONE, oneDone.items.first { it.itemId == "idli" }.status)
        // Undo DONE -> COOKING
        val undone = KdsStateMachine.advanceItemStatus(oneDone, idliKey, TicketItemStatus.COOKING, "dev_kitchen").getOrThrow().ticket
        assertEquals(TicketItemStatus.COOKING, undone.items.first { it.itemId == "idli" }.status)

        val ready = KdsStateMachine.advanceTicketStatus(undone, TicketStatus.READY, "dev_kitchen").getOrThrow().ticket
        assertEquals(TicketStatus.READY, ready.status)
        assertTrue(ready.items.all { it.status == TicketItemStatus.DONE })

        // Recall READY -> PREPARING
        val recalled = KdsStateMachine.recallTicket(ready, "dev_kitchen").getOrThrow()
        assertEquals(TicketStatus.PREPARING, recalled.ticket.status)
        assertEquals(KitchenDeltaType.RECALLED, recalled.deltas.first().deltaType)

        val readyAgain = KdsStateMachine.advanceTicketStatus(recalled.ticket, TicketStatus.READY, "dev_kitchen").getOrThrow().ticket
        val served = KdsStateMachine.advanceTicketStatus(readyAgain, TicketStatus.SERVED, "dev_counter").getOrThrow().ticket
        assertEquals(TicketStatus.SERVED, served.status)
        assertFalse(served.status.isActiveBoard)
    }

    @Test
    fun `mid-prep add-on emits ADDED delta and reduction after DONE flags NEEDS_ACK instead of deleting`() {
        val baseOrder = sampleOrder()
        val initial = KdsStateMachine.createTicketForOrder(
            shopId = "shop_1",
            order = baseOrder,
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 1L,
            deviceId = "dev_counter"
        )!!.ticket
        val prep = KdsStateMachine.advanceTicketStatus(initial, TicketStatus.PREPARING, "dev_kitchen").getOrThrow().ticket

        // Add +1 Plain Dosa mid-prep
        val updatedLines = listOf(
            baseOrder.lines[0],
            baseOrder.lines[1].copy(quantity = 2L)
        )
        val addDelta = KdsStateMachine.computeOrderDelta(prep, updatedLines, "dev_counter")!!
        assertTrue(addDelta.ticket.hasUnreadDelta)
        assertEquals(1, addDelta.ticket.totalDeltaQtyHighlight)
        assertEquals(KitchenDeltaType.ADDED, addDelta.deltas.first().deltaType)
        assertEquals(2, addDelta.ticket.items.first { it.itemId == "dosa" }.quantity)

        // Mark Idli DONE, then remove it from Counter -> must flag NEEDS_ACK instead of silently deleting
        val idliKey = addDelta.ticket.items.first { it.itemId == "idli" }.lineKey
        val withDoneIdli = KdsStateMachine.advanceItemStatus(addDelta.ticket, idliKey, TicketItemStatus.DONE, "dev_kitchen").getOrThrow().ticket
        val removeAfterDone = KdsStateMachine.computeOrderDelta(
            withDoneIdli,
            listOf(updatedLines[1]),
            "dev_counter"
        )!!
        val preservedIdli = removeAfterDone.ticket.items.firstOrNull { it.itemId == "idli" }
        assertNotNull("DONE item must NOT be silently deleted", preservedIdli)
        assertTrue(preservedIdli!!.needsAck)
    }

    @Test
    fun `partial stockout preserves remaining cookable items and locks settlement until acknowledged`() {
        val ticket = KdsStateMachine.createTicketForOrder(
            shopId = "shop_1",
            order = sampleOrder(),
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 5L,
            deviceId = "dev_counter"
        )!!.ticket
        val prep = KdsStateMachine.advanceTicketStatus(ticket, TicketStatus.PREPARING, "dev_kitchen").getOrThrow().ticket
        val idliKey = prep.items.first { it.itemId == "idli" }.lineKey

        val stockedOut = KdsStateMachine.markItemOutOfStockOrCancel(
            ticket = prep,
            lineKey = idliKey,
            reason = KitchenCancelReason.OUT_OF_STOCK,
            deviceId = "dev_kitchen"
        ).getOrThrow()

        assertEquals(TicketStatus.PREPARING, stockedOut.ticket.status)
        assertTrue(stockedOut.ticket.hasUnackedChefCancellation)
        assertEquals(KitchenCancelReason.OUT_OF_STOCK, stockedOut.deltas.first().reasonCode)
        // Remaining Dosa stays cookable!
        val dosaItem = stockedOut.ticket.items.first { it.itemId == "dosa" }
        assertTrue(dosaItem.isCookable)

        // Shift stockout banner extracts Idli
        assertEquals(
            listOf("Idli"),
            KdsStateMachine.extractShiftStockoutItems(listOf(stockedOut.ticket), "2026-12-23")
        )

        // Settlement MUST be blocked until Counter explicitly acknowledges
        val guard = KdsStateMachine.checkSettlementGuard(stockedOut.ticket)
        assertTrue(guard is SettlementGuardResult.BlockedChefCancellation)

        val acked = KdsStateMachine.acknowledgeChefCancellation(stockedOut.ticket, "dev_counter").ticket
        assertFalse(acked.hasUnackedChefCancellation)
        assertEquals(SettlementGuardResult.Allowed, KdsStateMachine.checkSettlementGuard(acked))
    }

    @Test
    fun `offline sync replay maps auth to NEEDS_ATTENTION, transient to PENDING_RETRY, and reuses mutationId`() = runBlocking {
        val dao = InMemoryKitchenTicketDao()
        val created = KdsStateMachine.createTicketForOrder(
            shopId = "shop_1",
            order = sampleOrder(),
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 1L,
            deviceId = "dev_counter",
            mutationIdFactory = { "mut_fixed_1" }
        )!!.ticket
        val delta = KitchenDelta(
            deltaId = "mut_fixed_2",
            ticketId = created.ticketId,
            shopId = "shop_1",
            orderId = created.orderId,
            deltaType = KitchenDeltaType.ADDED,
            itemId = "dosa",
            itemName = "Plain Dosa",
            deltaQty = 1,
            revisionSeq = 2L,
            deviceId = "dev_counter"
        )
        dao.upsertTicketAndDeltas(
            KitchenTicketEntity.fromDomain(created.copy(revisionSeq = 2L, mutationId = "mut_fixed_2"), syncPending = true),
            listOf(KitchenDeltaEntity.fromDomain(delta, syncPending = true))
        )

        // 1. Unauthenticated -> NEEDS_ATTENTION
        val unauthGateway = RecordingKitchenGateway(uid = null, outcome = KitchenTicketRemoteOutcome.Synced)
        val unauthResult = KitchenTicketSyncEngine.replayPendingTickets(dao, unauthGateway, "shop_1")
        assertTrue(unauthResult.unauthenticated)
        assertEquals(OrderSyncState.NEEDS_ATTENTION, dao.getById(created.ticketId)?.syncState)
        assertEquals(OrderSyncErrorCode.UNAUTHENTICATED, dao.getById(created.ticketId)?.syncErrorCode)

        // 2. Transient offline failure -> PENDING_RETRY
        val offlineGateway = RecordingKitchenGateway(uid = "shop_1", outcome = KitchenTicketRemoteOutcome.TransientFailure(IOException("offline")))
        val offlineResult = KitchenTicketSyncEngine.replayPendingTickets(dao, offlineGateway, "shop_1")
        assertEquals(1, offlineResult.transientFailureCount)
        assertEquals(OrderSyncState.PENDING_RETRY, dao.getById(created.ticketId)?.syncState)
        assertEquals(listOf("mut_fixed_2"), offlineGateway.pushedDeltaIds.last())

        // 3. Retry succeeds with the EXACT same mutationId (zero duplicates)
        val onlineGateway = RecordingKitchenGateway(uid = "shop_1", outcome = KitchenTicketRemoteOutcome.Synced)
        val onlineResult = KitchenTicketSyncEngine.replayPendingTickets(dao, onlineGateway, "shop_1")
        assertEquals(1, onlineResult.syncedCount)
        assertEquals(0, onlineResult.remainingPendingCount)
        assertEquals(listOf("mut_fixed_2"), onlineGateway.pushedDeltaIds.last())
        assertFalse(dao.getById(created.ticketId)!!.syncPending)
    }

    @Test
    fun `KdsCoordinator enqueues background sync on offline and transient failure, not on synced or permission denied`() = runBlocking {
        // Offline -> enqueues background sync
        val dao = InMemoryKitchenTicketDao()
        var enqueueCount = 0
        val offlineCoord = KdsCoordinator(
            shopId = "shop_1",
            dao = dao,
            remoteGateway = RecordingKitchenGateway(uid = "shop_1", outcome = KitchenTicketRemoteOutcome.Synced),
            deviceIdProvider = { "dev_counter" },
            isOnlineProvider = { false },
            onEnqueueBackgroundSync = { enqueueCount++ }
        )
        offlineCoord.emitTicketForOrder(sampleOrder(id = "ord_off"), kdsEnabled = true, isQuickCheckout = false)
        assertEquals(1, enqueueCount)
        assertTrue(dao.getByOrderId("ord_off")!!.syncPending)

        // Online + TransientFailure -> enqueues background sync
        enqueueCount = 0
        val transientCoord = KdsCoordinator(
            shopId = "shop_1",
            dao = dao,
            remoteGateway = RecordingKitchenGateway(uid = "shop_1", outcome = KitchenTicketRemoteOutcome.TransientFailure(IOException("timeout"))),
            deviceIdProvider = { "dev_counter" },
            isOnlineProvider = { true },
            onEnqueueBackgroundSync = { enqueueCount++ }
        )
        transientCoord.emitTicketForOrder(sampleOrder(id = "ord_tr"), kdsEnabled = true, isQuickCheckout = false)
        assertEquals(1, enqueueCount)
        assertEquals(OrderSyncState.PENDING_RETRY, dao.getByOrderId("ord_tr")!!.syncState)

        // Online + PermissionDenied -> does NOT enqueue retry loop
        enqueueCount = 0
        val permCoord = KdsCoordinator(
            shopId = "shop_1",
            dao = dao,
            remoteGateway = RecordingKitchenGateway(uid = "shop_1", outcome = KitchenTicketRemoteOutcome.PermissionDenied(SecurityException("denied"))),
            deviceIdProvider = { "dev_counter" },
            isOnlineProvider = { true },
            onEnqueueBackgroundSync = { enqueueCount++ }
        )
        permCoord.emitTicketForOrder(sampleOrder(id = "ord_perm"), kdsEnabled = true, isQuickCheckout = false)
        assertEquals(0, enqueueCount)
        assertEquals(OrderSyncState.NEEDS_ATTENTION, dao.getByOrderId("ord_perm")!!.syncState)

        // Online + Synced -> clears syncPending and does NOT enqueue
        enqueueCount = 0
        val syncedCoord = KdsCoordinator(
            shopId = "shop_1",
            dao = dao,
            remoteGateway = RecordingKitchenGateway(uid = "shop_1", outcome = KitchenTicketRemoteOutcome.Synced),
            deviceIdProvider = { "dev_counter" },
            isOnlineProvider = { true },
            onEnqueueBackgroundSync = { enqueueCount++ }
        )
        syncedCoord.emitTicketForOrder(sampleOrder(id = "ord_ok"), kdsEnabled = true, isQuickCheckout = false)
        assertEquals(0, enqueueCount)
        assertFalse(dao.getByOrderId("ord_ok")!!.syncPending)
    }

    @Test
    fun `queue ordering uses receiptSeq instead of device clock and scopes active board to current shift`() {
        val lateClockEarlySeq = KdsStateMachine.createTicketForOrder(
            shopId = "shop_1",
            order = sampleOrder(id = "ord_1", businessDate = "2026-12-23"),
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 1L,
            deviceId = "dev_a",
            nowMillis = 999_999_999L
        )!!.ticket
        val earlyClockLateSeq = KdsStateMachine.createTicketForOrder(
            shopId = "shop_1",
            order = sampleOrder(id = "ord_2", businessDate = "2026-12-23"),
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 2L,
            deviceId = "dev_b",
            nowMillis = 100L
        )!!.ticket
        val oldShiftTicket = KdsStateMachine.createTicketForOrder(
            shopId = "shop_1",
            order = sampleOrder(id = "ord_old", businessDate = "2026-12-22"),
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 1L,
            deviceId = "dev_b"
        )!!.ticket

        val active = KdsStateMachine.filterActiveShiftTickets(
            listOf(earlyClockLateSeq, oldShiftTicket, lateClockEarlySeq),
            todayBusinessDate = "2026-12-23"
        )
        assertEquals(listOf("kt_ord_1", "kt_ord_2"), active.map { it.ticketId })

        val history = KdsStateMachine.filterHistoryTickets(
            listOf(earlyClockLateSeq, oldShiftTicket, lateClockEarlySeq),
            todayBusinessDate = "2026-12-23"
        )
        assertEquals(listOf("kt_ord_old"), history.map { it.ticketId })
    }

    @Test
    fun `CapabilityGate isolates KITCHEN mode and applies Owner PIN only when enabled and configured`() {
        assertFalse(CapabilityGate.hasCapability(DeviceRole.KITCHEN, Capability.VIEW_REPORTS, kdsEnabled = true))
        assertFalse(CapabilityGate.hasCapability(DeviceRole.KITCHEN, Capability.EDIT_MASTER_MENU, kdsEnabled = true))
        assertFalse(CapabilityGate.hasCapability(DeviceRole.KITCHEN, Capability.SETTLE_BILL, kdsEnabled = true))
        assertTrue(CapabilityGate.hasCapability(DeviceRole.KITCHEN, Capability.VIEW_KITCHEN_QUEUE, kdsEnabled = true))
        assertTrue(CapabilityGate.hasCapability(DeviceRole.KITCHEN, Capability.MARK_STOCKOUT, kdsEnabled = true))
        assertFalse(CapabilityGate.hasCapability(DeviceRole.COUNTER, Capability.VIEW_KITCHEN_QUEUE, kdsEnabled = false))
        assertTrue(CapabilityGate.hasCapability(DeviceRole.COUNTER, Capability.SETTLE_BILL, kdsEnabled = false))

        assertFalse(CapabilityGate.requiresOwnerPin(ownerPinGuardEnabled = false, hasConfiguredPin = true, PinProtectedTarget.EXIT_KITCHEN_MODE))
        assertFalse(CapabilityGate.requiresOwnerPin(ownerPinGuardEnabled = true, hasConfiguredPin = false, PinProtectedTarget.REPORTS))
        assertTrue(CapabilityGate.requiresOwnerPin(ownerPinGuardEnabled = true, hasConfiguredPin = true, PinProtectedTarget.EXIT_KITCHEN_MODE))
        assertTrue(CapabilityGate.requiresOwnerPin(ownerPinGuardEnabled = true, hasConfiguredPin = true, PinProtectedTarget.REPORTS))
        assertTrue(CapabilityGate.requiresOwnerPin(ownerPinGuardEnabled = true, hasConfiguredPin = true, PinProtectedTarget.MENU_MASTER))
    }

    @Test
    fun `MIGRATION_4_5 preserves v4 orders and drafts while creating kitchen_tickets and kitchen_deltas`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbName = "migration_4_5_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(
                    object : SupportSQLiteOpenHelper.Callback(4) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `orders` (`orderId` TEXT NOT NULL, `totalPaise` INTEGER NOT NULL, PRIMARY KEY(`orderId`))"
                            )
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `order_drafts` (`uid` TEXT NOT NULL, `customerName` TEXT NOT NULL, PRIMARY KEY(`uid`))"
                            )
                        }

                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                    }
                )
                .build()
        )
        val db = helper.writableDatabase
        db.execSQL("INSERT INTO orders (orderId, totalPaise) VALUES ('ord_v4_keep', 25000)")
        db.execSQL("INSERT INTO order_drafts (uid, customerName) VALUES ('shop_1', 'Walk-in')")

        KadaiLocalDatabase.MIGRATION_4_5.migrate(db)

        db.query("SELECT totalPaise FROM orders WHERE orderId = 'ord_v4_keep'").use {
            assertTrue(it.moveToFirst())
            assertEquals(25000L, it.getLong(0))
        }
        db.query("SELECT customerName FROM order_drafts WHERE uid = 'shop_1'").use {
            assertTrue(it.moveToFirst())
            assertEquals("Walk-in", it.getString(0))
        }
        db.query("SELECT name FROM sqlite_master WHERE type='table' AND name IN ('kitchen_tickets', 'kitchen_deltas')").use {
            val tables = buildSet {
                while (it.moveToNext()) add(it.getString(0))
            }
            assertEquals(setOf("kitchen_tickets", "kitchen_deltas"), tables)
        }
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `partial stockout reconciles counter bill down from 500 to 300 rupees when 200 rupee item is cancelled`() {
        val lines = listOf(
            OrderLine(itemId = "i1", itemName = "Idli", categoryId = "c1", categoryName = "Tiffin", unitPricePaise = 5000L, quantity = 2L), // 100
            OrderLine(itemId = "i2", itemName = "Biryani", categoryId = "c2", categoryName = "Mains", unitPricePaise = 20000L, quantity = 1L), // 200
            OrderLine(itemId = "i3", itemName = "Chai", categoryId = "c3", categoryName = "Drinks", unitPricePaise = 2500L, quantity = 2L), // 50
            OrderLine(itemId = "i4", itemName = "Masala Dosa", categoryId = "c1", categoryName = "Tiffin", unitPricePaise = 15000L, quantity = 1L) // 150
        )
        val order = sampleOrder(id = "ord_500", lines = lines)
        assertEquals(50_000L, order.totalPaise)

        val ticket = KdsStateMachine.createTicketForOrder(
            shopId = "shop_1",
            order = order,
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 1L,
            deviceId = "dev_counter"
        )!!.ticket

        val biryaniKey = KdsStateMachine.buildLineKey(lines[1])
        val afterStockout = KdsStateMachine.markItemOutOfStockOrCancel(
            ticket = ticket,
            lineKey = biryaniKey,
            reason = KitchenCancelReason.OUT_OF_STOCK,
            deviceId = "dev_kitchen"
        ).getOrThrow().ticket

        val reconciledLines = KdsStateMachine.reconcileOrderLinesWithTicket(order.lines, afterStockout)
        assertEquals(3, reconciledLines.size)
        assertFalse(reconciledLines.any { it.itemId == "i2" })
        assertEquals(30_000L, reconciledLines.sumOf { it.lineTotalPaise })
    }

    @Test
    fun `sequential stockout of last remaining item and full ticket cancellation produce empty reconciled lines`() {
        val singleItemOrder = sampleOrder(
            id = "ord_single",
            lines = listOf(OrderLine("i1", "Pongal", "c1", "Tiffin", 7000L, 1L))
        )
        val ticket = KdsStateMachine.createTicketForOrder(
            shopId = "shop_1",
            order = singleItemOrder,
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 2L,
            deviceId = "dev_counter"
        )!!.ticket

        val lastItemStockout = KdsStateMachine.markItemOutOfStockOrCancel(
            ticket = ticket,
            lineKey = KdsStateMachine.buildLineKey(singleItemOrder.lines.first()),
            reason = KitchenCancelReason.OUT_OF_STOCK,
            deviceId = "dev_kitchen"
        ).getOrThrow().ticket

        assertEquals(TicketStatus.CANCELLED, lastItemStockout.status)
        assertTrue(KdsStateMachine.reconcileOrderLinesWithTicket(singleItemOrder.lines, lastItemStockout).isEmpty())

        // Full ticket cancellation on multi-item ticket also empties reconciled lines
        val multiOrder = sampleOrder(id = "ord_multi")
        val multiTicket = KdsStateMachine.createTicketForOrder(
            shopId = "shop_1",
            order = multiOrder,
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 3L,
            deviceId = "dev_counter"
        )!!.ticket
        val fullCancelled = KdsStateMachine.cancelTicket(
            ticket = multiTicket,
            reason = KitchenCancelReason.OUT_OF_STOCK,
            deviceId = "dev_kitchen"
        ).getOrThrow().ticket
        assertTrue(KdsStateMachine.reconcileOrderLinesWithTicket(multiOrder.lines, fullCancelled).isEmpty())
    }

    @Test
    fun `re-adding previously stocked-out item revives ticket item to QUEUED and preserves it in bill`() {
        val order = sampleOrder(id = "ord_revive")
        val ticket = KdsStateMachine.createTicketForOrder(
            shopId = "shop_1",
            order = order,
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 4L,
            deviceId = "dev_counter"
        )!!.ticket

        val idliKey = KdsStateMachine.buildLineKey(order.lines[0])
        val withIdliStockout = KdsStateMachine.markItemOutOfStockOrCancel(
            ticket = ticket,
            lineKey = idliKey,
            reason = KitchenCancelReason.OUT_OF_STOCK,
            deviceId = "dev_kitchen"
        ).getOrThrow().ticket

        // Initially reconciliation strips Idli
        assertEquals(listOf("dosa"), KdsStateMachine.reconcileOrderLinesWithTicket(order.lines, withIdliStockout).map { it.itemId })

        // Later, Counter explicitly re-adds Idli (e.g., item came back in stock)
        val revived = KdsStateMachine.computeOrderDelta(
            existing = withIdliStockout,
            nextLines = order.lines,
            deviceId = "dev_counter"
        )!!
        val idliTicketItem = revived.ticket.items.first { it.itemId == "idli" }
        assertEquals(TicketItemStatus.QUEUED, idliTicketItem.status)
        assertNull(idliTicketItem.cancelReason)
        assertFalse(idliTicketItem.chefCancelledUnacked)
        assertFalse(revived.ticket.hasUnackedChefCancellation)
        assertTrue(revived.deltas.any { it.deltaType == KitchenDeltaType.ADDED && it.itemId == "idli" })

        val reconciledAfterRevival = KdsStateMachine.reconcileOrderLinesWithTicket(order.lines, revived.ticket)
        assertEquals(listOf("idli", "dosa"), reconciledAfterRevival.map { it.itemId })
        assertEquals(14_000L, reconciledAfterRevival.sumOf { it.lineTotalPaise })
    }

    @Test
    fun `PreviewSandboxRepository supports 0-paise remaining lines and dine-in seat release on cancel`() = runBlocking {
        val sandboxUid = com.example.security.AuthEnvironmentGuard.PREVIEW_SANDBOX_UID
        val repo = com.example.data.repository.PreviewSandboxRepository(isAllowed = true)
        val tables = repo.observeTables(sandboxUid).first().items
        val firstTable = tables.firstOrNull { it.freeSeats >= 2L }
        assertNotNull(firstTable)

        val complimentaryOrder = RestaurantOrder(
            id = "ord_free_addon",
            requestId = "ord_free_addon",
            orderType = OrderType.DINE_IN.name,
            status = OrderStatus.ORDERED.name,
            tableId = firstTable!!.id,
            tableName = firstTable.name,
            peopleCount = 2L,
            takeawayCode = "D-099",
            businessDate = "2026-12-23",
            lines = listOf(
                OrderLine("i_main", "Biryani", "c1", "Mains", 20000L, 1L),
                OrderLine("i_free", "Salan", "c1", "Sides", 0L, 1L)
            ),
            totalPaise = 20000L
        )
        assertTrue(repo.createOrder(complimentaryOrder, isOnline = true).isSuccess)

        // Partial stockout removes Biryani, leaving complimentary 0-paise Salan
        assertTrue(repo.updateOrderLines("ord_free_addon", listOf(complimentaryOrder.lines[1]), isOnline = true).isSuccess)
        val updated = repo.observeOrders(sandboxUid).first().items.first { it.id == "ord_free_addon" }
        assertEquals(0L, updated.totalPaise)
        assertEquals(1, updated.lines.size)

        // Cancelling the order releases occupied seats cleanly
        val occupiedBeforeCancel = repo.observeTables(sandboxUid).first().items.first { it.id == firstTable.id }.occupiedSeats
        assertTrue(occupiedBeforeCancel >= 2L)
        assertTrue(repo.cancelOrder(updated, isOnline = true).isSuccess)
        val cancelled = repo.observeOrders(sandboxUid).first().items.first { it.id == "ord_free_addon" }
        assertEquals(OrderStatus.CANCELLED.name, cancelled.status)
        val occupiedAfterCancel = repo.observeTables(sandboxUid).first().items.first { it.id == firstTable.id }.occupiedSeats
        assertEquals((occupiedBeforeCancel - 2L).coerceAtLeast(0L), occupiedAfterCancel)
    }

    @Test
    fun `post-SERVED mid-meal add-on reopens ticket to NEW, preserves round-1 DONE items, and round-2 stockout transitions to READY`() {
        val baseOrder = sampleOrder(
            id = "ord_round2",
            lines = listOf(
                OrderLine("idli", "Idli", "c1", "Tiffin", 4000L, 2L),
                OrderLine("dosa", "Plain Dosa", "c1", "Tiffin", 6000L, 1L)
            )
        )
        val created = KdsStateMachine.createTicketForOrder(
            shopId = "shop_1",
            order = baseOrder,
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 10L,
            deviceId = "dev_counter"
        )!!.ticket
        val ready = KdsStateMachine.advanceTicketStatus(created, TicketStatus.READY, "dev_kitchen").getOrThrow().ticket
        val served = KdsStateMachine.advanceTicketStatus(ready, TicketStatus.SERVED, "dev_counter").getOrThrow().ticket
        assertEquals(TicketStatus.SERVED, served.status)

        // Customer adds +1 Filter Coffee & +1 extra Plain Dosa while eating
        val nextLines = listOf(
            baseOrder.lines[0],
            baseOrder.lines[1].copy(quantity = 2L),
            OrderLine("coffee", "Filter Coffee", "c2", "Drinks", 3000L, 1L)
        )
        val reopened = KdsStateMachine.computeOrderDelta(served, nextLines, "dev_counter")!!
        assertEquals(TicketStatus.NEW, reopened.ticket.status)
        assertTrue(reopened.ticket.status.isActiveBoard)
        assertTrue(reopened.ticket.hasUnreadDelta)
        assertEquals(2, reopened.ticket.totalDeltaQtyHighlight)
        // Round-1 Idli stays DONE; bumped Dosa moves to QUEUED with deltaPendingQty = 1; new Coffee is QUEUED with deltaPendingQty = 1
        val idli = reopened.ticket.items.first { it.itemId == "idli" }
        val dosa = reopened.ticket.items.first { it.itemId == "dosa" }
        val coffee = reopened.ticket.items.first { it.itemId == "coffee" }
        assertEquals(TicketItemStatus.DONE, idli.status)
        assertEquals(TicketItemStatus.QUEUED, dosa.status)
        assertEquals(1, dosa.deltaPendingQty)
        assertEquals(TicketItemStatus.QUEUED, coffee.status)
        assertEquals(1, coffee.deltaPendingQty)

        // Chef stocks out Filter Coffee, completes Dosa -> wait, stock out Coffee first then Dosa?
        // Test round-2 stockout directly transitioning reopened NEW ticket to READY when remaining cookable items are DONE
        val dosaDone = KdsStateMachine.advanceItemStatus(reopened.ticket, dosa.lineKey, TicketItemStatus.DONE, "dev_kitchen").getOrThrow().ticket
        assertEquals(TicketStatus.NEW, dosaDone.status)
        val coffeeOut = KdsStateMachine.markItemOutOfStockOrCancel(
            ticket = dosaDone,
            lineKey = coffee.lineKey,
            reason = KitchenCancelReason.OUT_OF_STOCK,
            deviceId = "dev_kitchen"
        ).getOrThrow().ticket
        assertEquals(TicketStatus.READY, coffeeOut.status)
    }

    @Test
    fun `post-SERVED item removal flags NEEDS_ACK and reopens to READY while CANCELLED stays terminal`() {
        val baseOrder = sampleOrder(id = "ord_post_served_rm")
        val created = KdsStateMachine.createTicketForOrder(
            shopId = "shop_1",
            order = baseOrder,
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 11L,
            deviceId = "dev_counter"
        )!!.ticket
        val ready = KdsStateMachine.advanceTicketStatus(created, TicketStatus.READY, "dev_kitchen").getOrThrow().ticket
        val served = KdsStateMachine.advanceTicketStatus(ready, TicketStatus.SERVED, "dev_counter").getOrThrow().ticket

        val removed = KdsStateMachine.computeOrderDelta(served, listOf(baseOrder.lines[0]), "dev_counter")!!
        assertEquals(TicketStatus.READY, removed.ticket.status)
        assertTrue(removed.ticket.status.isActiveBoard)
        val dosa = removed.ticket.items.first { it.itemId == "dosa" }
        assertTrue(dosa.needsAck)

        val cancelled = KdsStateMachine.cancelTicket(created, KitchenCancelReason.CUSTOMER_CHANGE, "dev_kitchen").getOrThrow().ticket
        assertNull(KdsStateMachine.computeOrderDelta(cancelled, baseOrder.lines + OrderLine("tea", "Tea", "c2", "Drinks", 2000L, 1L), "dev_counter"))
    }

    private class RecordingKitchenGateway(
        private val uid: String?,
        private val outcome: KitchenTicketRemoteOutcome
    ) : KitchenTicketRemoteGateway {
        val pushedDeltaIds = mutableListOf<List<String>>()
        override fun currentUserId(): String? = uid
        override fun observeShopTickets(shopId: String): Flow<List<KitchenTicket>> = MutableStateFlow(emptyList())
        override suspend fun pushTicketAndDeltasIdempotently(
            shopId: String,
            ticket: KitchenTicket,
            deltas: List<KitchenDelta>
        ): KitchenTicketRemoteOutcome {
            pushedDeltaIds.add(deltas.map { it.deltaId })
            return outcome
        }
    }

    private class InMemoryKitchenTicketDao : KitchenTicketDao {
        private val tickets = MutableStateFlow<Map<String, KitchenTicketEntity>>(emptyMap())
        private val deltas = MutableStateFlow<Map<String, KitchenDeltaEntity>>(emptyMap())

        override fun observeTicketsForShop(shopId: String): Flow<List<KitchenTicketEntity>> =
            tickets.map { map -> map.values.filter { it.shopId == shopId } }

        override suspend fun getTicketsForShop(shopId: String): List<KitchenTicketEntity> =
            tickets.value.values.filter { it.shopId == shopId }

        override fun observePendingSyncTickets(shopId: String): Flow<List<KitchenTicketEntity>> =
            tickets.map { map -> map.values.filter { it.shopId == shopId && it.syncPending } }

        override suspend fun getPendingSyncTickets(shopId: String, limit: Int): List<KitchenTicketEntity> =
            tickets.value.values.filter { it.shopId == shopId && it.syncPending }.take(limit)

        override suspend fun countPendingSyncTickets(shopId: String): Int =
            tickets.value.values.count { it.shopId == shopId && it.syncPending }

        override suspend fun getById(ticketId: String): KitchenTicketEntity? = tickets.value[ticketId]

        override suspend fun getByOrderId(orderId: String): KitchenTicketEntity? =
            tickets.value.values.firstOrNull { it.orderId == orderId }

        override suspend fun getMaxReceiptSeqForDate(shopId: String, businessDate: String): Long =
            tickets.value.values.filter { it.shopId == shopId && it.businessDate == businessDate }.maxOfOrNull { it.receiptSeq } ?: 0L

        override suspend fun upsertTicket(entity: KitchenTicketEntity) {
            tickets.value = tickets.value + (entity.ticketId to entity)
        }

        override suspend fun upsertTickets(entities: List<KitchenTicketEntity>) {
            tickets.value = tickets.value + entities.associateBy { it.ticketId }
        }

        override suspend fun upsertDeltas(entities: List<KitchenDeltaEntity>) {
            deltas.value = deltas.value + entities.associateBy { it.deltaId }
        }

        override fun observeDeltasForTicket(ticketId: String): Flow<List<KitchenDeltaEntity>> =
            deltas.map { map -> map.values.filter { it.ticketId == ticketId } }

        override suspend fun getPendingDeltasForTicket(ticketId: String): List<KitchenDeltaEntity> =
            deltas.value.values.filter { it.ticketId == ticketId && it.syncPending }

        override suspend fun markTicketSynced(ticketId: String, syncedRevisionSeq: Long) {
            val cur = tickets.value[ticketId] ?: return
            if (cur.revisionSeq <= syncedRevisionSeq) {
                tickets.value = tickets.value + (ticketId to cur.copy(syncPending = false, syncState = OrderSyncState.SYNCED, syncErrorCode = "", syncErrorReason = ""))
            }
        }

        override suspend fun markDeltasSynced(ticketId: String, syncedRevisionSeq: Long) {
            deltas.value = deltas.value.mapValues { (_, d) ->
                if (d.ticketId == ticketId && d.revisionSeq <= syncedRevisionSeq) d.copy(syncPending = false, syncState = OrderSyncState.SYNCED) else d
            }
        }

        override suspend fun markTicketSyncFailure(
            ticketId: String,
            syncState: String,
            errorCode: String,
            errorReason: String,
            attemptedAtMillis: Long
        ) {
            val cur = tickets.value[ticketId] ?: return
            tickets.value = tickets.value + (ticketId to cur.copy(
                syncPending = true,
                syncState = syncState,
                syncErrorCode = errorCode,
                syncErrorReason = errorReason,
                syncAttempts = cur.syncAttempts + 1,
                lastSyncAttemptMillis = attemptedAtMillis
            ))
        }

        override suspend fun markShopPendingTicketsFailure(
            shopId: String,
            syncState: String,
            errorCode: String,
            errorReason: String,
            attemptedAtMillis: Long
        ) {
            tickets.value = tickets.value.mapValues { (_, t) ->
                if (t.shopId == shopId && t.syncPending) {
                    t.copy(syncState = syncState, syncErrorCode = errorCode, syncErrorReason = errorReason, lastSyncAttemptMillis = attemptedAtMillis)
                } else t
            }
        }

        override suspend fun clearTicketsForShop(shopId: String) {
            tickets.value = tickets.value.filterValues { it.shopId != shopId }
        }

        override suspend fun clearDeltasForShop(shopId: String) {
            deltas.value = deltas.value.filterValues { it.shopId != shopId }
        }
    }
}
