package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.UiStrings
import com.example.security.PinSecurity
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.PasscodeTextField
import com.example.ui.theme.AppIcons
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.Chilli
import com.example.ui.theme.ChilliSoft
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceWhite
import com.example.util.BiometricHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AccountSettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onShowMessage: (String) -> Unit
) {
    val profile = snapshot.profile
    val scope = rememberCoroutineScope()
    var ownerName by remember(profile?.ownerName) { mutableStateOf(profile?.ownerName.orEmpty()) }
    var restaurantName by remember(profile?.restaurantName) { mutableStateOf(profile?.restaurantName.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val ownerRequester = remember { BringIntoViewRequester() }
    val restRequester = remember { BringIntoViewRequester() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        OutlinedTextField(
            value = ownerName,
            onValueChange = { if (it.length <= 60) ownerName = it; errorMsg = null },
            label = { Text(strings.ownerNameLabel) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(ownerRequester)
                .onFocusEvent { if (it.isFocused) scope.launch { ownerRequester.bringIntoView() } }
        )
        OutlinedTextField(
            value = restaurantName,
            onValueChange = { if (it.length <= 80) restaurantName = it; errorMsg = null },
            label = { Text(strings.restaurantNameLabel) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(restRequester)
                .onFocusEvent { if (it.isFocused) scope.launch { restRequester.bringIntoView() } }
        )
        OutlinedTextField(
            value = profile?.mobileNumber.orEmpty(),
            onValueChange = {},
            enabled = false,
            label = { Text(strings.mobileNumberLabel) },
            supportingText = { Text(strings.mobileLockedNote) },
            modifier = Modifier.fillMaxWidth()
        )
        if (errorMsg != null) Text(errorMsg.orEmpty(), color = Chilli)
        Button(
            onClick = {
                val o = ownerName.trim()
                val r = restaurantName.trim()
                when {
                    o.length !in 2..60 -> errorMsg = strings.errOwnerName
                    r.length !in 2..80 -> errorMsg = strings.errRestaurantName
                    else -> viewModel.updateAccountDetails(o, r) { res ->
                        res.onSuccess { onShowMessage(strings.save) }
                        res.onFailure { errorMsg = it.localizedMessage }
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(strings.save)
        }
    }
}

@Composable
internal fun SecuritySettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val biometricAvailable = remember(context) { BiometricHelper.isBiometricAvailable(context) }
    val profile = snapshot.profile
    val currentHash = profile?.settingsPinHash.orEmpty()
    val biometricEnabled = profile?.biometricEnabled ?: true

    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (biometricAvailable) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = SurfaceWhite,
                border = BorderStroke(1.dp, Steel),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(AppIcons.Fingerprint, contentDescription = null, tint = BananaLeaf)
                        Text(
                            text = strings.useFingerprintLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Switch(
                        checked = biometricEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateSecurityPreferences(biometricEnabled = checked) { res ->
                                res.onSuccess { onShowMessage(strings.save) }
                            }
                        },
                        modifier = Modifier.testTag("switch_biometric_enabled")
                    )
                }
            }
        }

        if (currentHash.isNotBlank()) {
            PasscodeTextField(
                value = currentPin,
                onValueChange = { currentPin = it; errorMsg = null },
                label = strings.currentPasscodeLabel,
                strings = strings,
                modifier = Modifier.fillMaxWidth()
            )
        }
        PasscodeTextField(
            value = newPin,
            onValueChange = { newPin = it; errorMsg = null },
            label = strings.newPasscodeLabel,
            strings = strings,
            modifier = Modifier.fillMaxWidth()
        )
        PasscodeTextField(
            value = confirmPin,
            onValueChange = { confirmPin = it; errorMsg = null },
            label = strings.confirmPasscodeLabel,
            strings = strings,
            modifier = Modifier.fillMaxWidth()
        )
        if (errorMsg != null) Text(errorMsg.orEmpty(), color = Chilli)
        Button(
            onClick = {
                when {
                    currentHash.isNotBlank() && !PinSecurity.verifyPin(currentPin, currentHash) ->
                        errorMsg = strings.wrongPasscodeError
                    !PinSecurity.isValidPinFormat(newPin) ->
                        errorMsg = strings.errPasscodeRule
                    newPin != confirmPin ->
                        errorMsg = strings.errPasscodeMismatch
                    else -> viewModel.updateSettingsPasscode(PinSecurity.hashPin(newPin.trim())) { res ->
                        res.onSuccess {
                            currentPin = ""
                            newPin = ""
                            confirmPin = ""
                            onShowMessage(strings.passcodeUpdatedMsg)
                        }
                        res.onFailure { errorMsg = it.localizedMessage }
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(strings.save)
        }
    }
}

@Composable
internal fun AboutSettingsPane(
    strings: UiStrings,
    onLogOut: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = SurfaceWhite,
            border = BorderStroke(1.dp, Steel),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.appVersionLabel, style = MaterialTheme.typography.bodyMedium, color = FilterCoffeeMuted)
                Text("1.0", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                HorizontalDivider(color = Steel)
                Text(strings.privacyPolicyLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(strings.privacyPolicyText, style = MaterialTheme.typography.bodyMedium, color = FilterCoffeeMuted)
            }
        }
        Button(
            onClick = onLogOut,
            colors = ButtonDefaults.buttonColors(containerColor = Chilli),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Icon(AppIcons.Logout, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.navLogOut)
        }
    }
}

@Composable
internal fun DeleteAccountPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onLogOut: () -> Unit
) {
    val pinHash = snapshot.profile?.settingsPinHash.orEmpty()
    var pinInput by remember { mutableStateOf("") }
    var confirmText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isDeleting by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(color = ChilliSoft, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = strings.deleteAccountWarning,
                color = Chilli,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(16.dp)
            )
        }
        if (pinHash.isNotBlank()) {
            PasscodeTextField(
                value = pinInput,
                onValueChange = { pinInput = it; errorMsg = null },
                label = strings.enterPasscodeLabel,
                strings = strings,
                modifier = Modifier.fillMaxWidth()
            )
        }
        OutlinedTextField(
            value = confirmText,
            onValueChange = { confirmText = it; errorMsg = null },
            label = { Text(strings.typeDeleteHint) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (errorMsg != null) Text(errorMsg.orEmpty(), color = Chilli)
        Button(
            onClick = {
                if (pinHash.isNotBlank() && !PinSecurity.verifyPin(pinInput, pinHash)) {
                    errorMsg = strings.wrongPasscodeError
                } else {
                    isDeleting = true
                    viewModel.deleteAllData { res ->
                        isDeleting = false
                        res.onSuccess { onLogOut() }
                        res.onFailure { errorMsg = it.localizedMessage }
                    }
                }
            },
            enabled = confirmText.trim() == strings.deleteKeyword && !isDeleting,
            colors = ButtonDefaults.buttonColors(containerColor = Chilli),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(strings.deleteAccountButton)
        }
    }
}
