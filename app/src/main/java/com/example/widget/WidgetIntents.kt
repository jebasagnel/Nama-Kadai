package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.glance.action.Action
import androidx.glance.appwidget.action.actionStartActivity
import com.example.MainActivity
import java.util.Locale

internal object WidgetIntents {

    val supportedRoutes: List<String> = listOf(
        KadaiWidgetRoutes.ROUTE_NEW_ORDER,
        KadaiWidgetRoutes.ROUTE_TABLES,
        KadaiWidgetRoutes.ROUTE_SALES,
        KadaiWidgetRoutes.ROUTE_ORDERS,
        KadaiWidgetRoutes.ROUTE_KITCHEN
    )

    fun actionForRoute(route: String): String =
        "com.example.widget.ACTION_OPEN_${route.trim().uppercase(Locale.US)}"

    fun createLaunchIntent(context: Context, route: String): Intent {
        val appContext = context.applicationContext
        return Intent(appContext, MainActivity::class.java).apply {
            // Distinct action ensures PendingIntent/RemoteViews never conflate buttons with different routes.
            action = actionForRoute(route)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(KadaiWidgetRoutes.EXTRA_WIDGET_ROUTE, route)
        }
    }

    fun openRouteAction(context: Context, route: String): Action =
        actionStartActivity(createLaunchIntent(context, route))
}
