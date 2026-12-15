package com.example.data.local

import com.example.data.model.DiningTable
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.ui.RestaurantSnapshot
import com.google.firebase.Timestamp

/**
 * Pure Kotlin merge policy that overlays locally settled orders onto the latest Firestore snapshot
 * so Home KPIs, active tables, Completed Orders, and Sales reflect Cash/UPI/Split payments
 * immediately—even while Firestore sync is in-flight or blocked by network / permission errors.
 */
object LocalOrderMergePolicy {

    fun merge(
        snapshot: RestaurantSnapshot,
        localSettledOrders: Map<String, RestaurantOrder>
    ): RestaurantSnapshot {
        if (localSettledOrders.isEmpty()) return snapshot

        val releasedSeatsByTable = HashMap<String, Long>()
        val seenIds = HashSet<String>(snapshot.orders.size + localSettledOrders.size)
        val mergedOrders = ArrayList<RestaurantOrder>(snapshot.orders.size + localSettledOrders.size)

        for (remote in snapshot.orders) {
            seenIds.add(remote.id)
            val local = localSettledOrders[remote.id]
            if (local == null) {
                mergedOrders.add(remote)
                continue
            }

            if (remote.statusEnum == OrderStatus.ORDERED && local.statusEnum == OrderStatus.COMPLETED) {
                if (remote.typeEnum == OrderType.DINE_IN) {
                    for (alloc in remote.effectiveAllocations()) {
                        if (alloc.tableId.isNotBlank() && alloc.seatsCount > 0L) {
                            releasedSeatsByTable[alloc.tableId] =
                                (releasedSeatsByTable[alloc.tableId] ?: 0L) + alloc.seatsCount
                        }
                    }
                }
                mergedOrders.add(
                    local.copy(
                        requestId = local.requestId.ifBlank { remote.requestId },
                        tableId = local.tableId.ifBlank { remote.tableId },
                        tableName = local.tableName.ifBlank { remote.tableName },
                        peopleCount = if (local.peopleCount > 0L) local.peopleCount else remote.peopleCount,
                        seatAllocations = local.seatAllocations.ifEmpty { remote.seatAllocations },
                        linkedSeats = local.linkedSeats.ifEmpty { remote.linkedSeats },
                        takeawayCode = local.takeawayCode.ifBlank { remote.takeawayCode },
                        takeawayNumber = if (local.takeawayNumber > 0L) local.takeawayNumber else remote.takeawayNumber,
                        customerName = local.customerName.ifBlank { remote.customerName },
                        lines = local.lines.ifEmpty { remote.lines },
                        createdAt = local.createdAt ?: remote.createdAt
                    )
                )
            } else if (
                remote.statusEnum == OrderStatus.COMPLETED &&
                local.statusEnum == OrderStatus.COMPLETED &&
                local.paymentEnum == PaymentMethod.SPLIT &&
                remote.paymentEnum != PaymentMethod.SPLIT
            ) {
                mergedOrders.add(local)
            } else {
                mergedOrders.add(remote)
            }
        }

        for (local in localSettledOrders.values) {
            if (local.id.isNotBlank() && !seenIds.contains(local.id)) {
                mergedOrders.add(local)
            }
        }

        mergedOrders.sortByDescending { order ->
            order.createdAt ?: order.paidAt ?: Timestamp(0L, 0)
        }

        val updatedTables = if (releasedSeatsByTable.isEmpty()) {
            snapshot.tables
        } else {
            snapshot.tables.map { table ->
                releaseTableSeats(table, releasedSeatsByTable[table.id] ?: 0L)
            }
        }

        return snapshot.copy(
            tables = updatedTables,
            orders = mergedOrders
        )
    }

    private fun releaseTableSeats(table: DiningTable, freedSeats: Long): DiningTable {
        if (freedSeats <= 0L) return table
        return table.copy(
            occupiedSeats = (table.occupiedSeats - freedSeats).coerceAtLeast(0L)
        )
    }
}
