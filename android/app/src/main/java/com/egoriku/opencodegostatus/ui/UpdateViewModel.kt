package com.egoriku.opencodegostatus.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.egoriku.opencodego.domain.VersionComparator
import com.egoriku.opencodegostatus.data.LatestRelease
import com.egoriku.opencodegostatus.data.UpdateChecker
import com.egoriku.opencodegostatus.data.UpdateDownloader
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class UpdateFailureKind { CHECK, DOWNLOAD, INSTALL }

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data object UpToDate : UpdateCheckState
    data class Downloading(val release: LatestRelease, val progress: Int?) : UpdateCheckState
    data class Ready(val release: LatestRelease) : UpdateCheckState
    data class Failed(val kind: UpdateFailureKind) : UpdateCheckState
}

class UpdateViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext

    val currentVersion: String = runCatching {
        appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName
    }.getOrNull() ?: "0.1.0"

    private val _state = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val state: StateFlow<UpdateCheckState> = _state.asStateFlow()

    private val _downloadedApk = MutableStateFlow<File?>(null)
    val downloadedApk: StateFlow<File?> = _downloadedApk.asStateFlow()

    private val _installPrompt = MutableStateFlow<LatestRelease?>(null)
    val installPrompt: StateFlow<LatestRelease?> = _installPrompt.asStateFlow()

    private var updateJob: Job? = null
    private var promptedTag: String? = null
    private var launched = false

    fun checkOnLaunch() {
        if (launched) return
        launched = true
        checkForUpdates()
    }

    fun checkForUpdates() {
        val current = _state.value
        if (current is UpdateCheckState.Ready) {
            if (_downloadedApk.value?.isFile == true) _installPrompt.value = current.release
            return
        }
        if (current is UpdateCheckState.Checking ||
            current is UpdateCheckState.Downloading ||
            updateJob?.isActive == true
        ) {
            return
        }
        updateJob = viewModelScope.launch {
            _state.value = UpdateCheckState.Checking
            val release = UpdateChecker.latest()
            if (release == null) {
                _state.value = UpdateCheckState.Failed(UpdateFailureKind.CHECK)
                return@launch
            }
            if (!VersionComparator().isNewer(release.tag, currentVersion)) {
                _state.value = UpdateCheckState.UpToDate
                return@launch
            }
            _state.value = UpdateCheckState.Downloading(release, null)
            val apk = UpdateDownloader.downloadApk(appContext, release) { progress ->
                val state = _state.value
                if (state is UpdateCheckState.Downloading && state.release.tag == release.tag) {
                    _state.value = UpdateCheckState.Downloading(release, progress)
                }
            }
            if (apk == null) {
                _state.value = UpdateCheckState.Failed(UpdateFailureKind.DOWNLOAD)
                return@launch
            }
            _downloadedApk.value = apk
            _state.value = UpdateCheckState.Ready(release)
            if (promptedTag != release.tag) {
                promptedTag = release.tag
                _installPrompt.value = release
            }
        }
    }

    fun dismissInstallPrompt() {
        _installPrompt.value = null
    }

    fun markInstallFailed() {
        _state.value = UpdateCheckState.Failed(UpdateFailureKind.INSTALL)
    }
}
