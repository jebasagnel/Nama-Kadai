package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.R
import com.example.util.BusinessDayUtils

/**
 * 2x2 Today's Pulse square card showing today's total sales, Cash vs UPI summary,
 * completed orders count, and an interactive Glance-persisted privacy toggle.
 */
class SalesPulseWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(120.dp, 120.dp),
            DpSize(175.dp, 165.dp),
            DpSize(220.dp, 200.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = runCatching { KadaiWidgetDataReader.loadSnapshot(context) }
            .getOrElse { KadaiWidgetSnapshot(isSignedIn = false) }
        provideContent {
            val prefs = currentState<Preferences>()
            val isMasked = prefs[PRIVACY_MASKED_KEY] ?: false
            GlanceTheme {
                SalesPulseContent(
                    context = context,
                    snapshot = snapshot,
                    isMasked = isMasked
                )
            }
        }
    }

    companion object {
        val PRIVACY_MASKED_KEY = booleanPreferencesKey("sales_pulse_privacy_masked")
    }
}

class ToggleSalesPrivacyAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            val current = prefs[SalesPulseWidget.PRIVACY_MASKED_KEY] ?: false
            prefs.toMutablePreferences().apply {
                this[SalesPulseWidget.PRIVACY_MASKED_KEY] = !current
            }
        }
        SalesPulseWidget().update(context, glanceId)
    }
}

@Composable
private fun SalesPulseContent(
    context: Context,
    snapshot: KadaiWidgetSnapshot,
    isMasked: Boolean
) {
    val size = LocalSize.current
    val strings = WidgetLocalizedStrings(snapshot.language)
    val isCompact = size.width < 165.dp || size.height < 145.dp
    val clickRoute = if (snapshot.isKitchenLocked) KadaiWidgetRoutes.ROUTE_KITCHEN else KadaiWidgetRoutes.ROUTE_SALES

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_card_surface))
            .cornerRadius(22.dp)
            .clickable(WidgetIntents.openRouteAction(context, clickRoute))
            .padding(if (isCompact) 12.dp else 14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .size(22.dp)
                    .background(ImageProvider(R.drawable.widget_badge_green_soft))
                    .cornerRadius(7.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_stat_kadai),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(KadaiWidgetPalette.primaryGreen),
                    modifier = GlanceModifier.size(13.dp)
                )
            }
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = snapshot.shopName.ifBlank { strings.appName },
                style = TextStyle(
                    color = KadaiWidgetPalette.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            if (snapshot.isSignedIn && !snapshot.isKitchenLocked) {
                Box(
                    modifier = GlanceModifier
                        .size(34.dp)
                        .cornerRadius(12.dp)
                        .clickable(actionRunCallback<ToggleSalesPrivacyAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(
                            if (isMasked) R.drawable.ic_widget_visibility_off else R.drawable.ic_widget_visibility
                        ),
                        contentDescription = strings.privacyToggleDesc(isMasked),
                        colorFilter = ColorFilter.tint(KadaiWidgetPalette.textMuted),
                        modifier = GlanceModifier.size(17.dp)
                    )
                }
            }
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        if (!snapshot.isSignedIn) {
            Text(
                text = strings.todaySalesLabel,
                style = TextStyle(
                    color = KadaiWidgetPalette.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = strings.signInPrompt,
                style = TextStyle(
                    color = KadaiWidgetPalette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 2
            )
        } else if (snapshot.isKitchenLocked) {
            Text(
                text = strings.kitchenModeLockedTitle,
                style = TextStyle(
                    color = KadaiWidgetPalette.textPrimary,
                    fontSize = if (isCompact) 14.sp else 16.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = strings.kitchenModeLockedSub,
                style = TextStyle(
                    color = KadaiWidgetPalette.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 2
            )
            Spacer(modifier = GlanceModifier.height(8.dp))
            Box(
                modifier = GlanceModifier
                    .background(ImageProvider(R.drawable.widget_pill_turmeric))
                    .cornerRadius(10.dp)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = strings.kitchenNewPrepCompact(
                        snapshot.kitchenNewCount,
                        snapshot.kitchenPreparingCount
                    ),
                    style = TextStyle(
                        color = KadaiWidgetPalette.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
        } else {
            val totalDisplay = if (isMasked) {
                strings.maskedSalesAmount
            } else {
                BusinessDayUtils.formatRupees(snapshot.totalSalesPaise)
            }
            val splitDisplay = if (isMasked) {
                strings.maskedSplitSummary
            } else {
                "${strings.cashLabel} ${BusinessDayUtils.formatRupees(snapshot.cashSalesPaise)} · " +
                    "${strings.upiLabel} ${BusinessDayUtils.formatRupees(snapshot.upiSalesPaise)}"
            }

            Text(
                text = strings.todaySalesLabel,
                style = TextStyle(
                    color = KadaiWidgetPalette.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = totalDisplay,
                style = TextStyle(
                    color = KadaiWidgetPalette.textPrimary,
                    fontSize = if (isCompact) 20.sp else 23.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(6.dp))
            Text(
                text = splitDisplay,
                style = TextStyle(
                    color = KadaiWidgetPalette.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = if (isCompact) 1 else 2
            )
            Spacer(modifier = GlanceModifier.height(6.dp))
            Box(
                modifier = GlanceModifier
                    .background(ImageProvider(R.drawable.widget_badge_green_soft))
                    .cornerRadius(10.dp)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = strings.completedOrdersText(snapshot.completedOrdersCount),
                    style = TextStyle(
                        color = KadaiWidgetPalette.primaryGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

class SalesPulseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SalesPulseWidget()
}
