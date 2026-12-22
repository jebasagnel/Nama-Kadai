package com.example.data.firebase

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import com.example.R
import com.example.util.ImageUtils
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield

/**
 * Pure, testable tracker for which Firebase UID owns the current on-device Firestore SQLite cache.
 * Stored in a dedicated SharedPreferences file excluded from Android Auto Backup.
 */
class AccountScopeTracker(private val prefs: SharedPreferences) {

    fun getLastActiveUid(): String? =
        prefs.getString(KEY_LAST_ACTIVE_UID, null)?.takeIf { it.isNotBlank() }

    fun setLastActiveUid(uid: String?) {
        val clean = uid?.trim().orEmpty()
        prefs.edit {
            if (clean.isEmpty()) remove(KEY_LAST_ACTIVE_UID) else putString(KEY_LAST_ACTIVE_UID, clean)
        }
    }

    fun needsCacheResetForUser(targetUid: String): Boolean {
        if (targetUid.isBlank()) return false
        val previous = getLastActiveUid()
        return previous != null && previous != targetUid
    }

    fun shouldWarnBeforeLogout(hasPendingWrites: Boolean): Boolean = hasPendingWrites

    companion object {
        internal const val PREFS_NAME = "kadai_account_scope"
        private const val KEY_LAST_ACTIVE_UID = "last_active_uid"
    }
}

/**
 * Coordinates safe listener teardown and Firestore local persistence isolation across Gmail account switches.
 *
 * Guarantees:
 * - Same-account launches/restarts preserve the local SQLite cache and pending offline write queue.
 * - Cross-account switches or explicit clean/discard logouts ONLY call terminate() + clearPersistence()
 *   after all snapshot listeners and ViewModels have been disposed, serialized behind [cacheMutex], and
 *   before any new user session constructs a RestaurantRepository.
 */
object AccountCacheManager {
    private val cacheMutex = Mutex()

    private fun tracker(context: Context): AccountScopeTracker {
        val prefs = context.applicationContext.getSharedPreferences(
            AccountScopeTracker.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        return AccountScopeTracker(prefs)
    }

    suspend fun ensureIsolatedForUser(
        context: Context,
        userId: String,
        onBeforeCacheWipe: suspend () -> Unit = {}
    ) {
        if (userId.isBlank()) return
        val appContext = context.applicationContext
        cacheMutex.withLock {
            val scopeTracker = tracker(appContext)
            if (scopeTracker.needsCacheResetForUser(userId)) {
                withContext(NonCancellable) {
                    onBeforeCacheWipe()
                    yield()
                    ImageUtils.clearMemoryCache()
                    clearFirestorePersistenceInternal(appContext)
                }
            }
            scopeTracker.setLastActiveUid(userId)
        }
    }

    suspend fun teardownAndClearCache(
        context: Context,
        onDetachSession: () -> Unit
    ) {
        val appContext = context.applicationContext
        cacheMutex.withLock {
            withContext(NonCancellable) {
                onDetachSession()
                yield()
                ImageUtils.clearMemoryCache()
                clearFirestorePersistenceInternal(appContext)
                tracker(appContext).setLastActiveUid(null)
            }
        }
    }

    private suspend fun clearFirestorePersistenceInternal(appContext: Context) {
        val dbId = appContext.getString(R.string.firestore_database_id)
        val db = runCatching { FirebaseFirestore.getInstance(dbId) }.getOrNull() ?: return
        runCatching {
            withTimeoutOrNull(2500L) { db.terminate().await() }
        }.onFailure { err ->
            Log.w("AccountCache", "Firestore terminate skipped: ${err.javaClass.simpleName}")
        }
        runCatching {
            withTimeoutOrNull(2500L) { db.clearPersistence().await() }
        }.onFailure { err ->
            Log.w("AccountCache", "Firestore clearPersistence skipped: ${err.javaClass.simpleName}")
        }
    }
}
