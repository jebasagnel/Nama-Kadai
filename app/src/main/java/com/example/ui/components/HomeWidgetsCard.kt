package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.UiStrings
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import com.example.widget.KadaiPinWidgetKind
import com.example.widget.KadaiWidgetPinHelper

private data class WidgetPinOption(
    val kind: KadaiPinWidgetKind,
    val title: String,
    val subtitle: String,
    val testTag: String
)

@Composable
fun HomeWidgetsSettingsCard(
    strings: UiStrings,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    isKitchenLocked: Boolean = false,
    tableManagementEnabled: Boolean = true,
    kdsEnabled: Boolean = false
) {
    val context = LocalContext.current
    val isPinSupported = remember(context) { KadaiWidgetPinHelper.isPinSupported(context) }
    val showKitchenQueueWidget = isKitchenLocked || (tableManagementEnabled && kdsEnabled)
    val options = remember(strings, isKitchenLocked, showKitchenQueueWidget) {
        buildList {
            if (!isKitchenLocked) {
                add(
                    WidgetPinOption(
                        kind = KadaiPinWidgetKind.QUICK_BILL,
                        title = strings.homeWidgetQuickBillTitle,
                        subtitle = strings.homeWidgetQuickBillSub,
                        testTag = "pin_widget_quick_bill"
                    )
                )
                add(
                    WidgetPinOption(
                        kind = KadaiPinWidgetKind.SALES_PULSE,
                        title = strings.homeWidgetSalesPulseTitle,
                        subtitle = strings.homeWidgetSalesPulseSub,
                        testTag = "pin_widget_sales_pulse"
                    )
                )
                add(
                    WidgetPinOption(
                        kind = KadaiPinWidgetKind.ACTIVE_FLOOR,
                        title = strings.homeWidgetActiveFloorTitle,
                        subtitle = strings.homeWidgetActiveFloorSub,
                        testTag = "pin_widget_active_floor"
                    )
                )
            }
            if (showKitchenQueueWidget) {
                add(
                    WidgetPinOption(
                        kind = KadaiPinWidgetKind.KITCHEN_QUEUE,
                        title = strings.homeWidgetKitchenQueueTitle,
                        subtitle = strings.homeWidgetKitchenQueueSub,
                        testTag = "pin_widget_kitchen_queue"
                    )
                )
            }
        }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = KadaiTheme.colors.surfaceWhite,
        border = BorderStroke(1.dp, KadaiTheme.colors.steel),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_home_widgets_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(KadaiTheme.colors.bananaLeafSoft)
                ) {
                    Icon(
                        imageVector = AppIcons.Widgets,
                        contentDescription = null,
                        tint = KadaiTheme.colors.bananaLeaf,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.homeWidgetsCardTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KadaiTheme.colors.filterCoffee
                    )
                    Text(
                        text = strings.homeWidgetsCardSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = KadaiTheme.colors.filterCoffeeMuted
                    )
                }
            }

            if (isKitchenLocked) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = KadaiTheme.colors.turmericSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_home_widgets_kitchen_locked_note")
                ) {
                    Text(
                        text = strings.homeWidgetsKitchenLockedNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = KadaiTheme.colors.filterCoffee,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            options.forEachIndexed { index, option ->
                if (index > 0 || !isKitchenLocked) {
                    HorizontalDivider(color = KadaiTheme.colors.steel)
                }
                WidgetPinRow(
                    title = option.title,
                    subtitle = option.subtitle,
                    pinLabel = strings.homeWidgetPinButton,
                    showPinAction = isPinSupported,
                    testTag = option.testTag,
                    onPin = {
                        val requested = KadaiWidgetPinHelper.requestPin(context, option.kind)
                        onShowMessage(
                            if (requested) {
                                strings.homeWidgetPinRequestedMsg.format(option.title)
                            } else {
                                strings.homeWidgetPinUnsupportedMsg
                            }
                        )
                    }
                )
            }

            if (!isPinSupported) {
                Text(
                    text = strings.homeWidgetPinUnsupportedMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = KadaiTheme.colors.filterCoffeeMuted
                )
            }
        }
    }
}

@Composable
private fun WidgetPinRow(
    title: String,
    subtitle: String,
    pinLabel: String,
    showPinAction: Boolean,
    testTag: String,
    onPin: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = KadaiTheme.colors.filterCoffee,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = KadaiTheme.colors.filterCoffeeMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showPinAction) {
            OutlinedButton(
                onClick = onPin,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(testTag)
            ) {
                Text(
                    text = pinLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = KadaiTheme.colors.bananaLeaf
                )
            }
        }
    }
}
