package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.i18n.UiStrings
import com.example.kds.DeviceRole
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.KadaiSegmentedTabs
import com.example.ui.components.LocalFloatingBottomBarInset
import com.example.ui.components.SegmentedTabOption
import com.example.ui.theme.KadaiTheme
import com.example.util.TrackScrollJankState

@Composable
internal fun KdsSettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onShowMessage: (String) -> Unit
) {
    val kdsConfig by viewModel.kdsConfig.collectAsStateWithLifecycle()
    val hasConfiguredPin = !snapshot.profile?.settingsPinHash.isNullOrBlank()
    val colors = KadaiTheme.colors

    val roleOptions = remember(strings) {
        listOf(
            SegmentedTabOption(strings.kdsRoleCounter, "kds_role_counter"),
            SegmentedTabOption(strings.kdsRoleKitchen, "kds_role_kitchen")
        )
    }

    val isOwnerCounterView = kdsConfig.deviceRole == DeviceRole.COUNTER
    val listState = rememberLazyListState()
    TrackScrollJankState("settings_kds_list", listState)
    val floatingBottomInset = LocalFloatingBottomBarInset.current

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("kds_settings_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = 16.dp,
            end = 16.dp,
            bottom = 24.dp + floatingBottomInset
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "kds_enable_toggle") {
            KdsSwitchCard(
                title = strings.kdsEnableTitle,
                subtitle = strings.kdsEnableSubtitle,
                checked = kdsConfig.kdsEnabled,
                onCheckedChange = { enabled ->
                    viewModel.setKdsEnabled(enabled)
                },
                testTag = "kds_enable_switch",
                highlighted = kdsConfig.kdsEnabled
            )
        }

        item(key = "kds_role_card") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = colors.surfaceWhite,
                border = BorderStroke(1.dp, colors.steel),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.kdsDeviceRoleTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (kdsConfig.kdsEnabled) colors.filterCoffee else colors.filterCoffeeMuted
                    )
                    Text(
                        text = strings.kdsRoleSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.filterCoffeeMuted,
                        lineHeight = 18.sp
                    )
                    KadaiSegmentedTabs(
                        options = roleOptions,
                        selectedIndex = if (kdsConfig.deviceRole == DeviceRole.KITCHEN) 1 else 0,
                        onSelect = { index ->
                            if (!kdsConfig.kdsEnabled && index == 1) {
                                onShowMessage(strings.kdsEnableTitle)
                                return@KadaiSegmentedTabs
                            }
                            viewModel.setDeviceRole(
                                if (index == 1) DeviceRole.KITCHEN else DeviceRole.COUNTER
                            )
                        }
                    )
                }
            }
        }

        item(key = "kds_owner_pin_guard") {
            KdsSwitchCard(
                title = strings.kdsOwnerPinGuardTitle,
                subtitle = if (hasConfiguredPin) {
                    strings.kdsOwnerPinGuardSubtitle
                } else {
                    "${strings.kdsOwnerPinGuardSubtitle}\n${strings.kdsOwnerPinNotSetHint}"
                },
                checked = kdsConfig.ownerPinGuardEnabled,
                enabled = hasConfiguredPin || kdsConfig.ownerPinGuardEnabled,
                onCheckedChange = { enabled ->
                    if (enabled && !hasConfiguredPin) {
                        onShowMessage(strings.kdsOwnerPinNotSetHint)
                    } else {
                        viewModel.setOwnerPinGuardEnabled(enabled)
                    }
                },
                testTag = "kds_owner_pin_guard_switch"
            )
        }

        item(key = "kds_reinstall_lock_status") {
            val protectionActive = kdsConfig.kdsEnabled && kdsConfig.ownerPinGuardEnabled && hasConfiguredPin
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (protectionActive) colors.bananaLeafSoft.copy(alpha = 0.25f) else colors.turmericSoft,
                border = BorderStroke(
                    1.dp,
                    if (protectionActive) colors.bananaLeaf.copy(alpha = 0.45f) else colors.turmeric.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("kds_reinstall_lock_status_card")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = strings.kdsReinstallProtectionActiveTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.filterCoffee
                    )
                    Text(
                        text = if (protectionActive) {
                            strings.kdsReinstallProtectionActiveSubtitle
                        } else {
                            strings.kdsReinstallProtectionNeedsPinSubtitle
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.filterCoffeeMuted,
                        lineHeight = 17.sp
                    )
                }
            }
        }

        item(key = "kds_chime_toggle") {
            KdsSwitchCard(
                title = strings.kdsChimeTitle,
                subtitle = "${strings.kdsChimeSubtitle}\n${strings.kdsChimeOwnerOnlyNote}",
                checked = kdsConfig.kitchenChimeEnabled,
                enabled = kdsConfig.kdsEnabled && isOwnerCounterView,
                onCheckedChange = { enabled ->
                    if (!viewModel.setKitchenChimeEnabled(enabled)) {
                        onShowMessage(strings.kdsSoundOwnerOnlyHint)
                    }
                },
                testTag = "kds_chime_switch"
            )
        }

        item(key = "kds_haptics_toggle") {
            KdsSwitchCard(
                title = strings.kdsHapticsTitle,
                subtitle = if (kdsConfig.kitchenHapticsEnabled) {
                    strings.kdsHapticsOnDesc
                } else {
                    strings.kdsHapticsOffDesc
                },
                checked = kdsConfig.kitchenHapticsEnabled,
                enabled = kdsConfig.kdsEnabled,
                onCheckedChange = { viewModel.setKitchenHapticsEnabled(it) },
                testTag = "kds_haptics_switch"
            )
        }

        item(key = "kds_stockout_banner_toggle") {
            KdsSwitchCard(
                title = strings.kdsStockoutBannerTitle,
                subtitle = strings.kdsStockoutBannerSubtitle,
                checked = kdsConfig.stockoutBannerEnabled,
                enabled = kdsConfig.kdsEnabled,
                onCheckedChange = { viewModel.setStockoutBannerEnabled(it) },
                testTag = "kds_stockout_banner_switch"
            )
        }

        item(key = "kds_stockout_mutate_menu_toggle") {
            KdsSwitchCard(
                title = strings.kdsStockoutMutateMenuTitle,
                subtitle = strings.kdsStockoutMutateMenuSubtitle,
                checked = kdsConfig.stockoutMutatesMenuActive,
                enabled = kdsConfig.kdsEnabled,
                onCheckedChange = { viewModel.setStockoutMutatesMenuActive(it) },
                testTag = "kds_stockout_mutate_menu_switch"
            )
        }
    }
}

@Composable
private fun KdsSwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    enabled: Boolean = true,
    highlighted: Boolean = false
) {
    val colors = KadaiTheme.colors
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (highlighted) colors.bananaLeafSoft.copy(alpha = 0.22f) else colors.surfaceWhite,
        border = BorderStroke(
            1.dp,
            if (highlighted) colors.bananaLeaf.copy(alpha = 0.45f) else colors.steel
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) colors.filterCoffee else colors.filterCoffeeMuted
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.filterCoffeeMuted,
                    lineHeight = 17.sp
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.surfaceWhite,
                    checkedTrackColor = colors.bananaLeaf
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
