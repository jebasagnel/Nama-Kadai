package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.OrderReplaySyncEngine
import com.example.data.firebase.PendingOrderRemoteGateway
import com.example.data.firebase.PendingOrderUpsertOutcome
import com.example.data.firebase.ReplaySyncResult
import com.example.data.firebase.handleFirestoreError
import com.example.data.local.OrderRecordDao
import com.example.data.model.AppLanguage
import com.example.data.model.COMBOS_CATEGORY_ID
import com.example.data.model.DiningTable
import com.example.data.model.LinkedSeat
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.model.RestaurantProfile
import com.example.data.model.TableSeatAllocation
import com.example.data.model.UNASSIGNED_CATEGORY_ID
import com.example.data.model.buildCombinedTableName
import com.example.data.model.mergeSeatAllocations
import com.example.kds.DeviceRole
import com.example.kds.ShopDeviceBinding
import com.example.kds.ShopKdsPolicy
import com.example.security.InputSanitizer
import com.example.util.BusinessDayUtils
import com.example.util.ImportMenuBatchItem
import com.example.util.MenuImportParser
import com.example.util.StoreBackupPlan
import com.example.util.StoreBackupRestoreResult
import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

data class ObservedProfile(
    val profile: RestaurantProfile?,
    val isFromCache: Boolean,
    val hasPendingWrites: Boolean
)

data class ObservedCollection<T>(
    val items: List<T>,
    val hasPendingWrites: Boolean
)

data class ReturningSecurityPrefs(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val settingsPinHash: String = "",
    val biometricEnabled: Boolean = true,
    val hasProfile: Boolean = false,
    val profileConfirmedMissing: Boolean = false,
    val permissionDenied: Boolean = false,
    val kdsPolicy: ShopKdsPolicy? = null,
    val deviceBinding: ShopDeviceBinding? = null,
    val networkVerificationFailed: Boolean = false
)

class SeatConflictException : IllegalStateException("Seats are no longer free. Pick another table")

class RestaurantRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : RestaurantDataSource {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val _backgroundSyncErrors = MutableSharedFlow<String>(extraBufferCapacity = 4)
    override val backgroundSyncErrors: SharedFlow<String> = _backgroundSyncErrors.asSharedFlow()

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    override fun currentUserEmail(): String? = auth.currentUser?.email

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun categoriesCol(uid: String) = userDoc(uid).collection("categories")
    private fun itemsCol(uid: String) = userDoc(uid).collection("items")
    private fun tablesCol(uid: String) = userDoc(uid).collection("tables")
    private fun ordersCol(uid: String) = userDoc(uid).collection("orders")
    private fun shopKdsPolicyDoc(shopId: String) = db.collection("shops").document(shopId).collection("config").document("kds")
    private fun shopDevicesCol(shopId: String) = db.collection("shops").document(shopId).collection("devices")
    private fun shopDeviceDoc(shopId: String, deviceKey: String) = shopDevicesCol(shopId).document(deviceKey)

    /**
     * Reads persisted user profile security preferences alongside Cloud KDS policy & device binding.
     * On fresh interactive sign-in (`preferServer = true`) or cache miss, prefers server verification
     * and sets `networkVerificationFailed = true` when offline/unreadable so reinstalled Kitchen handsets
     * fail closed instead of dropping straight into Counter mode.
     */
    suspend fun fetchReturningUserSecurityPrefs(
        userId: String,
        deviceKey: String = "",
        preferServer: Boolean = false
    ): ReturningSecurityPrefs {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            return ReturningSecurityPrefs()
        }
        val ref = userDoc(userId)
        val cachedSnap = runCatching {
            withTimeoutOrNull(450L) { ref.get(Source.CACHE).await() }
        }.getOrNull()
        var isPermissionDenied = false
        val serverSnap = if (preferServer || cachedSnap == null || !cachedSnap.exists()) {
            try {
                withTimeoutOrNull(2200L) { ref.get(Source.SERVER).await() }
                    ?: withTimeoutOrNull(1400L) { ref.get().await() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fsErr = generateSequence(e as Throwable?) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    isPermissionDenied = true
                }
                null
            }
        } else {
            null
        }
        val snap = serverSnap ?: cachedSnap?.takeIf { it.exists() }
        if (snap == null) {
            return ReturningSecurityPrefs(
                permissionDenied = isPermissionDenied,
                networkVerificationFailed = !isPermissionDenied
            )
        }

        val (kdsPolicy, deviceBinding) = fetchKdsSecurityPairBestEffort(
            shopId = userId,
            deviceKey = deviceKey,
            preferServer = preferServer || cachedSnap == null || !cachedSnap.exists()
        )

        if (!snap.exists()) {
            return ReturningSecurityPrefs(
                hasProfile = false,
                profileConfirmedMissing = true,
                kdsPolicy = kdsPolicy,
                deviceBinding = deviceBinding
            )
        }
        val profile = snap.toObject(RestaurantProfile::class.java)
            ?: return ReturningSecurityPrefs(
                hasProfile = false,
                kdsPolicy = kdsPolicy,
                deviceBinding = deviceBinding
            )
        return ReturningSecurityPrefs(
            language = profile.appLanguage,
            settingsPinHash = profile.settingsPinHash,
            biometricEnabled = profile.biometricEnabled,
            hasProfile = true,
            kdsPolicy = kdsPolicy,
            deviceBinding = deviceBinding
        )
    }

    private suspend fun fetchKdsSecurityPairBestEffort(
        shopId: String,
        deviceKey: String,
        preferServer: Boolean
    ): Pair<ShopKdsPolicy?, ShopDeviceBinding?> {
        val policyRef = shopKdsPolicyDoc(shopId)
        val policySnap = runCatching {
            if (preferServer) {
                withTimeoutOrNull(1600L) { policyRef.get(Source.SERVER).await() }
                    ?: withTimeoutOrNull(450L) { policyRef.get(Source.CACHE).await() }
            } else {
                withTimeoutOrNull(900L) { policyRef.get().await() }
                    ?: withTimeoutOrNull(400L) { policyRef.get(Source.CACHE).await() }
            }
        }.getOrNull()
        val policy = policySnap?.takeIf { it.exists() }?.let { snap ->
            runCatching { snap.toObject(ShopKdsPolicy::class.java) }.getOrNull()
        }

        val binding = if (deviceKey.isNotBlank() && InputSanitizer.isValidDocumentId(deviceKey)) {
            val deviceRef = shopDeviceDoc(shopId, deviceKey)
            val deviceSnap = runCatching {
                if (preferServer) {
                    withTimeoutOrNull(1600L) { deviceRef.get(Source.SERVER).await() }
                        ?: withTimeoutOrNull(450L) { deviceRef.get(Source.CACHE).await() }
                } else {
                    withTimeoutOrNull(900L) { deviceRef.get().await() }
                        ?: withTimeoutOrNull(400L) { deviceRef.get(Source.CACHE).await() }
                }
            }.getOrNull()
            deviceSnap?.takeIf { it.exists() }?.let { snap ->
                runCatching { snap.toObject(ShopDeviceBinding::class.java) }.getOrNull()
            }
        } else {
            null
        }
        return policy to binding
    }

    override fun observeProfile(userId: String): Flow<ObservedProfile> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val docRef = userDoc(uid)
        emitAll(
            docRef.snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    val profile = if (snap.exists()) {
                        snap.toObject(RestaurantProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                    ObservedProfile(
                        profile = profile,
                        isFromCache = snap.metadata.isFromCache,
                        hasPendingWrites = snap.metadata.hasPendingWrites()
                    )
                }
                .catch { error ->
                    logFlowErrorAndRethrow(error, OperationType.GET, docRef.path, uid)
                }
        )
    }

    override fun observeCategories(userId: String): Flow<ObservedCollection<MenuCategory>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val colRef = categoriesCol(uid)
        emitAll(
            colRef.snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    ObservedCollection(
                        items = snap.toObjects(MenuCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedBy { it.sortOrder },
                        hasPendingWrites = snap.metadata.hasPendingWrites()
                    )
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, colRef.path, uid) }
        )
    }

    override fun observeItems(userId: String): Flow<ObservedCollection<MenuItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val colRef = itemsCol(uid)
        emitAll(
            colRef.snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    ObservedCollection(
                        items = snap.toObjects(MenuItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .filter { !it.archived }
                            .sortedBy { it.name.lowercase() },
                        hasPendingWrites = snap.metadata.hasPendingWrites()
                    )
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, colRef.path, uid) }
        )
    }

    override fun observeTables(userId: String): Flow<ObservedCollection<DiningTable>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val colRef = tablesCol(uid)
        emitAll(
            colRef.snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    ObservedCollection(
                        items = snap.toObjects(DiningTable::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedBy { it.name.lowercase() },
                        hasPendingWrites = snap.metadata.hasPendingWrites()
                    )
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, colRef.path, uid) }
        )
    }

    override fun observeOrders(userId: String): Flow<ObservedCollection<RestaurantOrder>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val colRef = ordersCol(uid)
        emitAll(
            colRef.snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    ObservedCollection(
                        items = snap.toObjects(RestaurantOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) },
                        hasPendingWrites = snap.metadata.hasPendingWrites()
                    )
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

    /**
     * Awaits server acknowledgement briefly when online, or returns immediately after
     * Firestore persists the write into its durable SQLite offline queue so UI actions
     * never hang offline and automatically sync once connectivity returns.
     */
    private suspend fun Task<Void>.awaitQueuedWrite(
        isOnline: Boolean,
        op: OperationType,
        path: String
    ) {
        val expectedUid = auth.currentUser?.uid
        addOnFailureListener { err ->
            if (expectedUid != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(err, op, path)
                val msg = err.localizedMessage ?: "Failed to sync local change to cloud"
                _backgroundSyncErrors.tryEmit(msg)
            }
        }
        val waitMs = if (isOnline) 2500L else 150L
        withTimeoutOrNull(waitMs) {
            await()
        }
    }

    override suspend fun flushPendingWrites(timeoutMs: Long): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = userDoc(uid).path
            withTimeout(timeoutMs) {
                db.waitForPendingWrites().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: TimeoutCancellationException) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(IllegalStateException("Could not finish syncing right now. Check your internet connection."))
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun isNetworkUnavailable(error: Throwable): Boolean {
        if (error is TimeoutCancellationException) return true
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return fsErr?.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
            fsErr?.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
    }

    override fun isPermissionDeniedError(error: Throwable?): Boolean {
        if (error == null) return false
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return fsErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
    }

    override fun emitBackgroundSyncNotice(message: String) {
        if (message.isNotBlank()) {
            _backgroundSyncErrors.tryEmit(message)
        }
    }

    override suspend fun initializeOrUpdateProfile(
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
        upiId: String,
        biometricEnabled: Boolean,
        isOnline: Boolean
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            docPath = ref.path
            val existing = runCatching {
                if (isOnline) {
                    withTimeoutOrNull(3000L) { ref.get(Source.SERVER).await() } ?: ref.get().await()
                } else {
                    ref.get(Source.CACHE).await()
                }
            }.getOrElse { ref.get().await() }
            val cleanOwnerName = InputSanitizer.sanitizeText(ownerName, 60).ifEmpty { "Owner" }
            val cleanRestaurantName = InputSanitizer.sanitizeText(restaurantName, 80)
            val cleanMobile = InputSanitizer.sanitizeText(mobileNumber, 20)
            val cleanUpiId = InputSanitizer.sanitizeText(upiId, 100)
            val cleanPendingDate = InputSanitizer.sanitizeText(pendingBusinessDayEffectiveDate, 16)
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "ownerName" to cleanOwnerName,
                    "restaurantName" to cleanRestaurantName,
                    "mobileNumber" to cleanMobile,
                    "language" to language.name,
                    "businessDayEndMinutes" to businessDayEndMinutes.coerceIn(0L, 1439L),
                    "pendingBusinessDayEndMinutes" to pendingBusinessDayEndMinutes.coerceIn(0L, 1439L),
                    "pendingBusinessDayEffectiveDate" to cleanPendingDate,
                    "setupCompleted" to setupCompleted,
                    "settingsPinHash" to settingsPinHash,
                    "upiQrBase64" to upiQrBase64,
                    "upiId" to cleanUpiId,
                    "biometricEnabled" to biometricEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).awaitQueuedWrite(isOnline, OperationType.WRITE, docPath)
            } else {
                val updates = mapOf(
                    "ownerName" to cleanOwnerName,
                    "restaurantName" to cleanRestaurantName,
                    "mobileNumber" to cleanMobile,
                    "language" to language.name,
                    "businessDayEndMinutes" to businessDayEndMinutes.coerceIn(0L, 1439L),
                    "pendingBusinessDayEndMinutes" to pendingBusinessDayEndMinutes.coerceIn(0L, 1439L),
                    "pendingBusinessDayEffectiveDate" to cleanPendingDate,
                    "setupCompleted" to setupCompleted,
                    "settingsPinHash" to settingsPinHash,
                    "upiQrBase64" to upiQrBase64,
                    "upiId" to cleanUpiId,
                    "biometricEnabled" to biometricEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updates).awaitQueuedWrite(isOnline, OperationType.WRITE, docPath)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun refreshAuthSession(forceTokenRefresh: Boolean): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("User not signed in"))
        return try {
            withTimeout(4000L) {
                user.getIdToken(forceTokenRefresh).await()
                user.reload().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthInvalidUserException) {
            handleFirestoreError(e, OperationType.GET, "auth/${user.uid}")
            auth.signOut()
            Result.failure(e)
        } catch (e: TimeoutCancellationException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun verifyCloudSync(): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            docPath = ref.path
            withTimeout(5000L) {
                db.waitForPendingWrites().await()
                ref.get(Source.SERVER).await()
            }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(IllegalStateException("Still offline or slow connection. Offline changes are saved locally and will auto-sync when online."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    override suspend fun patchProfile(updates: Map<String, Any>, isOnline: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            docPath = ref.path
            val payload = updates.toMutableMap().apply {
                when (val rawOwner = this["ownerName"]) {
                    is String -> this["ownerName"] = InputSanitizer.sanitizeText(rawOwner, 60)
                }
                when (val rawRest = this["restaurantName"]) {
                    is String -> this["restaurantName"] = InputSanitizer.sanitizeText(rawRest, 80)
                }
                when (val rawUpi = this["upiId"]) {
                    is String -> this["upiId"] = InputSanitizer.sanitizeText(rawUpi, 100)
                }
                when (val rawEffDate = this["pendingBusinessDayEffectiveDate"]) {
                    is String -> this["pendingBusinessDayEffectiveDate"] = InputSanitizer.sanitizeText(rawEffDate, 16)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(payload).awaitQueuedWrite(isOnline, OperationType.UPDATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addCategory(name: String, sortOrder: Long, isOnline: Boolean): Result<String> {
        var docPath = "users/unauthenticated/categories"
        return try {
            val uid = requireUserId()
            val cleanName = InputSanitizer.sanitizeText(name, 40)
            require(cleanName.isNotEmpty()) { "Category name required" }
            val ref = categoriesCol(uid).document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "name" to cleanName,
                    "sortOrder" to sortOrder.coerceIn(0L, 10000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitQueuedWrite(isOnline, OperationType.CREATE, docPath)
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateCategory(categoryId: String, name: String, sortOrder: Long, isOnline: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/categories/$categoryId"
        return try {
            val uid = requireUserId()
            require(InputSanitizer.isValidDocumentId(categoryId)) { "Invalid categoryId" }
            val cleanName = InputSanitizer.sanitizeText(name, 40)
            require(cleanName.isNotEmpty()) { "Category name required" }
            val ref = categoriesCol(uid).document(categoryId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "name" to cleanName,
                    "sortOrder" to sortOrder.coerceIn(0L, 10000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitQueuedWrite(isOnline, OperationType.UPDATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveCategoryWithAssignments(
        categoryId: String,
        name: String,
        sortOrder: Long,
        itemIdsToAssign: List<String>,
        itemIdsToUnassign: List<String>,
        isOnline: Boolean
    ): Result<Unit> {
        var docPath = "users/unauthenticated/categories/$categoryId"
        return try {
            val uid = requireUserId()
            require(
                InputSanitizer.isValidDocumentId(categoryId) &&
                    categoryId != UNASSIGNED_CATEGORY_ID &&
                    categoryId != COMBOS_CATEGORY_ID
            ) { "Invalid categoryId" }
            val cleanName = InputSanitizer.sanitizeText(name, 40)
            require(cleanName.isNotEmpty()) { "Category name required" }

            val assignIds = itemIdsToAssign
                .asSequence()
                .map { it.trim() }
                .filter { InputSanitizer.isValidDocumentId(it) && it != COMBOS_CATEGORY_ID }
                .distinct()
                .toList()
            val assignSet = assignIds.toHashSet()
            val unassignIds = itemIdsToUnassign
                .asSequence()
                .map { it.trim() }
                .filter {
                    InputSanitizer.isValidDocumentId(it) &&
                        it != COMBOS_CATEGORY_ID &&
                        it !in assignSet
                }
                .distinct()
                .toList()

            val updates = ArrayList<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>(
                1 + assignIds.size + unassignIds.size
            )
            val catRef = categoriesCol(uid).document(categoryId)
            docPath = catRef.path
            updates += catRef to mapOf(
                "name" to cleanName,
                "sortOrder" to sortOrder.coerceIn(0L, 10000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            assignIds.forEach { itemId ->
                updates += itemsCol(uid).document(itemId) to mapOf(
                    "categoryId" to categoryId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            unassignIds.forEach { itemId ->
                updates += itemsCol(uid).document(itemId) to mapOf(
                    "categoryId" to UNASSIGNED_CATEGORY_ID,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }

            updates.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, fields) ->
                    batch.update(ref, fields)
                }
                batch.commit().awaitQueuedWrite(isOnline, OperationType.UPDATE, docPath)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun reorderCategories(orderedCategoryIds: List<String>, isOnline: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/categories"
        return try {
            val uid = requireUserId()
            docPath = categoriesCol(uid).path
            val validIds = orderedCategoryIds.filter { InputSanitizer.isValidDocumentId(it) }.distinct()
            val batch = db.batch()
            validIds.forEachIndexed { index, catId ->
                val ref = categoriesCol(uid).document(catId)
                batch.update(
                    ref,
                    mapOf(
                        "sortOrder" to index.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().awaitQueuedWrite(isOnline, OperationType.UPDATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteCategory(categoryId: String, isOnline: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/categories/$categoryId"
        return try {
            val uid = requireUserId()
            require(InputSanitizer.isValidDocumentId(categoryId)) { "Invalid categoryId" }
            val ref = categoriesCol(uid).document(categoryId)
            docPath = ref.path
            ref.delete().awaitQueuedWrite(isOnline, OperationType.DELETE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveItem(
        itemId: String?,
        categoryId: String,
        name: String,
        pricePaise: Long,
        active: Boolean,
        photoBase64: String,
        isOnline: Boolean
    ): Result<String> {
        var docPath = "users/unauthenticated/items"
        return try {
            val uid = requireUserId()
            require(InputSanitizer.isValidDocumentId(categoryId)) { "Invalid categoryId" }
            if (!itemId.isNullOrBlank()) {
                require(InputSanitizer.isValidDocumentId(itemId)) { "Invalid itemId" }
            }
            val cleanName = InputSanitizer.sanitizeText(name, 60)
            require(cleanName.isNotEmpty()) { "Item name required" }
            val ref = if (itemId.isNullOrBlank()) itemsCol(uid).document() else itemsCol(uid).document(itemId)
            docPath = ref.path
            if (itemId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "categoryId" to categoryId,
                        "name" to cleanName,
                        "pricePaise" to pricePaise.coerceIn(1L, 9_999_999L),
                        "active" to active,
                        "archived" to false,
                        "photoBase64" to photoBase64,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitQueuedWrite(isOnline, OperationType.WRITE, docPath)
            } else {
                ref.update(
                    mapOf(
                        "categoryId" to categoryId,
                        "name" to cleanName,
                        "pricePaise" to pricePaise.coerceIn(1L, 9_999_999L),
                        "active" to active,
                        "archived" to false,
                        "photoBase64" to photoBase64,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitQueuedWrite(isOnline, OperationType.WRITE, docPath)
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleItemActive(itemId: String, active: Boolean, isOnline: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/items/$itemId"
        return try {
            val uid = requireUserId()
            require(InputSanitizer.isValidDocumentId(itemId)) { "Invalid itemId" }
            val ref = itemsCol(uid).document(itemId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitQueuedWrite(isOnline, OperationType.UPDATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun archiveItem(itemId: String, isOnline: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/items/$itemId"
        return try {
            val uid = requireUserId()
            require(InputSanitizer.isValidDocumentId(itemId)) { "Invalid itemId" }
            val ref = itemsCol(uid).document(itemId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "archived" to true,
                    "active" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitQueuedWrite(isOnline, OperationType.UPDATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun importMenuCatalogBatch(
        items: List<ImportMenuBatchItem>,
        isOnline: Boolean
    ): Result<List<Pair<String, com.example.data.model.DietaryType>>> {
        var docPath = "users/unauthenticated/items"
        return try {
            val uid = requireUserId()
            docPath = itemsCol(uid).path
            if (items.isEmpty()) return Result.success(emptyList())

            require(InputSanitizer.isValidDocumentId(com.example.data.model.UNASSIGNED_CATEGORY_ID)) {
                "Invalid unassigned category sentinel"
            }

            val preparedItems = ArrayList<Triple<com.google.firebase.firestore.DocumentReference, Map<String, Any>, com.example.data.model.DietaryType>>()
            items.forEach { entry ->
                val cleanName = MenuImportParser.sanitizeMenuItemName(entry.name)
                if (cleanName.isEmpty()) return@forEach
                val safePrice = entry.pricePaise.coerceIn(1L, 9_999_999L)
                val itemRef = itemsCol(uid).document()
                val itemPayload = mapOf(
                    "categoryId" to com.example.data.model.UNASSIGNED_CATEGORY_ID,
                    "name" to cleanName,
                    "pricePaise" to safePrice,
                    "active" to true,
                    "archived" to false,
                    "photoBase64" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                preparedItems.add(Triple(itemRef, itemPayload, entry.dietaryType))
            }

            if (preparedItems.isEmpty()) return Result.success(emptyList())

            preparedItems.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, payload, _) ->
                    batch.set(ref, payload)
                }
                batch.commit().awaitQueuedWrite(isOnline, OperationType.CREATE, docPath)
            }
            Result.success(preparedItems.map { (ref, _, dietary) -> ref.id to dietary })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun bulkMoveItemsCategory(
        itemIds: List<String>,
        targetCategoryId: String,
        isOnline: Boolean
    ): Result<Int> {
        var docPath = "users/unauthenticated/items"
        return try {
            val uid = requireUserId()
            require(InputSanitizer.isValidDocumentId(targetCategoryId)) { "Invalid categoryId" }
            val validIds = itemIds.filter { InputSanitizer.isValidDocumentId(it) }.distinct()
            if (validIds.isEmpty()) return Result.success(0)
            docPath = itemsCol(uid).path

            validIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { itemId ->
                    batch.update(
                        itemsCol(uid).document(itemId),
                        mapOf(
                            "categoryId" to targetCategoryId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().awaitQueuedWrite(isOnline, OperationType.UPDATE, docPath)
            }
            Result.success(validIds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveTable(tableId: String?, name: String, totalSeats: Long, isOnline: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/tables"
        return try {
            val uid = requireUserId()
            if (!tableId.isNullOrBlank()) {
                require(InputSanitizer.isValidDocumentId(tableId)) { "Invalid tableId" }
            }
            val cleanName = InputSanitizer.sanitizeText(name, 20)
            require(cleanName.isNotEmpty()) { "Table name required" }
            val ref = if (tableId.isNullOrBlank()) tablesCol(uid).document() else tablesCol(uid).document(tableId)
            docPath = ref.path
            if (tableId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "name" to cleanName,
                        "totalSeats" to totalSeats.coerceIn(1L, 20L),
                        "occupiedSeats" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitQueuedWrite(isOnline, OperationType.WRITE, docPath)
            } else {
                ref.update(
                    mapOf(
                        "name" to cleanName,
                        "totalSeats" to totalSeats.coerceIn(1L, 20L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitQueuedWrite(isOnline, OperationType.WRITE, docPath)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteTable(tableId: String, isOnline: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/tables/$tableId"
        return try {
            val uid = requireUserId()
            require(InputSanitizer.isValidDocumentId(tableId)) { "Invalid tableId" }
            val ref = tablesCol(uid).document(tableId)
            docPath = ref.path
            ref.delete().awaitQueuedWrite(isOnline, OperationType.DELETE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun createOrder(
        order: RestaurantOrder,
        isOnline: Boolean,
        allowZeroTotal: Boolean
    ): Result<Unit> {
        var docPath = "users/unauthenticated/orders"
        return try {
            val uid = requireUserId()
            require(InputSanitizer.isValidDocumentId(order.requestId)) { "Order requestId invalid" }
            val boundedLines = order.lines.take(100)
            require(boundedLines.isNotEmpty()) { "Order must contain at least one item" }
            val orderRef = ordersCol(uid).document(order.requestId)
            docPath = orderRef.path

            val allocations = if (order.typeEnum == OrderType.DINE_IN) {
                order.effectiveAllocations().filter { InputSanitizer.isValidDocumentId(it.tableId) }
            } else {
                emptyList()
            }
            val totalGuests = if (order.typeEnum == OrderType.DINE_IN && allocations.isNotEmpty()) {
                allocations.sumOf { it.seatsCount }
            } else {
                order.peopleCount
            }
            val cleanLinkedSeats = if (order.typeEnum == OrderType.DINE_IN) {
                order.linkedSeats
                    .filter {
                        InputSanitizer.isValidDocumentId(it.tableId) &&
                            it.chairId.isNotBlank() &&
                            it.tableId != order.tableId
                    }
                    .distinctBy { it.chairId }
            } else {
                emptyList()
            }
            val effectiveTableId = order.tableId.ifBlank { allocations.firstOrNull()?.tableId.orEmpty() }
            val effectiveTableName = InputSanitizer.sanitizeText(
                when {
                    cleanLinkedSeats.isNotEmpty() -> order.primaryTableNameOnly().ifBlank { order.tableName }
                    allocations.size > 1 -> buildCombinedTableName(allocations).ifBlank { order.tableName }
                    else -> order.tableName
                },
                100
            )
            val cleanCustomerName = InputSanitizer.sanitizeText(order.customerName, 30)
            val cleanTakeawayCode = InputSanitizer.sanitizeText(order.takeawayCode, 40)

            val payload = buildMap<String, Any> {
                put("requestId", order.requestId)
                put("orderType", order.orderType)
                put("status", OrderStatus.ORDERED.name)
                put("tableId", effectiveTableId)
                put("tableName", effectiveTableName)
                put("peopleCount", totalGuests)
                if (allocations.size > 1) {
                    put("seatAllocations", allocations.map { it.toMap() })
                }
                if (cleanLinkedSeats.isNotEmpty()) {
                    put("linkedSeats", cleanLinkedSeats.map { it.toMap() })
                }
                put("takeawayCode", cleanTakeawayCode)
                put("takeawayNumber", order.takeawayNumber)
                put("customerName", cleanCustomerName)
                put("businessDate", order.businessDate)
                val computedLinesTotal = boundedLines.sumOf { it.lineTotalPaise }
                val finalTotalPaise = when {
                    allowZeroTotal -> order.totalPaise.coerceIn(0L, 99_999_999L)
                    order.totalPaise > 0L -> order.totalPaise.coerceIn(1L, 99_999_999L)
                    else -> computedLinesTotal.coerceIn(0L, 99_999_999L)
                }
                put("lines", boundedLines.map { it.toMap() })
                put("totalPaise", finalTotalPaise)
                put("paymentMethod", "")
                put("amountReceivedPaise", 0L)
                put("paymentRequestId", "")
                put("collected", false)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            if (order.typeEnum == OrderType.DINE_IN && allocations.isNotEmpty()) {
                val tableEntries = allocations.map { alloc ->
                    tablesCol(uid).document(alloc.tableId) to alloc
                }
                val commitOfflineBatch = suspend {
                    val batch = db.batch()
                    batch.set(orderRef, payload)
                    tableEntries.forEach { (tableRef, alloc) ->
                        batch.update(
                            tableRef,
                            mapOf(
                                "occupiedSeats" to FieldValue.increment(alloc.seatsCount),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.commit().awaitQueuedWrite(false, OperationType.CREATE, docPath)
                }
                if (isOnline) {
                    try {
                        withTimeout(3500L) {
                            db.runTransaction { tx ->
                                val existingOrder = tx.get(orderRef)
                                if (existingOrder.exists()) {
                                    return@runTransaction
                                }
                                val tableSnaps = tableEntries.map { (tableRef, alloc) ->
                                    Triple(tableRef, alloc, tx.get(tableRef))
                                }
                                val updatedCounts = tableSnaps.map { (tableRef, alloc, tableSnap) ->
                                    val totalSeats = tableSnap.getLong("totalSeats") ?: 0L
                                    val occupiedSeats = tableSnap.getLong("occupiedSeats") ?: 0L
                                    val freeSeats = (totalSeats - occupiedSeats).coerceAtLeast(0L)
                                    if (freeSeats < alloc.seatsCount) {
                                        throw SeatConflictException()
                                    }
                                    tableRef to (occupiedSeats + alloc.seatsCount)
                                }
                                updatedCounts.forEach { (tableRef, nextOccupied) ->
                                    tx.update(
                                        tableRef,
                                        mapOf(
                                            "occupiedSeats" to nextOccupied,
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    )
                                }
                                tx.set(orderRef, payload)
                            }.await()
                        }
                    } catch (e: SeatConflictException) {
                        throw e
                    } catch (_: TimeoutCancellationException) {
                        commitOfflineBatch()
                    } catch (e: Exception) {
                        if (isNetworkUnavailable(e)) {
                            commitOfflineBatch()
                        } else {
                            throw e
                        }
                    }
                } else {
                    commitOfflineBatch()
                }
            } else {
                orderRef.set(payload).awaitQueuedWrite(isOnline, OperationType.CREATE, docPath)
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

    override suspend fun updateOrderLines(orderId: String, lines: List<OrderLine>, isOnline: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/orders/$orderId"
        return try {
            val uid = requireUserId()
            require(InputSanitizer.isValidDocumentId(orderId)) { "Invalid orderId" }
            val boundedLines = lines.take(100)
            require(boundedLines.isNotEmpty()) { "Order must contain at least one item" }
            val ref = ordersCol(uid).document(orderId)
            docPath = ref.path
            val safeTotal = boundedLines.sumOf { it.lineTotalPaise }.coerceIn(0L, 99_999_999L)
            ref.update(
                mapOf(
                    "lines" to boundedLines.map { it.toMap() },
                    "totalPaise" to safeTotal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitQueuedWrite(isOnline, OperationType.UPDATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateOrderTotalBeforePayment(
        orderId: String,
        lines: List<OrderLine>,
        updatedTotalPaise: Long,
        isOnline: Boolean
    ): Result<Unit> {
        var docPath = "users/unauthenticated/orders/$orderId"
        return try {
            val uid = requireUserId()
            require(InputSanitizer.isValidDocumentId(orderId)) { "Invalid orderId" }
            val boundedLines = lines.take(100)
            require(boundedLines.isNotEmpty()) { "Order must contain at least one item" }
            val ref = ordersCol(uid).document(orderId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "lines" to boundedLines.map { it.toMap() },
                    "totalPaise" to updatedTotalPaise.coerceIn(0L, 99_999_999L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitQueuedWrite(isOnline, OperationType.UPDATE, docPath)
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
        newTable: DiningTable,
        isOnline: Boolean = true
    ): Result<Unit> {
        var docPath = "users/unauthenticated/orders/${order.id}"
        return try {
            val uid = requireUserId()
            require(InputSanitizer.isValidDocumentId(order.id)) { "Invalid orderId" }
            require(InputSanitizer.isValidDocumentId(newTable.id)) { "Invalid tableId" }
            val orderRef = ordersCol(uid).document(order.id)
            docPath = orderRef.path
            val oldTableRef = order.tableId
                .takeIf { InputSanitizer.isValidDocumentId(it) }
                ?.let { tablesCol(uid).document(it) }
            val newTableRef = tablesCol(uid).document(newTable.id)
            val commitOfflineBatch = suspend {
                val batch = db.batch()
                if (oldTableRef != null) {
                    batch.update(
                        oldTableRef,
                        mapOf(
                            "occupiedSeats" to FieldValue.increment(-order.peopleCount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.update(
                    newTableRef,
                    mapOf(
                        "occupiedSeats" to FieldValue.increment(order.peopleCount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    orderRef,
                    mapOf(
                        "tableId" to newTable.id,
                        "tableName" to newTable.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().awaitQueuedWrite(false, OperationType.UPDATE, docPath)
            }
            if (isOnline) {
                try {
                    withTimeout(3500L) {
                        db.runTransaction { tx ->
                            val newTableSnap = tx.get(newTableRef)
                            val totalSeats = newTableSnap.getLong("totalSeats") ?: 0L
                            val occupiedSeats = newTableSnap.getLong("occupiedSeats") ?: 0L
                            if (totalSeats - occupiedSeats < order.peopleCount) {
                                throw SeatConflictException()
                            }
                            if (oldTableRef != null) {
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
                    }
                } catch (e: SeatConflictException) {
                    throw e
                } catch (_: TimeoutCancellationException) {
                    commitOfflineBatch()
                } catch (e: Exception) {
                    if (isNetworkUnavailable(e)) {
                        commitOfflineBatch()
                    } else {
                        throw e
                    }
                }
            } else {
                commitOfflineBatch()
            }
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

    override suspend fun mergeSeatsIntoOrder(
        order: RestaurantOrder,
        additions: List<TableSeatAllocation>,
        isOnline: Boolean
    ): Result<Unit> {
        var docPath = "users/unauthenticated/orders/${order.id}"
        return try {
            val uid = requireUserId()
            val cleanAdditions = mergeSeatAllocations(additions)
            if (cleanAdditions.isEmpty() || order.typeEnum != OrderType.DINE_IN) {
                return Result.success(Unit)
            }
            val orderRef = ordersCol(uid).document(order.id)
            docPath = orderRef.path
            val baseAllocations = order.effectiveAllocations()
            val mergedAllocations = mergeSeatAllocations(baseAllocations + cleanAdditions)
            val updatedPeopleCount = mergedAllocations.sumOf { it.seatsCount }
            val updatedTableId = mergedAllocations.firstOrNull()?.tableId ?: order.tableId
            val updatedTableName = buildCombinedTableName(mergedAllocations).ifBlank { order.tableName }

            val orderUpdates = mapOf(
                "tableId" to updatedTableId,
                "tableName" to updatedTableName,
                "peopleCount" to updatedPeopleCount,
                "seatAllocations" to mergedAllocations.map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val addEntries = cleanAdditions.map { alloc ->
                tablesCol(uid).document(alloc.tableId) to alloc
            }

            val commitOfflineBatch = suspend {
                val batch = db.batch()
                addEntries.forEach { (tableRef, alloc) ->
                    batch.update(
                        tableRef,
                        mapOf(
                            "occupiedSeats" to FieldValue.increment(alloc.seatsCount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.update(orderRef, orderUpdates)
                batch.commit().awaitQueuedWrite(false, OperationType.UPDATE, docPath)
            }

            if (isOnline) {
                try {
                    withTimeout(3500L) {
                        db.runTransaction { tx ->
                            val ordSnap = tx.get(orderRef)
                            if (ordSnap.getString("status") != OrderStatus.ORDERED.name) {
                                return@runTransaction
                            }
                            val tableSnaps = addEntries.map { (tableRef, alloc) ->
                                Triple(tableRef, alloc, tx.get(tableRef))
                            }
                            val nextOccupiedByTable = tableSnaps.map { (tableRef, alloc, tblSnap) ->
                                val totalSeats = tblSnap.getLong("totalSeats") ?: 0L
                                val currentOcc = tblSnap.getLong("occupiedSeats") ?: 0L
                                val freeSeats = (totalSeats - currentOcc).coerceAtLeast(0L)
                                if (freeSeats < alloc.seatsCount) {
                                    throw SeatConflictException()
                                }
                                tableRef to (currentOcc + alloc.seatsCount)
                            }
                            nextOccupiedByTable.forEach { (tableRef, nextOcc) ->
                                tx.update(
                                    tableRef,
                                    mapOf(
                                        "occupiedSeats" to nextOcc,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            }
                            tx.update(orderRef, orderUpdates)
                        }.await()
                    }
                } catch (e: SeatConflictException) {
                    throw e
                } catch (_: TimeoutCancellationException) {
                    commitOfflineBatch()
                } catch (e: Exception) {
                    if (isNetworkUnavailable(e)) {
                        commitOfflineBatch()
                    } else {
                        throw e
                    }
                }
            } else {
                commitOfflineBatch()
            }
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

    override suspend fun updateLinkedSeats(
        order: RestaurantOrder,
        newLinkedSeats: List<LinkedSeat>,
        isOnline: Boolean
    ): Result<Unit> {
        var docPath = "users/unauthenticated/orders/${order.id}"
        return try {
            val uid = requireUserId()
            if (
                order.typeEnum != OrderType.DINE_IN ||
                order.statusEnum != OrderStatus.ORDERED ||
                !InputSanitizer.isValidDocumentId(order.tableId)
            ) {
                return Result.success(Unit)
            }
            val orderRef = ordersCol(uid).document(order.id)
            docPath = orderRef.path

            val cleanNewLinked = newLinkedSeats
                .filter { it.tableId.isNotBlank() && it.chairId.isNotBlank() && it.tableId != order.tableId }
                .distinctBy { it.chairId }

            val primaryName = order.primaryTableNameOnly().ifBlank { order.tableName }
            val primaryAlloc = TableSeatAllocation(
                tableId = order.tableId,
                tableName = primaryName,
                seatsCount = order.primarySeatsCount()
            )
            val newLinkedAllocs = cleanNewLinked
                .groupBy { it.tableId }
                .map { (tid, seats) ->
                    TableSeatAllocation(
                        tableId = tid,
                        tableName = seats.first().tableName,
                        seatsCount = seats.size.toLong()
                    )
                }
            val newPerTableList = mergeSeatAllocations(listOf(primaryAlloc) + newLinkedAllocs)
            val oldCountsByTable = order.effectiveAllocations()
                .groupBy { it.tableId }
                .mapValues { (_, list) -> list.sumOf { it.seatsCount } }
            val newCountsByTable = newPerTableList
                .groupBy { it.tableId }
                .mapValues { (_, list) -> list.sumOf { it.seatsCount } }

            val deltaEntries = (oldCountsByTable.keys + newCountsByTable.keys)
                .filter { it.isNotBlank() }
                .distinct()
                .mapNotNull { tid ->
                    val delta = (newCountsByTable[tid] ?: 0L) - (oldCountsByTable[tid] ?: 0L)
                    if (delta != 0L) tablesCol(uid).document(tid) to delta else null
                }

            val updatedPeopleCount = newPerTableList.sumOf { it.seatsCount }
            val orderUpdates = mapOf(
                "tableId" to order.tableId,
                "tableName" to primaryName,
                "peopleCount" to updatedPeopleCount,
                "seatAllocations" to if (newPerTableList.size > 1) {
                    newPerTableList.map { it.toMap() }
                } else {
                    emptyList<Map<String, Any>>()
                },
                "linkedSeats" to cleanNewLinked.map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val commitOfflineBatch = suspend {
                val batch = db.batch()
                deltaEntries.forEach { (tableRef, delta) ->
                    batch.update(
                        tableRef,
                        mapOf(
                            "occupiedSeats" to FieldValue.increment(delta),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.update(orderRef, orderUpdates)
                batch.commit().awaitQueuedWrite(false, OperationType.UPDATE, docPath)
            }

            if (isOnline) {
                try {
                    withTimeout(3500L) {
                        db.runTransaction { tx ->
                            val ordSnap = tx.get(orderRef)
                            if (ordSnap.getString("status") != OrderStatus.ORDERED.name) {
                                return@runTransaction
                            }
                            val tableSnaps = deltaEntries.map { (tableRef, delta) ->
                                Triple(tableRef, delta, tx.get(tableRef))
                            }
                            val nextOccupiedByTable = tableSnaps.mapNotNull { (tableRef, delta, tblSnap) ->
                                if (!tblSnap.exists()) return@mapNotNull null
                                val totalSeats = tblSnap.getLong("totalSeats") ?: 0L
                                val currentOcc = tblSnap.getLong("occupiedSeats") ?: 0L
                                if (delta > 0L) {
                                    val freeSeats = (totalSeats - currentOcc).coerceAtLeast(0L)
                                    if (freeSeats < delta) {
                                        throw SeatConflictException()
                                    }
                                }
                                tableRef to (currentOcc + delta).coerceAtLeast(0L)
                            }
                            nextOccupiedByTable.forEach { (tableRef, nextOcc) ->
                                tx.update(
                                    tableRef,
                                    mapOf(
                                        "occupiedSeats" to nextOcc,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            }
                            tx.update(orderRef, orderUpdates)
                        }.await()
                    }
                } catch (e: SeatConflictException) {
                    throw e
                } catch (_: TimeoutCancellationException) {
                    commitOfflineBatch()
                } catch (e: Exception) {
                    if (isNetworkUnavailable(e)) {
                        commitOfflineBatch()
                    } else {
                        throw e
                    }
                }
            } else {
                commitOfflineBatch()
            }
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

    override suspend fun completeOrderPayment(
        order: RestaurantOrder,
        method: PaymentMethod,
        amountReceivedPaise: Long,
        paymentRequestId: String,
        isOnline: Boolean,
        cashAmount: Double?,
        upiAmount: Double?
    ): Result<Unit> {
        var docPath = "users/unauthenticated/orders/${order.id}"
        return try {
            val uid = requireUserId()
            require(InputSanitizer.isValidDocumentId(order.id)) { "Invalid orderId" }
            require(order.statusEnum == OrderStatus.ORDERED) { "Order is already finalized" }
            val orderRef = ordersCol(uid).document(order.id)
            docPath = orderRef.path
            val safeTotalRupees = (order.totalPaise.coerceIn(0L, 99_999_999L)) / 100.0
            val resolvedCash = when {
                cashAmount != null -> kotlin.math.round(cashAmount.coerceIn(0.0, 999_999.99) * 100.0) / 100.0
                method == PaymentMethod.CASH -> safeTotalRupees
                else -> 0.0
            }
            val resolvedUpi = when {
                upiAmount != null -> kotlin.math.round(upiAmount.coerceIn(0.0, 999_999.99) * 100.0) / 100.0
                method == PaymentMethod.UPI -> safeTotalRupees
                else -> 0.0
            }
            val orderUpdates = buildMap<String, Any> {
                put("status", OrderStatus.COMPLETED.name)
                put("paymentMethod", method.wireValue)
                if (method == PaymentMethod.SPLIT) {
                    put("cashAmount", resolvedCash)
                    put("upiAmount", resolvedUpi)
                }
                put("amountReceivedPaise", amountReceivedPaise.coerceIn(0L, 99_999_999L))
                put("paymentRequestId", paymentRequestId)
                put("collected", true)
                put("paidAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val allocations = if (order.typeEnum == OrderType.DINE_IN) {
                order.effectiveAllocations().filter { InputSanitizer.isValidDocumentId(it.tableId) }
            } else {
                emptyList()
            }
            if (allocations.isNotEmpty()) {
                val tableEntries = allocations.map { alloc ->
                    tablesCol(uid).document(alloc.tableId) to alloc
                }
                val commitOfflineBatch = suspend {
                    val batch = db.batch()
                    batch.update(orderRef, orderUpdates)
                    tableEntries.forEach { (tableRef, alloc) ->
                        batch.update(
                            tableRef,
                            mapOf(
                                "occupiedSeats" to FieldValue.increment(-alloc.seatsCount),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.commit().awaitQueuedWrite(false, OperationType.UPDATE, docPath)
                }
                if (isOnline) {
                    try {
                        withTimeout(3500L) {
                            db.runTransaction { tx ->
                                val ordSnap = tx.get(orderRef)
                                if (ordSnap.getString("status") == OrderStatus.COMPLETED.name) {
                                    return@runTransaction
                                }
                                val tableSnaps = tableEntries.map { (tableRef, alloc) ->
                                    Triple(tableRef, alloc, tx.get(tableRef))
                                }
                                tableSnaps.forEach { (tableRef, alloc, tblSnap) ->
                                    if (tblSnap.exists()) {
                                        val currentOcc = tblSnap.getLong("occupiedSeats") ?: 0L
                                        tx.update(
                                            tableRef,
                                            mapOf(
                                                "occupiedSeats" to (currentOcc - alloc.seatsCount).coerceAtLeast(0L),
                                                "updatedAt" to FieldValue.serverTimestamp()
                                            )
                                        )
                                    }
                                }
                                tx.update(orderRef, orderUpdates)
                            }.await()
                        }
                    } catch (_: TimeoutCancellationException) {
                        commitOfflineBatch()
                    } catch (e: Exception) {
                        if (isNetworkUnavailable(e)) {
                            commitOfflineBatch()
                        } else {
                            throw e
                        }
                    }
                } else {
                    commitOfflineBatch()
                }
            } else {
                orderRef.update(orderUpdates).awaitQueuedWrite(isOnline, OperationType.UPDATE, docPath)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun cancelOrder(order: RestaurantOrder, isOnline: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/orders/${order.id}"
        return try {
            val uid = requireUserId()
            require(InputSanitizer.isValidDocumentId(order.id)) { "Invalid orderId" }
            require(order.statusEnum == OrderStatus.ORDERED) { "Order is already finalized" }
            val orderRef = ordersCol(uid).document(order.id)
            docPath = orderRef.path
            val orderUpdates = mapOf(
                "status" to OrderStatus.CANCELLED.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val allocations = if (order.typeEnum == OrderType.DINE_IN) {
                order.effectiveAllocations().filter { InputSanitizer.isValidDocumentId(it.tableId) }
            } else {
                emptyList()
            }
            if (allocations.isNotEmpty()) {
                val tableEntries = allocations.map { alloc ->
                    tablesCol(uid).document(alloc.tableId) to alloc
                }
                val commitOfflineBatch = suspend {
                    val batch = db.batch()
                    batch.update(orderRef, orderUpdates)
                    tableEntries.forEach { (tableRef, alloc) ->
                        batch.update(
                            tableRef,
                            mapOf(
                                "occupiedSeats" to FieldValue.increment(-alloc.seatsCount),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.commit().awaitQueuedWrite(false, OperationType.UPDATE, docPath)
                }
                if (isOnline) {
                    try {
                        withTimeout(3500L) {
                            db.runTransaction { tx ->
                                val ordSnap = tx.get(orderRef)
                                if (ordSnap.getString("status") != OrderStatus.ORDERED.name) {
                                    return@runTransaction
                                }
                                val tableSnaps = tableEntries.map { (tableRef, alloc) ->
                                    Triple(tableRef, alloc, tx.get(tableRef))
                                }
                                tableSnaps.forEach { (tableRef, alloc, tblSnap) ->
                                    if (tblSnap.exists()) {
                                        val currentOcc = tblSnap.getLong("occupiedSeats") ?: 0L
                                        tx.update(
                                            tableRef,
                                            mapOf(
                                                "occupiedSeats" to (currentOcc - alloc.seatsCount).coerceAtLeast(0L),
                                                "updatedAt" to FieldValue.serverTimestamp()
                                            )
                                        )
                                    }
                                }
                                tx.update(orderRef, orderUpdates)
                            }.await()
                        }
                    } catch (_: TimeoutCancellationException) {
                        commitOfflineBatch()
                    } catch (e: Exception) {
                        if (isNetworkUnavailable(e)) {
                            commitOfflineBatch()
                        } else {
                            throw e
                        }
                    }
                } else {
                    commitOfflineBatch()
                }
            } else {
                orderRef.update(orderUpdates).awaitQueuedWrite(isOnline, OperationType.UPDATE, docPath)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteAllAccountData(): Result<Unit> {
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
            userDoc(uid).delete().awaitQueuedWrite(true, OperationType.DELETE, docPath)
            withTimeoutOrNull(3000L) {
                db.waitForPendingWrites().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Restores deduplicated store backup entities using chunked batches that strictly comply with
     * firestore.rules without altering schemas or security rules. Completed and cancelled orders
     * are created first in ORDERED state (Phase 1) and transitioned in separate update batches
     * (Phase 2) using only rule-permitted affected keys.
     */
    override suspend fun restoreStoreBackup(
        plan: StoreBackupPlan,
        isOnline: Boolean
    ): Result<StoreBackupRestoreResult> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = userDoc(uid).path
            val ops = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()

            plan.categoriesToCreate.forEach { cat ->
                if (!InputSanitizer.isValidDocumentId(cat.id)) return@forEach
                val cleanName = InputSanitizer.sanitizeText(cat.name, 40)
                if (cleanName.isEmpty()) return@forEach
                ops.add(
                    categoriesCol(uid).document(cat.id) to mapOf(
                        "name" to cleanName,
                        "sortOrder" to cat.sortOrder.coerceIn(0L, 10_000L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            plan.itemsToCreate.forEach { item ->
                if (!InputSanitizer.isValidDocumentId(item.id)) return@forEach
                val cleanName = InputSanitizer.sanitizeText(item.name, 60)
                if (cleanName.isEmpty() || item.pricePaise !in 1L..9_999_999L) return@forEach
                val catId = item.categoryId.takeIf { InputSanitizer.isValidDocumentId(it) } ?: UNASSIGNED_CATEGORY_ID
                val safePhoto = if (item.photoBase64.length <= 200_000) item.photoBase64 else ""
                ops.add(
                    itemsCol(uid).document(item.id) to mapOf(
                        "categoryId" to catId,
                        "name" to cleanName,
                        "pricePaise" to item.pricePaise,
                        "active" to item.active,
                        "archived" to item.archived,
                        "photoBase64" to safePhoto,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            plan.tablesToCreate.forEach { table ->
                if (!InputSanitizer.isValidDocumentId(table.id)) return@forEach
                val cleanName = InputSanitizer.sanitizeText(table.name, 20)
                if (cleanName.isEmpty() || table.totalSeats !in 1L..20L) return@forEach
                ops.add(
                    tablesCol(uid).document(table.id) to mapOf(
                        "name" to cleanName,
                        "totalSeats" to table.totalSeats,
                        "occupiedSeats" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val phase2Updates = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()
            val validOrdersCount = plan.ordersToCreate.count { order ->
                if (!InputSanitizer.isValidDocumentId(order.id)) return@count false
                val reqId = order.requestId.takeIf { InputSanitizer.isValidDocumentId(it) } ?: order.id
                val ref = ordersCol(uid).document(order.id)
                val boundedLines = order.lines.take(100)
                val safeTotal = order.totalPaise.coerceIn(0L, 99_999_999L)
                val createPayload = buildMap<String, Any> {
                    put("requestId", reqId)
                    put("orderType", order.typeEnum.name)
                    put("status", OrderStatus.ORDERED.name)
                    put("tableId", InputSanitizer.sanitizeText(order.tableId, 128))
                    put("tableName", InputSanitizer.sanitizeText(order.tableName, 100))
                    put("peopleCount", order.peopleCount.coerceIn(0L, 100L))
                    if (order.seatAllocations.isNotEmpty()) {
                        put("seatAllocations", order.seatAllocations.take(20).map { it.toMap() })
                    }
                    if (order.linkedSeats.isNotEmpty()) {
                        put("linkedSeats", order.linkedSeats.take(40).map { it.toMap() })
                    }
                    put("takeawayCode", InputSanitizer.sanitizeText(order.takeawayCode, 40))
                    put("takeawayNumber", order.takeawayNumber.coerceIn(0L, 9999L))
                    put("customerName", InputSanitizer.sanitizeText(order.customerName, 30))
                    put("businessDate", order.businessDate)
                    put("lines", boundedLines.map { it.toMap() })
                    put("totalPaise", safeTotal)
                    put("paymentMethod", "")
                    put("amountReceivedPaise", 0L)
                    put("paymentRequestId", "")
                    put("collected", false)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ops.add(ref to createPayload)
                when (order.statusEnum) {
                    OrderStatus.COMPLETED -> {
                        val methodWire = when (order.paymentEnum) {
                            PaymentMethod.UPI -> PaymentMethod.UPI.wireValue
                            PaymentMethod.SPLIT -> PaymentMethod.SPLIT.wireValue
                            else -> PaymentMethod.CASH.wireValue
                        }
                        val resolvedCash = kotlin.math.round((order.effectiveCashPaise() / 100.0).coerceIn(0.0, 999_999.99) * 100.0) / 100.0
                        val resolvedUpi = kotlin.math.round((order.effectiveUpiPaise() / 100.0).coerceIn(0.0, 999_999.99) * 100.0) / 100.0
                        val payReqId = InputSanitizer.sanitizeText(
                            order.paymentRequestId.ifBlank { "restored_${order.id}" },
                            128
                        )
                        phase2Updates.add(
                            ref to buildMap<String, Any> {
                                put("status", OrderStatus.COMPLETED.name)
                                put("paymentMethod", methodWire)
                                if (methodWire == PaymentMethod.SPLIT.wireValue) {
                                    put("cashAmount", resolvedCash)
                                    put("upiAmount", resolvedUpi)
                                }
                                put("amountReceivedPaise", order.amountReceivedPaise.coerceIn(0L, 99_999_999L))
                                put("paymentRequestId", payReqId)
                                put("collected", true)
                                put("paidAt", FieldValue.serverTimestamp())
                                put("updatedAt", FieldValue.serverTimestamp())
                            }
                        )
                    }
                    OrderStatus.CANCELLED -> {
                        phase2Updates.add(
                            ref to mapOf(
                                "status" to OrderStatus.CANCELLED.name,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    OrderStatus.ORDERED -> Unit
                }
                true
            }

            // Phase 1: Create documents in chunks under Firestore's 500-op WriteBatch limit
            ops.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, data) -> batch.set(ref, data) }
                batch.commit().awaitQueuedWrite(isOnline, OperationType.CREATE, docPath)
            }

            // Phase 2: Transition historical COMPLETED / CANCELLED orders
            phase2Updates.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, updateData) -> batch.update(ref, updateData) }
                batch.commit().awaitQueuedWrite(isOnline, OperationType.UPDATE, docPath)
            }

            Result.success(
                StoreBackupRestoreResult(
                    categoriesRestored = plan.categoriesToCreate.size,
                    itemsRestored = plan.itemsToCreate.size,
                    tablesRestored = plan.tablesToCreate.size,
                    combosRestored = plan.combosToAdd.size,
                    dietaryTagsRestored = plan.dietaryTagsToAdd.size,
                    ordersRestored = validOrdersCount
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun confirmOrderSyncedOnServer(orderId: String): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        if (!InputSanitizer.isValidDocumentId(orderId)) return false
        return try {
            val snap = withTimeoutOrNull(2500L) {
                ordersCol(uid).document(orderId).get(Source.SERVER).await()
            } ?: return false
            snap.exists() && snap.getString("status") == OrderStatus.COMPLETED.name
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    override suspend fun replayPendingOrders(
        orderRecordDao: OrderRecordDao,
        batchSize: Int,
        targetOrderId: String?,
        expectedUid: String?
    ): ReplaySyncResult {
        val gateway = object : PendingOrderRemoteGateway {
            override fun currentUserId(): String? = auth.currentUser?.uid

            override suspend fun refreshAuthSession(forceTokenRefresh: Boolean): Result<Unit> =
                this@RestaurantRepository.refreshAuthSession(forceTokenRefresh = forceTokenRefresh)

            override suspend fun upsertCompletedOrderIdempotently(
                uid: String,
                order: RestaurantOrder
            ): PendingOrderUpsertOutcome = upsertCompletedOrderToFirestore(uid, order)
        }
        return OrderReplaySyncEngine.replayPendingOrders(
            dao = orderRecordDao,
            gateway = gateway,
            batchSize = batchSize,
            targetOrderId = targetOrderId,
            expectedUid = expectedUid
        )
    }

    private suspend fun upsertCompletedOrderToFirestore(
        uid: String,
        order: RestaurantOrder
    ): PendingOrderUpsertOutcome {
        if (!InputSanitizer.isValidDocumentId(order.id)) {
            return PendingOrderUpsertOutcome.NonTransientFailure(
                IllegalArgumentException("Invalid orderId for replay")
            )
        }
        val orderRef = ordersCol(uid).document(order.id)
        val docPath = orderRef.path
        return try {
            val remoteSnap = withTimeout(REPLAY_TIMEOUT_MS) {
                orderRef.get(Source.SERVER).await()
            }

            val boundedLines = order.lines.take(100)
            val safeTotalPaise = order.totalPaise.coerceIn(0L, 99_999_999L)
            val methodWire = when (order.paymentEnum) {
                PaymentMethod.UPI -> PaymentMethod.UPI.wireValue
                PaymentMethod.SPLIT -> PaymentMethod.SPLIT.wireValue
                else -> PaymentMethod.CASH.wireValue
            }
            val resolvedCash = kotlin.math.round(
                (order.effectiveCashPaise() / 100.0).coerceIn(0.0, 999_999.99) * 100.0
            ) / 100.0
            val resolvedUpi = kotlin.math.round(
                (order.effectiveUpiPaise() / 100.0).coerceIn(0.0, 999_999.99) * 100.0
            ) / 100.0
            val payReqId = InputSanitizer.sanitizeText(
                order.paymentRequestId.ifBlank { "replay_${order.id}" },
                128
            ).ifBlank { "replay_${order.id}" }

            val completeUpdates = buildMap<String, Any> {
                put("status", OrderStatus.COMPLETED.name)
                put("paymentMethod", methodWire)
                if (methodWire == PaymentMethod.SPLIT.wireValue) {
                    put("cashAmount", resolvedCash)
                    put("upiAmount", resolvedUpi)
                }
                put("amountReceivedPaise", order.amountReceivedPaise.coerceIn(0L, 99_999_999L))
                put("paymentRequestId", payReqId)
                put("collected", true)
                put("paidAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            if (remoteSnap.exists()) {
                val remoteOrder = runCatching {
                    remoteSnap.toObject(RestaurantOrder::class.java)
                }.getOrNull()
                val remoteStatus = remoteOrder?.statusEnum
                    ?: OrderStatus.fromRaw(remoteSnap.getString("status").orEmpty())
                if (remoteStatus == OrderStatus.COMPLETED || remoteStatus == OrderStatus.CANCELLED) {
                    return PendingOrderUpsertOutcome.Synced
                }

                if (
                    boundedLines.isNotEmpty() &&
                    remoteOrder != null &&
                    (remoteOrder.totalPaise != safeTotalPaise || remoteOrder.lines != boundedLines)
                ) {
                    withTimeout(REPLAY_TIMEOUT_MS) {
                        db.runTransaction { tx ->
                            val snap = tx.get(orderRef)
                            if (snap.exists() && snap.getString("status") == OrderStatus.ORDERED.name) {
                                tx.update(
                                    orderRef,
                                    mapOf(
                                        "lines" to boundedLines.map { it.toMap() },
                                        "totalPaise" to safeTotalPaise,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            }
                        }.await()
                    }
                }

                val sourceForAllocs = remoteOrder ?: order
                val allocations = if (sourceForAllocs.typeEnum == OrderType.DINE_IN) {
                    sourceForAllocs.effectiveAllocations()
                        .filter { InputSanitizer.isValidDocumentId(it.tableId) }
                } else {
                    emptyList()
                }
                withTimeout(REPLAY_TIMEOUT_MS) {
                    db.runTransaction { tx ->
                        val ordSnap = tx.get(orderRef)
                        if (!ordSnap.exists() || ordSnap.getString("status") != OrderStatus.ORDERED.name) {
                            return@runTransaction
                        }
                        if (allocations.isNotEmpty()) {
                            val tableEntries = allocations.map { alloc ->
                                tablesCol(uid).document(alloc.tableId) to alloc
                            }
                            val tableSnaps = tableEntries.map { (tableRef, alloc) ->
                                Triple(tableRef, alloc, tx.get(tableRef))
                            }
                            tableSnaps.forEach { (tableRef, alloc, tblSnap) ->
                                if (tblSnap.exists()) {
                                    val currentOcc = tblSnap.getLong("occupiedSeats") ?: 0L
                                    tx.update(
                                        tableRef,
                                        mapOf(
                                            "occupiedSeats" to (currentOcc - alloc.seatsCount).coerceAtLeast(0L),
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    )
                                }
                            }
                        }
                        tx.update(orderRef, completeUpdates)
                    }.await()
                }
                PendingOrderUpsertOutcome.Synced
            } else {
                val reqId = order.requestId.takeIf { InputSanitizer.isValidDocumentId(it) } ?: order.id
                val bizDate = order.businessDate.takeIf { BUSINESS_DATE_REGEX.matches(it) }
                    ?: BusinessDayUtils.computeBusinessDate(
                        timestampMillis = order.paidAt?.toDate()?.time ?: System.currentTimeMillis(),
                        businessDayEndMinutes = 0
                    )
                val cleanLinkedSeats = if (order.typeEnum == OrderType.DINE_IN) {
                    order.linkedSeats
                        .filter {
                            InputSanitizer.isValidDocumentId(it.tableId) &&
                                it.chairId.isNotBlank() &&
                                it.tableId != order.tableId
                        }
                        .distinctBy { it.chairId }
                        .take(40)
                } else {
                    emptyList()
                }
                val cleanAllocations = if (order.typeEnum == OrderType.DINE_IN) {
                    order.seatAllocations
                        .filter { InputSanitizer.isValidDocumentId(it.tableId) && it.seatsCount > 0L }
                        .take(20)
                } else {
                    emptyList()
                }
                val createPayload = buildMap<String, Any> {
                    put("requestId", reqId)
                    put("orderType", order.typeEnum.name)
                    put("status", OrderStatus.ORDERED.name)
                    put("tableId", InputSanitizer.sanitizeText(order.tableId, 128))
                    put("tableName", InputSanitizer.sanitizeText(order.tableName, 100))
                    put("peopleCount", order.peopleCount.coerceIn(0L, 100L))
                    if (cleanAllocations.isNotEmpty()) {
                        put("seatAllocations", cleanAllocations.map { it.toMap() })
                    }
                    if (cleanLinkedSeats.isNotEmpty()) {
                        put("linkedSeats", cleanLinkedSeats.map { it.toMap() })
                    }
                    put("takeawayCode", InputSanitizer.sanitizeText(order.takeawayCode, 40))
                    put("takeawayNumber", order.takeawayNumber.coerceIn(0L, 9999L))
                    put("customerName", InputSanitizer.sanitizeText(order.customerName, 30))
                    put("businessDate", bizDate)
                    put("lines", boundedLines.map { it.toMap() })
                    put("totalPaise", safeTotalPaise)
                    put("paymentMethod", "")
                    put("amountReceivedPaise", 0L)
                    put("paymentRequestId", "")
                    put("collected", false)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }

                withTimeout(REPLAY_TIMEOUT_MS) {
                    db.runTransaction { tx ->
                        if (!tx.get(orderRef).exists()) {
                            tx.set(orderRef, createPayload)
                        }
                    }.await()
                }
                withTimeout(REPLAY_TIMEOUT_MS) {
                    db.runTransaction { tx ->
                        val ordSnap = tx.get(orderRef)
                        if (ordSnap.exists() && ordSnap.getString("status") == OrderStatus.ORDERED.name) {
                            tx.update(orderRef, completeUpdates)
                        }
                    }.await()
                }
                PendingOrderUpsertOutcome.Synced
            }
        } catch (e: TimeoutCancellationException) {
            PendingOrderUpsertOutcome.TransientFailure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            when {
                isPermissionDeniedError(e) -> {
                    handleFirestoreError(e, OperationType.WRITE, docPath)
                    PendingOrderUpsertOutcome.PermissionDenied(e)
                }
                OrderReplaySyncEngine.isTransientNetworkOrServerError(e) -> {
                    PendingOrderUpsertOutcome.TransientFailure(e)
                }
                else -> {
                    handleFirestoreError(e, OperationType.WRITE, docPath)
                    PendingOrderUpsertOutcome.NonTransientFailure(e)
                }
            }
        }
    }

    override suspend fun fetchShopKdsSecurityState(
        deviceKey: String
    ): Result<Pair<ShopKdsPolicy?, ShopDeviceBinding?>> {
        val docPath = "shops/unauthenticated/config/kds"
        return try {
            val uid = requireUserId()
            val pair = fetchKdsSecurityPairBestEffort(
                shopId = uid,
                deviceKey = deviceKey,
                preferServer = true
            )
            Result.success(pair)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    override fun observeShopKdsPolicy(shopId: String): Flow<ShopKdsPolicy?> = flow {
        val uid = requireUserId()
        check(uid == shopId) { "Signed-in user mismatch" }
        val ref = shopKdsPolicyDoc(uid)
        emitAll(
            ref.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        runCatching { snap.toObject(ShopKdsPolicy::class.java) }.getOrNull()
                    } else {
                        null
                    }
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    handleFirestoreError(error, OperationType.GET, ref.path)
                    emit(null)
                }
        )
    }

    override suspend fun saveShopKdsPolicy(
        policy: ShopKdsPolicy,
        isOnline: Boolean
    ): Result<Unit> {
        var docPath = "shops/unauthenticated/config/kds"
        return try {
            val uid = requireUserId()
            val byKey = policy.updatedByDeviceKey.ifBlank { "dev_unknown" }.take(128)
            val ref = shopKdsPolicyDoc(uid)
            docPath = ref.path
            val payload = mapOf(
                "shopId" to uid,
                "kdsEnabled" to policy.kdsEnabled,
                "ownerPinGuardEnabled" to policy.ownerPinGuardEnabled,
                "lockUnknownDevicesToKitchen" to policy.lockUnknownDevicesToKitchen,
                "kitchenChimeEnabled" to policy.kitchenChimeEnabled,
                "updatedAtMillis" to System.currentTimeMillis().coerceAtLeast(0L),
                "updatedByDeviceKey" to byKey,
                "serverTimestamp" to FieldValue.serverTimestamp()
            )
            ref.set(payload).awaitQueuedWrite(isOnline, OperationType.WRITE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveShopDeviceBinding(
        binding: ShopDeviceBinding,
        isOnline: Boolean
    ): Result<Unit> {
        var docPath = "shops/unauthenticated/devices/${binding.deviceKey}"
        return try {
            val uid = requireUserId()
            val safeDeviceKey = binding.deviceKey.trim()
            require(InputSanitizer.isValidDocumentId(safeDeviceKey)) { "Invalid deviceKey" }
            val ref = shopDeviceDoc(uid, safeDeviceKey)
            docPath = ref.path
            val normalizedRole = binding.deviceRoleEnum
            val safeTrusted = if (normalizedRole == DeviceRole.KITCHEN) false else binding.trustedCounter
            val safeLabel = InputSanitizer.sanitizeText(binding.deviceLabel, 60)
            val payload = mapOf(
                "deviceKey" to safeDeviceKey,
                "shopId" to uid,
                "role" to normalizedRole.name,
                "trustedCounter" to safeTrusted,
                "deviceLabel" to safeLabel,
                "updatedAtMillis" to System.currentTimeMillis().coerceAtLeast(0L),
                "serverTimestamp" to FieldValue.serverTimestamp()
            )
            ref.set(payload).awaitQueuedWrite(isOnline, OperationType.WRITE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private companion object {
        const val REPLAY_TIMEOUT_MS = 8000L
        val BUSINESS_DATE_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
    }
}
