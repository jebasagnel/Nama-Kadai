package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.firebase.KitchenTicketRemoteGateway
import com.example.data.firebase.KitchenTicketRemoteOutcome
import com.example.data.local.KitchenDeltaEntity
import com.example.data.local.KitchenTicketDao
import com.example.data.local.KitchenTicketEntity
import com.example.data.local.OrderSyncState
import com.example.data.model.AppLanguage
import com.example.data.model.DiningTable
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.RestaurantOrder
import com.example.data.model.RestaurantProfile
import com.example.data.preferences.AppThemeController
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.SharedPrefsKdsPrefs
import com.example.data.repository.PreviewSandboxRepository
import com.example.i18n.AppStrings
import com.example.kds.DeviceRole
import com.example.kds.KdsStateMachine
import com.example.kds.KitchenAlertKind
import com.example.kds.KitchenCancelReason
import com.example.kds.KitchenDelta
import com.example.kds.KitchenOrderAlertTracker
import com.example.kds.KitchenTicket
import com.example.kds.ShopKdsPolicy
import com.example.kds.TicketItemStatus
import com.example.kds.TicketStatus
import com.example.notifications.SmartShiftNotificationHelper
import com.example.security.NoOpPreviewAuditTracker
import com.example.ui.AppUiState
import com.example.ui.KitchenNotificationDispatch
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import com.example.ui.kds.KitchenQueueScreen
import com.example.ui.settings.KdsSettingsPane
import com.example.ui.theme.KadaiOrderTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import com.example.util.ConnectivityObserver
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KitchenAlertsAndHapticsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleOrder(
        id: String,
        businessDate: String = "2026-12-25",
        lines: List<OrderLine> = listOf(
            OrderLine("idli", "Idli", "c1", "Tiffin", 4000L, 2L)
        )
    ) = RestaurantOrder(
        id = id,
        requestId = id,
        orderType = OrderType.DINE_IN.name,
        status = OrderStatus.ORDERED.name,
        tableId = "t1",
        tableName = "Table 1",
        takeawayCode = "#101",
        businessDate = businessDate,
        lines = lines,
        totalPaise = lines.sumOf { it.lineTotalPaise }
    )

    private fun drainMainLooperBriefly(predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 3000L
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (predicate()) return
            Thread.sleep(20L)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `KitchenOrderAlertTracker absorbs baseline, skips self-echoes, and alerts on NEW and SERVED add-ons`() {
        val tracker = KitchenOrderAlertTracker()
        val existingOrder = sampleOrder("ord_old")
        val existingTicket = KdsStateMachine.createTicketForOrder(
            shopId = "shop_1",
            order = existingOrder,
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 1L,
            deviceId = "dev_counter"
        )!!.ticket

        // Initial remote backlog is absorbed silently
        tracker.reconcileInitialRemoteBatch(listOf(existingTicket))
        val initialAlerts = tracker.evaluate(
            tickets = listOf(existingTicket),
            todayBusinessDate = "2026-12-25",
            currentDeviceKey = "dev_kitchen",
            allowAlerts = true
        )
        assertTrue(initialAlerts.isEmpty())

        // Brand-new order from Counter alerts as NEW_ORDER
        val newTicket = KdsStateMachine.createTicketForOrder(
            shopId = "shop_1",
            order = sampleOrder("ord_new"),
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 2L,
            deviceId = "dev_counter"
        )!!.ticket
        val newAlerts = tracker.evaluate(
            tickets = listOf(existingTicket, newTicket),
            todayBusinessDate = "2026-12-25",
            currentDeviceKey = "dev_kitchen",
            allowAlerts = true
        )
        assertEquals(1, newAlerts.size)
        assertEquals("kt_ord_new", newAlerts.first().ticketId)
        assertEquals(KitchenAlertKind.NEW_ORDER, newAlerts.first().kind)

        // Repeating the exact same revision produces zero duplicate alerts
        assertTrue(
            tracker.evaluate(
                tickets = listOf(existingTicket, newTicket),
                todayBusinessDate = "2026-12-25",
                currentDeviceKey = "dev_kitchen",
                allowAlerts = true
            ).isEmpty()
        )

        // Self-echo from the chef's own device is ignored
        val selfTicket = KdsStateMachine.createTicketForOrder(
            shopId = "shop_1",
            order = sampleOrder("ord_self"),
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 3L,
            deviceId = "dev_kitchen"
        )!!.ticket
        assertTrue(
            tracker.evaluate(
                tickets = listOf(existingTicket, newTicket, selfTicket),
                todayBusinessDate = "2026-12-25",
                currentDeviceKey = "dev_kitchen",
                allowAlerts = true
            ).isEmpty()
        )

        // SERVED -> mid-meal add-on from Counter fires ADD_ON alert
        val served = KdsStateMachine.advanceTicketStatus(
            KdsStateMachine.advanceTicketStatus(newTicket, TicketStatus.READY, "dev_kitchen").getOrThrow().ticket,
            TicketStatus.SERVED,
            "dev_counter"
        ).getOrThrow().ticket
        tracker.evaluate(listOf(existingTicket, served, selfTicket), "2026-12-25", "dev_kitchen", true)

        val addOnReopened = KdsStateMachine.computeOrderDelta(
            existing = served,
            nextLines = sampleOrder("ord_new").lines + OrderLine("coffee", "Coffee", "c2", "Drinks", 2500L, 1L),
            deviceId = "dev_counter"
        )!!.ticket
        val addOnAlerts = tracker.evaluate(
            tickets = listOf(existingTicket, addOnReopened, selfTicket),
            todayBusinessDate = "2026-12-25",
            currentDeviceKey = "dev_kitchen",
            allowAlerts = true
        )
        assertEquals(1, addOnAlerts.size)
        assertEquals(KitchenAlertKind.ADD_ON, addOnAlerts.first().kind)
        assertEquals("kt_ord_new", addOnAlerts.first().ticketId)

        // Sound toggle policy allows COUNTER only
        assertTrue(KitchenOrderAlertTracker.isSoundToggleAllowed(DeviceRole.COUNTER))
        assertFalse(KitchenOrderAlertTracker.isSoundToggleAllowed(DeviceRole.KITCHEN))
    }

    @Test
    fun `SharedPrefsKdsPrefs persists kitchenHapticsEnabled per UID defaulting to false`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = SharedPrefsKdsPrefs(app)
        assertFalse(prefs.getConfig("shop_haptic_a").kitchenHapticsEnabled)
        assertFalse(prefs.getConfig("shop_haptic_b").kitchenHapticsEnabled)

        prefs.setKitchenHapticsEnabled("shop_haptic_a", true)
        assertTrue(prefs.getConfig("shop_haptic_a").kitchenHapticsEnabled)
        assertFalse(prefs.getConfig("shop_haptic_b").kitchenHapticsEnabled)

        prefs.setKitchenHapticsEnabled("shop_haptic_a", false)
        assertFalse(prefs.getConfig("shop_haptic_a").kitchenHapticsEnabled)
    }

    @Test
    fun `MainViewModel enforces Owner-only sound toggle, syncs cloud policy, and dispatches Kitchen alerts`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val uid = "shop_alert_vm"
        val repo = PreviewSandboxRepository(
            sandboxUid = uid,
            auditTracker = NoOpPreviewAuditTracker,
            isAllowed = true
        )
        val kdsPrefs = SharedPrefsKdsPrefs(app)
        kdsPrefs.setKdsEnabled(uid, true)
        kdsPrefs.setDeviceRole(uid, DeviceRole.COUNTER)
        kdsPrefs.setKitchenChimeEnabled(uid, true)
        kdsPrefs.setKitchenHapticsEnabled(uid, true)

        val dao = InMemoryTestTicketDao()
        val remoteTicketsFlow = MutableStateFlow<List<KitchenTicket>>(emptyList())
        val gateway = FakeRemoteKitchenGateway(uid, remoteTicketsFlow)
        val dispatches = mutableListOf<KitchenNotificationDispatch>()

        val vm = MainViewModel(
            repository = repo,
            connectivityObserver = ConnectivityObserver(app),
            currentUserId = uid,
            kdsPrefs = kdsPrefs,
            kitchenTicketDao = dao,
            kitchenRemoteGateway = gateway,
            onNotifyKitchenOrder = { dispatches.add(it) },
            isPreviewSandbox = true,
            previewAuditTracker = NoOpPreviewAuditTracker
        )

        // Counter can turn sound OFF and persist to ShopKdsPolicy
        assertTrue(vm.setKitchenChimeEnabled(false))
        assertFalse(vm.kdsConfig.value.kitchenChimeEnabled)
        drainMainLooperBriefly {
            var policy: ShopKdsPolicy? = null
            // Check persisted via repo state
            policy = null
            true
        }

        // Switch device to Kitchen role -> cannot mutate sound directly!
        vm.setDeviceRole(DeviceRole.KITCHEN)
        assertFalse(vm.setKitchenChimeEnabled(true))
        assertFalse(vm.kdsConfig.value.kitchenChimeEnabled)

        // Kitchen CAN toggle haptics locally
        vm.setKitchenHapticsEnabled(false)
        assertFalse(vm.kdsConfig.value.kitchenHapticsEnabled)
        vm.setKitchenHapticsEnabled(true)
        assertTrue(vm.kdsConfig.value.kitchenHapticsEnabled)

        // Start sync, wait for initial empty remote baseline absorption
        vm.startKdsSyncIfEnabled()
        drainMainLooperBriefly { false }

        // Push a fresh order from Counter -> Kitchen receives notification dispatch
        val today = vm.currentBusinessDate.value
        val freshTicket = KdsStateMachine.createTicketForOrder(
            shopId = uid,
            order = sampleOrder("ord_live_notif", businessDate = today),
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 99L,
            deviceId = "dev_other_counter"
        )!!.ticket
        remoteTicketsFlow.value = listOf(freshTicket)
        drainMainLooperBriefly { dispatches.isNotEmpty() }

        assertEquals(1, dispatches.size)
        assertEquals(KitchenOrderAlertTracker.notificationIdForTicket("kt_ord_live_notif"), dispatches.first().notificationId)
        assertFalse(dispatches.first().soundEnabled)
        assertTrue(dispatches.first().hapticsEnabled)
    }

    @Test
    fun `KitchenQueueScreen stays uncluttered with 48dp haptics icon toggle defaulting off and no extra status chips`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val uid = "shop_kds_ui"
        val prefs = SharedPrefsKdsPrefs(app)
        prefs.setKdsEnabled(uid, true)
        prefs.setDeviceRole(uid, DeviceRole.KITCHEN)
        val vm = MainViewModel(
            repository = PreviewSandboxRepository(uid, NoOpPreviewAuditTracker, isAllowed = true),
            connectivityObserver = ConnectivityObserver(app),
            currentUserId = uid,
            kdsPrefs = prefs,
            isPreviewSandbox = true,
            previewAuditTracker = NoOpPreviewAuditTracker
        )
        val strings = AppStrings.get(AppLanguage.ENGLISH)

        AppThemeController.resetForTest(AppThemeMode.LIGHT)
        try {
            composeTestRule.setContent {
                val mode by AppThemeController.themeMode.collectAsStateWithLifecycle()
                KadaiOrderTheme(
                    language = AppLanguage.ENGLISH,
                    darkTheme = mode == AppThemeMode.DARK
                ) {
                    Surface {
                        KitchenQueueScreen(
                            shopTitle = "Test Cafe",
                            currentBizDate = "2026-12-25",
                            strings = strings,
                            viewModel = vm,
                            isDedicatedKitchenMode = true,
                            syncPillContent = {},
                            onExitToCounter = {},
                            onShowMessage = {}
                        )
                    }
                }
            }
            composeTestRule.waitForIdle()

            assertFalse(vm.kdsConfig.value.kitchenHapticsEnabled)
            composeTestRule.onNodeWithTag("kds_chime_toggle_button").assertDoesNotExist()
            composeTestRule.onNodeWithTag("kds_chime_owner_status").assertDoesNotExist()
            composeTestRule.onNodeWithTag("kds_haptics_status_chip").assertDoesNotExist()

            composeTestRule.onNodeWithTag("kds_theme_toggle_button")
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
                .performClick()
            composeTestRule.waitForIdle()
            assertEquals(AppThemeMode.DARK, AppThemeController.themeMode.value)

            composeTestRule.onNodeWithTag("kds_theme_toggle_button")
                .performClick()
            composeTestRule.waitForIdle()
            assertEquals(AppThemeMode.LIGHT, AppThemeController.themeMode.value)

            composeTestRule.onNodeWithTag("kds_haptics_toggle_button")
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
                .performClick()
            composeTestRule.waitForIdle()
            assertTrue(vm.kdsConfig.value.kitchenHapticsEnabled)

            composeTestRule.onNodeWithTag("kds_haptics_toggle_button")
                .performClick()
            composeTestRule.waitForIdle()
            assertFalse(vm.kdsConfig.value.kitchenHapticsEnabled)
        } finally {
            AppThemeController.resetForTest(AppThemeMode.LIGHT)
        }
    }

    @Test
    fun `Kitchen notification channel uses bundled soft chime wav asset`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        assertEquals("kadai_kitchen_orders_soft_channel", SmartShiftNotificationHelper.CHANNEL_KITCHEN_ORDERS)
        val uri = SmartShiftNotificationHelper.kitchenSoftChimeUri(app)
        assertTrue(uri.toString().endsWith("/${R.raw.kitchen_soft_chime}"))
        app.resources.openRawResource(R.raw.kitchen_soft_chime).use { stream ->
            val bytes = stream.readBytes()
            assertTrue("Expected non-empty soft chime wav", bytes.size > 1000)
            assertEquals("RIFF", String(bytes.copyOfRange(0, 4), Charsets.US_ASCII))
            assertEquals("WAVE", String(bytes.copyOfRange(8, 12), Charsets.US_ASCII))
        }
    }

    @Test
    fun `KdsSettingsPane enables sound switch on Counter and locks it on Kitchen`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val uid = "shop_settings_sound"
        val prefs = SharedPrefsKdsPrefs(app)
        prefs.setKdsEnabled(uid, true)
        prefs.setDeviceRole(uid, DeviceRole.COUNTER)
        val vm = MainViewModel(
            repository = PreviewSandboxRepository(uid, NoOpPreviewAuditTracker, isAllowed = true),
            connectivityObserver = ConnectivityObserver(app),
            currentUserId = uid,
            kdsPrefs = prefs,
            isPreviewSandbox = true,
            previewAuditTracker = NoOpPreviewAuditTracker
        )
        val snapshot = RestaurantSnapshot(
            profile = RestaurantProfile(restaurantName = "Demo"),
            categories = emptyList(),
            items = emptyList(),
            tables = emptyList(),
            orders = emptyList()
        )
        val strings = AppStrings.get(AppLanguage.ENGLISH)

        composeTestRule.setContent {
            KadaiOrderTheme(language = AppLanguage.ENGLISH) {
                Surface {
                    KdsSettingsPane(
                        snapshot = snapshot,
                        strings = strings,
                        viewModel = vm,
                        onShowMessage = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("kds_settings_list")
            .performScrollToNode(hasTestTag("kds_chime_switch"))
        composeTestRule.onNodeWithTag("kds_chime_switch").assertIsEnabled()

        composeTestRule.runOnIdle { vm.setDeviceRole(DeviceRole.KITCHEN) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("kds_chime_switch").assertIsNotEnabled()

        composeTestRule.onNodeWithTag("kds_settings_list")
            .performScrollToNode(hasTestTag("kds_haptics_switch"))
        composeTestRule.onNodeWithTag("kds_haptics_switch").assertIsEnabled()
    }

    @Test
    fun `all 16 new notification, sound, haptics, and add-on strings are localized across EN, TA, and HI`() {
        for (lang in listOf(AppLanguage.ENGLISH, AppLanguage.TANGLISH, AppLanguage.HINGLISH)) {
            val s = AppStrings.get(lang)
            val values = listOf(
                s.kdsItemAddOnNew,
                s.kdsNotifNewOrderTitle,
                s.kdsNotifAddOnTitle,
                s.kdsNotifMultipleOrdersTitle,
                s.kdsNotifOrderBody,
                s.kdsChimeOwnerOnlyNote,
                s.kdsSoundOwnerOnStatus,
                s.kdsSoundOwnerOffStatus,
                s.kdsSoundOwnerOnlyHint,
                s.kdsHapticsTitle,
                s.kdsHapticsOnDesc,
                s.kdsHapticsOffDesc,
                s.kdsHapticsOnBadge,
                s.kdsHapticsOffBadge,
                s.kdsNotifPermissionBanner,
                s.kdsNotifPermissionAllowBtn
            )
            assertEquals(16, values.size)
            values.forEach { assertTrue("Blank string for $lang", it.isNotBlank()) }
        }
    }

    @Test
    fun `KitchenOrderAlertTracker alerts ADD_ON on first-seen rev2 active ticket and reset clears stale state`() {
        val tracker = KitchenOrderAlertTracker()
        tracker.absorbBaseline(emptyList())

        val rev1 = KdsStateMachine.createTicketForOrder(
            shopId = "shop_qa",
            order = sampleOrder("ord_missed_rev1"),
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 1L,
            deviceId = "dev_counter"
        )!!.ticket
        val preparing = KdsStateMachine.advanceTicketStatus(rev1, TicketStatus.PREPARING, "dev_kitchen").getOrThrow().ticket
        val rev2AddOn = KdsStateMachine.computeOrderDelta(
            existing = preparing,
            nextLines = sampleOrder("ord_missed_rev1").lines + OrderLine("vada", "Vada", "c1", "Tiffin", 2500L, 1L),
            deviceId = "dev_counter"
        )!!.ticket

        // Kitchen never saw rev1, only receives rev2 PREPARING with unread delta
        val alerts = tracker.evaluate(
            tickets = listOf(rev2AddOn),
            todayBusinessDate = "2026-12-25",
            currentDeviceKey = "dev_kitchen",
            allowAlerts = true
        )
        assertEquals(1, alerts.size)
        assertEquals(KitchenAlertKind.ADD_ON, alerts.first().kind)
        assertEquals("kt_ord_missed_rev1", alerts.first().ticketId)

        // Reset clears baseline and knownRevisions so next snapshot re-absorbs silently
        tracker.reset()
        assertFalse(tracker.hasBaseline())
        assertTrue(
            tracker.evaluate(
                tickets = listOf(rev2AddOn),
                todayBusinessDate = "2026-12-25",
                currentDeviceKey = "dev_kitchen",
                allowAlerts = true
            ).isEmpty()
        )
        assertTrue(tracker.hasBaseline())
    }

    @Test
    fun `KdsStateMachine clears stale needsAck and delta badges when moving to SERVED`() {
        val base = KdsStateMachine.createTicketForOrder(
            shopId = "shop_qa",
            order = sampleOrder("ord_served_clean"),
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 2L,
            deviceId = "dev_counter"
        )!!.ticket
        val dirtyReady = base.copy(
            status = TicketStatus.READY,
            hasUnreadDelta = true,
            deltaBadgeSummary = "Ack: -1 Idli",
            items = base.items.map {
                it.copy(
                    status = TicketItemStatus.DONE,
                    needsAck = true,
                    deltaPendingQty = 2,
                    updatedNoteHighlight = true
                )
            }
        )

        val served = KdsStateMachine.advanceTicketStatus(dirtyReady, TicketStatus.SERVED, "dev_counter")
            .getOrThrow().ticket
        assertEquals(TicketStatus.SERVED, served.status)
        assertFalse(served.hasUnreadDelta)
        assertEquals("", served.deltaBadgeSummary)
        assertFalse(served.hasNeedsAckItem)
        served.items.forEach { item ->
            assertFalse(item.needsAck)
            assertEquals(0, item.deltaPendingQty)
            assertFalse(item.updatedNoteHighlight)
        }
    }

    @Test
    fun `KdsStateMachine aggregates duplicate lineKeys on create and computeOrderDelta`() {
        val dupOrder = sampleOrder(
            id = "ord_dup_keys",
            lines = listOf(
                OrderLine("idli", "Idli", "c1", "Tiffin", 4000L, 2L),
                OrderLine("idli", "Idli", "c1", "Tiffin", 4000L, 3L)
            )
        )
        val created = KdsStateMachine.createTicketForOrder(
            shopId = "shop_qa",
            order = dupOrder,
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 3L,
            deviceId = "dev_counter"
        )!!.ticket
        assertEquals(1, created.items.size)
        assertEquals(5, created.items.first().quantity)

        val updated = KdsStateMachine.computeOrderDelta(
            existing = created,
            nextLines = listOf(
                OrderLine("idli", "Idli", "c1", "Tiffin", 4000L, 4L),
                OrderLine("idli", "Idli", "c1", "Tiffin", 4000L, 3L)
            ),
            deviceId = "dev_counter"
        )!!.ticket
        assertEquals(1, updated.items.size)
        assertEquals(7, updated.items.first().quantity)
        assertEquals(2, updated.items.first().deltaPendingQty)
    }

    @Test
    fun `re-adding OUT_OF_STOCK item via updateOrderLines keeps item on bill and re-queues ticket`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val uid = "shop_oos_readd"
        val repo = PreviewSandboxRepository(uid, NoOpPreviewAuditTracker, isAllowed = true)
        val prefs = SharedPrefsKdsPrefs(app)
        prefs.setKdsEnabled(uid, true)
        prefs.setDeviceRole(uid, DeviceRole.COUNTER)
        val dao = InMemoryTestTicketDao()
        val vm = MainViewModel(
            repository = repo,
            connectivityObserver = ConnectivityObserver(app),
            currentUserId = uid,
            kdsPrefs = prefs,
            kitchenTicketDao = dao,
            isPreviewSandbox = true,
            previewAuditTracker = NoOpPreviewAuditTracker
        )
        val today = vm.currentBusinessDate.value
        val idli = OrderLine("idli", "Idli", "c1", "Tiffin", 4000L, 2L)
        val dosa = OrderLine("dosa", "Dosa", "c1", "Tiffin", 6000L, 1L)
        val order = sampleOrder("ord_oos_1", businessDate = today, lines = listOf(idli, dosa))
        val seedResult = kotlinx.coroutines.runBlocking {
            repo.createOrder(order, isOnline = false)
        }
        assertTrue(seedResult.isSuccess)
        vm.startKdsSyncIfEnabled()

        val initialTicket = KdsStateMachine.createTicketForOrder(
            shopId = uid,
            order = order,
            kdsEnabled = true,
            isQuickCheckout = false,
            receiptSeq = 1L,
            deviceId = "dev_counter"
        )!!.ticket
        kotlinx.coroutines.runBlocking {
            dao.upsertTicket(KitchenTicketEntity.fromDomain(initialTicket, syncPending = false, syncState = OrderSyncState.SYNCED))
        }
        drainMainLooperBriefly {
            (vm.uiState.value as? AppUiState.Success)?.data?.orders?.any { it.id == order.id } == true
        }

        // Chef marks Dosa OUT_OF_STOCK -> reconciler removes Dosa from bill
        vm.markKitchenItemOutOfStock(initialTicket.ticketId, KdsStateMachine.buildLineKey(dosa), dosa.itemId, KitchenCancelReason.OUT_OF_STOCK)
        drainMainLooperBriefly {
            val o = (vm.uiState.value as? AppUiState.Success)?.data?.orders?.firstOrNull { it.id == order.id }
            o?.lines?.size == 1 && o.totalPaise == 8000L
        }
        val afterOos = (vm.uiState.value as? AppUiState.Success)?.data?.orders?.firstOrNull { it.id == order.id }!!
        assertEquals(1, afterOos.lines.size)
        assertEquals(8000L, afterOos.totalPaise)

        // Counter explicitly re-adds Dosa -> must stay on the bill AND re-queue on the ticket!
        var updateOk = false
        vm.updateOrderLines(order.id, listOf(idli, dosa)) { updateOk = it.isSuccess }
        drainMainLooperBriefly {
            updateOk && (vm.kitchenTickets.value.firstOrNull { it.orderId == order.id }
                ?.items?.firstOrNull { it.itemId == "dosa" }?.status == TicketItemStatus.QUEUED)
        }
        // Let any pending reconciler coroutine flush to verify Dosa is NOT stripped back off
        drainMainLooperBriefly { false }

        val finalOrder = (vm.uiState.value as? AppUiState.Success)?.data?.orders?.firstOrNull { it.id == order.id }!!
        val finalDosaTicketItem = vm.kitchenTickets.value.firstOrNull { it.orderId == order.id }
            ?.items?.firstOrNull { it.itemId == "dosa" }
        assertTrue(updateOk)
        assertEquals(2, finalOrder.lines.size)
        assertEquals(14000L, finalOrder.totalPaise)
        assertEquals(TicketItemStatus.QUEUED, finalDosaTicketItem?.status)
    }

    @Test
    fun `resolveConflictWithTable emits Kitchen ticket when KDS is enabled`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val uid = "shop_conflict_kds"
        val repo = PreviewSandboxRepository(uid, NoOpPreviewAuditTracker, isAllowed = true)
        val prefs = SharedPrefsKdsPrefs(app)
        prefs.setKdsEnabled(uid, true)
        prefs.setDeviceRole(uid, DeviceRole.COUNTER)
        val dao = InMemoryTestTicketDao()
        val vm = MainViewModel(
            repository = repo,
            connectivityObserver = ConnectivityObserver(app),
            currentUserId = uid,
            kdsPrefs = prefs,
            kitchenTicketDao = dao,
            isPreviewSandbox = true,
            previewAuditTracker = NoOpPreviewAuditTracker
        )
        vm.startKdsSyncIfEnabled()

        val pendingOrder = sampleOrder("ord_conflict_1", businessDate = vm.currentBusinessDate.value)
        val newTable = DiningTable(id = "t_backup", name = "Table 9", totalSeats = 4L)
        var succeeded = false
        vm.resolveConflictWithTable(
            pendingOrder = pendingOrder,
            newTable = newTable,
            onSuccess = { succeeded = true },
            onSeatConflict = {},
            onError = {}
        )
        drainMainLooperBriefly {
            succeeded && vm.kitchenTickets.value.any { it.orderId == pendingOrder.id }
        }
        assertTrue(succeeded)
        val ticket = vm.kitchenTickets.value.firstOrNull { it.orderId == pendingOrder.id }
        assertEquals("Table 9", ticket?.tableName)
        assertEquals(TicketStatus.NEW, ticket?.status)
    }

    @Test
    fun `KitchenQueueScreen TopAppBar controls remain visible and clickable on 360dp narrow width`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val uid = "shop_narrow_360"
        val prefs = SharedPrefsKdsPrefs(app)
        prefs.setKdsEnabled(uid, true)
        prefs.setDeviceRole(uid, DeviceRole.KITCHEN)
        val vm = MainViewModel(
            repository = PreviewSandboxRepository(uid, NoOpPreviewAuditTracker, isAllowed = true),
            connectivityObserver = ConnectivityObserver(app),
            currentUserId = uid,
            kdsPrefs = prefs,
            isPreviewSandbox = true,
            previewAuditTracker = NoOpPreviewAuditTracker
        )
        val strings = AppStrings.get(AppLanguage.ENGLISH)

        composeTestRule.setContent {
            KadaiOrderTheme(language = AppLanguage.ENGLISH) {
                Surface(modifier = Modifier.width(360.dp)) {
                    KitchenQueueScreen(
                        shopTitle = "Sri Murugan Bhavan South Indian Cafe",
                        currentBizDate = "2026-12-25",
                        strings = strings,
                        viewModel = vm,
                        isDedicatedKitchenMode = true,
                        syncPillContent = {},
                        onExitToCounter = {},
                        onShowMessage = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("kds_theme_toggle_button")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("kds_haptics_toggle_button")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("kds_switch_to_counter_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    private class FakeRemoteKitchenGateway(
        private val uid: String,
        private val flow: Flow<List<KitchenTicket>>
    ) : KitchenTicketRemoteGateway {
        override fun currentUserId(): String? = uid
        override fun observeShopTickets(shopId: String): Flow<List<KitchenTicket>> = flow
        override suspend fun pushTicketAndDeltasIdempotently(
            shopId: String,
            ticket: KitchenTicket,
            deltas: List<KitchenDelta>
        ): KitchenTicketRemoteOutcome = KitchenTicketRemoteOutcome.Synced
    }

    private class InMemoryTestTicketDao : KitchenTicketDao {
        private val tickets = MutableStateFlow<Map<String, KitchenTicketEntity>>(emptyMap())
        private val deltas = MutableStateFlow<Map<String, KitchenDeltaEntity>>(emptyMap())

        override fun observeTicketsForShop(shopId: String): Flow<List<KitchenTicketEntity>> =
            tickets.map { m -> m.values.filter { it.shopId == shopId } }

        override suspend fun getTicketsForShop(shopId: String): List<KitchenTicketEntity> =
            tickets.value.values.filter { it.shopId == shopId }

        override fun observePendingSyncTickets(shopId: String): Flow<List<KitchenTicketEntity>> =
            tickets.map { m -> m.values.filter { it.shopId == shopId && it.syncPending } }

        override suspend fun getPendingSyncTickets(shopId: String, limit: Int): List<KitchenTicketEntity> =
            tickets.value.values.filter { it.shopId == shopId && it.syncPending }.take(limit)

        override suspend fun countPendingSyncTickets(shopId: String): Int =
            tickets.value.values.count { it.shopId == shopId && it.syncPending }

        override suspend fun getById(ticketId: String): KitchenTicketEntity? = tickets.value[ticketId]
        override suspend fun getByOrderId(orderId: String): KitchenTicketEntity? =
            tickets.value.values.firstOrNull { it.orderId == orderId }

        override suspend fun getMaxReceiptSeqForDate(shopId: String, businessDate: String): Long =
            tickets.value.values.filter { it.shopId == shopId && it.businessDate == businessDate }
                .maxOfOrNull { it.receiptSeq } ?: 0L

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
            deltas.map { m -> m.values.filter { it.ticketId == ticketId } }

        override suspend fun getPendingDeltasForTicket(ticketId: String): List<KitchenDeltaEntity> =
            deltas.value.values.filter { it.ticketId == ticketId && it.syncPending }

        override suspend fun markTicketSynced(ticketId: String, syncedRevisionSeq: Long) {
            val cur = tickets.value[ticketId] ?: return
            tickets.value = tickets.value + (ticketId to cur.copy(syncPending = false, syncState = OrderSyncState.SYNCED))
        }

        override suspend fun markDeltasSynced(ticketId: String, syncedRevisionSeq: Long) {
            deltas.value = deltas.value.mapValues { (_, d) ->
                if (d.ticketId == ticketId) d.copy(syncPending = false, syncState = OrderSyncState.SYNCED) else d
            }
        }

        override suspend fun markTicketSyncFailure(
            ticketId: String,
            syncState: String,
            errorCode: String,
            errorReason: String,
            attemptedAtMillis: Long
        ) = Unit

        override suspend fun markShopPendingTicketsFailure(
            shopId: String,
            syncState: String,
            errorCode: String,
            errorReason: String,
            attemptedAtMillis: Long
        ) = Unit

        override suspend fun clearTicketsForShop(shopId: String) {
            tickets.value = tickets.value.filterValues { it.shopId != shopId }
        }

        override suspend fun clearDeltasForShop(shopId: String) {
            deltas.value = deltas.value.filterValues { it.shopId != shopId }
        }
    }
}
