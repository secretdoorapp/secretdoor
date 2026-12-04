package com.x8bit.bitwarden.ui.platform.feature.settings.accountsecurity

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bitwarden.ui.platform.base.util.EventsEffect
import com.bitwarden.ui.platform.base.util.mirrorIfRtl
import com.bitwarden.ui.platform.base.util.standardHorizontalMargin
import com.bitwarden.ui.platform.components.account.dialog.BitwardenLogoutConfirmationDialog
import com.bitwarden.ui.platform.components.appbar.BitwardenTopAppBar
import com.bitwarden.ui.platform.components.badge.NotificationBadge
import com.bitwarden.ui.platform.components.button.model.BitwardenButtonData
import com.bitwarden.ui.platform.components.card.BitwardenActionCard
import com.bitwarden.ui.platform.components.card.actionCardExitAnimation
import com.bitwarden.ui.platform.components.dialog.BitwardenBasicDialog
import com.bitwarden.ui.platform.components.dialog.BitwardenLoadingDialog
import com.bitwarden.ui.platform.components.model.CardStyle
import com.bitwarden.ui.platform.components.row.BitwardenTextRow
import com.bitwarden.ui.platform.components.scaffold.BitwardenScaffold
import com.bitwarden.ui.platform.components.util.rememberVectorPainter
import com.bitwarden.ui.platform.composition.LocalIntentManager
import com.bitwarden.ui.platform.manager.IntentManager
import com.bitwarden.ui.platform.manager.util.startAppSettingsActivity
import com.bitwarden.ui.platform.resource.BitwardenDrawable
import com.bitwarden.ui.platform.resource.BitwardenString
import com.bitwarden.ui.platform.theme.BitwardenTheme
import com.bitwarden.ui.util.asText
import com.x8bit.bitwarden.data.platform.repository.model.VaultTimeout
import com.x8bit.bitwarden.ui.platform.components.row.SettingsPickerRow
import com.x8bit.bitwarden.ui.platform.components.toggle.BitwardenUnlockWithBiometricsSwitch
import com.x8bit.bitwarden.ui.platform.components.toggle.BitwardenUnlockWithPinSwitch
import com.x8bit.bitwarden.ui.platform.components.toggle.ScreenCaptureRow
import com.x8bit.bitwarden.ui.platform.composition.LocalBiometricsManager
import com.x8bit.bitwarden.ui.platform.manager.biometrics.BiometricSupportStatus
import com.x8bit.bitwarden.ui.platform.manager.biometrics.BiometricsManager
import com.x8bit.bitwarden.ui.platform.util.displayLabel
import javax.crypto.Cipher

/**
 * The session timeouts offered, the same as on iPhone.
 */
private val SESSION_TIMEOUT_OPTIONS = VaultTimeout.Type.entries.filter {
    it != VaultTimeout.Type.NEVER && it != VaultTimeout.Type.CUSTOM
}

/**
 * Displays the account security screen.
 */
@Suppress("LongMethod", "LongParameterList", "CyclomaticComplexMethod")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSecurityScreen(
    onNavigateBack: () -> Unit,
    onNavigateToChangeMasterPassword: () -> Unit,
    onNavigateToSetupUnlockScreen: () -> Unit,
    viewModel: AccountSecurityViewModel = hiltViewModel(),
    biometricsManager: BiometricsManager = LocalBiometricsManager.current,
    intentManager: IntentManager = LocalIntentManager.current,
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    var showBiometricsPrompt by rememberSaveable { mutableStateOf(false) }
    val unlockWithBiometricToggle: (cipher: Cipher) -> Unit = {
        viewModel.trySendAction(AccountSecurityAction.UnlockWithBiometricToggleEnabled(it))
    }
    EventsEffect(viewModel = viewModel) { event ->
        when (event) {
            AccountSecurityEvent.NavigateBack -> onNavigateBack()

            AccountSecurityEvent.NavigateToApplicationDataSettings -> {
                intentManager.startAppSettingsActivity()
            }


            AccountSecurityEvent.NavigateToChangeMasterPassword -> {
                onNavigateToChangeMasterPassword()
            }

            is AccountSecurityEvent.ShowBiometricsPrompt -> {
                showBiometricsPrompt = true
                biometricsManager.promptBiometrics(
                    onSuccess = {
                        unlockWithBiometricToggle(it)
                        showBiometricsPrompt = false
                    },
                    onCancel = { showBiometricsPrompt = false },
                    onLockOut = { showBiometricsPrompt = false },
                    onError = { showBiometricsPrompt = false },
                    cipher = event.cipher,
                )
            }

            AccountSecurityEvent.NavigateToSetupUnlockScreen -> onNavigateToSetupUnlockScreen()
        }
    }

    AccountSecurityDialogs(
        state = state,
        onDismissRequest = { viewModel.trySendAction(AccountSecurityAction.DismissDialog) },
        onConfirmLogoutClick = {
            viewModel.trySendAction(AccountSecurityAction.ConfirmLogoutClick)
        },
    )
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    BitwardenScaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            BitwardenTopAppBar(
                title = stringResource(id = BitwardenString.account_security),
                scrollBehavior = scrollBehavior,
                navigationIcon = rememberVectorPainter(id = BitwardenDrawable.ic_back),
                navigationIconContentDescription = stringResource(id = BitwardenString.back),
                onNavigationIconClick = {
                    viewModel.trySendAction(AccountSecurityAction.BackClick)
                },
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(modifier = Modifier.height(height = 12.dp))
            AnimatedVisibility(
                visible = state.shouldShowUnlockActionCard,
                label = "UnlockActionCard",
                exit = actionCardExitAnimation(),
            ) {
                BitwardenActionCard(
                    cardTitle = stringResource(id = BitwardenString.set_up_unlock),
                    actionButton = BitwardenButtonData(
                        label = BitwardenString.get_started.asText(),
                        onClick = {
                            viewModel.trySendAction(AccountSecurityAction.UnlockActionCardCtaClick)
                        },
                    ),
                    onDismissClick = {
                        viewModel.trySendAction(AccountSecurityAction.UnlockActionCardDismiss)
                    },
                    leadingContent = {
                        NotificationBadge(notificationCount = 1)
                    },
                    modifier = Modifier
                        .standardHorizontalMargin()
                        .padding(bottom = 16.dp),
                )
            }

            val biometricSupportStatus = biometricsManager.biometricSupportStatus
            val isBiometricRowShown = biometricSupportStatus != BiometricSupportStatus.NOT_SUPPORTED
            // One list with icons, as on iPhone.
            BitwardenUnlockWithBiometricsSwitch(
                biometricSupportStatus = biometricSupportStatus,
                isChecked = state.isUnlockWithBiometricsEnabled || showBiometricsPrompt,
                onDisableBiometrics = {
                    viewModel.trySendAction(AccountSecurityAction.UnlockWithBiometricToggleDisabled)
                },
                onEnableBiometrics = {
                    viewModel.trySendAction(AccountSecurityAction.EnableBiometricsClick)
                },
                cardStyle = CardStyle.Top(),
                leadingIconRes = BitwardenDrawable.ic_shield,
                modifier = Modifier
                    .testTag("UnlockWithBiometricsSwitch")
                    .fillMaxWidth()
                    .standardHorizontalMargin(),
            )
            BitwardenUnlockWithPinSwitch(
                isUnlockWithPasswordEnabled = state.isUnlockWithPasswordEnabled,
                isUnlockWithPinEnabled = state.isUnlockWithPinEnabled,
                onUnlockWithPinToggleAction = {
                    viewModel.trySendAction(AccountSecurityAction.UnlockWithPinToggle(it))
                },
                cardStyle = if (isBiometricRowShown) CardStyle.Middle() else CardStyle.Top(),
                leadingIconRes = BitwardenDrawable.ic_keyboard,
                modifier = Modifier
                    .testTag("UnlockWithPinSwitch")
                    .fillMaxWidth()
                    .standardHorizontalMargin(),
            )
            ScreenCaptureRow(
                currentValue = state.isScreenCaptureAllowed,
                onValueChange = {
                    viewModel.trySendAction(AccountSecurityAction.AllowScreenCaptureToggle(it))
                },
                cardStyle = CardStyle.Middle(),
                leadingIconRes = BitwardenDrawable.ic_camera,
                modifier = Modifier
                    .testTag("AllowScreenCaptureSwitch")
                    .fillMaxWidth()
                    .standardHorizontalMargin(),
            )
            SettingsPickerRow(
                title = stringResource(id = BitwardenString.session_timeout),
                iconRes = BitwardenDrawable.ic_clock,
                options = SESSION_TIMEOUT_OPTIONS,
                selectedOption = state.vaultTimeout.type,
                optionLabel = { it.displayLabel },
                onOptionSelected = {
                    viewModel.trySendAction(AccountSecurityAction.VaultTimeoutTypeSelect(it))
                },
                cardStyle = if (state.isUnlockWithPasswordEnabled || state.hasUnlockMechanism) {
                    CardStyle.Middle()
                } else {
                    CardStyle.Bottom
                },
                modifier = Modifier
                    .testTag("VaultTimeoutChooser")
                    .fillMaxWidth()
                    .standardHorizontalMargin(),
            )
            if (state.isUnlockWithPasswordEnabled) {
                BitwardenTextRow(
                    text = stringResource(id = BitwardenString.change_master_password),
                    onClick = {
                        viewModel.trySendAction(AccountSecurityAction.ChangeMasterPasswordClick)
                    },
                    cardStyle = if (state.hasUnlockMechanism) {
                        CardStyle.Middle()
                    } else {
                        CardStyle.Bottom
                    },
                    leadingIconRes = BitwardenDrawable.ic_key,
                    modifier = Modifier
                        .testTag("ChangeMasterPasswordLabel")
                        .standardHorizontalMargin()
                        .fillMaxWidth(),
                ) {
                    Icon(
                        painter = rememberVectorPainter(id = BitwardenDrawable.ic_chevron_right),
                        contentDescription = null,
                        tint = BitwardenTheme.colorScheme.text.secondary,
                        modifier = Modifier
                            .mirrorIfRtl()
                            .size(size = 16.dp),
                    )
                }
            }
            if (state.hasUnlockMechanism) {
                BitwardenTextRow(
                    text = stringResource(id = BitwardenString.lock_now),
                    onClick = { viewModel.trySendAction(AccountSecurityAction.LockNowClick) },
                    cardStyle = CardStyle.Bottom,
                    leadingIconRes = BitwardenDrawable.ic_locked,
                    modifier = Modifier
                        .testTag("LockNowLabel")
                        .standardHorizontalMargin()
                        .fillMaxWidth(),
                )
            }
            Spacer(modifier = Modifier.height(height = 16.dp))
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun AccountSecurityDialogs(
    state: AccountSecurityState,
    onDismissRequest: () -> Unit,
    onConfirmLogoutClick: () -> Unit,
) {
    when (val dialogState = state.dialog) {
        AccountSecurityDialog.ConfirmLogout -> BitwardenLogoutConfirmationDialog(
            onDismissRequest = onDismissRequest,
            onConfirmClick = onConfirmLogoutClick,
        )

        is AccountSecurityDialog.Loading -> BitwardenLoadingDialog(
            text = dialogState.message(),
        )

        is AccountSecurityDialog.Error -> BitwardenBasicDialog(
            title = dialogState.title(),
            message = dialogState.message(),
            onDismissRequest = onDismissRequest,
        )

        null -> Unit
    }
}
