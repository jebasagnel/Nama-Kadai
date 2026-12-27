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
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.R

/**
 * 4x2 wide strip showing open bills/tables count, a subtle Turmeric indicator only when
 * `syncPending > 0`, and at most 3 compact rows capped well inside RemoteViews limits.
 */
class ActiveFloorWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(250.dp, 110.dp),
            DpSize(300.dp, 150.dp),
            DpSize(340.dp, 190.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = runCatching { KadaiWidgetDataReader.loadSnapshot(context) }
            .getOrElse { KadaiWidgetSnapshot(isSignedIn = false) }
        provideContent {
            GlanceTheme {
                ActiveFloorContent(context = context, snapshot = snapshot)
            }
        }
    }
}

@Composable
private fun ActiveFloorContent(
    context: Context,
    snapshot: KadaiWidgetSnapshot
) {
    val size = LocalSize.current
    val strings = WidgetLocalizedStrings(snapshot.language)
    val openAction = WidgetIntents.openRouteAction(
        context,
        if (snapshot.isKitchenLocked) KadaiWidgetRoutes.ROUTE_KITCHEN else KadaiWidgetRoutes.ROUTE_ORDERS
    )
    val cappedBills = snapshot.activeBills.take(KadaiWidgetSnapshotMapper.MAX_ACTIVE_FLOOR_ROWS)
    val showMeta = size.height >= 145.dp && cappedBills.size <= 2

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_card_surface))
            .cornerRadius(22.dp)
            .clickable(openAction)
            .padding(horizontal = 14.dp, vertical = 12.dp)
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
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(
                text = if (snapshot.isKitchenLocked) strings.kitchenModeLockedTitle else strings.activeFloorTitle,
                style = TextStyle(
                    color = KadaiWidgetPalette.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            if (snapshot.isSignedIn && !snapshot.isKitchenLocked) {
                Spacer(modifier = GlanceModifier.width(6.dp))
                Box(
                    modifier = GlanceModifier
                        .background(ImageProvider(R.drawable.widget_badge_green_soft))
                        .cornerRadius(10.dp)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = strings.openBillsCountText(snapshot.openBillsCount),
                        style = TextStyle(
                            color = KadaiWidgetPalette.primaryGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            if (snapshot.isSignedIn && !snapshot.isKitchenLocked && snapshot.pendingSyncCount > 0) {
                Row(
                    modifier = GlanceModifier
                        .background(ImageProvider(R.drawable.widget_pill_turmeric))
                        .cornerRadius(10.dp)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.widget_turmeric_dot),
                        contentDescription = null,
                        modifier = GlanceModifier.size(6.dp)
                    )
                    Spacer(modifier = GlanceModifier.width(5.dp))
                    Text(
                        text = strings.pendingSyncText(snapshot.pendingSyncCount),
                        style = TextStyle(
                            color = KadaiWidgetPalette.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        if (!snapshot.isSignedIn) {
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .background(ImageProvider(R.drawable.widget_row_surface))
                    .cornerRadius(14.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = strings.signInPrompt,
                    style = TextStyle(
                        color = KadaiWidgetPalette.textMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
            }
        } else if (snapshot.isKitchenLocked) {
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .background(ImageProvider(R.drawable.widget_row_surface))
                    .cornerRadius(14.dp)
                    .clickable(openAction)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = strings.kitchenModeLockedSub,
                        style = TextStyle(
                            color = KadaiWidgetPalette.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.height(3.dp))
                    Text(
                        text = strings.kitchenNewPrepCompact(
                            snapshot.kitchenNewCount,
                            snapshot.kitchenPreparingCount
                        ),
                        style = TextStyle(
                            color = KadaiWidgetPalette.primaryGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
                Spacer(modifier = GlanceModifier.width(8.dp))
                Box(
                    modifier = GlanceModifier
                        .background(ImageProvider(R.drawable.widget_pill_green))
                        .cornerRadius(12.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = strings.openKitchenLabel,
                        style = TextStyle(
                            color = KadaiWidgetPalette.onPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }
        } else if (cappedBills.isEmpty()) {
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .background(ImageProvider(R.drawable.widget_row_surface))
                    .cornerRadius(14.dp)
                    .clickable(openAction)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(28.dp)
                        .background(ImageProvider(R.drawable.widget_badge_green_soft))
                        .cornerRadius(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_check),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(KadaiWidgetPalette.primaryGreen),
                        modifier = GlanceModifier.size(16.dp)
                    )
                }
                Spacer(modifier = GlanceModifier.width(10.dp))
                Text(
                    text = strings.noOpenBillsLabel,
                    style = TextStyle(
                        color = KadaiWidgetPalette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_chevron),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(KadaiWidgetPalette.textMuted),
                    modifier = GlanceModifier.size(16.dp)
                )
            }
        } else {
            Column(modifier = GlanceModifier.fillMaxWidth()) {
                cappedBills.forEachIndexed { index, bill ->
                    if (index > 0) {
                        Spacer(modifier = GlanceModifier.height(5.dp))
                    }
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(ImageProvider(R.drawable.widget_row_surface))
                            .cornerRadius(14.dp)
                            .clickable(openAction)
                            .padding(horizontal = 10.dp, vertical = if (showMeta) 7.dp else 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = bill.title,
                                style = TextStyle(
                                    color = KadaiWidgetPalette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 1
                            )
                            if (showMeta && bill.subtitle.isNotBlank()) {
                                Text(
                                    text = bill.subtitle,
                                    style = TextStyle(
                                        color = KadaiWidgetPalette.textMuted,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        Text(
                            text = bill.amountText,
                            style = TextStyle(
                                color = KadaiWidgetPalette.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        Spacer(modifier = GlanceModifier.width(2.dp))
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_chevron),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(KadaiWidgetPalette.textMuted),
                            modifier = GlanceModifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

class ActiveFloorWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ActiveFloorWidget()
}
