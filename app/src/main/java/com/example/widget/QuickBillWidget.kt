package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.R

/**
 * 2x1 compact pill widget offering one-tap access to New Order and Tables / Takeaway.
 */
class QuickBillWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(140.dp, 52.dp),
            DpSize(220.dp, 68.dp),
            DpSize(280.dp, 88.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = runCatching { KadaiWidgetDataReader.loadQuickBillSnapshot(context) }
            .getOrElse { KadaiWidgetSnapshot(isSignedIn = false) }
        provideContent {
            GlanceTheme {
                QuickBillContent(context = context, snapshot = snapshot)
            }
        }
    }
}

@Composable
private fun QuickBillContent(
    context: Context,
    snapshot: KadaiWidgetSnapshot
) {
    val size = LocalSize.current
    val strings = WidgetLocalizedStrings(snapshot.language)
    val showBrandIcon = size.width >= 200.dp
    val showBrandLabel = size.width >= 260.dp
    val isNarrow = size.width < 200.dp

    if (snapshot.isKitchenLocked) {
        val openKitchenAction = WidgetIntents.openRouteAction(context, KadaiWidgetRoutes.ROUTE_KITCHEN)
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(R.drawable.widget_card_surface))
                .cornerRadius(22.dp)
                .clickable(openKitchenAction)
                .padding(horizontal = if (isNarrow) 8.dp else 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBrandIcon) {
                Box(
                    modifier = GlanceModifier
                        .size(34.dp)
                        .background(ImageProvider(R.drawable.widget_badge_green_soft))
                        .cornerRadius(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_stat_kadai),
                        contentDescription = strings.appName,
                        colorFilter = ColorFilter.tint(KadaiWidgetPalette.primaryGreen),
                        modifier = GlanceModifier.size(18.dp)
                    )
                }
                Spacer(modifier = GlanceModifier.width(8.dp))
            }

            Row(
                modifier = GlanceModifier
                    .defaultWeight()
                    .height(40.dp)
                    .background(ImageProvider(R.drawable.widget_pill_green))
                    .cornerRadius(16.dp)
                    .clickable(openKitchenAction)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isNarrow) strings.kitchenModeLockedTitle else strings.openKitchenLabel,
                    style = TextStyle(
                        color = KadaiWidgetPalette.onPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.width(6.dp))

            Box(
                modifier = GlanceModifier
                    .height(40.dp)
                    .background(ImageProvider(R.drawable.widget_pill_turmeric))
                    .cornerRadius(16.dp)
                    .clickable(openKitchenAction)
                    .padding(horizontal = if (isNarrow) 8.dp else 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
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
        }
        return
    }

    val secondaryLabel = strings.secondaryQuickLabel(snapshot.tableManagementEnabled)
    val primaryLabel = if (isNarrow) strings.compactNewOrderLabel else strings.newOrderLabel

    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_card_surface))
            .cornerRadius(22.dp)
            .padding(horizontal = if (isNarrow) 8.dp else 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showBrandIcon) {
            Box(
                modifier = GlanceModifier
                    .size(34.dp)
                    .background(ImageProvider(R.drawable.widget_badge_green_soft))
                    .cornerRadius(12.dp)
                    .clickable(WidgetIntents.openRouteAction(context, KadaiWidgetRoutes.ROUTE_TABLES)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_stat_kadai),
                    contentDescription = strings.appName,
                    colorFilter = ColorFilter.tint(KadaiWidgetPalette.primaryGreen),
                    modifier = GlanceModifier.size(18.dp)
                )
            }

            if (showBrandLabel) {
                Spacer(modifier = GlanceModifier.width(8.dp))
                Text(
                    text = strings.appName,
                    style = TextStyle(
                        color = KadaiWidgetPalette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.width(8.dp))
        }

        Row(
            modifier = GlanceModifier
                .defaultWeight()
                .height(40.dp)
                .background(ImageProvider(R.drawable.widget_pill_green))
                .cornerRadius(16.dp)
                .clickable(WidgetIntents.openRouteAction(context, KadaiWidgetRoutes.ROUTE_NEW_ORDER))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_add),
                contentDescription = null,
                colorFilter = ColorFilter.tint(KadaiWidgetPalette.onPrimary),
                modifier = GlanceModifier.size(14.dp)
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
            Text(
                text = primaryLabel,
                style = TextStyle(
                    color = KadaiWidgetPalette.onPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.width(6.dp))

        Box(
            modifier = GlanceModifier
                .height(40.dp)
                .background(ImageProvider(R.drawable.widget_pill_muted))
                .cornerRadius(16.dp)
                .clickable(WidgetIntents.openRouteAction(context, KadaiWidgetRoutes.ROUTE_TABLES))
                .padding(horizontal = if (isNarrow) 10.dp else 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = secondaryLabel,
                style = TextStyle(
                    color = KadaiWidgetPalette.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }
    }
}

class QuickBillWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickBillWidget()
}
