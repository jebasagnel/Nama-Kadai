package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build

enum class KadaiPinWidgetKind {
    QUICK_BILL,
    SALES_PULSE,
    ACTIVE_FLOOR,
    KITCHEN_QUEUE
}

object KadaiWidgetPinHelper {
    fun isPinSupported(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported
        }.getOrDefault(false)
    }

    fun requestPin(context: Context, kind: KadaiPinWidgetKind): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val appWidgetManager = runCatching {
            AppWidgetManager.getInstance(context)
        }.getOrNull() ?: return false
        if (!appWidgetManager.isRequestPinAppWidgetSupported) return false

        val receiverClass = when (kind) {
            KadaiPinWidgetKind.QUICK_BILL -> QuickBillWidgetReceiver::class.java
            KadaiPinWidgetKind.SALES_PULSE -> SalesPulseWidgetReceiver::class.java
            KadaiPinWidgetKind.ACTIVE_FLOOR -> ActiveFloorWidgetReceiver::class.java
            KadaiPinWidgetKind.KITCHEN_QUEUE -> KitchenQueueWidgetReceiver::class.java
        }
        val provider = ComponentName(context, receiverClass)
        return runCatching {
            appWidgetManager.requestPinAppWidget(provider, null, null)
        }.getOrDefault(false)
    }
}
