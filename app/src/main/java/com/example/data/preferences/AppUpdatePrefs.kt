package com.example.data.preferences

import android.content.Context

data class AppUpdateTrackingState(
    val targetVersionCode: Int = 0,
    val targetVersionName: String = "",
    val firstSeenUpdateAtMs: Long = 0L,
    val lastReminderNotifiedAtMs: Long = 0L,
    val lastSnoozedAtMs: Long = 0L
)

interface AppUpdatePrefs {
    fun getTrackingState(): AppUpdateTrackingState
    fun saveTrackingState(state: AppUpdateTrackingState)
    fun clearTrackingState()
    fun getCustomRepoOwner(): String
    fun getCustomRepoName(): String
    fun getCustomReadToken(): String
}

class SharedPrefsAppUpdatePrefs(
    context: Context
) : AppUpdatePrefs {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    override fun getTrackingState(): AppUpdateTrackingState {
        return AppUpdateTrackingState(
            targetVersionCode = prefs.getInt(KEY_TARGET_VERSION_CODE, 0).coerceAtLeast(0),
            targetVersionName = prefs.getString(KEY_TARGET_VERSION_NAME, "").orEmpty(),
            firstSeenUpdateAtMs = prefs.getLong(KEY_FIRST_SEEN_AT_MS, 0L).coerceAtLeast(0L),
            lastReminderNotifiedAtMs = prefs.getLong(KEY_LAST_REMINDER_AT_MS, 0L).coerceAtLeast(0L),
            lastSnoozedAtMs = prefs.getLong(KEY_LAST_SNOOZED_AT_MS, 0L).coerceAtLeast(0L)
        )
    }

    override fun saveTrackingState(state: AppUpdateTrackingState) {
        prefs.edit()
            .putInt(KEY_TARGET_VERSION_CODE, state.targetVersionCode.coerceAtLeast(0))
            .putString(KEY_TARGET_VERSION_NAME, state.targetVersionName.take(40))
            .putLong(KEY_FIRST_SEEN_AT_MS, state.firstSeenUpdateAtMs.coerceAtLeast(0L))
            .putLong(KEY_LAST_REMINDER_AT_MS, state.lastReminderNotifiedAtMs.coerceAtLeast(0L))
            .putLong(KEY_LAST_SNOOZED_AT_MS, state.lastSnoozedAtMs.coerceAtLeast(0L))
            .apply()
    }

    override fun clearTrackingState() {
        prefs.edit()
            .remove(KEY_TARGET_VERSION_CODE)
            .remove(KEY_TARGET_VERSION_NAME)
            .remove(KEY_FIRST_SEEN_AT_MS)
            .remove(KEY_LAST_REMINDER_AT_MS)
            .remove(KEY_LAST_SNOOZED_AT_MS)
            .apply()
    }

    override fun getCustomRepoOwner(): String = prefs.getString(KEY_CUSTOM_OWNER, "").orEmpty()

    override fun getCustomRepoName(): String = prefs.getString(KEY_CUSTOM_REPO, "").orEmpty()

    override fun getCustomReadToken(): String = prefs.getString(KEY_CUSTOM_TOKEN, "").orEmpty()

    companion object {
        const val PREFS_NAME = "kadai_app_update_prefs"
        private const val KEY_TARGET_VERSION_CODE = "target_version_code"
        private const val KEY_TARGET_VERSION_NAME = "target_version_name"
        private const val KEY_FIRST_SEEN_AT_MS = "first_seen_update_at_ms"
        private const val KEY_LAST_REMINDER_AT_MS = "last_reminder_notified_at_ms"
        private const val KEY_LAST_SNOOZED_AT_MS = "last_snoozed_at_ms"
        private const val KEY_CUSTOM_OWNER = "custom_repo_owner"
        private const val KEY_CUSTOM_REPO = "custom_repo_name"
        private const val KEY_CUSTOM_TOKEN = "custom_read_token"
    }
}
