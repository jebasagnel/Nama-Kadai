package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.glance.action.Action
import androidx.glance.appwidget.action.actionStartActivity
import com.example.MainActivity

internal object WidgetIntents {

    fun createLaunchIntent(context: Context, route: String): Intent {
        val appContext = context.applicationContext
        return Intent(appContext, MainActivity::class.java).apply {
            // Distinct action ensures PendingIntent/RemoteViews never conflate buttons with different routes.
            action = "com.example.widget.ACTION_OPEN_${route.uppercase()}"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(KadaiWidgetRoutes.EXTRA_WIDGET_ROUTE, route)
        }
    }

    fun openRouteAction(context: Context, route: String): Action =
        actionStartActivity(createLaunchIntent(context, route))
}
