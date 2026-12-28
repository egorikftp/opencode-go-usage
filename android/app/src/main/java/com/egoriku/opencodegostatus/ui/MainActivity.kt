package com.egoriku.opencodegostatus.ui

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.glance.appwidget.updateAll
import com.egoriku.opencodego.domain.DevicePollPolicy
import com.egoriku.opencodego.domain.VersionComparator
import com.egoriku.opencodegostatus.data.ApkInstaller
import com.egoriku.opencodegostatus.data.AuthRepository
import com.egoriku.opencodegostatus.data.DeviceAuthorization
import com.egoriku.opencodegostatus.data.LatestRelease
import com.egoriku.opencodegostatus.data.Localization
import com.egoriku.opencodegostatus.data.SettingsStore
import com.egoriku.opencodegostatus.data.StatusRepository
import com.egoriku.opencodegostatus.data.UpdateChecker
import com.egoriku.opencodegostatus.data.UpdateDownloader
import com.egoriku.opencodegostatus.data.WidgetScheduler
import com.egoriku.opencodegostatus.widget.OpenCodeGoWidget
import com.egoriku.opencodegostatus.widget.OpenCodeGoWidgetReceiver
import com.egoriku.opencodegostatus.R
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContext = applicationContext

        setContent {
            val context = LocalContext.current
            val store = remember { SettingsStore(appContext) }
            var language by remember { mutableStateOf(store.language) }
            val localizedContext = remember(language) {
                Localization.localizedContext(appContext, language)
            }
            var apiKey by remember { mutableStateOf(store.apiKey) }
            var intervalMinutes by remember { mutableIntStateOf(store.refreshIntervalMinutes) }
            var thresholdAlerts by remember { mutableStateOf(store.thresholdAlerts) }
            val notificationPermission = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                thresholdAlerts = granted
                store.thresholdAlerts = granted
            }
            fun setAlerts(enabled: Boolean) {
                if (enabled && Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(
                        appContext,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    thresholdAlerts = enabled
                    store.thresholdAlerts = enabled
                }
            }
            var widgetFormat by remember { mutableStateOf(store.widgetFormat) }
            var widgetState by remember { mutableStateOf(store.loadWidgetState()) }
            var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
            var refreshing by remember { mutableStateOf(false) }
            var saved by remember { mutableStateOf(false) }
            var oauthSignedIn by remember { mutableStateOf(store.hasOAuth) }
            var oauthEmail by remember { mutableStateOf(store.oauthEmail) }
            var deviceLogin by remember { mutableStateOf<DeviceAuthorization?>(null) }
            var signInPending by remember { mutableStateOf(false) }
            var signInError by remember { mutableStateOf<String?>(null) }
            var signInJob by remember { mutableStateOf<Job?>(null) }
            var signInGeneration by remember { mutableIntStateOf(0) }
            var updateState by remember { mutableStateOf<UpdateCheckState>(UpdateCheckState.Idle) }
            var downloadedApk by remember { mutableStateOf<File?>(null) }
            var updateJob by remember { mutableStateOf<Job?>(null) }
            var showInstallDialog by remember { mutableStateOf<LatestRelease?>(null) }
            var promptedUpdateTag by rememberSaveable { mutableStateOf<String?>(null) }
            val currentVersion = remember {
                runCatching {
                    appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName
                }.getOrNull() ?: "0.1.0"
            }
            val scope = rememberCoroutineScope()
            val unknownSourcesLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) {
                if (ApkInstaller.canInstall(appContext)) {
                    downloadedApk?.let { file ->
                        if (!ApkInstaller.install(appContext, file)) {
                            updateState = UpdateCheckState.Failed(UpdateFailureKind.INSTALL)
                        }
                    }
                }
            }

            fun startUpdateCheck() {
                val current = updateState
                if (current is UpdateCheckState.Ready) {
                    if (downloadedApk?.isFile == true) showInstallDialog = current.release
                    return
                }
                if (current is UpdateCheckState.Checking ||
                    current is UpdateCheckState.Downloading ||
                    updateJob?.isActive == true
                ) {
                    return
                }
                updateJob = scope.launch {
                    updateState = UpdateCheckState.Checking
                    val release = UpdateChecker.latest()
                    if (release == null) {
                        updateState = UpdateCheckState.Failed(UpdateFailureKind.CHECK)
                        return@launch
                    }
                    if (!VersionComparator().isNewer(release.tag, currentVersion)) {
                        updateState = UpdateCheckState.UpToDate
                        return@launch
                    }
                    updateState = UpdateCheckState.Downloading(release, null)
                    val apk = UpdateDownloader.downloadApk(appContext, release) { progress ->
                        val state = updateState
                        if (state is UpdateCheckState.Downloading && state.release.tag == release.tag) {
                            updateState = UpdateCheckState.Downloading(release, progress)
                        }
                    }
                    if (apk == null) {
                        updateState = UpdateCheckState.Failed(UpdateFailureKind.DOWNLOAD)
                        return@launch
                    }
                    downloadedApk = apk
                    updateState = UpdateCheckState.Ready(release)
                    if (promptedUpdateTag != release.tag) {
                        promptedUpdateTag = release.tag
                        showInstallDialog = release
                    }
                }
            }

            fun installUpdate() {
                val file = downloadedApk?.takeIf { it.isFile } ?: run {
                    updateState = UpdateCheckState.Failed(UpdateFailureKind.INSTALL)
                    return
                }
                if (!ApkInstaller.canInstall(appContext)) {
                    unknownSourcesLauncher.launch(ApkInstaller.installPermissionIntent(appContext))
                    return
                }
                if (!ApkInstaller.install(appContext, file)) {
                    updateState = UpdateCheckState.Failed(UpdateFailureKind.INSTALL)
                }
            }

            fun refresh() {
                if (refreshing) return
                refreshing = true
                scope.launch {
                    try {
                        StatusRepository(appContext).refresh()
                    } finally {
                        withContext(NonCancellable) {
                            try {
                                OpenCodeGoWidget().updateAll(appContext)
                            } catch (_: Exception) {
                                // The launcher may have no widgets left.
                            }
                        }
                        widgetState = store.loadWidgetState()
                        oauthSignedIn = store.hasOAuth
                        oauthEmail = store.oauthEmail
                        refreshing = false
                    }
                }
            }

            fun openUrl(url: String) {
                ExternalLinks.openInBrowser(appContext, url)
            }

            fun openAuthUrl(url: String) {
                ExternalLinks.openAuthPage(context, url)
            }

            fun launchSignInFlow(initialDevice: DeviceAuthorization?, openBrowser: Boolean) {
                val generation = ++signInGeneration
                signInJob?.cancel()
                signInError = null
                signInPending = true
                deviceLogin = initialDevice
                signInJob = scope.launch {
                    val auth = AuthRepository(appContext)
                    val device = initialDevice ?: try {
                        auth.requestDeviceCode()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        if (generation == signInGeneration) {
                            signInError = e.message ?: e.javaClass.simpleName
                            signInPending = false
                            signInJob = null
                        }
                        return@launch
                    }
                    if (generation != signInGeneration) return@launch
                    if (initialDevice == null) {
                        store.savePendingDevice(device)
                        deviceLogin = device
                    }
                    if (openBrowser) openAuthUrl(device.verificationUrl)
                    val policy = DevicePollPolicy(device.expiresAtMillis, device.intervalSeconds)
                    var terminalError: String? = null
                    while (isActive) {
                        val now = System.currentTimeMillis()
                        if (policy.isExpired(now)) {
                            terminalError = "expired_token"
                            break
                        }
                        delay(policy.nextDelayMillis(now))
                        if (policy.isExpired(System.currentTimeMillis())) {
                            terminalError = "expired_token"
                            break
                        }
                        val token = try {
                            auth.pollToken(device.deviceCode)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: IOException) {
                            // Transient network/5xx failure: keep polling until expiry.
                            continue
                        } catch (e: Exception) {
                            terminalError = e.message ?: e.javaClass.simpleName
                            break
                        }
                        when (token.error) {
                            null -> {
                                val access = token.accessToken
                                if (access != null && auth.completeSignIn(token)) {
                                    if (generation == signInGeneration) {
                                        store.clearPendingDevice()
                                        oauthSignedIn = true
                                        oauthEmail = store.oauthEmail
                                        deviceLogin = null
                                        signInError = null
                                        saved = false
                                        signInPending = false
                                        signInJob = null
                                        scope.launch {
                                            val email = auth.fetchAndStoreEmail(access)
                                            if (email != null && generation == signInGeneration) {
                                                oauthEmail = email
                                            }
                                        }
                                        refresh()
                                    }
                                    return@launch
                                }
                                terminalError = "invalid_response"
                                break
                            }
                            "authorization_pending" -> Unit
                            "slow_down" -> policy.slowDown()
                            "invalid_response" -> Unit
                            else -> {
                                terminalError = token.errorDescription ?: token.error
                                break
                            }
                        }
                    }
                    if (generation == signInGeneration) {
                        signInError = terminalError
                        signInPending = false
                        deviceLogin = null
                        signInJob = null
                        if (terminalError != null) store.clearPendingDevice()
                    }
                }
            }

            fun startSignIn() {
                if (signInPending) return
                launchSignInFlow(initialDevice = null, openBrowser = true)
            }

            fun cancelSignIn() {
                signInGeneration++
                signInJob?.cancel()
                signInJob = null
                signInPending = false
                deviceLogin = null
                signInError = null
                store.clearPendingDevice()
            }

            LaunchedEffect(Unit) {
                val pending = store.loadPendingDevice()
                if (pending != null) {
                    if (store.hasOAuth) {
                        store.clearPendingDevice()
                    } else {
                        launchSignInFlow(initialDevice = pending, openBrowser = false)
                    }
                }
                if (store.hasCredentials) refresh()
                startUpdateCheck()
                while (isActive) {
                    delay(60_000)
                    nowMillis = System.currentTimeMillis()
                }
            }

            LaunchedEffect(saved) {
                if (saved) {
                    delay(2000)
                    saved = false
                }
            }

            CompositionLocalProvider(LocalContext provides localizedContext) {
                OpenCodeGoTheme {
                    SettingsScreen(
                        language = language,
                        apiKey = apiKey,
                        oauthSignedIn = oauthSignedIn,
                        oauthEmail = oauthEmail,
                        deviceLogin = deviceLogin,
                        signInPending = signInPending,
                        signInError = signInError,
                        intervalMinutes = intervalMinutes,
                        thresholdAlerts = thresholdAlerts,
                        widgetFormat = widgetFormat,
                        state = widgetState,
                        nowMillis = nowMillis,
                        refreshing = refreshing,
                        saved = saved,
                        version = currentVersion,
                        updateState = updateState,
                        onCheckUpdates = { startUpdateCheck() },
                        onInstallUpdate = { installUpdate() },
                        onOpenConsole = { openUrl("https://opencode.ai/console") },
                        onAddWidget = {
                            val manager = AppWidgetManager.getInstance(appContext)
                            val requested = Build.VERSION.SDK_INT >= 26 &&
                                manager.isRequestPinAppWidgetSupported &&
                                manager.requestPinAppWidget(
                                    ComponentName(appContext, OpenCodeGoWidgetReceiver::class.java),
                                    null,
                                    null,
                                )
                            if (!requested) {
                                Toast.makeText(
                                    appContext,
                                    localizedContext.getString(R.string.widget_pin_unavailable),
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        },
                        onApiKeyChange = {
                            apiKey = it
                            saved = false
                        },
                        onLanguageChange = {
                            language = it
                            saved = false
                        },
                        onIntervalChange = {
                            intervalMinutes = it
                            saved = false
                        },
                        onThresholdAlertsChange = { setAlerts(it) },
                        onWidgetFormatChange = {
                            widgetFormat = it
                            saved = false
                        },
                        onSave = {
                            store.apiKey = apiKey.trim()
                            store.language = language
                            store.refreshIntervalMinutes = intervalMinutes
                            store.widgetFormat = widgetFormat
                            WidgetScheduler.schedule(appContext, intervalMinutes)
                            saved = true
                            refresh()
                            scope.launch { OpenCodeGoWidget().updateAll(appContext) }
                        },
                        onRefresh = { refresh() },
                        onSignIn = { startSignIn() },
                        onOpenPage = { deviceLogin?.let { openAuthUrl(it.verificationUrl) } },
                        onCancelSignIn = { cancelSignIn() },
                        onSignOut = {
                            cancelSignIn()
                            scope.launch {
                                val auth = AuthRepository(appContext)
                                auth.revoke()
                                store.clearOAuth()
                                oauthSignedIn = false
                                oauthEmail = null
                                refresh()
                            }
                        },
                    )
                    showInstallDialog?.let { release ->
                        AlertDialog(
                            onDismissRequest = { showInstallDialog = null },
                            title = {
                                Text(stringResource(R.string.update_install_title, release.tag))
                            },
                            text = { Text(stringResource(R.string.update_install_message)) },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        showInstallDialog = null
                                        installUpdate()
                                    },
                                ) {
                                    Text(stringResource(R.string.action_install_update))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showInstallDialog = null }) {
                                    Text(stringResource(R.string.action_later))
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
