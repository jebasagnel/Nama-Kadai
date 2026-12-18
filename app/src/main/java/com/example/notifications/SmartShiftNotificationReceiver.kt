package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.BuildConfig
import com.example.data.preferences.SharedPrefsAppUpdatePrefs
import com.example.data.preferences.SharedPrefsSmartAlertPrefs
import com.example.i18n.AppStrings
import com.example.util.AppUpdateEscalationPolicy
import com.example.util.UpdateUrgencyStage
import com.example.widget.KadaiWidgetUpdater

class SmartShiftNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val action = intent?.action ?: return
        val prefs = SharedPrefsSmartAlertPrefs(appContext)
        val activeUid = prefs.getActiveUid()

        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                if (activeUid.isNotBlank()) {
                    SmartShiftAlarmScheduler.rescheduleAll(appContext, activeUid)
                }
                KadaiWidgetUpdater.refreshAll(appContext)
            }

            SmartShiftAlarmScheduler.ACTION_SMART_BUSINESS_ALERT -> {
                val uid = intent.getStringExtra(SmartShiftAlarmScheduler.EXTRA_UID).orEmpty()
                if (uid.isBlank() || uid != activeUid) {
                    SmartShiftAlarmScheduler.cancelAll(appContext)
                    KadaiWidgetUpdater.refreshAll(appContext)
                    return
                }
                val kindName = intent.getStringExtra(SmartShiftAlarmScheduler.EXTRA_KIND).orEmpty()
                val kind = SmartAlertKind.entries.firstOrNull { it.name == kindName } ?: return
                val slotKey = intent.getStringExtra(SmartShiftAlarmScheduler.EXTRA_SLOT_KEY).orEmpty()
                val pulseIndex = intent.getIntExtra(SmartShiftAlarmScheduler.EXTRA_PULSE_INDEX, 0)

                val nowMillis = System.currentTimeMillis()
                val config = prefs.getConfig(uid)
                val metrics = prefs.getMetrics(uid)
                val crafted = SmartShiftNotificationEngine.composeNotification(
                    kind = kind,
                    config = config,
                    metrics = metrics,
                    nowMillis = nowMillis,
                    pulseIndex = pulseIndex
                )
                if (crafted != null) {
                    SmartShiftNotificationHelper.showNotification(appContext, crafted)
                }
                if (kind == SmartAlertKind.OPENING || kind == SmartAlertKind.SHIFT_PULSE) {
                    maybeShowDailyUpdateReminder(appContext, metrics.language, nowMillis)
                }
                if (slotKey.isNotBlank()) {
                    prefs.setLastFiredSlotKey(uid, slotKey)
                }
                SmartShiftAlarmScheduler.rescheduleAll(appContext, uid, nowMillis)
                KadaiWidgetUpdater.refreshAll(appContext)
            }

            SmartShiftAlarmScheduler.ACTION_UNSETTLED_GUARD -> {
                val uid = intent.getStringExtra(SmartShiftAlarmScheduler.EXTRA_UID).orEmpty()
                if (uid.isBlank() || uid != activeUid) {
                    SmartShiftAlarmScheduler.cancelAll(appContext)
                    KadaiWidgetUpdater.refreshAll(appContext)
                    return
                }
                val nowMillis = System.currentTimeMillis()
                val config = prefs.getConfig(uid)
                val metrics = prefs.getMetrics(uid)
                val crafted = SmartShiftNotificationEngine.composeNotification(
                    kind = SmartAlertKind.UNSETTLED_GUARD,
                    config = config,
                    metrics = metrics,
                    nowMillis = nowMillis
                )
                if (crafted != null) {
                    SmartShiftNotificationHelper.showNotification(appContext, crafted)
                }
                prefs.setLastGuardFiredAtMs(uid, nowMillis)
                SmartShiftAlarmScheduler.rescheduleAll(appContext, uid, nowMillis)
                KadaiWidgetUpdater.refreshAll(appContext)
            }
        }
    }

    private fun maybeShowDailyUpdateReminder(
        appContext: Context,
        language: com.example.data.model.AppLanguage,
        nowMillis: Long
    ) {
        val updatePrefs = SharedPrefsAppUpdatePrefs(appContext)
        val tracking = updatePrefs.getTrackingState()
        if (!AppUpdateEscalationPolicy.shouldSendDailyReminder(
                installedVersionCode = BuildConfig.VERSION_CODE,
                tracking = tracking,
                nowMillis = nowMillis
            )
        ) {
            return
        }
        val eval = AppUpdateEscalationPolicy.evaluate(
            installedVersionCode = BuildConfig.VERSION_CODE,
            remoteVersionCode = tracking.targetVersionCode,
            remoteVersionName = tracking.targetVersionName,
            priorTracking = tracking,
            nowMillis = nowMillis
        )
        if (eval.stage != UpdateUrgencyStage.GRACE_PERIOD) return
        val strings = AppStrings.get(language)
        val versionLabel = tracking.targetVersionName.ifBlank { "v${tracking.targetVersionCode}" }
        val title = strings.notifUpdateReminderTitle.format(strings.appTitle, versionLabel)
        val body = strings.notifUpdateReminderBody.format(eval.daysRemainingInGrace)
        SmartShiftNotificationHelper.showAppUpdateReminderNotification(appContext, title, body)
        updatePrefs.saveTrackingState(eval.updatedTracking.copy(lastReminderNotifiedAtMs = nowMillis))
    }
}
