package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.LinkedSeat
import com.example.data.model.OrderType
import com.example.security.InputSanitizer
import com.example.util.MenuCatalogExporter
import com.example.util.SimpleJsonParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class OngoingOrderDraft(
    val uid: String,
    val step: Int = 1,
    val orderType: OrderType? = null,
    val selectedTableId: String = "",
    val selectedTableName: String = "",
    val selectedChairIndices: Set<Int> = emptySet(),
    val peopleCount: Int = 1,
    val linkedSeats: List<LinkedSeat> = emptyList(),
    val customerName: String = "",
    val itemQuantities: Map<String, Int> = emptyMap(),
    val comboQuantities: Map<String, Int> = emptyMap(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val hasCartItems: Boolean
        get() = itemQuantities.values.any { it > 0 } || comboQuantities.values.any { it > 0 }

    val totalItemsCount: Int
        get() = itemQuantities.values.sumOf { it.coerceAtLeast(0) } +
            comboQuantities.values.sumOf { it.coerceAtLeast(0) }

    fun hasMeaningfulContent(
        tableManagementEnabled: Boolean = true,
        quickPayNowEnabled: Boolean = true
    ): Boolean {
        if (hasCartItems) return true
        if (customerName.isNotBlank()) return true
        if (selectedTableId.isNotBlank() || linkedSeats.isNotEmpty()) return true
        val isDefaultQuickLanding = !tableManagementEnabled && quickPayNowEnabled &&
            step <= 3 && (orderType == null || orderType == OrderType.TAKEAWAY)
        return !isDefaultQuickLanding && orderType != null
    }
}

object OrderDraftCodec {
    private const val MAX_DRAFT_LINES = 200
    private const val MAX_LINKED_SEATS = 40
    private const val MAX_CHAIRS = 64

    fun encodeIntSet(values: Set<Int>): String {
        val sb = StringBuilder()
        sb.append('[')
        values.asSequence()
            .filter { it in 0..999 }
            .sorted()
            .take(MAX_CHAIRS)
            .forEachIndexed { idx, v ->
                if (idx > 0) sb.append(',')
                sb.append(v)
            }
        sb.append(']')
        return sb.toString()
    }

    fun decodeIntSet(rawJson: String): Set<Int> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptySet()
        return runCatching {
            val arr = SimpleJsonParser(trimmed).parse() as? List<*> ?: return emptySet()
            val out = LinkedHashSet<Int>()
            for (item in arr.take(MAX_CHAIRS)) {
                val v = when (item) {
                    is Number -> item.toInt()
                    is String -> item.trim().toIntOrNull() ?: -1
                    else -> -1
                }
                if (v in 0..999) out.add(v)
            }
            out
        }.getOrElse { emptySet() }
    }

    fun encodeQuantities(quantities: Map<String, Int>): String {
        val sb = StringBuilder()
        sb.append('{')
        var written = 0
        for ((rawKey, qty) in quantities) {
            if (written >= MAX_DRAFT_LINES) break
            val cleanKey = InputSanitizer.sanitizeText(rawKey, 128)
            if (InputSanitizer.isValidDocumentId(cleanKey) && qty > 0) {
                if (written > 0) sb.append(',')
                sb.append(MenuCatalogExporter.quoteJson(cleanKey))
                sb.append(':')
                sb.append(qty.coerceIn(1, 99))
                written++
            }
        }
        sb.append('}')
        return sb.toString()
    }

    fun decodeQuantities(rawJson: String): Map<String, Int> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyMap()
        return runCatching {
            val obj = SimpleJsonParser(trimmed).parse() as? Map<*, *> ?: return emptyMap()
            val out = LinkedHashMap<String, Int>()
            for ((rawKeyAny, rawVal) in obj) {
                if (out.size >= MAX_DRAFT_LINES) break
                val rawKey = rawKeyAny as? String ?: continue
                val cleanKey = InputSanitizer.sanitizeText(rawKey, 128)
                val qty = when (rawVal) {
                    is Number -> rawVal.toInt()
                    is String -> rawVal.trim().toIntOrNull() ?: 0
                    else -> 0
                }
                if (InputSanitizer.isValidDocumentId(cleanKey) && qty > 0) {
                    out[cleanKey] = qty.coerceIn(1, 99)
                }
            }
            out
        }.getOrElse { emptyMap() }
    }

    fun encodeOrderLines(lines: List<com.example.data.model.OrderLine>): String {
        val sb = StringBuilder()
        sb.append('[')
        lines.take(100).forEachIndexed { idx, line ->
            if (idx > 0) sb.append(',')
            sb.append('{')
            sb.append("\"itemId\":").append(MenuCatalogExporter.quoteJson(line.itemId)).append(',')
            sb.append("\"itemName\":").append(MenuCatalogExporter.quoteJson(line.itemName)).append(',')
            sb.append("\"categoryId\":").append(MenuCatalogExporter.quoteJson(line.categoryId)).append(',')
            sb.append("\"categoryName\":").append(MenuCatalogExporter.quoteJson(line.categoryName)).append(',')
            sb.append("\"unitPricePaise\":").append(line.unitPricePaise.coerceIn(0L, 9_999_999L)).append(',')
            sb.append("\"quantity\":").append(line.quantity.coerceIn(1L, 99L)).append(',')
            sb.append("\"comboBreakdown\":").append(MenuCatalogExporter.quoteJson(line.comboBreakdown))
            sb.append('}')
        }
        sb.append(']')
        return sb.toString()
    }

    fun decodeOrderLines(rawJson: String): List<com.example.data.model.OrderLine> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()
        return runCatching {
            val arr = SimpleJsonParser(trimmed).parse() as? List<*> ?: return emptyList()
            buildList(100.coerceAtMost(arr.size)) {
                for (entry in arr.take(100)) {
                    val obj = entry as? Map<*, *> ?: continue
                    val itemId = InputSanitizer.sanitizeText((obj["itemId"] as? String).orEmpty(), 128)
                    val itemName = InputSanitizer.sanitizeText((obj["itemName"] as? String).orEmpty(), 60)
                    val categoryId = InputSanitizer.sanitizeText((obj["categoryId"] as? String).orEmpty(), 128)
                    val categoryName = InputSanitizer.sanitizeText((obj["categoryName"] as? String).orEmpty(), 40)
                    val unitPrice = ((obj["unitPricePaise"] as? Number)?.toLong() ?: 0L).coerceIn(0L, 9_999_999L)
                    val quantity = ((obj["quantity"] as? Number)?.toLong() ?: 1L).coerceIn(1L, 99L)
                    val comboBreakdown = InputSanitizer.sanitizeText((obj["comboBreakdown"] as? String).orEmpty(), 240)
                    if (itemName.isNotEmpty() || itemId.isNotEmpty()) {
                        add(
                            com.example.data.model.OrderLine(
                                itemId = itemId,
                                itemName = itemName,
                                categoryId = categoryId,
                                categoryName = categoryName,
                                unitPricePaise = unitPrice,
                                quantity = quantity,
                                comboBreakdown = comboBreakdown
                            )
                        )
                    }
                }
            }
        }.getOrElse { emptyList() }
    }

    fun encodeSeatAllocations(allocations: List<com.example.data.model.TableSeatAllocation>): String {
        val sb = StringBuilder()
        sb.append('[')
        allocations.take(20).forEachIndexed { idx, alloc ->
            if (idx > 0) sb.append(',')
            sb.append('{')
            sb.append("\"tableId\":").append(MenuCatalogExporter.quoteJson(alloc.tableId)).append(',')
            sb.append("\"tableName\":").append(MenuCatalogExporter.quoteJson(alloc.tableName)).append(',')
            sb.append("\"seatsCount\":").append(alloc.seatsCount.coerceIn(0L, 100L))
            sb.append('}')
        }
        sb.append(']')
        return sb.toString()
    }

    fun decodeSeatAllocations(rawJson: String): List<com.example.data.model.TableSeatAllocation> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()
        return runCatching {
            val arr = SimpleJsonParser(trimmed).parse() as? List<*> ?: return emptyList()
            buildList(20.coerceAtMost(arr.size)) {
                for (entry in arr.take(20)) {
                    val obj = entry as? Map<*, *> ?: continue
                    val tableId = InputSanitizer.sanitizeText((obj["tableId"] as? String).orEmpty(), 128)
                    val tableName = InputSanitizer.sanitizeText((obj["tableName"] as? String).orEmpty(), 40)
                    val seatsCount = ((obj["seatsCount"] as? Number)?.toLong() ?: 0L).coerceIn(0L, 100L)
                    if (InputSanitizer.isValidDocumentId(tableId) && seatsCount > 0L) {
                        add(
                            com.example.data.model.TableSeatAllocation(
                                tableId = tableId,
                                tableName = tableName,
                                seatsCount = seatsCount
                            )
                        )
                    }
                }
            }
        }.getOrElse { emptyList() }
    }

    fun encodeLinkedSeats(seats: List<LinkedSeat>): String {
        val sb = StringBuilder()
        sb.append('[')
        seats.take(MAX_LINKED_SEATS).forEachIndexed { idx, seat ->
            if (idx > 0) sb.append(',')
            sb.append('{')
            sb.append("\"tableId\":").append(MenuCatalogExporter.quoteJson(seat.tableId)).append(',')
            sb.append("\"tableName\":").append(MenuCatalogExporter.quoteJson(seat.tableName)).append(',')
            sb.append("\"chairId\":").append(MenuCatalogExporter.quoteJson(seat.chairId)).append(',')
            sb.append("\"chairLabel\":").append(MenuCatalogExporter.quoteJson(seat.chairLabel))
            sb.append('}')
        }
        sb.append(']')
        return sb.toString()
    }

    fun decodeLinkedSeats(rawJson: String): List<LinkedSeat> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()
        return runCatching {
            val arr = SimpleJsonParser(trimmed).parse() as? List<*> ?: return emptyList()
            buildList(MAX_LINKED_SEATS.coerceAtMost(arr.size)) {
                for (entry in arr.take(MAX_LINKED_SEATS)) {
                    val obj = entry as? Map<*, *> ?: continue
                    val tableId = InputSanitizer.sanitizeText((obj["tableId"] as? String).orEmpty(), 128)
                    val tableName = InputSanitizer.sanitizeText((obj["tableName"] as? String).orEmpty(), 40)
                    val chairId = InputSanitizer.sanitizeText((obj["chairId"] as? String).orEmpty(), 128)
                    val chairLabel = InputSanitizer.sanitizeText((obj["chairLabel"] as? String).orEmpty(), 40)
                    if (InputSanitizer.isValidDocumentId(tableId) && chairId.isNotEmpty()) {
                        add(
                            LinkedSeat(
                                tableId = tableId,
                                tableName = tableName,
                                chairId = chairId,
                                chairLabel = chairLabel
                            )
                        )
                    }
                }
            }
        }.getOrElse { emptyList() }
    }
}

@Entity(tableName = "order_drafts")
data class OrderDraftEntity(
    @PrimaryKey val uid: String,
    val step: Int,
    val orderTypeName: String,
    val selectedTableId: String,
    val selectedTableName: String,
    val selectedChairIndicesJson: String,
    val peopleCount: Int,
    val linkedSeatsJson: String,
    val customerName: String,
    val itemQuantitiesJson: String,
    val comboQuantitiesJson: String,
    val updatedAtMillis: Long
) {
    fun toDomain(): OngoingOrderDraft = OngoingOrderDraft(
        uid = uid,
        step = step.coerceIn(1, 4),
        orderType = OrderType.entries.firstOrNull { it.name == orderTypeName },
        selectedTableId = InputSanitizer.sanitizeText(selectedTableId, 128),
        selectedTableName = InputSanitizer.sanitizeText(selectedTableName, 40),
        selectedChairIndices = OrderDraftCodec.decodeIntSet(selectedChairIndicesJson),
        peopleCount = peopleCount.coerceIn(0, 99),
        linkedSeats = OrderDraftCodec.decodeLinkedSeats(linkedSeatsJson),
        customerName = InputSanitizer.sanitizeText(customerName, 30),
        itemQuantities = OrderDraftCodec.decodeQuantities(itemQuantitiesJson),
        comboQuantities = OrderDraftCodec.decodeQuantities(comboQuantitiesJson),
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(draft: OngoingOrderDraft): OrderDraftEntity = OrderDraftEntity(
            uid = draft.uid,
            step = draft.step.coerceIn(1, 4),
            orderTypeName = draft.orderType?.name.orEmpty(),
            selectedTableId = InputSanitizer.sanitizeText(draft.selectedTableId, 128),
            selectedTableName = InputSanitizer.sanitizeText(draft.selectedTableName, 40),
            selectedChairIndicesJson = OrderDraftCodec.encodeIntSet(draft.selectedChairIndices),
            peopleCount = draft.peopleCount.coerceIn(0, 99),
            linkedSeatsJson = OrderDraftCodec.encodeLinkedSeats(draft.linkedSeats),
            customerName = InputSanitizer.sanitizeText(draft.customerName, 30),
            itemQuantitiesJson = OrderDraftCodec.encodeQuantities(draft.itemQuantities),
            comboQuantitiesJson = OrderDraftCodec.encodeQuantities(draft.comboQuantities),
            updatedAtMillis = draft.updatedAtMillis
        )
    }
}

@Dao
interface OrderDraftDao {
    @Query("SELECT * FROM order_drafts WHERE uid = :uid LIMIT 1")
    fun observeDraft(uid: String): Flow<OrderDraftEntity?>

    @Query("SELECT * FROM order_drafts WHERE uid = :uid LIMIT 1")
    suspend fun getDraft(uid: String): OrderDraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(entity: OrderDraftEntity)

    @Query("DELETE FROM order_drafts WHERE uid = :uid")
    suspend fun deleteDraft(uid: String)
}

object OrderSyncState {
    const val SYNCED = "SYNCED"
    const val PENDING_RETRY = "PENDING_RETRY"
    const val NEEDS_ATTENTION = "NEEDS_ATTENTION"
    const val NON_TRANSIENT_ERROR = "NON_TRANSIENT_ERROR"
}

object OrderSyncErrorCode {
    const val NONE = ""
    const val UNAUTHENTICATED = "UNAUTHENTICATED"
    const val PERMISSION_DENIED = "PERMISSION_DENIED"
    const val TRANSIENT = "TRANSIENT"
    const val NON_TRANSIENT = "NON_TRANSIENT"
}

@Entity(tableName = "orders")
data class OrderRecordEntity(
    @PrimaryKey val orderId: String,
    val orderType: String,
    val status: String,
    val paymentMethod: String,
    val totalPaise: Long,
    val cashAmount: Double = 0.0,
    val upiAmount: Double = 0.0,
    val businessDate: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val uid: String = "",
    val requestId: String = "",
    val tableId: String = "",
    val tableName: String = "",
    val peopleCount: Long = 0L,
    val takeawayCode: String = "",
    val takeawayNumber: Long = 0L,
    val customerName: String = "",
    val linesJson: String = "[]",
    val seatAllocationsJson: String = "[]",
    val linkedSeatsJson: String = "[]",
    val amountReceivedPaise: Long = 0L,
    val paymentRequestId: String = "",
    val paidAtMillis: Long = 0L,
    val createdAtMillis: Long = 0L,
    val syncPending: Boolean = false,
    val syncState: String = "",
    val syncErrorReason: String = "",
    val syncErrorCode: String = "",
    val syncAttempts: Int = 0,
    val lastSyncAttemptMillis: Long = 0L
) {
    val resolvedSyncState: String
        get() = when {
            !syncPending -> OrderSyncState.SYNCED
            syncState.isNotBlank() -> syncState
            else -> OrderSyncState.PENDING_RETRY
        }

    fun toRestaurantOrder(): com.example.data.model.RestaurantOrder {
        val paidTs = millisToTimestamp(paidAtMillis.takeIf { it > 0L } ?: updatedAtMillis)
        val createdTs = millisToTimestamp(createdAtMillis.takeIf { it > 0L } ?: paidAtMillis.takeIf { it > 0L } ?: updatedAtMillis)
        val updatedTs = millisToTimestamp(updatedAtMillis)
        return com.example.data.model.RestaurantOrder(
            id = orderId,
            requestId = requestId.ifBlank { orderId },
            orderType = orderType,
            status = status,
            tableId = tableId,
            tableName = tableName,
            peopleCount = peopleCount,
            seatAllocations = OrderDraftCodec.decodeSeatAllocations(seatAllocationsJson),
            linkedSeats = OrderDraftCodec.decodeLinkedSeats(linkedSeatsJson),
            takeawayCode = takeawayCode,
            takeawayNumber = takeawayNumber,
            customerName = customerName,
            businessDate = businessDate,
            lines = OrderDraftCodec.decodeOrderLines(linesJson),
            totalPaise = totalPaise.coerceIn(0L, 99_999_999L),
            paymentMethod = paymentMethod,
            cashAmount = cashAmount.coerceIn(0.0, 999_999.99),
            upiAmount = upiAmount.coerceIn(0.0, 999_999.99),
            amountReceivedPaise = amountReceivedPaise.coerceIn(0L, 99_999_999L),
            paymentRequestId = paymentRequestId,
            collected = status == com.example.data.model.OrderStatus.COMPLETED.name,
            paidAt = paidTs,
            createdAt = createdTs,
            updatedAt = updatedTs
        )
    }

    companion object {
        private fun millisToTimestamp(millis: Long): com.google.firebase.Timestamp? {
            if (millis <= 0L) return null
            val seconds = millis / 1000L
            val nanos = ((millis % 1000L) * 1_000_000L).toInt().coerceIn(0, 999_999_999)
            return com.google.firebase.Timestamp(seconds, nanos)
        }

        private fun timestampToMillis(ts: com.google.firebase.Timestamp?): Long {
            if (ts == null) return 0L
            return ts.seconds * 1000L + ts.nanoseconds / 1_000_000L
        }

        fun fromDomain(
            uid: String,
            order: com.example.data.model.RestaurantOrder,
            syncPending: Boolean
        ): OrderRecordEntity {
            val nowMs = System.currentTimeMillis()
            val paidMs = timestampToMillis(order.paidAt).takeIf { it > 0L } ?: nowMs
            val createdMs = timestampToMillis(order.createdAt).takeIf { it > 0L } ?: paidMs
            return OrderRecordEntity(
                orderId = order.id,
                orderType = order.orderType,
                status = order.status,
                paymentMethod = order.paymentMethod,
                totalPaise = order.totalPaise.coerceIn(0L, 99_999_999L),
                cashAmount = order.cashAmount.coerceIn(0.0, 999_999.99),
                upiAmount = order.upiAmount.coerceIn(0.0, 999_999.99),
                businessDate = order.businessDate,
                updatedAtMillis = nowMs,
                uid = uid,
                requestId = order.requestId.ifBlank { order.id },
                tableId = order.tableId,
                tableName = order.tableName,
                peopleCount = order.peopleCount,
                takeawayCode = order.takeawayCode,
                takeawayNumber = order.takeawayNumber,
                customerName = order.customerName,
                linesJson = OrderDraftCodec.encodeOrderLines(order.lines),
                seatAllocationsJson = OrderDraftCodec.encodeSeatAllocations(order.seatAllocations),
                linkedSeatsJson = OrderDraftCodec.encodeLinkedSeats(order.linkedSeats),
                amountReceivedPaise = order.amountReceivedPaise.coerceIn(0L, 99_999_999L),
                paymentRequestId = order.paymentRequestId,
                paidAtMillis = paidMs,
                createdAtMillis = createdMs,
                syncPending = syncPending,
                syncState = if (syncPending) OrderSyncState.PENDING_RETRY else OrderSyncState.SYNCED
            )
        }
    }
}

@Dao
interface OrderRecordDao {
    @Query("SELECT * FROM orders ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<OrderRecordEntity>>

    @Query("SELECT * FROM orders WHERE uid = :uid OR uid = '' ORDER BY updatedAtMillis DESC")
    fun observeForUser(uid: String): Flow<List<OrderRecordEntity>>

    @Query("SELECT * FROM orders WHERE orderId = :orderId LIMIT 1")
    suspend fun getById(orderId: String): OrderRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: OrderRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<OrderRecordEntity>)

    @Query(
        "UPDATE orders SET syncPending = 0, syncState = 'SYNCED', " +
            "syncErrorReason = '', syncErrorCode = '' WHERE orderId = :orderId"
    )
    suspend fun markSynced(orderId: String)

    @Query(
        "UPDATE orders SET syncPending = 1, syncState = :syncState, " +
            "syncErrorCode = :errorCode, syncErrorReason = :errorReason, " +
            "syncAttempts = syncAttempts + 1, lastSyncAttemptMillis = :attemptedAtMillis " +
            "WHERE orderId = :orderId"
    )
    suspend fun markSyncFailure(
        orderId: String,
        syncState: String,
        errorCode: String,
        errorReason: String,
        attemptedAtMillis: Long
    )

    @Query(
        "UPDATE orders SET syncState = :syncState, " +
            "syncErrorCode = :errorCode, syncErrorReason = :errorReason, " +
            "lastSyncAttemptMillis = :attemptedAtMillis " +
            "WHERE uid = :uid AND syncPending = 1"
    )
    suspend fun markUserPendingOrdersFailure(
        uid: String,
        syncState: String,
        errorCode: String,
        errorReason: String,
        attemptedAtMillis: Long
    )

    @Query(
        "SELECT * FROM orders WHERE uid = :uid AND syncPending = 1 " +
            "ORDER BY paidAtMillis ASC, updatedAtMillis ASC"
    )
    fun observePendingSyncOrders(uid: String): Flow<List<OrderRecordEntity>>

    @Query(
        "SELECT * FROM orders WHERE uid = :uid AND syncPending = 1 " +
            "ORDER BY paidAtMillis ASC, updatedAtMillis ASC LIMIT :limit"
    )
    suspend fun getPendingSyncOrders(uid: String, limit: Int): List<OrderRecordEntity>

    @Query("SELECT COUNT(*) FROM orders WHERE uid = :uid AND syncPending = 1")
    suspend fun countPendingSyncOrders(uid: String): Int

    @Query("SELECT * FROM orders WHERE uid = :uid ORDER BY paidAtMillis DESC, updatedAtMillis DESC")
    suspend fun getOrdersForUser(uid: String): List<OrderRecordEntity>

    @Query(
        "SELECT * FROM orders WHERE uid = :uid AND " +
            "(status = 'ORDERED' OR syncPending = 1 OR businessDate = :todayBizDate OR businessDate = '') " +
            "ORDER BY paidAtMillis DESC, updatedAtMillis DESC LIMIT :limit"
    )
    suspend fun getWidgetRelevantOrders(
        uid: String,
        todayBizDate: String,
        limit: Int = 500
    ): List<OrderRecordEntity>

    @Query("DELETE FROM orders WHERE uid = :uid AND status = 'ORDERED' AND syncPending = 0")
    suspend fun clearCachedActiveOrdersForUser(uid: String)

    @Query("DELETE FROM orders")
    suspend fun clearAll()
}

@Database(
    entities = [
        OrderDraftEntity::class,
        OrderRecordEntity::class,
        KitchenTicketEntity::class,
        KitchenDeltaEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class KadaiLocalDatabase : RoomDatabase() {
    abstract fun orderDraftDao(): OrderDraftDao
    abstract fun orderRecordDao(): OrderRecordDao
    abstract fun kitchenTicketDao(): KitchenTicketDao

    companion object {
        const val DATABASE_NAME = "kadai_local.db"

        /**
         * Strict non-destructive migration policy:
         * Room must NEVER call fallbackToDestructiveMigration* so ongoing drafts and local shop
         * records are preserved across every in-place update. Add additive Migration(n, n+1)
         * entries here whenever schema changes occur.
         */
        const val DESTRUCTIVE_MIGRATION_ENABLED = false

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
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
                        PRIMARY KEY(`orderId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `uid` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `requestId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `tableId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `tableName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `peopleCount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `takeawayCode` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `takeawayNumber` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `customerName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `linesJson` TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `seatAllocationsJson` TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `linkedSeatsJson` TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `amountReceivedPaise` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `paymentRequestId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `paidAtMillis` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `createdAtMillis` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `syncPending` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `syncState` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `syncErrorReason` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `syncErrorCode` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `syncAttempts` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `lastSyncAttemptMillis` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `orders` SET `syncState` = 'PENDING_RETRY' WHERE `syncPending` = 1")
                db.execSQL("UPDATE `orders` SET `syncState` = 'SYNCED' WHERE `syncPending` = 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `kitchen_tickets` (
                        `ticketId` TEXT NOT NULL,
                        `shopId` TEXT NOT NULL,
                        `orderId` TEXT NOT NULL,
                        `orderNumberLabel` TEXT NOT NULL,
                        `tableName` TEXT NOT NULL DEFAULT '',
                        `orderType` TEXT NOT NULL DEFAULT 'DINE_IN',
                        `businessDate` TEXT NOT NULL DEFAULT '',
                        `status` TEXT NOT NULL DEFAULT 'NEW',
                        `receiptSeq` INTEGER NOT NULL DEFAULT 0,
                        `revisionSeq` INTEGER NOT NULL DEFAULT 1,
                        `mutationId` TEXT NOT NULL DEFAULT '',
                        `deviceId` TEXT NOT NULL DEFAULT '',
                        `itemsJson` TEXT NOT NULL DEFAULT '[]',
                        `cancelReason` TEXT NOT NULL DEFAULT '',
                        `hasUnackedChefCancellation` INTEGER NOT NULL DEFAULT 0,
                        `hasUnreadDelta` INTEGER NOT NULL DEFAULT 0,
                        `deltaBadgeSummary` TEXT NOT NULL DEFAULT '',
                        `createdAtMillis` INTEGER NOT NULL DEFAULT 0,
                        `serverTimestampMillis` INTEGER NOT NULL DEFAULT 0,
                        `updatedAtMillis` INTEGER NOT NULL DEFAULT 0,
                        `syncPending` INTEGER NOT NULL DEFAULT 0,
                        `syncState` TEXT NOT NULL DEFAULT 'SYNCED',
                        `syncErrorCode` TEXT NOT NULL DEFAULT '',
                        `syncErrorReason` TEXT NOT NULL DEFAULT '',
                        `syncAttempts` INTEGER NOT NULL DEFAULT 0,
                        `lastSyncAttemptMillis` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`ticketId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_kitchen_tickets_shopId_businessDate_status` " +
                        "ON `kitchen_tickets` (`shopId`, `businessDate`, `status`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_kitchen_tickets_orderId` " +
                        "ON `kitchen_tickets` (`orderId`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `kitchen_deltas` (
                        `deltaId` TEXT NOT NULL,
                        `ticketId` TEXT NOT NULL,
                        `shopId` TEXT NOT NULL,
                        `orderId` TEXT NOT NULL,
                        `deltaType` TEXT NOT NULL,
                        `itemId` TEXT NOT NULL DEFAULT '',
                        `itemName` TEXT NOT NULL DEFAULT '',
                        `deltaQty` INTEGER NOT NULL DEFAULT 0,
                        `note` TEXT NOT NULL DEFAULT '',
                        `reasonCode` TEXT NOT NULL DEFAULT '',
                        `revisionSeq` INTEGER NOT NULL DEFAULT 1,
                        `deviceId` TEXT NOT NULL DEFAULT '',
                        `createdAtMillis` INTEGER NOT NULL DEFAULT 0,
                        `serverTimestampMillis` INTEGER NOT NULL DEFAULT 0,
                        `acknowledged` INTEGER NOT NULL DEFAULT 0,
                        `syncPending` INTEGER NOT NULL DEFAULT 0,
                        `syncState` TEXT NOT NULL DEFAULT 'SYNCED',
                        `syncErrorCode` TEXT NOT NULL DEFAULT '',
                        `syncErrorReason` TEXT NOT NULL DEFAULT '',
                        `syncAttempts` INTEGER NOT NULL DEFAULT 0,
                        `lastSyncAttemptMillis` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`deltaId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_kitchen_deltas_ticketId_revisionSeq` " +
                        "ON `kitchen_deltas` (`ticketId`, `revisionSeq`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_kitchen_deltas_shopId_syncPending` " +
                        "ON `kitchen_deltas` (`shopId`, `syncPending`)"
                )
            }
        }

        val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)

        @Volatile
        private var instance: KadaiLocalDatabase? = null

        fun getInstance(context: Context): KadaiLocalDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildPersistentDatabase(context.applicationContext).also { instance = it }
            }
        }

        internal fun buildPersistentDatabase(appContext: Context): KadaiLocalDatabase {
            return Room.databaseBuilder(
                appContext,
                KadaiLocalDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(*MIGRATIONS)
                .build()
        }
    }
}

interface OrderDraftRepository {
    fun observeDraft(uid: String): Flow<OngoingOrderDraft?>
    suspend fun getDraft(uid: String): OngoingOrderDraft?
    suspend fun saveDraft(draft: OngoingOrderDraft)
    suspend fun clearDraft(uid: String)
}

class RoomOrderDraftRepository(
    private val dao: OrderDraftDao
) : OrderDraftRepository {
    override fun observeDraft(uid: String): Flow<OngoingOrderDraft?> =
        dao.observeDraft(uid).map { it?.toDomain() }

    override suspend fun getDraft(uid: String): OngoingOrderDraft? {
        if (uid.isBlank()) return null
        return dao.getDraft(uid)?.toDomain()
    }

    override suspend fun saveDraft(draft: OngoingOrderDraft) {
        if (draft.uid.isBlank()) return
        dao.upsertDraft(OrderDraftEntity.fromDomain(draft))
    }

    override suspend fun clearDraft(uid: String) {
        if (uid.isBlank()) return
        dao.deleteDraft(uid)
    }
}
