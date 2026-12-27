package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import com.example.kds.KitchenCancelReason
import com.example.kds.KitchenDelta
import com.example.kds.KitchenDeltaType
import com.example.kds.KitchenTicket
import com.example.kds.KitchenTicketItem
import com.example.kds.TicketItemStatus
import com.example.kds.TicketStatus
import com.example.security.InputSanitizer
import com.example.util.MenuCatalogExporter
import com.example.util.SimpleJsonParser
import kotlinx.coroutines.flow.Flow

object KitchenTicketCodec {
    private const val MAX_ITEMS = 100

    fun encodeItems(items: List<KitchenTicketItem>): String {
        val sb = StringBuilder()
        sb.append('[')
        items.take(MAX_ITEMS).forEachIndexed { idx, item ->
            if (idx > 0) sb.append(',')
            sb.append('{')
            sb.append("\"lineKey\":").append(MenuCatalogExporter.quoteJson(item.lineKey)).append(',')
            sb.append("\"itemId\":").append(MenuCatalogExporter.quoteJson(item.itemId)).append(',')
            sb.append("\"itemName\":").append(MenuCatalogExporter.quoteJson(item.itemName)).append(',')
            sb.append("\"quantity\":").append(item.quantity.coerceIn(1, 99)).append(',')
            sb.append("\"note\":").append(MenuCatalogExporter.quoteJson(item.note)).append(',')
            sb.append("\"status\":").append(MenuCatalogExporter.quoteJson(item.status.name)).append(',')
            sb.append("\"cancelReason\":").append(MenuCatalogExporter.quoteJson(item.cancelReason?.name.orEmpty())).append(',')
            sb.append("\"chefCancelledUnacked\":").append(item.chefCancelledUnacked).append(',')
            sb.append("\"needsAck\":").append(item.needsAck).append(',')
            sb.append("\"deltaPendingQty\":").append(item.deltaPendingQty.coerceIn(0, 99)).append(',')
            sb.append("\"updatedNoteHighlight\":").append(item.updatedNoteHighlight)
            sb.append('}')
        }
        sb.append(']')
        return sb.toString()
    }

    fun decodeItems(rawJson: String): List<KitchenTicketItem> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()
        return runCatching {
            val arr = SimpleJsonParser(trimmed).parse() as? List<*> ?: return emptyList()
            buildList(MAX_ITEMS.coerceAtMost(arr.size)) {
                for (entry in arr.take(MAX_ITEMS)) {
                    val obj = entry as? Map<*, *> ?: continue
                    val lineKey = InputSanitizer.sanitizeText((obj["lineKey"] as? String).orEmpty(), 180)
                    val itemId = InputSanitizer.sanitizeText((obj["itemId"] as? String).orEmpty(), 128)
                    val itemName = InputSanitizer.sanitizeText((obj["itemName"] as? String).orEmpty(), 60)
                    val quantity = ((obj["quantity"] as? Number)?.toInt() ?: 1).coerceIn(1, 99)
                    val note = InputSanitizer.sanitizeText((obj["note"] as? String).orEmpty(), 240)
                    val status = TicketItemStatus.fromRaw(obj["status"] as? String)
                    val cancelReason = KitchenCancelReason.fromRaw(obj["cancelReason"] as? String)
                    val chefCancelledUnacked = obj["chefCancelledUnacked"] as? Boolean ?: false
                    val needsAck = obj["needsAck"] as? Boolean ?: false
                    val deltaPendingQty = ((obj["deltaPendingQty"] as? Number)?.toInt() ?: 0).coerceIn(0, 99)
                    val updatedNoteHighlight = obj["updatedNoteHighlight"] as? Boolean ?: false
                    if (lineKey.isNotEmpty() || itemName.isNotEmpty()) {
                        add(
                            KitchenTicketItem(
                                lineKey = lineKey.ifBlank { itemId.ifBlank { itemName.lowercase() } },
                                itemId = itemId,
                                itemName = itemName,
                                quantity = quantity,
                                note = note,
                                status = status,
                                cancelReason = cancelReason,
                                chefCancelledUnacked = chefCancelledUnacked,
                                needsAck = needsAck,
                                deltaPendingQty = deltaPendingQty,
                                updatedNoteHighlight = updatedNoteHighlight
                            )
                        )
                    }
                }
            }
        }.getOrElse { emptyList() }
    }
}

@Entity(
    tableName = "kitchen_tickets",
    indices = [
        Index(value = ["shopId", "businessDate", "status"]),
        Index(value = ["orderId"])
    ]
)
data class KitchenTicketEntity(
    @PrimaryKey val ticketId: String,
    val shopId: String,
    val orderId: String,
    val orderNumberLabel: String,
    val tableName: String = "",
    val orderType: String = "DINE_IN",
    val businessDate: String = "",
    val status: String = TicketStatus.NEW.name,
    val receiptSeq: Long = 0L,
    val revisionSeq: Long = 1L,
    val mutationId: String = "",
    val deviceId: String = "",
    val itemsJson: String = "[]",
    val cancelReason: String = "",
    val hasUnackedChefCancellation: Boolean = false,
    val hasUnreadDelta: Boolean = false,
    val deltaBadgeSummary: String = "",
    val createdAtMillis: Long = 0L,
    val serverTimestampMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
    val syncPending: Boolean = false,
    val syncState: String = OrderSyncState.SYNCED,
    val syncErrorCode: String = OrderSyncErrorCode.NONE,
    val syncErrorReason: String = "",
    val syncAttempts: Int = 0,
    val lastSyncAttemptMillis: Long = 0L
) {
    val resolvedSyncState: String
        get() = when {
            !syncPending -> OrderSyncState.SYNCED
            syncState.isNotBlank() -> syncState
            else -> OrderSyncState.PENDING_RETRY
        }

    fun toDomain(): KitchenTicket = KitchenTicket(
        ticketId = ticketId,
        shopId = shopId,
        orderId = orderId,
        orderNumberLabel = orderNumberLabel,
        tableName = tableName,
        orderType = orderType,
        businessDate = businessDate,
        status = TicketStatus.fromRaw(status),
        receiptSeq = receiptSeq,
        revisionSeq = revisionSeq,
        mutationId = mutationId,
        deviceId = deviceId,
        items = KitchenTicketCodec.decodeItems(itemsJson),
        cancelReason = KitchenCancelReason.fromRaw(cancelReason),
        hasUnackedChefCancellation = hasUnackedChefCancellation,
        hasUnreadDelta = hasUnreadDelta,
        deltaBadgeSummary = deltaBadgeSummary,
        createdAtMillis = createdAtMillis,
        serverTimestampMillis = serverTimestampMillis,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(
            ticket: KitchenTicket,
            syncPending: Boolean,
            syncState: String = if (syncPending) OrderSyncState.PENDING_RETRY else OrderSyncState.SYNCED,
            syncErrorCode: String = OrderSyncErrorCode.NONE,
            syncErrorReason: String = "",
            syncAttempts: Int = 0,
            lastSyncAttemptMillis: Long = 0L
        ): KitchenTicketEntity = KitchenTicketEntity(
            ticketId = ticket.ticketId,
            shopId = ticket.shopId,
            orderId = ticket.orderId,
            orderNumberLabel = ticket.orderNumberLabel,
            tableName = ticket.tableName,
            orderType = ticket.orderType,
            businessDate = ticket.businessDate,
            status = ticket.status.name,
            receiptSeq = ticket.receiptSeq,
            revisionSeq = ticket.revisionSeq,
            mutationId = ticket.mutationId,
            deviceId = ticket.deviceId,
            itemsJson = KitchenTicketCodec.encodeItems(ticket.items),
            cancelReason = ticket.cancelReason?.name.orEmpty(),
            hasUnackedChefCancellation = ticket.hasUnackedChefCancellation,
            hasUnreadDelta = ticket.hasUnreadDelta,
            deltaBadgeSummary = ticket.deltaBadgeSummary,
            createdAtMillis = ticket.createdAtMillis,
            serverTimestampMillis = ticket.serverTimestampMillis,
            updatedAtMillis = ticket.updatedAtMillis,
            syncPending = syncPending,
            syncState = syncState,
            syncErrorCode = syncErrorCode,
            syncErrorReason = syncErrorReason,
            syncAttempts = syncAttempts,
            lastSyncAttemptMillis = lastSyncAttemptMillis
        )
    }
}

@Entity(
    tableName = "kitchen_deltas",
    indices = [
        Index(value = ["ticketId", "revisionSeq"]),
        Index(value = ["shopId", "syncPending"])
    ]
)
data class KitchenDeltaEntity(
    @PrimaryKey val deltaId: String,
    val ticketId: String,
    val shopId: String,
    val orderId: String,
    val deltaType: String,
    val itemId: String = "",
    val itemName: String = "",
    val deltaQty: Int = 0,
    val note: String = "",
    val reasonCode: String = "",
    val revisionSeq: Long = 1L,
    val deviceId: String = "",
    val createdAtMillis: Long = 0L,
    val serverTimestampMillis: Long = 0L,
    val acknowledged: Boolean = false,
    val syncPending: Boolean = false,
    val syncState: String = OrderSyncState.SYNCED,
    val syncErrorCode: String = OrderSyncErrorCode.NONE,
    val syncErrorReason: String = "",
    val syncAttempts: Int = 0,
    val lastSyncAttemptMillis: Long = 0L
) {
    fun toDomain(): KitchenDelta = KitchenDelta(
        deltaId = deltaId,
        ticketId = ticketId,
        shopId = shopId,
        orderId = orderId,
        deltaType = KitchenDeltaType.fromRaw(deltaType),
        itemId = itemId,
        itemName = itemName,
        deltaQty = deltaQty,
        note = note,
        reasonCode = KitchenCancelReason.fromRaw(reasonCode),
        revisionSeq = revisionSeq,
        deviceId = deviceId,
        createdAtMillis = createdAtMillis,
        serverTimestampMillis = serverTimestampMillis,
        acknowledged = acknowledged
    )

    companion object {
        fun fromDomain(
            delta: KitchenDelta,
            syncPending: Boolean
        ): KitchenDeltaEntity = KitchenDeltaEntity(
            deltaId = delta.deltaId,
            ticketId = delta.ticketId,
            shopId = delta.shopId,
            orderId = delta.orderId,
            deltaType = delta.deltaType.name,
            itemId = delta.itemId,
            itemName = delta.itemName,
            deltaQty = delta.deltaQty,
            note = delta.note,
            reasonCode = delta.reasonCode?.name.orEmpty(),
            revisionSeq = delta.revisionSeq,
            deviceId = delta.deviceId,
            createdAtMillis = delta.createdAtMillis,
            serverTimestampMillis = delta.serverTimestampMillis,
            acknowledged = delta.acknowledged,
            syncPending = syncPending,
            syncState = if (syncPending) OrderSyncState.PENDING_RETRY else OrderSyncState.SYNCED
        )
    }
}

@Dao
interface KitchenTicketDao {
    @Query(
        "SELECT * FROM kitchen_tickets WHERE shopId = :shopId " +
            "ORDER BY receiptSeq ASC, serverTimestampMillis ASC, ticketId ASC"
    )
    fun observeTicketsForShop(shopId: String): Flow<List<KitchenTicketEntity>>

    @Query(
        "SELECT * FROM kitchen_tickets WHERE shopId = :shopId " +
            "ORDER BY receiptSeq ASC, serverTimestampMillis ASC, ticketId ASC"
    )
    suspend fun getTicketsForShop(shopId: String): List<KitchenTicketEntity>

    @Query(
        "SELECT * FROM kitchen_tickets WHERE shopId = :shopId AND syncPending = 1 " +
            "ORDER BY updatedAtMillis ASC"
    )
    fun observePendingSyncTickets(shopId: String): Flow<List<KitchenTicketEntity>>

    @Query(
        "SELECT * FROM kitchen_tickets WHERE shopId = :shopId AND syncPending = 1 " +
            "ORDER BY updatedAtMillis ASC LIMIT :limit"
    )
    suspend fun getPendingSyncTickets(shopId: String, limit: Int): List<KitchenTicketEntity>

    @Query("SELECT COUNT(*) FROM kitchen_tickets WHERE shopId = :shopId AND syncPending = 1")
    suspend fun countPendingSyncTickets(shopId: String): Int

    @Query("SELECT * FROM kitchen_tickets WHERE ticketId = :ticketId LIMIT 1")
    suspend fun getById(ticketId: String): KitchenTicketEntity?

    @Query("SELECT * FROM kitchen_tickets WHERE orderId = :orderId LIMIT 1")
    suspend fun getByOrderId(orderId: String): KitchenTicketEntity?

    @Query("SELECT COALESCE(MAX(receiptSeq), 0) FROM kitchen_tickets WHERE shopId = :shopId AND businessDate = :businessDate")
    suspend fun getMaxReceiptSeqForDate(shopId: String, businessDate: String): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTicket(entity: KitchenTicketEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTickets(entities: List<KitchenTicketEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeltas(entities: List<KitchenDeltaEntity>)

    @Query("SELECT * FROM kitchen_deltas WHERE ticketId = :ticketId ORDER BY revisionSeq DESC, createdAtMillis DESC")
    fun observeDeltasForTicket(ticketId: String): Flow<List<KitchenDeltaEntity>>

    @Query("SELECT * FROM kitchen_deltas WHERE ticketId = :ticketId AND syncPending = 1 ORDER BY revisionSeq ASC")
    suspend fun getPendingDeltasForTicket(ticketId: String): List<KitchenDeltaEntity>

    @Transaction
    suspend fun upsertTicketAndDeltas(
        ticket: KitchenTicketEntity,
        deltas: List<KitchenDeltaEntity>
    ) {
        upsertTicket(ticket)
        if (deltas.isNotEmpty()) {
            upsertDeltas(deltas)
        }
    }

    @Query(
        "UPDATE kitchen_tickets SET syncPending = 0, syncState = 'SYNCED', " +
            "syncErrorCode = '', syncErrorReason = '' WHERE ticketId = :ticketId AND revisionSeq <= :syncedRevisionSeq"
    )
    suspend fun markTicketSynced(ticketId: String, syncedRevisionSeq: Long)

    @Query(
        "UPDATE kitchen_deltas SET syncPending = 0, syncState = 'SYNCED', " +
            "syncErrorCode = '', syncErrorReason = '' WHERE ticketId = :ticketId AND revisionSeq <= :syncedRevisionSeq"
    )
    suspend fun markDeltasSynced(ticketId: String, syncedRevisionSeq: Long)

    @Query(
        "UPDATE kitchen_tickets SET syncPending = 1, syncState = :syncState, " +
            "syncErrorCode = :errorCode, syncErrorReason = :errorReason, " +
            "syncAttempts = syncAttempts + 1, lastSyncAttemptMillis = :attemptedAtMillis " +
            "WHERE ticketId = :ticketId"
    )
    suspend fun markTicketSyncFailure(
        ticketId: String,
        syncState: String,
        errorCode: String,
        errorReason: String,
        attemptedAtMillis: Long
    )

    @Query(
        "UPDATE kitchen_tickets SET syncState = :syncState, " +
            "syncErrorCode = :errorCode, syncErrorReason = :errorReason, " +
            "lastSyncAttemptMillis = :attemptedAtMillis " +
            "WHERE shopId = :shopId AND syncPending = 1"
    )
    suspend fun markShopPendingTicketsFailure(
        shopId: String,
        syncState: String,
        errorCode: String,
        errorReason: String,
        attemptedAtMillis: Long
    )

    @Query("DELETE FROM kitchen_tickets WHERE shopId = :shopId")
    suspend fun clearTicketsForShop(shopId: String)

    @Query("DELETE FROM kitchen_deltas WHERE shopId = :shopId")
    suspend fun clearDeltasForShop(shopId: String)
}
