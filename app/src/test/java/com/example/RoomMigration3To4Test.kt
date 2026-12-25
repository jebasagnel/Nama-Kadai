package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.KadaiLocalDatabase
import com.example.data.local.OrderRecordEntity
import com.example.data.local.OrderSyncErrorCode
import com.example.data.local.OrderSyncState
import com.example.data.model.AppLanguage
import com.example.i18n.AppStrings
import com.example.ui.components.PendingSyncQueueContent
import com.example.ui.theme.KadaiOrderTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomMigration3To4Test {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `MIGRATION_3_4 preserves v3 orders and backfills syncState cleanly`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbName = "migration_3_4_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(
                    object : SupportSQLiteOpenHelper.Callback(3) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            db.execSQL(
                                """
                                CREATE TABLE IF NOT EXISTS `orders` (
                                    `orderId` TEXT NOT NULL,
                                    `orderType` TEXT NOT NULL,
                                    `status` TEXT NOT NULL,
                                    `paymentMethod` TEXT NOT NULL,
                                    `totalPaise` INTEGER NOT NULL,
                                    `cashAmount` REAL NOT NULL DEFAULT 0.0,
                                    `upiAmount` REAL NOT NULL DEFAULT 0.0,
                                    `businessDate` TEXT NOT NULL DEFAULT '',
                                    `updatedAtMillis` INTEGER NOT NULL DEFAULT 0,
                                    `uid` TEXT NOT NULL DEFAULT '',
                                    `requestId` TEXT NOT NULL DEFAULT '',
                                    `tableId` TEXT NOT NULL DEFAULT '',
                                    `tableName` TEXT NOT NULL DEFAULT '',
                                    `peopleCount` INTEGER NOT NULL DEFAULT 0,
                                    `takeawayCode` TEXT NOT NULL DEFAULT '',
                                    `takeawayNumber` INTEGER NOT NULL DEFAULT 0,
                                    `customerName` TEXT NOT NULL DEFAULT '',
                                    `linesJson` TEXT NOT NULL DEFAULT '[]',
                                    `seatAllocationsJson` TEXT NOT NULL DEFAULT '[]',
                                    `linkedSeatsJson` TEXT NOT NULL DEFAULT '[]',
                                    `amountReceivedPaise` INTEGER NOT NULL DEFAULT 0,
                                    `paymentRequestId` TEXT NOT NULL DEFAULT '',
                                    `paidAtMillis` INTEGER NOT NULL DEFAULT 0,
                                    `createdAtMillis` INTEGER NOT NULL DEFAULT 0,
                                    `syncPending` INTEGER NOT NULL DEFAULT 0,
                                    PRIMARY KEY(`orderId`)
                                )
                                """.trimIndent()
                            )
                        }

                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                    }
                )
                .build()
        )

        val db = helper.writableDatabase
        db.execSQL(
            "INSERT INTO orders (orderId, orderType, status, paymentMethod, totalPaise, uid, syncPending, tableName) " +
                "VALUES ('ord_pending_v3', 'DINE_IN', 'COMPLETED', 'CASH', 15000, 'uid_1', 1, 'Table 4')"
        )
        db.execSQL(
            "INSERT INTO orders (orderId, orderType, status, paymentMethod, totalPaise, uid, syncPending, takeawayCode) " +
                "VALUES ('ord_synced_v3', 'TAKEAWAY', 'COMPLETED', 'UPI', 8000, 'uid_1', 0, 'T-007')"
        )

        // Apply real Room MIGRATION_3_4
        KadaiLocalDatabase.MIGRATION_3_4.migrate(db)

        // Verify pending row preserved and backfilled
        db.query(
            "SELECT orderId, totalPaise, tableName, syncPending, syncState, syncErrorCode, syncErrorReason, syncAttempts, lastSyncAttemptMillis " +
                "FROM orders WHERE orderId = 'ord_pending_v3'"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("ord_pending_v3", cursor.getString(0))
            assertEquals(15000L, cursor.getLong(1))
            assertEquals("Table 4", cursor.getString(2))
            assertEquals(1, cursor.getInt(3))
            assertEquals(OrderSyncState.PENDING_RETRY, cursor.getString(4))
            assertEquals("", cursor.getString(5))
            assertEquals("", cursor.getString(6))
            assertEquals(0, cursor.getInt(7))
            assertEquals(0L, cursor.getLong(8))
        }

        // Verify synced row preserved and backfilled
        db.query(
            "SELECT orderId, totalPaise, takeawayCode, syncPending, syncState " +
                "FROM orders WHERE orderId = 'ord_synced_v3'"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("ord_synced_v3", cursor.getString(0))
            assertEquals(8000L, cursor.getLong(1))
            assertEquals("T-007", cursor.getString(2))
            assertEquals(0, cursor.getInt(3))
            assertEquals(OrderSyncState.SYNCED, cursor.getString(4))
        }

        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `PendingSyncQueueContent shows auth CTA, count badge, and triggers per-item and all retries`() {
        var retriedItemId: String? = null
        var retryAllClicked = false
        var reauthClicked = false

        val pending = listOf(
            OrderRecordEntity(
                orderId = "ord_auth_fail",
                orderType = "DINE_IN",
                status = "COMPLETED",
                paymentMethod = "UPI",
                totalPaise = 24000L,
                tableName = "Table 2",
                uid = "uid_1",
                syncPending = true,
                syncState = OrderSyncState.NEEDS_ATTENTION,
                syncErrorCode = OrderSyncErrorCode.UNAUTHENTICATED,
                syncErrorReason = "Sign in again to resume syncing pending bills",
                syncAttempts = 2
            ),
            OrderRecordEntity(
                orderId = "ord_net_wait",
                orderType = "TAKEAWAY",
                status = "COMPLETED",
                paymentMethod = "CASH",
                totalPaise = 9000L,
                takeawayCode = "T-012",
                uid = "uid_1",
                syncPending = true,
                syncState = OrderSyncState.PENDING_RETRY,
                syncErrorCode = OrderSyncErrorCode.TRANSIENT,
                syncErrorReason = "Network unavailable",
                syncAttempts = 1
            )
        )

        composeRule.setContent {
            KadaiOrderTheme(darkTheme = false) {
                PendingSyncQueueContent(
                    pendingOrders = pending,
                    isRetrying = false,
                    retryingOrderId = null,
                    statusMessage = null,
                    strings = AppStrings.get(AppLanguage.ENGLISH),
                    onRetryItem = { retriedItemId = it },
                    onRetryAll = { retryAllClicked = true },
                    onReauthenticate = { reauthClicked = true },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("sync_queue_count_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("sync_queue_auth_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("sync_queue_reauth_button").performScrollTo().performClick()
        assertTrue(reauthClicked)

        composeRule.onNodeWithTag("sync_queue_retry_all_button").performScrollTo().performClick()
        assertTrue(retryAllClicked)

        composeRule.onNodeWithTag("sync_queue_list")
            .performScrollToNode(hasTestTag("sync_queue_retry_ord_auth_fail"))
        composeRule.onNodeWithTag("sync_queue_retry_ord_auth_fail").performClick()
        assertEquals("ord_auth_fail", retriedItemId)
    }
}
