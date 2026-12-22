package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.i18n.UiStrings
import com.example.notifications.SmartShiftNotificationHelper
import com.example.ui.MainViewModel
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import com.example.util.BusinessDayUtils

private enum class EditingAlertTime {
    OPENING,
    CLOSING
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartAlertsSettingsCard(
    viewModel: MainViewModel,
    strings: UiStrings,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val config by viewModel.smartAlertConfig.collectAsStateWithLifecycle()

    var hasNotifPermission by remember {
        mutableStateOf(SmartShiftNotificationHelper.hasNotificationPermission(context))
    }
    var requestedPermissionThisSession by remember { mutableStateOf(false) }
    var editingTime by remember { mutableStateOf<EditingAlertTime?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = SmartShiftNotificationHelper.hasNotificationPermission(context)
        if (granted) {
            SmartShiftNotificationHelper.ensureChannels(context)
            if (config.enabled) {
                viewModel.updateSmartAlertConfig(enabled = true)
            }
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = SmartShiftNotificationHelper.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openSystemNotificationSettings: () -> Unit = {
        runCatching {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = android.net.Uri.fromParts("package", context.packageName, null)
                }
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    val requestOrOpenPermission: () -> Unit = {
        val systemNotificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            systemNotificationsEnabled &&
            !requestedPermissionThisSession
        ) {
            requestedPermissionThisSession = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !systemNotificationsEnabled) {
            openSystemNotificationSettings()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            openSystemNotificationSettings()
        } else {
            openSystemNotificationSettings()
        }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = KadaiTheme.colors.surfaceWhite,
        border = BorderStroke(1.dp, KadaiTheme.colors.steel),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_smart_alerts_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.smartAlertsSectionTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = KadaiTheme.colors.filterCoffee
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (config.enabled) KadaiTheme.colors.bananaLeafSoft else KadaiTheme.colors.turmericSoft)
                ) {
                    Icon(
                        imageVector = AppIcons.Notifications,
                        contentDescription = null,
                        tint = if (config.enabled) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.filterCoffeeMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = strings.smartAlertsToggleTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = KadaiTheme.colors.filterCoffee
                    )
                    Text(
                        text = if (config.enabled) strings.smartAlertsToggleOnSub else strings.smartAlertsToggleOffSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = KadaiTheme.colors.filterCoffeeMuted
                    )
                }
                Switch(
                    checked = config.enabled,
                    onCheckedChange = { checked ->
                        viewModel.updateSmartAlertConfig(enabled = checked)
                        if (checked) {
                            SmartShiftNotificationHelper.ensureChannels(context)
                            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                if (!requestedPermissionThisSession) {
                                    requestedPermissionThisSession = true
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                            onShowMessage(strings.smartAlertsSavedMsg)
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = KadaiTheme.colors.surfaceWhite,
                        checkedTrackColor = KadaiTheme.colors.bananaLeaf
                    ),
                    modifier = Modifier.testTag("smart_alerts_master_switch")
                )
            }

            if (config.enabled && !hasNotifPermission) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = KadaiTheme.colors.turmericSoft,
                    border = BorderStroke(1.dp, KadaiTheme.colors.chilli.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smart_alerts_permission_notice")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.ErrorOutline,
                                contentDescription = null,
                                tint = KadaiTheme.colors.chilli,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.notifPermissionNeededMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = KadaiTheme.colors.filterCoffee,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedButton(
                            onClick = requestOrOpenPermission,
                            border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("smart_alerts_allow_notifications_button")
                        ) {
                            Text(
                                text = strings.allowNotificationsButton,
                                color = KadaiTheme.colors.bananaLeaf,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = KadaiTheme.colors.steel)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BusinessHourTile(
                    label = strings.openingTimeLabel,
                    value = BusinessDayUtils.formatEndTimeOfDay(config.openingMinutes),
                    enabled = config.enabled,
                    onClick = { editingTime = EditingAlertTime.OPENING },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("smart_alerts_opening_time_button")
                )
                BusinessHourTile(
                    label = strings.closingTimeLabel,
                    value = BusinessDayUtils.formatEndTimeOfDay(config.closingMinutes),
                    enabled = config.enabled,
                    onClick = { editingTime = EditingAlertTime.CLOSING },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("smart_alerts_closing_time_button")
                )
            }
        }
    }

    editingTime?.let { target ->
        val initialMinutes = if (target == EditingAlertTime.OPENING) {
            config.openingMinutes
        } else {
            config.closingMinutes
        }
        val pickerState = rememberTimePickerState(
            initialHour = initialMinutes / 60,
            initialMinute = initialMinutes % 60,
            is24Hour = false
        )
        Dialog(onDismissRequest = { editingTime = null }) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = KadaiTheme.colors.surfaceWhite) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (target == EditingAlertTime.OPENING) {
                            strings.openingTimeLabel
                        } else {
                            strings.closingTimeLabel
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KadaiTheme.colors.filterCoffee
                    )
                    TimePicker(state = pickerState)
                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TextButton(
                            onClick = { editingTime = null },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("smart_alerts_time_cancel_button")
                        ) {
                            Text(strings.cancel, color = KadaiTheme.colors.filterCoffee)
                        }
                        Button(
                            onClick = {
                                val mins = pickerState.hour * 60 + pickerState.minute
                                if (target == EditingAlertTime.OPENING) {
                                    viewModel.updateSmartAlertConfig(openingMinutes = mins)
                                } else {
                                    viewModel.updateSmartAlertConfig(closingMinutes = mins)
                                }
                                editingTime = null
                                onShowMessage(strings.smartAlertsSavedMsg)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("smart_alerts_time_save_button")
                        ) {
                            Text(strings.save)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BusinessHourTile(
    label: String,
    value: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = KadaiTheme.colors.surfaceWhite,
        border = BorderStroke(1.dp, KadaiTheme.colors.steel),
        modifier = modifier
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = KadaiTheme.colors.filterCoffeeMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.filterCoffeeMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = AppIcons.Schedule,
                contentDescription = label,
                tint = if (enabled) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.filterCoffeeMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
