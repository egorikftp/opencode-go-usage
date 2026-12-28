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
import com.egoriku.opencodegostatus.data.AppStrings
import com.egoriku.opencodegostatus.data.DeviceAuthorization
import com.egoriku.opencodegostatus.data.LatestRelease
import com.egoriku.opencodegostatus.data.Localization
import com.egoriku.opencodegostatus.data.SettingsStore
import com.egoriku.opencodegostatus.data.WidgetFormat
import com.egoriku.opencodegostatus.data.WidgetState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScreen(
    strings: AppStrings,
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
    updateStatus: String?,
    latestRelease: LatestRelease?,
    onCheckUpdates: () -> Unit,
    onOpenRelease: () -> Unit,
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
                title = { Text(strings.appName) },
                subtitle = { Text(strings.settings) },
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
                    strings = strings,
                    language = language,
                    state = state,
                    nowMillis = nowMillis,
                    refreshing = refreshing,
                    onRefresh = onRefresh,
                )
                AccountCard(
                    strings = strings,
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
                    strings = strings,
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
                    strings = strings,
                    version = version,
                    updateStatus = updateStatus,
                    latestRelease = latestRelease,
                    onCheckUpdates = onCheckUpdates,
                    onOpenRelease = onOpenRelease,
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
    strings: AppStrings,
    language: AppLanguage,
    state: WidgetState,
    nowMillis: Long,
    refreshing: Boolean,
    onRefresh: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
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
                    text = strings.statusTitle,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.weight(1f),
                )
                if (refreshing) {
                    LoadingIndicator(
                        modifier = Modifier
                            .size(32.dp)
                            .semantics { contentDescription = strings.statusRefreshing },
                    )
                } else {
                    FilledTonalIconButton(onClick = onRefresh) {
                        Icon(
                            painter = painterResource(R.drawable.ic_refresh),
                            contentDescription = strings.refreshNow,
                        )
                    }
                }
            }

            val snapshot = state.snapshot
            if (snapshot == null) {
                val errorKind = state.errorKind
                if (errorKind != null) {
                    ErrorBanner(strings.error(errorKind, state.errorDetail))
                } else {
                    Text(
                        text = strings.statusNoData,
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
                        strings = strings,
                        language = language,
                        nowMillis = nowMillis,
                    )
                }

                if (state.errorKind != null) {
                    ErrorBanner(strings.error(state.errorKind, state.errorDetail))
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
                                text = strings.statusCancelled,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.error,
                            )
                        } else if (endsAt != null) {
                            Text(
                                text = strings.until(Localization.formatDate(endsAt, language)),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = if (snapshot.extraUsage) strings.statusExtraOn else strings.statusExtraOff,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                        state.updatedAtMillis?.let { updatedAt ->
                            Text(
                                text = strings.updated(Localization.formatDateTime(updatedAt, language)),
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
    strings: AppStrings,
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
                    text = strings.windowTitle(window.id),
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
                text = strings.resets(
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
    strings: AppStrings,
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
    SectionCard(title = strings.settingsAccount, icon = R.drawable.ic_account) {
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
                            text = strings.settingsSignedIn,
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
                    Text(strings.settingsSignOut)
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
                            text = strings.settingsDeviceCode,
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
                                Text(strings.settingsOpenPage)
                            }
                            TextButton(
                                onClick = onCancelSignIn,
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                ),
                            ) {
                                Text(strings.settingsCancel)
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
                                text = strings.settingsSigningIn,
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
                        text = strings.settingsSigningIn,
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
                    Text(strings.settingsSignIn)
                }
            }
        }
        signInError?.let { detail ->
            ErrorBanner(strings.signInError(detail))
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

        OutlinedTextField(
            value = apiKey,
            onValueChange = onApiKeyChange,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            label = { Text(strings.settingsApiKey) },
            placeholder = { Text(strings.settingsApiKeyPlaceholder) },
            supportingText = { Text(strings.settingsApiKeyHint) },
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
    strings: AppStrings,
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
    SectionCard(title = strings.settingsPreferences, icon = R.drawable.ic_settings) {
        ChoiceRow(
            title = strings.settingsLanguage,
            options = AppLanguage.entries,
            selected = language,
            label = { strings.languageLabel(it) },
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
                    text = strings.alertsTitle,
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = strings.alertsHint,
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
            title = strings.settingsRefresh,
            options = SettingsStore.REFRESH_INTERVAL_OPTIONS,
            selected = intervalMinutes,
            label = { strings.intervalLabel(it) },
            onSelect = onIntervalChange,
        )
        ChoiceRow(
            title = strings.settingsWidgetFormat,
            options = WidgetFormat.entries,
            selected = widgetFormat,
            label = { strings.widgetFormatLabel(it) },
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
            Text(if (saved) strings.saved else strings.save)
        }
    }
}

@Composable
private fun ActionsCard(
    strings: AppStrings,
    version: String,
    updateStatus: String?,
    latestRelease: LatestRelease?,
    onCheckUpdates: () -> Unit,
    onOpenRelease: () -> Unit,
    onOpenConsole: () -> Unit,
    onAddWidget: () -> Unit,
) {
    SectionCard(title = strings.settingsActions, icon = R.drawable.ic_console) {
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
            Text(strings.console)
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
            Text(strings.addWidget)
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = strings.appVersion(version),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onCheckUpdates,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_update),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(strings.actionCheckUpdates)
            }
            updateStatus?.let { status ->
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            latestRelease?.let { release ->
                TextButton(
                    onClick = onOpenRelease,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(strings.updateAvailable(release.tag))
                }
            }
        }
    }
}

@Composable
private fun <T> ChoiceRow(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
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
        UsageLevel.WARNING -> if (dark) Color(0xFFD4A857) else Color(0xFF9A6B24)
        UsageLevel.CRITICAL -> MaterialTheme.colorScheme.error
    }
}
