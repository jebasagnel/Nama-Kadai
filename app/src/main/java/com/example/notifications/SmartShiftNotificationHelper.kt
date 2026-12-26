package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.preferences.SharedPrefsSmartAlertPrefs

object SmartShiftNotificationHelper {

    const val CHANNEL_SHIFT_PULSE = "kadai_shift_pulse_channel"
    const val CHANNEL_UNSETTLED_GUARD = "kadai_unsettled_guard_channel"
    const val CHANNEL_APP_UPDATES = "kadai_app_updates_channel"
    private const val LEGACY_CHANNEL_KITCHEN_ORDERS = "kadai_kitchen_orders_channel"
    const val CHANNEL_KITCHEN_ORDERS = "kadai_kitchen_orders_soft_channel"
    const val CHANNEL_KITCHEN_ORDERS_SILENT = "kadai_kitchen_orders_silent_channel"
    const val EXTRA_DEEP_LINK_TAB = "kadai_notif_tab"
    const val DEEP_LINK_KITCHEN = "KITCHEN"
    private const val NOTIFICATION_ID_UPDATE_REMINDER = 4301

    internal fun kitchenSoftChimeUri(context: Context): Uri =
        Uri.parse("android.resource://${context.packageName}/${R.raw.kitchen_soft_chime}")

    fun hasNotificationPermission(context: Context): Boolean {
        val systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!systemEnabled) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val shiftChannel = NotificationChannel(
            CHANNEL_SHIFT_PULSE,
            "Shift Pulse & Business Hours",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Opening prep, 2-hour shift insights, and day-end wrap-up reminders."
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(true)
            enableVibration(true)
        }

        val guardChannel = NotificationChannel(
            CHANNEL_UNSETTLED_GUARD,
            "Open Bills & Unsettled Order Guard",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Hourly reminders when unpaid Dine-In or Eat-Then-Pay bills remain open."
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(true)
            enableVibration(true)
        }

        val updatesChannel = NotificationChannel(
            CHANNEL_APP_UPDATES,
            "App Updates & Version Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Daily reminders when a new KadaiOrder update is available."
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(true)
            enableVibration(true)
        }

        val softChimeAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val gentleVibration = longArrayOf(0L, 90L, 65L, 120L)

        // Replace legacy default-sound channel so existing installs immediately get the soft chime.
        runCatching { manager.deleteNotificationChannel(LEGACY_CHANNEL_KITCHEN_ORDERS) }

        val kitchenOrdersChannel = NotificationChannel(
            CHANNEL_KITCHEN_ORDERS,
            "Kitchen Orders & Add-ons",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Gentle alerts when new orders or mid-meal add-ons arrive in the kitchen."
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(true)
            setSound(kitchenSoftChimeUri(context), softChimeAttributes)
            enableVibration(true)
            vibrationPattern = gentleVibration
        }

        val kitchenSilentChannel = NotificationChannel(
            CHANNEL_KITCHEN_ORDERS_SILENT,
            "Kitchen Orders (Silent)",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Visual kitchen alerts without notification sound when muted by Owner."
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(true)
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = gentleVibration
        }

        manager.createNotificationChannel(shiftChannel)
        manager.createNotificationChannel(guardChannel)
        manager.createNotificationChannel(updatesChannel)
        manager.createNotificationChannel(kitchenOrdersChannel)
        manager.createNotificationChannel(kitchenSilentChannel)
    }

    fun showKitchenOrderNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        playSound: Boolean,
        enableVibration: Boolean
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DEEP_LINK_TAB, DEEP_LINK_KITCHEN)
        }
        val tapPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val largeIcon = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_app_logo)
        }.getOrNull()

        val channelId = if (playSound) CHANNEL_KITCHEN_ORDERS else CHANNEL_KITCHEN_ORDERS_SILENT
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_kadai)
            .setColor(0xFF1B5E3A.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(body)
            )
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setSilent(!playSound && !enableVibration)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setContentIntent(tapPendingIntent)
            .apply {
                if (largeIcon != null) setLargeIcon(largeIcon)
                val gentleVibration = longArrayOf(0L, 90L, 65L, 120L)
                if (playSound && enableVibration) {
                    setSound(kitchenSoftChimeUri(context))
                    setVibrate(gentleVibration)
                    setDefaults(NotificationCompat.DEFAULT_LIGHTS)
                } else if (playSound) {
                    setSound(kitchenSoftChimeUri(context))
                    setVibrate(longArrayOf(0L))
                    setDefaults(NotificationCompat.DEFAULT_LIGHTS)
                } else if (enableVibration) {
                    setSound(null)
                    setVibrate(gentleVibration)
                } else {
                    setSound(null)
                    setVibrate(longArrayOf(0L))
                }
            }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    fun showAppUpdateReminderNotification(
        context: Context,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DEEP_LINK_TAB, "SETTINGS")
        }
        val tapPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_UPDATE_REMINDER,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val largeIcon = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_app_logo)
        }.getOrNull()

        val builder = NotificationCompat.Builder(context, CHANNEL_APP_UPDATES)
            .setSmallIcon(R.drawable.ic_stat_kadai)
            .setColor(0xFF1B5E3A.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(body)
            )
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(tapPendingIntent)
            .apply {
                if (largeIcon != null) setLargeIcon(largeIcon)
            }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_UPDATE_REMINDER, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    fun showNotification(context: Context, crafted: CraftedSmartNotification) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DEEP_LINK_TAB, crafted.deepLinkTab)
        }
        val tapPendingIntent = PendingIntent.getActivity(
            context,
            crafted.notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val largeIcon = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_app_logo)
        }.getOrNull()

        val channelId = if (crafted.isUrgentGuard) CHANNEL_UNSETTLED_GUARD else CHANNEL_SHIFT_PULSE

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_kadai)
            .setColor(0xFF1B5E3A.toInt())
            .setContentTitle(crafted.title)
            .setContentText(crafted.body)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(crafted.title)
                    .bigText(crafted.body)
            )
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(tapPendingIntent)
            .apply {
                if (largeIcon != null) setLargeIcon(largeIcon)
            }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        try {
            NotificationManagerCompat.from(context).notify(crafted.notificationId, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }
}

object SmartShiftAlarmScheduler {
    const val ACTION_SMART_BUSINESS_ALERT = "com.example.action.SMART_BUSINESS_ALERT"
    const val ACTION_UNSETTLED_GUARD = "com.example.action.UNSETTLED_GUARD"
    const val EXTRA_UID = "extra_uid"
    const val EXTRA_KIND = "extra_kind"
    const val EXTRA_SLOT_KEY = "extra_slot_key"
    const val EXTRA_PULSE_INDEX = "extra_pulse_index"

    private const val REQUEST_CODE_BUSINESS = 7101
    private const val REQUEST_CODE_GUARD = 7102

    fun rescheduleAll(
        context: Context,
        uid: String,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return
        if (uid.isBlank()) {
            cancelAll(appContext)
            return
        }

        val prefs = SharedPrefsSmartAlertPrefs(appContext)
        val config = prefs.getConfig(uid)
        if (!config.enabled) {
            cancelAll(appContext)
            return
        }

        SmartShiftNotificationHelper.ensureChannels(appContext)

        val lastSlot = prefs.getLastFiredSlotKey(uid)
        val nextTrigger = SmartShiftNotificationEngine.nextBusinessTrigger(
            config = config,
            nowMillis = nowMillis,
            lastFiredSlotKey = lastSlot
        )
        if (nextTrigger != null) {
            val intent = Intent(appContext, SmartShiftNotificationReceiver::class.java).apply {
                action = ACTION_SMART_BUSINESS_ALERT
                putExtra(EXTRA_UID, uid)
                putExtra(EXTRA_KIND, nextTrigger.kind.name)
                putExtra(EXTRA_SLOT_KEY, nextTrigger.slotKey)
                putExtra(EXTRA_PULSE_INDEX, nextTrigger.pulseIndex)
            }
            val pending = PendingIntent.getBroadcast(
                appContext,
                REQUEST_CODE_BUSINESS,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            scheduleIdleSafe(alarmManager, nextTrigger.triggerAtMillis, pending)
        } else {
            cancelPending(appContext, alarmManager, REQUEST_CODE_BUSINESS, ACTION_SMART_BUSINESS_ALERT)
        }

        val metrics = prefs.getMetrics(uid)
        val guardAt = SmartShiftNotificationEngine.nextUnsettledGuardTrigger(
            config = config,
            openBillsCount = metrics.openBillsCount,
            nowMillis = nowMillis,
            lastGuardFiredAtMs = prefs.getLastGuardFiredAtMs(uid)
        )
        if (guardAt != null) {
            val guardIntent = Intent(appContext, SmartShiftNotificationReceiver::class.java).apply {
                action = ACTION_UNSETTLED_GUARD
                putExtra(EXTRA_UID, uid)
            }
            val guardPending = PendingIntent.getBroadcast(
                appContext,
                REQUEST_CODE_GUARD,
                guardIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            scheduleIdleSafe(alarmManager, guardAt, guardPending)
        } else {
            cancelPending(appContext, alarmManager, REQUEST_CODE_GUARD, ACTION_UNSETTLED_GUARD)
        }
    }

    fun cancelAll(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return
        cancelPending(appContext, alarmManager, REQUEST_CODE_BUSINESS, ACTION_SMART_BUSINESS_ALERT)
        cancelPending(appContext, alarmManager, REQUEST_CODE_GUARD, ACTION_UNSETTLED_GUARD)
    }

    private fun scheduleIdleSafe(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun cancelPending(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        actionName: String
    ) {
        val intent = Intent(context, SmartShiftNotificationReceiver::class.java).apply {
            action = actionName
        }
        val existing = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }
}
