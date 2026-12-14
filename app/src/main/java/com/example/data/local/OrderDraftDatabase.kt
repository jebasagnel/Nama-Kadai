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
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface OrderRecordDao {
    @Query("SELECT * FROM orders ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<OrderRecordEntity>>

    @Query("SELECT * FROM orders WHERE orderId = :orderId LIMIT 1")
    suspend fun getById(orderId: String): OrderRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: OrderRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<OrderRecordEntity>)

    @Query("DELETE FROM orders")
    suspend fun clearAll()
}

@Database(
    entities = [OrderDraftEntity::class, OrderRecordEntity::class],
    version = 2,
    exportSchema = false
)
abstract class KadaiLocalDatabase : RoomDatabase() {
    abstract fun orderDraftDao(): OrderDraftDao
    abstract fun orderRecordDao(): OrderRecordDao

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

        val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)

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
