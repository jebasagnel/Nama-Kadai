package com.example

import com.example.data.local.KadaiLocalDatabase
import com.example.data.local.OngoingOrderDraft
import com.example.data.local.OrderDraftCodec
import com.example.data.local.OrderDraftDao
import com.example.data.local.OrderDraftEntity
import com.example.data.local.RoomOrderDraftRepository
import com.example.data.model.AppLanguage
import com.example.data.model.LinkedSeat
import com.example.data.model.OrderType
import com.example.i18n.AppStrings
import com.example.util.ActiveOrderWorkflowState
import com.example.util.UpdateInterruptionPolicy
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

class OrderDraftAndUpdateContinuityTest {

    private class FakeInMemoryOrderDraftDao(
        private val backingStore: MutableMap<String, OrderDraftEntity> = LinkedHashMap()
    ) : OrderDraftDao {
        private val stream = MutableStateFlow<Map<String, OrderDraftEntity>>(backingStore.toMap())

        override fun observeDraft(uid: String): Flow<OrderDraftEntity?> =
            stream.map { it[uid] }

        override suspend fun getDraft(uid: String): OrderDraftEntity? = backingStore[uid]

        override suspend fun upsertDraft(entity: OrderDraftEntity) {
            backingStore[entity.uid] = entity
            stream.value = backingStore.toMap()
        }

        override suspend fun deleteDraft(uid: String) {
            backingStore.remove(uid)
            stream.value = backingStore.toMap()
        }
    }

    @Test
    fun `draft codec and entity round trip sanitize invalid ids and clamp quantities`() {
        val rawQuantities = mapOf(
            "item_dosa" to 3,
            "item_idli" to 150,
            "invalid/id" to 2,
            "zero_qty" to 0
        )
        val encodedQty = OrderDraftCodec.encodeQuantities(rawQuantities)
        val decodedQty = OrderDraftCodec.decodeQuantities(encodedQty)
        assertEquals(mapOf("item_dosa" to 3, "item_idli" to 99), decodedQty)

        val encodedChairs = OrderDraftCodec.encodeIntSet(setOf(2, 0, 5))
        assertEquals(setOf(0, 2, 5), OrderDraftCodec.decodeIntSet(encodedChairs))

        val linked = listOf(
            LinkedSeat(
                tableId = "table_3",
                tableName = "Table 3",
                chairId = "table_3:c1",
                chairLabel = "C1"
            )
        )
        val encodedLinked = OrderDraftCodec.encodeLinkedSeats(linked)
        assertEquals(linked, OrderDraftCodec.decodeLinkedSeats(encodedLinked))

        val draft = OngoingOrderDraft(
            uid = "shop_owner_1",
            step = 9,
            orderType = OrderType.DINE_IN,
            selectedTableId = "table_2",
            selectedTableName = "Table 2",
            selectedChairIndices = setOf(0, 1),
            peopleCount = 2,
            linkedSeats = linked,
            customerName = "Arjun Kumar",
            itemQuantities = rawQuantities,
            comboQuantities = mapOf("combo_1" to 2),
            updatedAtMillis = 1_750_000_000_000L
        )
        val roundTripped = OrderDraftEntity.fromDomain(draft).toDomain()
        assertEquals(4, roundTripped.step)
        assertEquals(OrderType.DINE_IN, roundTripped.orderType)
        assertEquals("table_2", roundTripped.selectedTableId)
        assertEquals("Table 2", roundTripped.selectedTableName)
        assertEquals(setOf(0, 1), roundTripped.selectedChairIndices)
        assertEquals(2, roundTripped.peopleCount)
        assertEquals(linked, roundTripped.linkedSeats)
        assertEquals("Arjun Kumar", roundTripped.customerName)
        assertEquals(mapOf("item_dosa" to 3, "item_idli" to 99), roundTripped.itemQuantities)
        assertEquals(mapOf("combo_1" to 2), roundTripped.comboQuantities)
    }

    @Test
    fun `draft repository persists across instance restarts and disables destructive migration`() = runBlocking {
        assertFalse(KadaiLocalDatabase.DESTRUCTIVE_MIGRATION_ENABLED)
        assertEquals(4, KadaiLocalDatabase.MIGRATIONS.size)
        assertEquals(1, KadaiLocalDatabase.MIGRATIONS[0].startVersion)
        assertEquals(2, KadaiLocalDatabase.MIGRATIONS[0].endVersion)
        assertEquals(2, KadaiLocalDatabase.MIGRATIONS[1].startVersion)
        assertEquals(3, KadaiLocalDatabase.MIGRATIONS[1].endVersion)
        assertEquals(3, KadaiLocalDatabase.MIGRATIONS[2].startVersion)
        assertEquals(4, KadaiLocalDatabase.MIGRATIONS[2].endVersion)
        assertEquals(4, KadaiLocalDatabase.MIGRATIONS[3].startVersion)
        assertEquals(5, KadaiLocalDatabase.MIGRATIONS[3].endVersion)

        val sharedDiskBacking = LinkedHashMap<String, OrderDraftEntity>()
        val repoSession1 = RoomOrderDraftRepository(FakeInMemoryOrderDraftDao(sharedDiskBacking))

        val savedDraft = OngoingOrderDraft(
            uid = "shop_owner_1",
            step = 3,
            orderType = OrderType.DINE_IN,
            selectedTableId = "table_2",
            selectedTableName = "Table 2",
            selectedChairIndices = setOf(0, 1),
            peopleCount = 2,
            linkedSeats = listOf(
                LinkedSeat("table_3", "Table 3", "table_3:c0", "C1")
            ),
            customerName = "Arjun",
            itemQuantities = mapOf("item_dosa" to 2, "item_tea" to 1),
            comboQuantities = mapOf("combo_1" to 1),
            updatedAtMillis = 1_750_000_000_000L
        )
        repoSession1.saveDraft(savedDraft)

        // Simulate reopening repository/database after APK update with preserved SQLite store
        val repoSession2 = RoomOrderDraftRepository(FakeInMemoryOrderDraftDao(sharedDiskBacking))
        val restored = repoSession2.getDraft("shop_owner_1")
        assertNotNull(restored)
        restored!!
        assertEquals(3, restored.step)
        assertEquals(OrderType.DINE_IN, restored.orderType)
        assertEquals("table_2", restored.selectedTableId)
        assertEquals("Table 2", restored.selectedTableName)
        assertEquals(setOf(0, 1), restored.selectedChairIndices)
        assertEquals(2, restored.peopleCount)
        assertEquals(1, restored.linkedSeats.size)
        assertEquals("Arjun", restored.customerName)
        assertEquals(mapOf("item_dosa" to 2, "item_tea" to 1), restored.itemQuantities)
        assertEquals(mapOf("combo_1" to 1), restored.comboQuantities)
        assertEquals(4, restored.totalItemsCount)
        assertTrue(restored.hasCartItems)
        assertEquals(restored, repoSession2.observeDraft("shop_owner_1").first())

        repoSession2.clearDraft("shop_owner_1")
        assertNull(repoSession2.getDraft("shop_owner_1"))
    }

    @Test
    fun `meaningful draft detection ignores empty quick-mode landing and detects real drafts`() {
        val untouchedQuickLanding = OngoingOrderDraft(
            uid = "u1",
            step = 3,
            orderType = OrderType.TAKEAWAY
        )
        assertFalse(
            untouchedQuickLanding.hasMeaningfulContent(
                tableManagementEnabled = false,
                quickPayNowEnabled = true
            )
        )

        val quickWithItems = untouchedQuickLanding.copy(itemQuantities = mapOf("item_coffee" to 2))
        assertTrue(
            quickWithItems.hasMeaningfulContent(
                tableManagementEnabled = false,
                quickPayNowEnabled = true
            )
        )

        val dineInSelectedTable = OngoingOrderDraft(
            uid = "u1",
            step = 3,
            orderType = OrderType.DINE_IN,
            selectedTableId = "t1",
            selectedTableName = "Table 1"
        )
        assertTrue(
            dineInSelectedTable.hasMeaningfulContent(
                tableManagementEnabled = true,
                quickPayNowEnabled = true
            )
        )
    }

    @Test
    fun `update interruption policy blocks prompts and installer during active billing then resumes when idle`() {
        val idle = ActiveOrderWorkflowState()
        assertFalse(UpdateInterruptionPolicy.shouldDeferInstallPrompt(idle))
        assertTrue(UpdateInterruptionPolicy.canPresentGraceDialog(idle, hasGraceRelease = true, shouldShowGracePrompt = true))
        assertTrue(UpdateInterruptionPolicy.canPresentMandatoryPrompt(idle, isMandatory = true))
        assertTrue(UpdateInterruptionPolicy.canLaunchInstallerAutomatically(idle, canRequestPackageInstalls = true))

        val busyStates = listOf(
            ActiveOrderWorkflowState(isEditingCart = true),
            ActiveOrderWorkflowState(isViewingPaymentOrUpi = true),
            ActiveOrderWorkflowState(isSettlingBill = true),
            ActiveOrderWorkflowState(isEditingOrderDialog = true)
        )
        busyStates.forEach { state ->
            assertTrue(state.isBusy)
            assertTrue(UpdateInterruptionPolicy.shouldDeferInstallPrompt(state))
            assertFalse(UpdateInterruptionPolicy.canPresentGraceDialog(state, hasGraceRelease = true, shouldShowGracePrompt = true))
            assertFalse(UpdateInterruptionPolicy.canPresentMandatoryPrompt(state, isMandatory = true))
            assertFalse(UpdateInterruptionPolicy.canLaunchInstallerAutomatically(state, canRequestPackageInstalls = true))
        }

        // Transitioning back to idle releases queued update prompts immediately
        val recoveredIdle = busyStates.first().copy(isEditingCart = false)
        assertFalse(recoveredIdle.isBusy)
        assertFalse(UpdateInterruptionPolicy.shouldDeferInstallPrompt(recoveredIdle))
        assertTrue(UpdateInterruptionPolicy.canPresentMandatoryPrompt(recoveredIdle, isMandatory = true))
        assertTrue(UpdateInterruptionPolicy.canLaunchInstallerAutomatically(recoveredIdle, canRequestPackageInstalls = true))
    }

    @Test
    fun `localized draft restore and queued update strings exist across all languages`() {
        AppLanguage.entries.forEach { lang ->
            val s = AppStrings.get(lang)
            assertTrue(s.unfinishedOrderTitle.isNotBlank())
            val subFormatted = s.unfinishedOrderSub.format("Table 2", 3)
            assertTrue(subFormatted.contains("Table 2") && subFormatted.contains("3"))
            assertTrue(s.resumeOrderButton.isNotBlank())
            assertTrue(s.discardDraftButton.isNotBlank())
            assertTrue(s.updateQueuedNotice.isNotBlank())
        }
    }

    @Test
    fun `applicationId and existing version metadata remain preserved`() {
        assertEquals("com.aistudio.kadaiorder.rkmpxq", BuildConfig.APPLICATION_ID)
        assertEquals(14, BuildConfig.VERSION_CODE)
        assertEquals("1.4.1", BuildConfig.VERSION_NAME)
    }
}
