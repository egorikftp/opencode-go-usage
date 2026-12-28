@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package com.egoriku.opencodegostatus.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.egoriku.opencodego.domain.UsageLevel
import com.egoriku.opencodego.domain.UsageWindow as DomainUsageWindow
import com.egoriku.opencodegostatus.R
import com.egoriku.opencodegostatus.data.AppLanguage
import com.egoriku.opencodegostatus.data.DeviceAuthorization
import com.egoriku.opencodegostatus.data.LatestRelease
import com.egoriku.opencodegostatus.data.Localization
import com.egoriku.opencodegostatus.data.SettingsStore
import com.egoriku.opencodegostatus.data.WidgetFormat
import com.egoriku.opencodegostatus.data.StoredErrorKind
import com.egoriku.opencodegostatus.data.WidgetState

internal enum class UpdateFailureKind { CHECK, DOWNLOAD, INSTALL }

internal sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data object UpToDate : UpdateCheckState
    data class Downloading(val release: LatestRelease, val progress: Int?) : UpdateCheckState
    data class Ready(val release: LatestRelease) : UpdateCheckState
    data class Failed(val kind: UpdateFailureKind) : UpdateCheckState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScreen(
    language: AppLanguage,
    apiKey: String,
    oauthSignedIn: Boolean,
    oauthEmail: String?,
    deviceLogin: DeviceAuthorization?,
    signInPending: Boolean,
    signInError: String?,
    intervalMinutes: Int,
    thresholdAlerts: Boolean,
    widgetFormat: WidgetFormat,
    state: WidgetState,
    nowMillis: Long,
    refreshing: Boolean,
    saved: Boolean,
    version: String,
    updateState: UpdateCheckState,
    onCheckUpdates: () -> Unit,
    onInstallUpdate: () -> Unit,
    onOpenConsole: () -> Unit,
    onAddWidget: () -> Unit,
    onApiKeyChange: (String) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onIntervalChange: (Int) -> Unit,
    onThresholdAlertsChange: (Boolean) -> Unit,
    onWidgetFormatChange: (WidgetFormat) -> Unit,
    onSave: () -> Unit,
    onRefresh: () -> Unit,
    onSignIn: () -> Unit,
    onOpenPage: () -> Unit,
    onCancelSignIn: () -> Unit,
    onSignOut: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                subtitle = { Text(stringResource(R.string.action_settings)) },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                StatusCard(
                    language = language,
                    state = state,
                    nowMillis = nowMillis,
                    refreshing = refreshing,
                    onRefresh = onRefresh,
                )
                AccountCard(
                    apiKey = apiKey,
                    oauthSignedIn = oauthSignedIn,
                    oauthEmail = oauthEmail,
                    deviceLogin = deviceLogin,
                    signInPending = signInPending,
                    signInError = signInError,
                    onApiKeyChange = onApiKeyChange,
                    onSignIn = onSignIn,
                    onOpenPage = onOpenPage,
                    onCancelSignIn = onCancelSignIn,
                    onSignOut = onSignOut,
                )
                PreferencesCard(
                    language = language,
                    intervalMinutes = intervalMinutes,
                    thresholdAlerts = thresholdAlerts,
                    widgetFormat = widgetFormat,
                    refreshing = refreshing,
                    saved = saved,
                    onLanguageChange = onLanguageChange,
                    onIntervalChange = onIntervalChange,
                    onThresholdAlertsChange = onThresholdAlertsChange,
                    onWidgetFormatChange = onWidgetFormatChange,
                    onSave = onSave,
                )
                ActionsCard(
                    version = version,
                    updateState = updateState,
                    onCheckUpdates = onCheckUpdates,
                    onInstallUpdate = onInstallUpdate,
                    onOpenConsole = onOpenConsole,
                    onAddWidget = onAddWidget,
                )
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    @DrawableRes icon: Int,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        modifier = Modifier.padding(10.dp).size(20.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                )
            }
            content()
        }
    }
}

@Composable
private fun StatusCard(
    language: AppLanguage,
    state: WidgetState,
    nowMillis: Long,
    refreshing: Boolean,
    onRefresh: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val refreshingLabel = stringResource(R.string.status_refreshing)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerHigh),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.status_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.weight(1f),
                )
                FilledTonalIconButton(
                    onClick = { if (!refreshing) onRefresh() },
                ) {
                    if (refreshing) {
                        LoadingIndicator(
                            modifier = Modifier
                                .size(24.dp)
                                .semantics { contentDescription = refreshingLabel },
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_refresh),
                            contentDescription = stringResource(R.string.action_refresh_now),
                        )
                    }
                }
            }

            val snapshot = state.snapshot
            if (snapshot == null) {
                val errorKind = state.errorKind
                if (errorKind != null) {
                    ErrorBanner(errorText(errorKind, state.errorDetail))
                } else {
                    Text(
                        text = stringResource(R.string.status_no_data),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            } else {
                snapshot.windows.forEachIndexed { index, window ->
                    if (index > 0) {
                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.55f))
                    }
                    MeterRow(
                        window = window,
                        language = language,
                        nowMillis = nowMillis,
                    )
                }

                if (state.errorKind != null) {
                    ErrorBanner(errorText(state.errorKind, state.errorDetail))
                }

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = colors.surfaceContainerHighest.copy(alpha = 0.7f),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        val endsAt = snapshot.endsAtEpochMillis
                        if (snapshot.cancelAtPeriodEnd) {
                            Text(
                                text = stringResource(R.string.widget_cancelled),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.error,
                            )
                        } else if (endsAt != null) {
                            Text(
                                text = stringResource(
                                    R.string.widget_until,
                                    Localization.formatDate(endsAt, language),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = stringResource(
                                if (snapshot.extraUsage) R.string.status_extra_on else R.string.status_extra_off,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                        state.updatedAtMillis?.let { updatedAt ->
                            Text(
                                text = stringResource(
                                    R.string.widget_updated,
                                    Localization.formatDateTime(updatedAt, language),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.fillMaxWidth().padding(14.dp),
        )
    }
}

@Composable
private fun MeterRow(
    window: DomainUsageWindow,
    language: AppLanguage,
    nowMillis: Long,
) {
    val accent = usageColor(window.level)
    val animatedProgress by animateFloatAsState(
        targetValue = window.progress.toFloat().coerceIn(0f, 1f),
        label = "usageProgress",
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = windowTitleText(window.id),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                )
                Text(
                    text = "${window.usedFormatted} / ${window.limitFormatted}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "${window.percent}%",
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = accent,
                textAlign = TextAlign.End,
            )
        }
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape),
            color = accent,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(
                    R.string.widget_resets,
                    Localization.formatSkeleton(window.resetsAtEpochMillis, "MMMdjmm", language),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = Localization.formatRemaining(nowMillis, window.resetsAtEpochMillis, language),
                style = MaterialTheme.typography.labelSmall,
                color = accent,
            )
        }
    }
}

@Suppress("DEPRECATION") // OutlinedTextField + PasswordVisualTransformation is still the stable API in Material3 1.5.
@Composable
private fun AccountCard(
    apiKey: String,
    oauthSignedIn: Boolean,
    oauthEmail: String?,
    deviceLogin: DeviceAuthorization?,
    signInPending: Boolean,
    signInError: String?,
    onApiKeyChange: (String) -> Unit,
    onSignIn: () -> Unit,
    onOpenPage: () -> Unit,
    onCancelSignIn: () -> Unit,
    onSignOut: () -> Unit,
) {
    SectionCard(title = stringResource(R.string.settings_account), icon = R.drawable.ic_account) {
        when {
            oauthSignedIn -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_account),
                            contentDescription = null,
                            modifier = Modifier.padding(10.dp).size(20.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_signed_in),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        if (!oauthEmail.isNullOrBlank()) {
                            Text(
                                text = oauthEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                FilledTonalButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_logout),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_sign_out))
                }
            }
            deviceLogin != null -> {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_device_code),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = deviceLogin.userCode,
                            style = MaterialTheme.typography.headlineMediumEmphasized,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 2.sp,
                        )
                        Text(
                            text = deviceLogin.verificationUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onOpenPage,
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Text(stringResource(R.string.settings_open_page))
                            }
                            TextButton(
                                onClick = onCancelSignIn,
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                ),
                            ) {
                                Text(stringResource(R.string.settings_cancel))
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LoadingIndicator(
                                modifier = Modifier.size(20.dp),
                                color = LocalContentColor.current,
                            )
                            Text(
                                text = stringResource(R.string.settings_signing_in),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
            signInPending -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LoadingIndicator(modifier = Modifier.size(28.dp))
                    Text(
                        text = stringResource(R.string.settings_signing_in),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            else -> {
                Button(
                    onClick = onSignIn,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_account),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_sign_in))
                }
            }
        }
        signInError?.let { detail ->
            ErrorBanner(signInErrorText(detail))
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

        OutlinedTextField(
            value = apiKey,
            onValueChange = onApiKeyChange,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            label = { Text(stringResource(R.string.settings_api_key)) },
            placeholder = { Text(stringResource(R.string.settings_api_key_placeholder)) },
            supportingText = { Text(stringResource(R.string.settings_api_key_hint)) },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_key),
                    contentDescription = null,
                )
            },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
    }
}

@Composable
private fun PreferencesCard(
    language: AppLanguage,
    intervalMinutes: Int,
    thresholdAlerts: Boolean,
    widgetFormat: WidgetFormat,
    refreshing: Boolean,
    saved: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onIntervalChange: (Int) -> Unit,
    onThresholdAlertsChange: (Boolean) -> Unit,
    onWidgetFormatChange: (WidgetFormat) -> Unit,
    onSave: () -> Unit,
) {
    SectionCard(title = stringResource(R.string.settings_preferences), icon = R.drawable.ic_settings) {
        ChoiceRow(
            title = stringResource(R.string.settings_language),
            options = AppLanguage.entries,
            selected = language,
            label = { languageLabel(it) },
            onSelect = onLanguageChange,
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .toggleable(
                    value = thresholdAlerts,
                    role = Role.Switch,
                    onValueChange = onThresholdAlertsChange,
                )
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_notifications),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.alerts_title),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.alerts_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = thresholdAlerts,
                onCheckedChange = null,
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

        ChoiceRow(
            title = stringResource(R.string.settings_refresh),
            options = SettingsStore.REFRESH_INTERVAL_OPTIONS,
            selected = intervalMinutes,
            label = { intervalLabel(it) },
            onSelect = onIntervalChange,
        )
        ChoiceRow(
            title = stringResource(R.string.settings_widget_format),
            options = WidgetFormat.entries,
            selected = widgetFormat,
            label = { widgetFormatLabel(it) },
            onSelect = onWidgetFormatChange,
        )

        Button(
            onClick = onSave,
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier.fillMaxWidth(),
            enabled = !refreshing,
        ) {
            Icon(
                painter = painterResource(if (saved) R.drawable.ic_check else R.drawable.ic_save),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(if (saved) R.string.action_saved else R.string.action_save))
        }
    }
}

@Composable
private fun ActionsCard(
    version: String,
    updateState: UpdateCheckState,
    onCheckUpdates: () -> Unit,
    onInstallUpdate: () -> Unit,
    onOpenConsole: () -> Unit,
    onAddWidget: () -> Unit,
) {
    SectionCard(title = stringResource(R.string.settings_actions), icon = R.drawable.ic_console) {
        FilledTonalButton(
            onClick = onOpenConsole,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_console),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.action_open_console))
        }
        FilledTonalButton(
            onClick = onAddWidget,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_widgets),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.action_add_widget))
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.app_version, version),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onCheckUpdates,
                enabled = updateState !is UpdateCheckState.Checking &&
                    updateState !is UpdateCheckState.Downloading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_update),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_check_updates))
            }
            when (updateState) {
                UpdateCheckState.Idle -> Unit
                UpdateCheckState.Checking -> UpdateStatusRow(
                    text = stringResource(R.string.update_checking),
                    busy = true,
                )
                UpdateCheckState.UpToDate -> UpdateStatusRow(
                    text = stringResource(R.string.update_up_to_date),
                    busy = false,
                )
                is UpdateCheckState.Downloading -> Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    UpdateStatusRow(
                        text = stringResource(R.string.update_downloading, updateState.release.tag),
                        busy = updateState.progress == null,
                    )
                    updateState.progress?.let { progress ->
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                is UpdateCheckState.Ready -> Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.update_ready, updateState.release.tag),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onInstallUpdate,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_update),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_install_update))
                    }
                }
                is UpdateCheckState.Failed -> Text(
                    text = updateFailureText(updateState.kind),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun <T> ChoiceRow(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(option) },
                    label = { Text(label(option)) },
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

@Composable
private fun usageColor(level: UsageLevel): Color {
    val dark = isSystemInDarkTheme()
    return when (level) {
        UsageLevel.NORMAL -> MaterialTheme.colorScheme.primary
        UsageLevel.WARNING -> if (dark) Color(0xFFF3C14B) else Color(0xFF8A5A00)
        UsageLevel.CRITICAL -> MaterialTheme.colorScheme.error
    }
}

@Composable
private fun windowTitleText(id: String): String = when (id) {
    "fiveHour" -> stringResource(R.string.window_five_hour)
    "week" -> stringResource(R.string.window_week)
    "month" -> stringResource(R.string.window_month)
    else -> id
}

@Composable
private fun languageLabel(language: AppLanguage): String = when (language) {
    AppLanguage.SYSTEM -> stringResource(R.string.language_system)
    AppLanguage.ENGLISH -> "English"
    AppLanguage.RUSSIAN -> "Русский"
}

@Composable
private fun intervalLabel(minutes: Int): String = when (minutes) {
    15 -> stringResource(R.string.interval_15m)
    30 -> stringResource(R.string.interval_30m)
    60 -> stringResource(R.string.interval_1h)
    180 -> stringResource(R.string.interval_3h)
    1440 -> stringResource(R.string.interval_1d)
    else -> "$minutes min"
}

@Composable
private fun widgetFormatLabel(format: WidgetFormat): String = stringResource(
    when (format) {
        WidgetFormat.FULL -> R.string.widget_format_full
        WidgetFormat.MONTH -> R.string.widget_format_month
    },
)

@Composable
private fun signInErrorText(detail: String): String {
    val localized = when (detail) {
        "expired_token" -> stringResource(R.string.oauth_error_expired_token)
        "access_denied" -> stringResource(R.string.oauth_error_access_denied)
        "invalid_grant" -> stringResource(R.string.oauth_error_invalid_grant)
        "slow_down" -> stringResource(R.string.oauth_error_slow_down)
        else -> detail
    }
    return stringResource(R.string.settings_sign_in_error, localized)
}

@Composable
private fun errorText(kind: StoredErrorKind, detail: String?): String = when (kind) {
    StoredErrorKind.NOT_CONFIGURED -> stringResource(R.string.error_not_configured)
    StoredErrorKind.INVALID_KEY -> stringResource(R.string.error_invalid_key)
    StoredErrorKind.SESSION_EXPIRED -> stringResource(R.string.error_session_expired)
    StoredErrorKind.NO_GO_SUBSCRIPTION -> stringResource(R.string.error_no_go)
    StoredErrorKind.INVALID_RESPONSE -> stringResource(R.string.error_invalid_response)
    StoredErrorKind.NETWORK -> stringResource(R.string.error_network, detail.orEmpty())
    StoredErrorKind.SERVER -> stringResource(
        R.string.error_server,
        detail?.toIntOrNull() ?: 0,
    )
    StoredErrorKind.OTHER -> stringResource(R.string.error_other, detail.orEmpty())
}

@Composable
private fun UpdateStatusRow(text: String, busy: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (busy) {
            LoadingIndicator(modifier = Modifier.size(20.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun updateFailureText(kind: UpdateFailureKind): String = stringResource(
    when (kind) {
        UpdateFailureKind.CHECK -> R.string.update_error
        UpdateFailureKind.DOWNLOAD -> R.string.update_download_error
        UpdateFailureKind.INSTALL -> R.string.update_install_error
    },
)
