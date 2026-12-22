package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.i18n.UiStrings
import com.example.ui.MainViewModel
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import com.example.util.AppUpdateUiState
import com.example.util.ReleaseManifest

@Composable
fun AppUpdateBannerHost(
    viewModel: MainViewModel,
    strings: UiStrings,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val updateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val isDismissed by viewModel.isUpdateBannerDismissed.collectAsStateWithLifecycle()
    val showGraceDialog by viewModel.showGraceUpdateDialog.collectAsStateWithLifecycle()
    val isUpdateBlocked by viewModel.isUpdateInterruptionBlocked.collectAsStateWithLifecycle()
    var showReleaseDialog by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPendingInstallPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isMandatory = when (val s = updateState) {
        is AppUpdateUiState.UpdateAvailable -> s.isMandatory
        is AppUpdateUiState.Downloading -> s.isMandatory
        is AppUpdateUiState.ReadyToInstall -> s.isMandatory
        is AppUpdateUiState.Error -> s.isMandatory
        else -> false
    }

    val bannerRelease: ReleaseManifest? = when (val s = updateState) {
        is AppUpdateUiState.UpdateAvailable -> s.release
        is AppUpdateUiState.Downloading -> s.release
        is AppUpdateUiState.ReadyToInstall -> s.release
        is AppUpdateUiState.Error -> s.release
        else -> null
    }

    val shouldShowBanner = !isMandatory && bannerRelease != null && (
        !isDismissed ||
            updateState is AppUpdateUiState.Downloading ||
            (updateState as? AppUpdateUiState.ReadyToInstall)?.needsInstallPermission == true
        )

    AnimatedVisibility(visible = shouldShowBanner, modifier = modifier) {
        bannerRelease?.let { release ->
            Surface(
                color = KadaiTheme.colors.surfaceWhite,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clickable { showReleaseDialog = true }
                    .testTag("update_banner_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(KadaiTheme.colors.bananaLeafSoft)
                    ) {
                        Icon(
                            imageVector = AppIcons.ArrowDownward,
                            contentDescription = null,
                            tint = KadaiTheme.colors.bananaLeaf,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = strings.appUpdateAvailableTitle.format(release.latestVersionName),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = KadaiTheme.colors.filterCoffee,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subText = when (val s = updateState) {
                            is AppUpdateUiState.Downloading -> {
                                s.progressPercent?.let { strings.appUpdateDownloadingMsg.format(it) }
                                    ?: strings.appUpdateDownloadingUnknownMsg
                            }
                            is AppUpdateUiState.ReadyToInstall -> {
                                if (s.needsInstallPermission) strings.appUpdatePermissionTitle
                                else strings.appUpdateReadyInstallerMsg
                            }
                            is AppUpdateUiState.Error -> s.message
                            is AppUpdateUiState.UpdateAvailable -> {
                                if (s.daysRemainingInGrace > 0) {
                                    strings.updateGraceBannerSub.format(s.daysRemainingInGrace)
                                } else {
                                    strings.appUpdateAvailableSub
                                }
                            }
                            else -> strings.appUpdateAvailableSub
                        }
                        Text(
                            text = subText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (updateState is AppUpdateUiState.Error) KadaiTheme.colors.chilli else KadaiTheme.colors.filterCoffeeMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val primaryActionLabel = when (val s = updateState) {
                        is AppUpdateUiState.Downloading -> "${s.progressPercent ?: 0}%"
                        is AppUpdateUiState.ReadyToInstall -> {
                            if (s.needsInstallPermission) strings.allowInstallPermissionButton
                            else strings.installUpdateButton
                        }
                        else -> strings.updateNowButton
                    }

                    Button(
                        onClick = {
                            when (val s = updateState) {
                                is AppUpdateUiState.Downloading -> showReleaseDialog = true
                                is AppUpdateUiState.ReadyToInstall -> {
                                    if (s.needsInstallPermission) {
                                        viewModel.requestInstallPermissionAndResume(context)
                                    } else {
                                        viewModel.startUpdateDownloadAndInstall(context, release)
                                    }
                                }
                                else -> showReleaseDialog = true
                            }
                        },
                        enabled = updateState !is AppUpdateUiState.Downloading,
                        colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("update_banner_install_button")
                    ) {
                        Text(
                            text = primaryActionLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (updateState !is AppUpdateUiState.Downloading) {
                        IconButton(
                            onClick = { viewModel.dismissUpdateBanner() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("update_banner_dismiss_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.dismissLabel,
                                tint = KadaiTheme.colors.filterCoffeeMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (!isMandatory && !isUpdateBlocked && (showReleaseDialog || showGraceDialog) && bannerRelease != null) {
        AppUpdateDialog(
            state = updateState,
            release = bannerRelease,
            strings = strings,
            onDismiss = {
                showReleaseDialog = false
                if (showGraceDialog) {
                    viewModel.dismissGraceUpdateDialog()
                }
            },
            onInstall = {
                showReleaseDialog = false
                viewModel.startUpdateDownloadAndInstall(context, bannerRelease)
            },
            onAllowInstallPermission = { viewModel.requestInstallPermissionAndResume(context) }
        )
    }
}

@Composable
fun AppUpdateDialog(
    state: AppUpdateUiState,
    release: ReleaseManifest,
    strings: UiStrings,
    onDismiss: () -> Unit,
    onInstall: () -> Unit,
    onAllowInstallPermission: () -> Unit
) {
    val isDownloading = state is AppUpdateUiState.Downloading
    val needsPermission = (state as? AppUpdateUiState.ReadyToInstall)?.needsInstallPermission == true

    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        containerColor = KadaiTheme.colors.surfaceWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(KadaiTheme.colors.bananaLeafSoft)
                ) {
                    Icon(
                        imageVector = AppIcons.ArrowDownward,
                        contentDescription = null,
                        tint = KadaiTheme.colors.bananaLeaf,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = strings.appUpdateAvailableTitle.format(release.latestVersionName),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KadaiTheme.colors.filterCoffee
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} → v${release.latestVersionName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = KadaiTheme.colors.filterCoffeeMuted
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val graceSubtitle = (state as? AppUpdateUiState.UpdateAvailable)
                    ?.takeIf { it.daysRemainingInGrace > 0 }
                    ?.let { strings.updateGraceBannerSub.format(it.daysRemainingInGrace) }
                    ?: strings.appUpdateAvailableSub
                Text(
                    text = graceSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = KadaiTheme.colors.bananaLeaf,
                    fontWeight = FontWeight.Medium
                )

                if (release.releaseNotes.isNotBlank()) {
                    Text(
                        text = strings.appUpdateWhatsNewTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = KadaiTheme.colors.filterCoffee
                    )
                    Surface(
                        color = KadaiTheme.colors.bananaLeafSoft.copy(alpha = 0.45f),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                    ) {
                        Text(
                            text = release.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.filterCoffee,
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(10.dp)
                        )
                    }
                }

                when (state) {
                    is AppUpdateUiState.Downloading -> {
                        val pct = state.progressPercent
                        if (pct != null) {
                            LinearProgressIndicator(
                                progress = { (pct / 100f).coerceIn(0f, 1f) },
                                color = KadaiTheme.colors.bananaLeaf,
                                trackColor = KadaiTheme.colors.steel,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = strings.appUpdateDownloadingMsg.format(pct),
                                style = MaterialTheme.typography.bodySmall,
                                color = KadaiTheme.colors.filterCoffeeMuted
                            )
                        } else {
                            LinearProgressIndicator(
                                color = KadaiTheme.colors.bananaLeaf,
                                trackColor = KadaiTheme.colors.steel,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = strings.appUpdateDownloadingUnknownMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = KadaiTheme.colors.filterCoffeeMuted
                            )
                        }
                    }
                    is AppUpdateUiState.ReadyToInstall -> {
                        Surface(
                            color = KadaiTheme.colors.bananaLeafSoft,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (state.needsInstallPermission) {
                                    strings.appUpdatePermissionMsg
                                } else {
                                    strings.appUpdateReadyInstallerMsg
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = KadaiTheme.colors.filterCoffee,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    is AppUpdateUiState.Error -> {
                        Surface(
                            color = KadaiTheme.colors.chilliSoft,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = KadaiTheme.colors.chilli,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    else -> Unit
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDownloading,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("update_dialog_dismiss_button")
            ) {
                Text(
                    text = strings.remindMeLaterButton,
                    color = KadaiTheme.colors.filterCoffee,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        confirmButton = {
            if (needsPermission) {
                Button(
                    onClick = onAllowInstallPermission,
                    colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("update_dialog_allow_button")
                ) {
                    Text(
                        text = strings.allowInstallPermissionButton,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Button(
                    onClick = onInstall,
                    enabled = !isDownloading,
                    colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("update_dialog_install_button")
                ) {
                    Text(
                        text = if (state is AppUpdateUiState.Downloading) {
                            val pct = state.progressPercent
                            if (pct != null) "$pct%" else strings.checkingForUpdatesLabel
                        } else {
                            strings.updateNowButton
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    )
}

@Composable
fun MandatoryUpdateBlockingHost(
    viewModel: MainViewModel,
    strings: UiStrings
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val updateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val isUpdateBlocked by viewModel.isUpdateInterruptionBlocked.collectAsStateWithLifecycle()

    val mandatoryRelease: ReleaseManifest? = when (val s = updateState) {
        is AppUpdateUiState.UpdateAvailable -> if (s.isMandatory) s.release else null
        is AppUpdateUiState.Downloading -> if (s.isMandatory) s.release else null
        is AppUpdateUiState.ReadyToInstall -> if (s.isMandatory) s.release else null
        is AppUpdateUiState.Error -> if (s.isMandatory) s.release else null
        else -> null
    }

    if (mandatoryRelease == null || isUpdateBlocked) return

    BackHandler(enabled = true) {
        // Non-dismissible after 6-day grace period; keep user on update install screen.
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPendingInstallPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Surface(
        color = KadaiTheme.colors.kolamWhite,
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .testTag("mandatory_update_screen")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            Surface(
                color = KadaiTheme.colors.surfaceWhite,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(KadaiTheme.colors.bananaLeafSoft)
                    ) {
                        Icon(
                            imageVector = AppIcons.ArrowDownward,
                            contentDescription = null,
                            tint = KadaiTheme.colors.bananaLeaf,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Text(
                        text = strings.updateMandatoryTitle.format(mandatoryRelease.latestVersionName),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = KadaiTheme.colors.filterCoffee,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "v${BuildConfig.VERSION_NAME} → v${mandatoryRelease.latestVersionName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = KadaiTheme.colors.bananaLeaf,
                        fontWeight = FontWeight.SemiBold
                    )

                    when (val state = updateState) {
                        is AppUpdateUiState.Downloading -> {
                            val pct = state.progressPercent
                            Text(
                                text = strings.updateDownloadingMandatoryBody.format(
                                    mandatoryRelease.latestVersionName,
                                    if (pct != null) "$pct%" else "..."
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = KadaiTheme.colors.filterCoffee,
                                textAlign = TextAlign.Center
                            )
                            if (pct != null) {
                                LinearProgressIndicator(
                                    progress = { (pct / 100f).coerceIn(0f, 1f) },
                                    color = KadaiTheme.colors.bananaLeaf,
                                    trackColor = KadaiTheme.colors.steel,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                LinearProgressIndicator(
                                    color = KadaiTheme.colors.bananaLeaf,
                                    trackColor = KadaiTheme.colors.steel,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        is AppUpdateUiState.ReadyToInstall -> {
                            Text(
                                text = if (state.needsInstallPermission) {
                                    strings.appUpdatePermissionMsg
                                } else {
                                    strings.updateReadyMandatoryBody.format(mandatoryRelease.latestVersionName)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = KadaiTheme.colors.filterCoffee,
                                textAlign = TextAlign.Center
                            )
                        }
                        is AppUpdateUiState.Error -> {
                            Surface(
                                color = KadaiTheme.colors.chilliSoft,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KadaiTheme.colors.chilli,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        else -> {
                            Text(
                                text = strings.updateReadyMandatoryBody.format(mandatoryRelease.latestVersionName),
                                style = MaterialTheme.typography.bodyMedium,
                                color = KadaiTheme.colors.filterCoffee,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    if (mandatoryRelease.releaseNotes.isNotBlank()) {
                        Surface(
                            color = KadaiTheme.colors.bananaLeafSoft.copy(alpha = 0.45f),
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 180.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = strings.appUpdateWhatsNewTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = KadaiTheme.colors.filterCoffee
                                )
                                Text(
                                    text = mandatoryRelease.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KadaiTheme.colors.filterCoffee
                                )
                            }
                        }
                    }

                    Surface(
                        color = KadaiTheme.colors.bananaLeafSoft,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.updateDataSafeNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.filterCoffee,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    when (val state = updateState) {
                        is AppUpdateUiState.Downloading -> {
                            Button(
                                onClick = {},
                                enabled = false,
                                colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("mandatory_downloading_button")
                            ) {
                                Text(
                                    text = state.progressPercent?.let {
                                        strings.appUpdateDownloadingMsg.format(it)
                                    } ?: strings.appUpdateDownloadingUnknownMsg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        is AppUpdateUiState.ReadyToInstall -> {
                            if (state.needsInstallPermission) {
                                Button(
                                    onClick = { viewModel.requestInstallPermissionAndResume(context) },
                                    colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("mandatory_allow_install_button")
                                ) {
                                    Text(
                                        text = strings.allowInstallPermissionButton,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Button(
                                    onClick = { viewModel.startUpdateDownloadAndInstall(context, mandatoryRelease) },
                                    colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("mandatory_install_update_button")
                                ) {
                                    Text(
                                        text = strings.installUpdateButton,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        is AppUpdateUiState.Error -> {
                            Button(
                                onClick = { viewModel.startUpdateDownloadAndInstall(context, mandatoryRelease) },
                                colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("mandatory_retry_download_button")
                            ) {
                                Text(
                                    text = strings.retryDownloadButton,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        else -> {
                            Button(
                                onClick = { viewModel.startUpdateDownloadAndInstall(context, mandatoryRelease) },
                                colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("mandatory_retry_download_button")
                            ) {
                                Text(
                                    text = strings.updateNowButton,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppUpdatesSettingsCard(
    viewModel: MainViewModel,
    strings: UiStrings,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val updateState by viewModel.appUpdateState.collectAsStateWithLifecycle()

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPendingInstallPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = KadaiTheme.colors.surfaceWhite,
        border = BorderStroke(1.dp, KadaiTheme.colors.steel),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_app_updates_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        imageVector = AppIcons.ArrowDownward,
                        contentDescription = null,
                        tint = KadaiTheme.colors.bananaLeaf,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    val cleanVersion = BuildConfig.VERSION_NAME.trim().removePrefix("v").removePrefix("V")
                    Text(
                        text = strings.appUpdateCardTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KadaiTheme.colors.filterCoffee
                    )
                    Text(
                        text = "${strings.appVersionLabel}: v$cleanVersion",
                        style = MaterialTheme.typography.bodySmall,
                        color = KadaiTheme.colors.filterCoffeeMuted
                    )
                }
            }

            when (val state = updateState) {
                AppUpdateUiState.Idle -> Unit
                AppUpdateUiState.Checking -> {
                    LinearProgressIndicator(
                        color = KadaiTheme.colors.bananaLeaf,
                        trackColor = KadaiTheme.colors.steel,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = strings.checkingForUpdatesLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = KadaiTheme.colors.filterCoffeeMuted
                    )
                }
                AppUpdateUiState.Unconfigured -> {
                    Text(
                        text = strings.updateSourceNotConfiguredMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = KadaiTheme.colors.filterCoffeeMuted
                    )
                }
                is AppUpdateUiState.UpToDate -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = KadaiTheme.colors.bananaLeaf,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = strings.appUpToDateMsg.format("v${state.installedVersionName}"),
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.bananaLeaf,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                is AppUpdateUiState.UpdateAvailable -> {
                    HorizontalDivider(color = KadaiTheme.colors.steel)
                    Text(
                        text = strings.appUpdateAvailableTitle.format(state.release.latestVersionName),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = KadaiTheme.colors.bananaLeaf
                    )
                    if (state.release.releaseNotes.isNotBlank()) {
                        Text(
                            text = state.release.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.filterCoffeeMuted,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { viewModel.startUpdateDownloadAndInstall(context, state.release) },
                        colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_install_update_button")
                    ) {
                        Text(
                            text = strings.installUpdateButton,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                is AppUpdateUiState.Downloading -> {
                    HorizontalDivider(color = KadaiTheme.colors.steel)
                    val pct = state.progressPercent
                    if (pct != null) {
                        LinearProgressIndicator(
                            progress = { (pct / 100f).coerceIn(0f, 1f) },
                            color = KadaiTheme.colors.bananaLeaf,
                            trackColor = KadaiTheme.colors.steel,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = strings.appUpdateDownloadingMsg.format(pct),
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.filterCoffeeMuted
                        )
                    } else {
                        LinearProgressIndicator(
                            color = KadaiTheme.colors.bananaLeaf,
                            trackColor = KadaiTheme.colors.steel,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = strings.appUpdateDownloadingUnknownMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.filterCoffeeMuted
                        )
                    }
                }
                is AppUpdateUiState.ReadyToInstall -> {
                    HorizontalDivider(color = KadaiTheme.colors.steel)
                    if (state.needsInstallPermission) {
                        Text(
                            text = strings.appUpdatePermissionMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.filterCoffee
                        )
                        Button(
                            onClick = { viewModel.requestInstallPermissionAndResume(context) },
                            colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_allow_install_button")
                        ) {
                            Text(
                                text = strings.allowInstallPermissionButton,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Text(
                            text = strings.appUpdateReadyInstallerMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.bananaLeaf
                        )
                        Button(
                            onClick = { viewModel.startUpdateDownloadAndInstall(context, state.release) },
                            colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_install_update_button")
                        ) {
                            Text(
                                text = strings.installUpdateButton,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                is AppUpdateUiState.Error -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.ErrorOutline,
                            contentDescription = null,
                            tint = KadaiTheme.colors.chilli,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.chilli
                        )
                    }
                    state.release?.let { release ->
                        Button(
                            onClick = { viewModel.startUpdateDownloadAndInstall(context, release) },
                            colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_install_update_button")
                        ) {
                            Text(
                                text = strings.installUpdateButton,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (updateState !is AppUpdateUiState.Downloading) {
                OutlinedButton(
                    onClick = { viewModel.checkForAppUpdate(silent = false) },
                    enabled = updateState !is AppUpdateUiState.Checking,
                    border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_check_updates_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = KadaiTheme.colors.bananaLeaf,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = if (updateState is AppUpdateUiState.Checking) {
                            strings.checkingForUpdatesLabel
                        } else {
                            strings.checkForUpdatesButton
                        },
                        color = KadaiTheme.colors.filterCoffee,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
