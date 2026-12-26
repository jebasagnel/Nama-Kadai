package com.example.ui.kds

import android.Manifest
import android.os.Build
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.i18n.UiStrings
import com.example.notifications.SmartShiftNotificationHelper
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme

/**
 * Minimal permission-only prompt shown on dedicated Kitchen handsets when `POST_NOTIFICATIONS`
 * has not yet been granted. Alert sound and vibration settings remain cleanly in Settings, with
 * the compact haptics icon toggle in the Kitchen top bar.
 */
@Composable
internal fun KitchenAlertControlsBar(
    isDedicatedKitchenMode: Boolean,
    strings: UiStrings,
    modifier: Modifier = Modifier
) {
    val colors = KadaiTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasNotifPermission by remember(context) {
        mutableStateOf(SmartShiftNotificationHelper.hasNotificationPermission(context))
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

    val hasRegistryOwner = LocalActivityResultRegistryOwner.current != null
    val requestNotifLauncher = if (hasRegistryOwner) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            hasNotifPermission = granted && SmartShiftNotificationHelper.hasNotificationPermission(context)
        }
    } else {
        null
    }

    if (!isDedicatedKitchenMode || hasNotifPermission) return

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.turmericSoft,
        border = BorderStroke(1.dp, colors.turmeric.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("kds_notification_permission_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = AppIcons.Notifications,
                contentDescription = null,
                tint = if (colors.isDark) colors.turmeric else colors.filterCoffee,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = strings.kdsNotifPermissionBanner,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = colors.filterCoffee,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && requestNotifLauncher != null) {
                Button(
                    onClick = {
                        requestNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.bananaLeaf,
                        contentColor = colors.onBananaLeaf
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("kds_notification_allow_button")
                ) {
                    Text(
                        text = strings.kdsNotifPermissionAllowBtn,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
