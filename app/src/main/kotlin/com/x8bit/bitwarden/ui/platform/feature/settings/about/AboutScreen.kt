package com.x8bit.bitwarden.ui.platform.feature.settings.about

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bitwarden.ui.platform.base.util.EventsEffect
import com.bitwarden.ui.platform.base.util.mirrorIfRtl
import com.bitwarden.ui.platform.base.util.standardHorizontalMargin
import com.bitwarden.ui.platform.components.appbar.BitwardenTopAppBar
import com.bitwarden.ui.platform.components.button.model.BitwardenHelpButtonData
import com.bitwarden.ui.platform.components.header.BitwardenListHeaderText
import com.bitwarden.ui.platform.components.model.CardStyle
import com.bitwarden.ui.platform.components.row.BitwardenPushRow
import com.bitwarden.ui.platform.components.row.BitwardenTextRow
import com.bitwarden.ui.platform.components.scaffold.BitwardenScaffold
import com.bitwarden.ui.platform.components.toggle.BitwardenSwitch
import com.bitwarden.ui.platform.components.util.rememberVectorPainter
import com.bitwarden.ui.platform.composition.LocalIntentManager
import com.bitwarden.ui.platform.manager.IntentManager
import com.bitwarden.ui.platform.resource.BitwardenDrawable
import com.bitwarden.ui.platform.resource.BitwardenString
import com.bitwarden.ui.platform.theme.BitwardenTheme
import com.bitwarden.ui.util.Text
import com.x8bit.bitwarden.data.platform.util.SecretDoorLinks

/**
 * Displays the about screen.
 */
@Suppress("LongMethod")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onNavigateBack: () -> Unit,
    onNavigateToFlightRecorder: () -> Unit,
    onNavigateToRecordedLogs: () -> Unit,
    viewModel: AboutViewModel = hiltViewModel(),
    intentManager: IntentManager = LocalIntentManager.current,
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    EventsEffect(viewModel = viewModel) { event ->
        when (event) {
            AboutEvent.NavigateBack -> onNavigateBack.invoke()
            AboutEvent.NavigateToFlightRecorder -> onNavigateToFlightRecorder()
            AboutEvent.NavigateToRecordedLogs -> onNavigateToRecordedLogs()

            AboutEvent.NavigateToFlightRecorderHelp -> {
                intentManager.launchUri(SecretDoorLinks.FLIGHT_RECORDER_URL.toUri())
            }

            AboutEvent.NavigateToHelpCenter -> {
                intentManager.launchUri(SecretDoorLinks.HELP_CENTER_URL.toUri())
            }

            AboutEvent.NavigateToPrivacyPolicy -> {
                intentManager.launchUri(SecretDoorLinks.PRIVACY_URL.toUri())
            }

            AboutEvent.NavigateToSourceCode -> {
                intentManager.launchUri(SecretDoorLinks.REPOSITORY_URL.toUri())
            }

            AboutEvent.NavigateToLicense -> {
                intentManager.launchUri(SecretDoorLinks.LICENSE_URL.toUri())
            }

            AboutEvent.NavigateToSupport -> {
                intentManager.launchUri(SecretDoorLinks.SUPPORT_URL.toUri())
            }

            AboutEvent.NavigateToNotices -> {
                intentManager.launchUri(SecretDoorLinks.NOTICES_URL.toUri())
            }
        }
    }

    var isPrivacyAndLicenseShown by rememberSaveable { mutableStateOf(value = false) }
    BackHandler(enabled = isPrivacyAndLicenseShown) { isPrivacyAndLicenseShown = false }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    BitwardenScaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            BitwardenTopAppBar(
                title = stringResource(
                    id = if (isPrivacyAndLicenseShown) {
                        BitwardenString.privacy_and_license
                    } else {
                        BitwardenString.about
                    },
                ),
                scrollBehavior = scrollBehavior,
                navigationIcon = rememberVectorPainter(id = BitwardenDrawable.ic_back),
                navigationIconContentDescription = stringResource(id = BitwardenString.back),
                onNavigationIconClick = {
                    if (isPrivacyAndLicenseShown) {
                        isPrivacyAndLicenseShown = false
                    } else {
                        viewModel.trySendAction(AboutAction.BackClick)
                    }
                },
            )
        },
    ) {
        if (isPrivacyAndLicenseShown) {
            PrivacyAndLicenseContent(
                onLicenseClick = { viewModel.trySendAction(AboutAction.LicenseClick) },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            AboutScreenContent(
                state = state,
                modifier = Modifier.fillMaxSize(),
                onHelpCenterClick = { viewModel.trySendAction(AboutAction.HelpCenterClick) },
                onPrivacyPolicyClick = { viewModel.trySendAction(AboutAction.PrivacyPolicyClick) },
                onSourceCodeClick = { viewModel.trySendAction(AboutAction.SourceCodeClick) },
                onSupportClick = { viewModel.trySendAction(AboutAction.SupportClick) },
                onPrivacyAndLicenseClick = { isPrivacyAndLicenseShown = true },
                onNoticesClick = { viewModel.trySendAction(AboutAction.NoticesClick) },
                onSubmitCrashLogsCheckedChange = {
                    viewModel.trySendAction(AboutAction.SubmitCrashLogsClick(it))
                },
                onFlightRecorderCheckedChange = {
                    viewModel.trySendAction(AboutAction.FlightRecorderCheckedChange(it))
                },
                onFlightRecorderTooltipClick = {
                    viewModel.trySendAction(AboutAction.FlightRecorderTooltipClick)
                },
                onViewRecordedLogsClick = {
                    viewModel.trySendAction(AboutAction.ViewRecordedLogsClick)
                },
                onVersionClick = { viewModel.trySendAction(AboutAction.VersionClick) },
            )
        }
    }
}

@Suppress("LongMethod")
@Composable
private fun AboutScreenContent(
    state: AboutState,
    onHelpCenterClick: () -> Unit,
    onPrivacyPolicyClick: () -> Unit,
    onSupportClick: () -> Unit,
    onSourceCodeClick: () -> Unit,
    onNoticesClick: () -> Unit,
    onPrivacyAndLicenseClick: () -> Unit,
    onSubmitCrashLogsCheckedChange: (Boolean) -> Unit,
    onFlightRecorderCheckedChange: (Boolean) -> Unit,
    onFlightRecorderTooltipClick: () -> Unit,
    onViewRecordedLogsClick: () -> Unit,
    onVersionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState()),
    ) {
        Spacer(modifier = Modifier.height(height = 12.dp))
        CopyRow(
            text = state.version,
            onClick = onVersionClick,
            modifier = Modifier
                .standardHorizontalMargin()
                .fillMaxWidth()
                .testTag(tag = "CopyAboutInfoRow"),
        )
        BitwardenTextRow(
            text = stringResource(id = BitwardenString.manual),
            onClick = onHelpCenterClick,
            cardStyle = CardStyle.Middle(),
            leadingIconRes = BitwardenDrawable.ic_file_text,
            isExternalLink = true,
            modifier = Modifier
                .standardHorizontalMargin()
                .fillMaxWidth()
                .testTag(tag = "BitwardenHelpCenterRow"),
        )
        BitwardenTextRow(
            text = stringResource(id = BitwardenString.privacy_policy),
            onClick = onPrivacyPolicyClick,
            cardStyle = CardStyle.Middle(),
            leadingIconRes = BitwardenDrawable.ic_shield,
            isExternalLink = true,
            modifier = Modifier
                .standardHorizontalMargin()
                .fillMaxWidth()
                .testTag(tag = "PrivacyPolicyRow"),
        )
        BitwardenTextRow(
            text = stringResource(id = BitwardenString.support_page),
            onClick = onSupportClick,
            cardStyle = CardStyle.Middle(),
            leadingIconRes = BitwardenDrawable.ic_question_circle,
            isExternalLink = true,
            modifier = Modifier
                .standardHorizontalMargin()
                .fillMaxWidth()
                .testTag(tag = "SupportRow"),
        )
        BitwardenTextRow(
            text = stringResource(id = BitwardenString.source_code),
            onClick = onSourceCodeClick,
            cardStyle = CardStyle.Middle(),
            leadingIconRes = BitwardenDrawable.ic_puzzle,
            isExternalLink = true,
            modifier = Modifier
                .standardHorizontalMargin()
                .fillMaxWidth()
                .testTag(tag = "SourceCodeRow"),
        )
        BitwardenTextRow(
            text = stringResource(id = BitwardenString.open_source_notices),
            onClick = onNoticesClick,
            cardStyle = CardStyle.Middle(),
            leadingIconRes = BitwardenDrawable.ic_external_link,
            isExternalLink = true,
            modifier = Modifier
                .standardHorizontalMargin()
                .fillMaxWidth()
                .testTag(tag = "NoticesRow"),
        )
        BitwardenTextRow(
            text = stringResource(id = BitwardenString.privacy_and_license),
            onClick = onPrivacyAndLicenseClick,
            cardStyle = CardStyle.Bottom,
            leadingIconRes = BitwardenDrawable.ic_info_circle,
            isExternalLink = false,
            modifier = Modifier
                .standardHorizontalMargin()
                .fillMaxWidth()
                .testTag(tag = "PrivacyAndLicenseRow"),
        )
        Spacer(modifier = Modifier.height(height = 16.dp))
        CrashLogsCard(
            isVisible = state.shouldShowCrashLogsButton,
            isEnabled = state.isSubmitCrashLogsEnabled,
            onSubmitCrashLogsCheckedChange = onSubmitCrashLogsCheckedChange,
        )
        FlightRecorderCard(
            isFlightRecorderEnabled = state.isFlightRecorderEnabled,
            logExpiration = state.flightRecorderSubtext,
            onFlightRecorderCheckedChange = onFlightRecorderCheckedChange,
            onFlightRecorderTooltipClick = onFlightRecorderTooltipClick,
            onViewRecordedLogsClick = onViewRecordedLogsClick,
        )
        Text(
            text = state.copyrightInfo(),
            style = BitwardenTheme.typography.bodySmall,
            color = BitwardenTheme.colorScheme.text.secondary,
            modifier = Modifier
                .standardHorizontalMargin()
                .padding(all = 16.dp),
        )
        Spacer(modifier = Modifier.navigationBarsPadding())
    }
}

@Composable
private fun PrivacyAndLicenseContent(
    onLicenseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
    ) {
        listOf(
            BitwardenString.privacy_heading to listOf(
                BitwardenString.privacy_no_account,
                BitwardenString.privacy_zero_knowledge,
                BitwardenString.privacy_network,
                BitwardenString.privacy_backups,
            ),
            BitwardenString.no_responsibility_heading to
                listOf(BitwardenString.no_responsibility_text),
            BitwardenString.license_heading to listOf(BitwardenString.license_text),
        )
            .forEach { (heading, paragraphs) ->
                Spacer(modifier = Modifier.height(height = 16.dp))
                BitwardenListHeaderText(
                    label = stringResource(id = heading),
                    modifier = Modifier
                        .standardHorizontalMargin()
                        .padding(horizontal = 16.dp),
                )
                paragraphs.forEach {
                    Text(
                        text = stringResource(id = it),
                        style = BitwardenTheme.typography.bodyMedium,
                        color = BitwardenTheme.colorScheme.text.primary,
                        modifier = Modifier
                            .standardHorizontalMargin()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        BitwardenTextRow(
            text = stringResource(id = BitwardenString.license_gnu_gpl_v3),
            onClick = onLicenseClick,
            cardStyle = CardStyle.Full,
            isExternalLink = true,
            modifier = Modifier
                .standardHorizontalMargin()
                .fillMaxWidth()
                .testTag(tag = "LicenseRow"),
        )
        Spacer(modifier = Modifier.height(height = 16.dp))
        Spacer(modifier = Modifier.navigationBarsPadding())
    }
}

@Composable
private fun ColumnScope.CrashLogsCard(
    isVisible: Boolean,
    isEnabled: Boolean,
    onSubmitCrashLogsCheckedChange: (Boolean) -> Unit,
) {
    if (!isVisible) return
    BitwardenSwitch(
        label = stringResource(id = BitwardenString.submit_crash_logs),
        contentDescription = stringResource(id = BitwardenString.submit_crash_logs),
        isChecked = isEnabled,
        onCheckedChange = onSubmitCrashLogsCheckedChange,
        cardStyle = CardStyle.Full,
        modifier = Modifier
            .testTag(tag = "SubmitCrashLogsSwitch")
            .fillMaxWidth()
            .standardHorizontalMargin(),
    )
    Spacer(modifier = Modifier.height(height = 8.dp))
}

@Composable
private fun ColumnScope.FlightRecorderCard(
    isFlightRecorderEnabled: Boolean,
    logExpiration: Text?,
    onFlightRecorderCheckedChange: (Boolean) -> Unit,
    onFlightRecorderTooltipClick: () -> Unit,
    onViewRecordedLogsClick: () -> Unit,
) {
    BitwardenSwitch(
        label = stringResource(id = BitwardenString.flight_recorder),
        isChecked = isFlightRecorderEnabled,
        onCheckedChange = onFlightRecorderCheckedChange,
        helpData = BitwardenHelpButtonData(
            contentDescription = stringResource(id = BitwardenString.flight_recorder_help),
            onClick = onFlightRecorderTooltipClick,
            isExternalLink = true,
        ),
        subtext = logExpiration?.invoke(),
        cardStyle = CardStyle.Top(),
        modifier = Modifier
            .testTag(tag = "FlightRecorderSwitch")
            .fillMaxWidth()
            .standardHorizontalMargin(),
    )
    BitwardenPushRow(
        text = stringResource(id = BitwardenString.view_recorded_logs),
        onClick = onViewRecordedLogsClick,
        cardStyle = CardStyle.Bottom,
        modifier = Modifier
            .testTag(tag = "ViewRecordedLogs")
            .fillMaxWidth()
            .standardHorizontalMargin(),
    )
    Spacer(modifier = Modifier.height(height = 8.dp))
}

@Composable
private fun CopyRow(
    text: Text,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BitwardenTextRow(
        text = text(),
        onClick = onClick,
        withDivider = false,
        cardStyle = CardStyle.Top(),
        modifier = modifier,
    ) {
        Icon(
            painter = rememberVectorPainter(id = BitwardenDrawable.ic_copy),
            contentDescription = stringResource(id = BitwardenString.copy),
            tint = BitwardenTheme.colorScheme.icon.primary,
            modifier = Modifier.mirrorIfRtl(),
        )
    }
}
