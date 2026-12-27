package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CaffeinePreferencesRepository
import com.example.data.CaffeineSettings
import com.example.service.CaffeineKeepAwakeService
import com.example.service.CaffeineRuntimeState
import com.example.service.CaffeineStateHolder
import com.example.system.LauncherVisibilityManager
import com.example.system.TileAddStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CaffeineUiState(
    val runtime: CaffeineRuntimeState = CaffeineRuntimeState(),
    val settings: CaffeineSettings = CaffeineSettings(),
    val isLauncherIconHidden: Boolean = false,
    val showHideIconConfirmation: Boolean = false,
    val tileAddStatus: TileAddStatus = TileAddStatus.IDLE,
    val supportsOneTapTileAdd: Boolean = LauncherVisibilityManager.supportsOneTapTilePlacement(),
    val showManualGuide: Boolean = false,
    val needsNotificationPermission: Boolean = false,
    val notificationBannerDismissed: Boolean = false,
)

class CaffeineViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val preferencesRepository = CaffeinePreferencesRepository(appContext)

    private val isLauncherIconHiddenFlow = MutableStateFlow(
        LauncherVisibilityManager.isLauncherIconHidden(appContext),
    )
    private val showHideIconConfirmFlow = MutableStateFlow(false)
    private val tileAddStatusFlow = MutableStateFlow(TileAddStatus.IDLE)
    private val showManualGuideFlow = MutableStateFlow(false)
    private val needsNotificationPermissionFlow = MutableStateFlow(checkNeedsNotificationPermission())
    private val notificationBannerDismissedFlow = MutableStateFlow(false)

    val uiState: StateFlow<CaffeineUiState> = combine(
        CaffeineStateHolder.state,
        preferencesRepository.settingsFlow,
        isLauncherIconHiddenFlow,
        showHideIconConfirmFlow,
        tileAddStatusFlow,
        showManualGuideFlow,
        needsNotificationPermissionFlow,
        notificationBannerDismissedFlow,
    ) { values ->
        val runtime = values[0] as CaffeineRuntimeState
        val settings = values[1] as CaffeineSettings
        val launcherHidden = values[2] as Boolean
        val showConfirm = values[3] as Boolean
        val tileStatus = values[4] as TileAddStatus
        val manualGuide = values[5] as Boolean
        val needsNotif = values[6] as Boolean
        val notifDismissed = values[7] as Boolean
        CaffeineUiState(
            runtime = runtime,
            settings = settings,
            isLauncherIconHidden = launcherHidden,
            showHideIconConfirmation = showConfirm,
            tileAddStatus = tileStatus,
            supportsOneTapTileAdd = LauncherVisibilityManager.supportsOneTapTilePlacement(),
            showManualGuide = manualGuide,
            needsNotificationPermission = needsNotif,
            notificationBannerDismissed = notifDismissed,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CaffeineUiState(
            runtime = CaffeineStateHolder.state.value,
            isLauncherIconHidden = isLauncherIconHiddenFlow.value,
            needsNotificationPermission = needsNotificationPermissionFlow.value,
        ),
    )

    fun refreshSystemState() {
        isLauncherIconHiddenFlow.value = LauncherVisibilityManager.isLauncherIconHidden(appContext)
        needsNotificationPermissionFlow.value = checkNeedsNotificationPermission()
    }

    fun toggleCaffeine() {
        CaffeineKeepAwakeService.toggle(appContext)
    }

    fun requestAddTile() {
        LauncherVisibilityManager.requestAddQuickSettingsTile(appContext) { status ->
            tileAddStatusFlow.value = status
            if (status == TileAddStatus.MANUAL_REQUIRED || status == TileAddStatus.DISMISSED) {
                showManualGuideFlow.value = true
            }
        }
    }

    fun toggleManualGuide() {
        showManualGuideFlow.value = !showManualGuideFlow.value
    }

    fun onHideLauncherIconToggled(hide: Boolean) {
        if (hide) {
            showHideIconConfirmFlow.value = true
        } else {
            LauncherVisibilityManager.setLauncherIconHidden(appContext, hidden = false)
            isLauncherIconHiddenFlow.value = false
        }
    }

    fun confirmHideLauncherIcon() {
        showHideIconConfirmFlow.value = false
        LauncherVisibilityManager.setLauncherIconHidden(appContext, hidden = true)
        isLauncherIconHiddenFlow.value = true
    }

    fun dismissHideLauncherIconDialog() {
        showHideIconConfirmFlow.value = false
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        needsNotificationPermissionFlow.value = !granted && checkNeedsNotificationPermission()
    }

    fun dismissNotificationBanner() {
        notificationBannerDismissedFlow.value = true
    }

    fun setAutoOffOnScreenOff(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoOffOnScreenOff(enabled)
            CaffeineKeepAwakeService.refreshIfActive(appContext)
        }
    }

    fun setAutoOffOnLowBattery(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoOffOnLowBattery(enabled)
            CaffeineKeepAwakeService.refreshIfActive(appContext)
        }
    }

    fun setDimDisplayMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setDimDisplayMode(enabled)
            CaffeineKeepAwakeService.refreshIfActive(appContext)
        }
    }

    fun setTimeoutMinutes(minutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setTimeoutMinutes(minutes)
            CaffeineKeepAwakeService.refreshIfActive(appContext)
        }
    }

    private fun checkNeedsNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.POST_NOTIFICATIONS,
        ) != PackageManager.PERMISSION_GRANTED
    }
}
