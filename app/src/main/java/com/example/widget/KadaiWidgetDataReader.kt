package com.example.widget

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.KadaiLocalDatabase
import com.example.data.local.OrderRecordEntity
import com.example.data.model.OrderStatus
import com.example.data.preferences.SharedPrefsKdsPrefs
import com.example.data.preferences.SharedPrefsSmartAlertPrefs
import com.example.data.preferences.SharedPrefsTableManagementPrefs
import com.example.kds.DeviceRole
import com.example.kds.KdsStateMachine
import com.example.kds.TicketStatus
import com.example.ui.RestaurantSnapshot
import com.example.util.BusinessDayUtils
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object KadaiWidgetDataReader {
    const val MAX_WIDGET_QUERY_LIMIT = 500

    /**
     * Fast preferences-only snapshot for QuickBillWidget on Counter devices so 2x1 shortcut
     * renders without opening Room. On Kitchen-locked devices, reads local Room kitchen_tickets
     * only (zero order revenue data) to show live queue counts safely.
     */
    suspend fun loadQuickBillSnapshot(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): KadaiWidgetSnapshot {
        val appContext = context.applicationContext
        val alertPrefs = SharedPrefsSmartAlertPrefs(appContext)
        val activeUid = alertPrefs.getActiveUid().trim()
        if (activeUid.isEmpty()) {
            return KadaiWidgetSnapshot(isSignedIn = false)
        }
        val metrics = alertPrefs.getMetrics(activeUid)
        val tableMgmtEnabled = SharedPrefsTableManagementPrefs(appContext).isEnabled(activeUid)
        val kdsConfig = SharedPrefsKdsPrefs(appContext).getConfig(activeUid)
        val isKitchenLocked = kdsConfig.kdsEnabled && kdsConfig.deviceRole == DeviceRole.KITCHEN
        if (!isKitchenLocked) {
            return KadaiWidgetSnapshot(
                isSignedIn = true,
                shopName = metrics.shopName,
                language = metrics.language,
                tableManagementEnabled = tableMgmtEnabled,
                kdsEnabled = kdsConfig.kdsEnabled,
                isKitchenLocked = false
            )
        }
        val bizDate = BusinessDayUtils.computeBusinessDate(nowMillis, metrics.businessDayEndMinutes)
        val ticketEntities = runCatching {
            KadaiLocalDatabase.getInstance(appContext)
                .kitchenTicketDao()
                .getTicketsForShop(activeUid)
        }.getOrElse { emptyList() }
        val activeTickets = KdsStateMachine.filterActiveShiftTickets(
            tickets = ticketEntities.map { it.toDomain() },
            todayBusinessDate = bizDate
        )
        return KadaiWidgetSnapshot(
            isSignedIn = true,
            shopName = metrics.shopName,
            language = metrics.language,
            tableManagementEnabled = tableMgmtEnabled,
            kdsEnabled = true,
            isKitchenLocked = true,
            businessDate = bizDate,
            kitchenNewCount = activeTickets.count { it.status == TicketStatus.NEW },
            kitchenPreparingCount = activeTickets.count { it.status == TicketStatus.PREPARING },
            kitchenReadyCount = activeTickets.count { it.status == TicketStatus.READY }
        )
    }

    /**
     * Reads bounded cached local Room & preferences data for Glance widgets.
     * Never performs Firestore or network operations.
     */
    suspend fun loadSnapshot(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): KadaiWidgetSnapshot {
        val appContext = context.applicationContext
        val alertPrefs = SharedPrefsSmartAlertPrefs(appContext)
        val activeUid = alertPrefs.getActiveUid().trim()
        if (activeUid.isEmpty()) {
            return KadaiWidgetSnapshot(isSignedIn = false)
        }

        val metrics = alertPrefs.getMetrics(activeUid)
        val tableMgmtEnabled = SharedPrefsTableManagementPrefs(appContext).isEnabled(activeUid)
        val kdsConfig = SharedPrefsKdsPrefs(appContext).getConfig(activeUid)
        val isKitchenLocked = kdsConfig.kdsEnabled && kdsConfig.deviceRole == DeviceRole.KITCHEN
        val bizDate = BusinessDayUtils.computeBusinessDate(nowMillis, metrics.businessDayEndMinutes)

        val db = runCatching { KadaiLocalDatabase.getInstance(appContext) }.getOrNull()
        val entities = if (isKitchenLocked || db == null) {
            emptyList()
        } else {
            runCatching {
                db.orderRecordDao().getWidgetRelevantOrders(
                    uid = activeUid,
                    todayBizDate = bizDate,
                    limit = MAX_WIDGET_QUERY_LIMIT
                )
            }.getOrElse { emptyList() }
        }
        val kitchenTickets = if (db != null && kdsConfig.kdsEnabled && (tableMgmtEnabled || isKitchenLocked)) {
            runCatching {
                db.kitchenTicketDao().getTicketsForShop(activeUid)
            }.getOrElse { emptyList() }
        } else {
            emptyList()
        }

        return KadaiWidgetSnapshotMapper.buildSnapshot(
            uid = activeUid,
            shopName = metrics.shopName,
            language = metrics.language,
            tableManagementEnabled = tableMgmtEnabled,
            businessDayEndMinutes = metrics.businessDayEndMinutes,
            nowMillis = nowMillis,
            entities = entities,
            kdsEnabled = kdsConfig.kdsEnabled,
            deviceRole = kdsConfig.deviceRole,
            kitchenTickets = kitchenTickets
        )
    }
}

object KadaiWidgetCacheSync {
    private val syncMutex = Mutex()

    /**
     * Mirrors active (`ORDERED`) and today's settled (`COMPLETED`) orders into the existing
     * Room v3 `orders` table so Glance widgets can read purely from Room offline.
     * Never overwrites `syncPending = 1` local settlements awaiting background replay.
     */
    suspend fun syncSnapshotToRoom(
        context: Context,
        uid: String,
        snapshot: RestaurantSnapshot,
        todayBizDate: String
    ) {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return
        val appContext = context.applicationContext

        syncMutex.withLock {
            runCatching {
                val db = KadaiLocalDatabase.getInstance(appContext)
                val dao = db.orderRecordDao()
                db.withTransaction {
                    val existingById = dao.getOrdersForUser(cleanUid).associateBy { it.orderId }
                    dao.clearCachedActiveOrdersForUser(cleanUid)

                    val toUpsert = ArrayList<OrderRecordEntity>()

                    for (active in snapshot.activeOrders) {
                        if (active.id.isBlank()) continue
                        val existing = existingById[active.id]
                        if (existing != null && (existing.syncPending || existing.status == OrderStatus.COMPLETED.name)) {
                            continue
                        }
                        toUpsert.add(
                            OrderRecordEntity.fromDomain(
                                uid = cleanUid,
                                order = active,
                                syncPending = false
                            )
                        )
                    }

                    for (completed in snapshot.completedOrders) {
                        if (completed.id.isBlank()) continue
                        if (BusinessDayUtils.effectiveOrderBusinessDate(completed, snapshot.profile) != todayBizDate) {
                            continue
                        }
                        val existing = existingById[completed.id]
                        if (existing != null && existing.syncPending) {
                            continue
                        }
                        val needsUpsert = existing == null ||
                            existing.status != completed.status ||
                            existing.totalPaise != completed.totalPaise ||
                            existing.paymentMethod != completed.paymentMethod ||
                            existing.cashAmount != completed.cashAmount ||
                            existing.upiAmount != completed.upiAmount ||
                            existing.businessDate != completed.businessDate
                        if (needsUpsert) {
                            toUpsert.add(
                                OrderRecordEntity.fromDomain(
                                    uid = cleanUid,
                                    order = completed,
                                    syncPending = false
                                )
                            )
                        }
                    }

                    if (toUpsert.isNotEmpty()) {
                        dao.upsertAll(toUpsert)
                    }
                }
            }
        }
    }
}
