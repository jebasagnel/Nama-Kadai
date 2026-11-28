package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AppLanguage
import com.example.data.model.DiningTable
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.model.RestaurantProfile
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SeatConflictException : IllegalStateException("Seats are no longer free. Pick another table")

class RestaurantRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun categoriesCol(uid: String) = userDoc(uid).collection("categories")
    private fun itemsCol(uid: String) = userDoc(uid).collection("items")
    private fun tablesCol(uid: String) = userDoc(uid).collection("tables")
    private fun ordersCol(uid: String) = userDoc(uid).collection("orders")

    fun observeProfile(userId: String): Flow<RestaurantProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val docRef = userDoc(uid)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(RestaurantProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeCategories(userId: String): Flow<List<MenuCategory>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val colRef = categoriesCol(uid)
        emitAll(
            colRef.snapshots()
                .map { snap ->
                    snap.toObjects(MenuCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, colRef.path, uid) }
        )
    }

    fun observeItems(userId: String): Flow<List<MenuItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val colRef = itemsCol(uid)
        emitAll(
            colRef.snapshots()
                .map { snap ->
                    snap.toObjects(MenuItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { !it.archived }
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, colRef.path, uid) }
        )
    }

    fun observeTables(userId: String): Flow<List<DiningTable>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val colRef = tablesCol(uid)
        emitAll(
            colRef.snapshots()
                .map { snap ->
                    snap.toObjects(DiningTable::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, colRef.path, uid) }
        )
    }

    fun observeOrders(userId: String): Flow<List<RestaurantOrder>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val colRef = ordersCol(uid)
        emitAll(
            colRef.snapshots()
                .map { snap ->
                    snap.toObjects(RestaurantOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, colRef.path, uid) }
        )
    }

    private fun logFlowErrorAndRethrow(error: Throwable, op: OperationType, path: String, uid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    suspend fun initializeOrUpdateProfile(
        ownerName: String,
        restaurantName: String,
        mobileNumber: String,
        language: AppLanguage,
        businessDayEndMinutes: Long,
        pendingBusinessDayEndMinutes: Long,
        pendingBusinessDayEffectiveDate: String,
        setupCompleted: Boolean,
        settingsPinHash: String,
        upiQrBase64: String,
        upiId: String = "",
        biometricEnabled: Boolean = true,
        appLockEnabled: Boolean = true
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            docPath = ref.path
            val existing = ref.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "ownerName" to ownerName.trim().ifEmpty { "Owner" }.take(60),
                    "restaurantName" to restaurantName.trim().take(80),
                    "mobileNumber" to mobileNumber.trim(),
                    "language" to language.name,
                    "businessDayEndMinutes" to businessDayEndMinutes.coerceIn(0L, 1439L),
                    "pendingBusinessDayEndMinutes" to pendingBusinessDayEndMinutes.coerceIn(0L, 1439L),
                    "pendingBusinessDayEffectiveDate" to pendingBusinessDayEffectiveDate,
                    "setupCompleted" to setupCompleted,
                    "settingsPinHash" to settingsPinHash,
                    "upiQrBase64" to upiQrBase64,
                    "upiId" to upiId.trim().take(100),
                    "biometricEnabled" to biometricEnabled,
                    "appLockEnabled" to appLockEnabled,
                    "appLockConfigured" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                val updates = mapOf(
                    "ownerName" to ownerName.trim().ifEmpty { "Owner" }.take(60),
                    "restaurantName" to restaurantName.trim().take(80),
                    "mobileNumber" to mobileNumber.trim(),
                    "language" to language.name,
                    "businessDayEndMinutes" to businessDayEndMinutes.coerceIn(0L, 1439L),
                    "pendingBusinessDayEndMinutes" to pendingBusinessDayEndMinutes.coerceIn(0L, 1439L),
                    "pendingBusinessDayEffectiveDate" to pendingBusinessDayEffectiveDate,
                    "setupCompleted" to setupCompleted,
                    "settingsPinHash" to settingsPinHash,
                    "upiQrBase64" to upiQrBase64,
                    "upiId" to upiId.trim().take(100),
                    "biometricEnabled" to biometricEnabled,
                    "appLockEnabled" to appLockEnabled,
                    "appLockConfigured" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun verifyCloudSync(): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            docPath = ref.path
            db.waitForPendingWrites().await()
            ref.get(com.google.firebase.firestore.Source.SERVER).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun patchProfile(updates: Map<String, Any>): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            docPath = ref.path
            val payload = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addCategory(name: String, sortOrder: Long): Result<String> {
        var docPath = "users/unauthenticated/categories"
        return try {
            val uid = requireUserId()
            val ref = categoriesCol(uid).document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "name" to name.trim().take(40),
                    "sortOrder" to sortOrder.coerceIn(0L, 10000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCategory(categoryId: String, name: String, sortOrder: Long): Result<Unit> {
        var docPath = "users/unauthenticated/categories/$categoryId"
        return try {
            val uid = requireUserId()
            val ref = categoriesCol(uid).document(categoryId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "name" to name.trim().take(40),
                    "sortOrder" to sortOrder.coerceIn(0L, 10000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reorderCategories(orderedCategoryIds: List<String>): Result<Unit> {
        var docPath = "users/unauthenticated/categories"
        return try {
            val uid = requireUserId()
            docPath = categoriesCol(uid).path
            val batch = db.batch()
            orderedCategoryIds.forEachIndexed { index, catId ->
                val ref = categoriesCol(uid).document(catId)
                batch.update(
                    ref,
                    mapOf(
                        "sortOrder" to index.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        var docPath = "users/unauthenticated/categories/$categoryId"
        return try {
            val uid = requireUserId()
            val ref = categoriesCol(uid).document(categoryId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveItem(
        itemId: String?,
        categoryId: String,
        name: String,
        pricePaise: Long,
        active: Boolean,
        photoBase64: String
    ): Result<Unit> {
        var docPath = "users/unauthenticated/items"
        return try {
            val uid = requireUserId()
            val ref = if (itemId.isNullOrBlank()) itemsCol(uid).document() else itemsCol(uid).document(itemId)
            docPath = ref.path
            if (itemId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "categoryId" to categoryId,
                        "name" to name.trim().take(60),
                        "pricePaise" to pricePaise.coerceIn(1L, 9_999_999L),
                        "active" to active,
                        "archived" to false,
                        "photoBase64" to photoBase64,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "categoryId" to categoryId,
                        "name" to name.trim().take(60),
                        "pricePaise" to pricePaise.coerceIn(1L, 9_999_999L),
                        "active" to active,
                        "archived" to false,
                        "photoBase64" to photoBase64,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleItemActive(itemId: String, active: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/items/$itemId"
        return try {
            val uid = requireUserId()
            val ref = itemsCol(uid).document(itemId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun archiveItem(itemId: String): Result<Unit> {
        var docPath = "users/unauthenticated/items/$itemId"
        return try {
            val uid = requireUserId()
            val ref = itemsCol(uid).document(itemId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "archived" to true,
                    "active" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveTable(tableId: String?, name: String, totalSeats: Long): Result<Unit> {
        var docPath = "users/unauthenticated/tables"
        return try {
            val uid = requireUserId()
            val ref = if (tableId.isNullOrBlank()) tablesCol(uid).document() else tablesCol(uid).document(tableId)
            docPath = ref.path
            if (tableId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "name" to name.trim().take(20),
                        "totalSeats" to totalSeats.coerceIn(1L, 20L),
                        "occupiedSeats" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "name" to name.trim().take(20),
                        "totalSeats" to totalSeats.coerceIn(1L, 20L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTable(tableId: String): Result<Unit> {
        var docPath = "users/unauthenticated/tables/$tableId"
        return try {
            val uid = requireUserId()
            val ref = tablesCol(uid).document(tableId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createOrder(order: RestaurantOrder, isOnline: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/orders"
        return try {
            val uid = requireUserId()
            require(order.requestId.isNotBlank()) { "Order requestId required" }
            val orderRef = ordersCol(uid).document(order.requestId)
            docPath = orderRef.path

            val payload = mapOf(
                "requestId" to order.requestId,
                "orderType" to order.orderType,
                "status" to OrderStatus.ORDERED.name,
                "tableId" to order.tableId,
                "tableName" to order.tableName,
                "peopleCount" to order.peopleCount,
                "takeawayCode" to order.takeawayCode,
                "takeawayNumber" to order.takeawayNumber,
                "customerName" to order.customerName.trim().take(30),
                "businessDate" to order.businessDate,
                "lines" to order.lines.map { it.toMap() },
                "totalPaise" to order.lines.sumOf { it.lineTotalPaise },
                "paymentMethod" to "",
                "amountReceivedPaise" to 0L,
                "paymentRequestId" to "",
                "collected" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (order.typeEnum == OrderType.DINE_IN) {
                val tableRef = tablesCol(uid).document(order.tableId)
                if (isOnline) {
                    db.runTransaction { tx ->
                        val existingOrder = tx.get(orderRef)
                        if (existingOrder.exists()) {
                            return@runTransaction
                        }
                        val tableSnap = tx.get(tableRef)
                        val totalSeats = tableSnap.getLong("totalSeats") ?: 0L
                        val occupiedSeats = tableSnap.getLong("occupiedSeats") ?: 0L
                        val freeSeats = (totalSeats - occupiedSeats).coerceAtLeast(0L)
                        if (freeSeats < order.peopleCount) {
                            throw SeatConflictException()
                        }
                        tx.update(
                            tableRef,
                            mapOf(
                                "occupiedSeats" to (occupiedSeats + order.peopleCount),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.set(orderRef, payload)
                    }.await()
                } else {
                    val batch = db.batch()
                    batch.set(orderRef, payload)
                    batch.update(
                        tableRef,
                        mapOf(
                            "occupiedSeats" to FieldValue.increment(order.peopleCount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.commit().await()
                }
            } else {
                orderRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: SeatConflictException) {
            Result.failure(e)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderLines(orderId: String, lines: List<OrderLine>): Result<Unit> {
        var docPath = "users/unauthenticated/orders/$orderId"
        return try {
            val uid = requireUserId()
            val ref = ordersCol(uid).document(orderId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "lines" to lines.map { it.toMap() },
                    "totalPaise" to lines.sumOf { it.lineTotalPaise },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reassignOrderTable(
        order: RestaurantOrder,
        newTable: DiningTable
    ): Result<Unit> {
        var docPath = "users/unauthenticated/orders/${order.id}"
        return try {
            val uid = requireUserId()
            val orderRef = ordersCol(uid).document(order.id)
            docPath = orderRef.path
            val oldTableRef = tablesCol(uid).document(order.tableId)
            val newTableRef = tablesCol(uid).document(newTable.id)
            db.runTransaction { tx ->
                val newTableSnap = tx.get(newTableRef)
                val totalSeats = newTableSnap.getLong("totalSeats") ?: 0L
                val occupiedSeats = newTableSnap.getLong("occupiedSeats") ?: 0L
                if (totalSeats - occupiedSeats < order.peopleCount) {
                    throw SeatConflictException()
                }
                val oldTableSnap = tx.get(oldTableRef)
                if (oldTableSnap.exists()) {
                    val oldOcc = (oldTableSnap.getLong("occupiedSeats") ?: 0L)
                    tx.update(
                        oldTableRef,
                        mapOf(
                            "occupiedSeats" to (oldOcc - order.peopleCount).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.update(
                    newTableRef,
                    mapOf(
                        "occupiedSeats" to (occupiedSeats + order.peopleCount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    orderRef,
                    mapOf(
                        "tableId" to newTable.id,
                        "tableName" to newTable.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: SeatConflictException) {
            Result.failure(e)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun completeOrderPayment(
        order: RestaurantOrder,
        method: PaymentMethod,
        amountReceivedPaise: Long,
        paymentRequestId: String,
        isOnline: Boolean
    ): Result<Unit> {
        var docPath = "users/unauthenticated/orders/${order.id}"
        return try {
            val uid = requireUserId()
            val orderRef = ordersCol(uid).document(order.id)
            docPath = orderRef.path
            val orderUpdates = mapOf(
                "status" to OrderStatus.COMPLETED.name,
                "paymentMethod" to method.wireValue,
                "amountReceivedPaise" to amountReceivedPaise.coerceAtLeast(0L),
                "paymentRequestId" to paymentRequestId,
                "collected" to true,
                "paidAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (order.typeEnum == OrderType.DINE_IN && order.tableId.isNotBlank()) {
                val tableRef = tablesCol(uid).document(order.tableId)
                if (isOnline) {
                    db.runTransaction { tx ->
                        val ordSnap = tx.get(orderRef)
                        if (ordSnap.getString("status") == OrderStatus.COMPLETED.name) {
                            return@runTransaction
                        }
                        val tblSnap = tx.get(tableRef)
                        if (tblSnap.exists()) {
                            val currentOcc = tblSnap.getLong("occupiedSeats") ?: 0L
                            tx.update(
                                tableRef,
                                mapOf(
                                    "occupiedSeats" to (currentOcc - order.peopleCount).coerceAtLeast(0L),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        tx.update(orderRef, orderUpdates)
                    }.await()
                } else {
                    val batch = db.batch()
                    batch.update(orderRef, orderUpdates)
                    batch.update(
                        tableRef,
                        mapOf(
                            "occupiedSeats" to FieldValue.increment(-order.peopleCount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.commit().await()
                }
            } else {
                orderRef.update(orderUpdates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelOrder(order: RestaurantOrder, isOnline: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/orders/${order.id}"
        return try {
            val uid = requireUserId()
            val orderRef = ordersCol(uid).document(order.id)
            docPath = orderRef.path
            val orderUpdates = mapOf(
                "status" to OrderStatus.CANCELLED.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (order.typeEnum == OrderType.DINE_IN && order.tableId.isNotBlank()) {
                val tableRef = tablesCol(uid).document(order.tableId)
                if (isOnline) {
                    db.runTransaction { tx ->
                        val ordSnap = tx.get(orderRef)
                        if (ordSnap.getString("status") != OrderStatus.ORDERED.name) {
                            return@runTransaction
                        }
                        val tblSnap = tx.get(tableRef)
                        if (tblSnap.exists()) {
                            val currentOcc = tblSnap.getLong("occupiedSeats") ?: 0L
                            tx.update(
                                tableRef,
                                mapOf(
                                    "occupiedSeats" to (currentOcc - order.peopleCount).coerceAtLeast(0L),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        tx.update(orderRef, orderUpdates)
                    }.await()
                } else {
                    val batch = db.batch()
                    batch.update(orderRef, orderUpdates)
                    batch.update(
                        tableRef,
                        mapOf(
                            "occupiedSeats" to FieldValue.increment(-order.peopleCount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.commit().await()
                }
            } else {
                orderRef.update(orderUpdates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAllAccountData(): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = userDoc(uid).path
            val subCollections = listOf(
                ordersCol(uid),
                tablesCol(uid),
                itemsCol(uid),
                categoriesCol(uid)
            )
            for (col in subCollections) {
                val snaps = col.get().await()
                if (!snaps.isEmpty) {
                    snaps.documents.chunked(400).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                }
            }
            userDoc(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
