package com.bachatgat.app.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlayUpdateUiState(
    val isPlayUpdateAvailable: Boolean = false,
    val isUpdateDownloaded: Boolean = false,
    val isChecking: Boolean = false,
    val availableVersionCode: Int? = null
)

/**
 * Official Google Play In-App Updates helper (100% Play Policy compliant).
 * Handles USB/sideload installs safely without crashing when Play Store metadata is absent.
 */
class PlayInAppUpdateManager(context: Context) {

    private val appContext = context.applicationContext
    private val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(appContext)
    private var cachedUpdateInfo: AppUpdateInfo? = null

    private val _state = MutableStateFlow(PlayUpdateUiState())
    val state: StateFlow<PlayUpdateUiState> = _state.asStateFlow()

    private val installStateListener = InstallStateUpdatedListener { installState ->
        when (installState.installStatus()) {
            InstallStatus.DOWNLOADED -> {
                _state.value = _state.value.copy(
                    isUpdateDownloaded = true,
                    isPlayUpdateAvailable = false
                )
            }
            InstallStatus.INSTALLED, InstallStatus.CANCELED, InstallStatus.FAILED -> {
                if (installState.installStatus() == InstallStatus.INSTALLED) {
                    _state.value = PlayUpdateUiState()
                }
            }
            else -> Unit
        }
    }

    fun startListening() {
        runCatching { appUpdateManager.registerListener(installStateListener) }
    }

    fun stopListening() {
        runCatching { appUpdateManager.unregisterListener(installStateListener) }
    }

    fun checkForUpdate(
        launcher: ActivityResultLauncher<IntentSenderRequest>? = null,
        forceImmediate: Boolean = false,
        autoStartPrompt: Boolean = false,
        onResultMessage: ((String) -> Unit)? = null
    ) {
        _state.value = _state.value.copy(isChecking = true)
        appUpdateManager.appUpdateInfo
            .addOnSuccessListener { info ->
                cachedUpdateInfo = info
                val downloaded = info.installStatus() == InstallStatus.DOWNLOADED
                val available = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                val inProgress = info.updateAvailability() ==
                    UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS

                _state.value = PlayUpdateUiState(
                    isPlayUpdateAvailable = available,
                    isUpdateDownloaded = downloaded,
                    isChecking = false,
                    availableVersionCode = if (available) info.availableVersionCode() else null
                )

                if (launcher != null && inProgress && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
                    startFlow(info, AppUpdateType.IMMEDIATE, launcher)
                    return@addOnSuccessListener
                }

                if (autoStartPrompt && launcher != null && available && !downloaded) {
                    val wantImmediate = forceImmediate || info.updatePriority() >= 4
                    val type = when {
                        wantImmediate && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
                        info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> AppUpdateType.FLEXIBLE
                        info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
                        else -> null
                    }
                    if (type != null) {
                        startFlow(info, type, launcher)
                    }
                } else if (onResultMessage != null) {
                    when {
                        downloaded -> onResultMessage("अपडेट डाउनलोड झाले आहे. रीस्टार्ट करा.")
                        available -> onResultMessage("Play Store वर नवीन आवृत्ती उपलब्ध आहे.")
                        else -> onResultMessage("तुमचे अ‍ॅप आधीच नवीनतम आवृत्तीवर आहे.")
                    }
                }
            }
            .addOnFailureListener {
                _state.value = _state.value.copy(isChecking = false)
                onResultMessage?.invoke("सध्या अद्यतन तपासता आले नाही (USB इन्स्टॉल असल्यास Play Store वरून उघडा).")
            }
    }

    fun startAvailableUpdate(
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        forceImmediate: Boolean = false
    ) {
        val info = cachedUpdateInfo
        if (info != null && info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE) {
            val type = when {
                forceImmediate && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
                info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> AppUpdateType.FLEXIBLE
                info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
                else -> null
            }
            if (type != null) {
                startFlow(info, type, launcher)
                return
            }
        }
        openPlayStoreListing()
    }

    fun completeFlexibleUpdate() {
        runCatching { appUpdateManager.completeUpdate() }
    }

    fun openPlayStoreListing() {
        val pkg = appContext.packageName
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$pkg")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { appContext.startActivity(webIntent) }
        }
    }

    private fun startFlow(
        info: AppUpdateInfo,
        updateType: Int,
        launcher: ActivityResultLauncher<IntentSenderRequest>
    ) {
        runCatching {
            val options = AppUpdateOptions.newBuilder(updateType).build()
            appUpdateManager.startUpdateFlowForResult(info, launcher, options)
        }.onFailure {
            openPlayStoreListing()
        }
    }
}
