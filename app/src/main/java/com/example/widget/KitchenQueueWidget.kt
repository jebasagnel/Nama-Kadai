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
 * Kitchen-safe queue widget displaying live NEW / PREPARING counts, oldest active ticket,
 * and one-tap navigation into the Kitchen Queue screen. Never renders financial figures.
 */
class KitchenQueueWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(160.dp, 96.dp),
            DpSize(240.dp, 120.dp),
            DpSize(320.dp, 160.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = runCatching { KadaiWidgetDataReader.loadSnapshot(context) }
            .getOrElse { KadaiWidgetSnapshot(isSignedIn = false) }
        provideContent {
            GlanceTheme {
                KitchenQueueContent(context = context, snapshot = snapshot)
            }
        }
    }
}

@Composable
private fun KitchenQueueContent(
    context: Context,
    snapshot: KadaiWidgetSnapshot
) {
    val size = LocalSize.current
    val strings = WidgetLocalizedStrings(snapshot.language)
    val openKitchenAction = WidgetIntents.openRouteAction(context, KadaiWidgetRoutes.ROUTE_KITCHEN)
    val isCompact = size.width < 220.dp || size.height < 115.dp
    val showReadyPill = size.width >= 270.dp && snapshot.kitchenReadyCount > 0

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_card_surface))
            .cornerRadius(22.dp)
            .clickable(openKitchenAction)
            .padding(horizontal = if (isCompact) 12.dp else 14.dp, vertical = 12.dp)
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
                text = strings.kitchenQueueTitle,
                style = TextStyle(
                    color = KadaiWidgetPalette.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            if (showReadyPill) {
                Spacer(modifier = GlanceModifier.width(6.dp))
                Box(
                    modifier = GlanceModifier
                        .background(ImageProvider(R.drawable.widget_badge_green_soft))
                        .cornerRadius(10.dp)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${snapshot.kitchenReadyCount} ${strings.kitchenReadyShort}",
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

        Spacer(modifier = GlanceModifier.height(8.dp))

        when {
            !snapshot.isSignedIn -> {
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
            }

            !snapshot.tableManagementEnabled && !snapshot.isKitchenLocked -> {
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
                        text = strings.kitchenDisabledRetailHint,
                        style = TextStyle(
                            color = KadaiWidgetPalette.textMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 2
                    )
                }
            }

            !snapshot.kdsEnabled -> {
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
                        text = strings.kitchenDisabledKdsHint,
                        style = TextStyle(
                            color = KadaiWidgetPalette.textMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 2
                    )
                }
            }

            else -> {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .background(ImageProvider(R.drawable.widget_pill_turmeric))
                            .cornerRadius(12.dp)
                            .clickable(openKitchenAction)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${snapshot.kitchenNewCount} ${strings.kitchenNewShort}",
                            style = TextStyle(
                                color = KadaiWidgetPalette.textPrimary,
                                fontSize = if (isCompact) 12.sp else 13.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = GlanceModifier.width(8.dp))

                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .background(ImageProvider(R.drawable.widget_badge_green_soft))
                            .cornerRadius(12.dp)
                            .clickable(openKitchenAction)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${snapshot.kitchenPreparingCount} ${strings.kitchenPrepShort}",
                            style = TextStyle(
                                color = KadaiWidgetPalette.primaryGreen,
                                fontSize = if (isCompact) 12.sp else 13.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                val oldestSummary = strings.oldestTicketSummary(
                    label = snapshot.oldestPendingLabel,
                    waitMinutes = snapshot.oldestPendingWaitMinutes
                )
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .background(ImageProvider(R.drawable.widget_row_surface))
                        .cornerRadius(14.dp)
                        .clickable(openKitchenAction)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = oldestSummary.ifBlank { strings.kitchenNoPendingLabel },
                        style = TextStyle(
                            color = if (oldestSummary.isNotBlank()) {
                                KadaiWidgetPalette.textPrimary
                            } else {
                                KadaiWidgetPalette.textMuted
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Spacer(modifier = GlanceModifier.width(4.dp))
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

class KitchenQueueWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = KitchenQueueWidget()
}
