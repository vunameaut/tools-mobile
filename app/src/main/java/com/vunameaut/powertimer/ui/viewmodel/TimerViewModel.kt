package com.vunameaut.powertimer.ui.viewmodel

import android.app.Application
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import com.vunameaut.powertimer.data.model.ShutdownMode
import com.vunameaut.powertimer.data.model.TimerState
import com.vunameaut.powertimer.manager.PermissionManager
import com.vunameaut.powertimer.service.TimerForegroundService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PermissionStatusState(
    val hasNotification: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val isBatteryOptimizationIgnored: Boolean = false,
    val canScheduleExactAlarm: Boolean = false,
    val isDeviceAdminActive: Boolean = false,
    val canWriteSettings: Boolean = false
)

class TimerViewModel(application: Application) : AndroidViewModel(application) {

    private val permissionManager = PermissionManager(application)

    // Configuration before timer starts
    private val _selectedSeconds = MutableStateFlow(1800L) // Mặc định 30 phút
    val selectedSeconds: StateFlow<Long> = _selectedSeconds.asStateFlow()

    // Mặc định dùng chế độ Chuẩn Ngân Hàng (Không yêu cầu bật Trợ năng!)
    private val _selectedMode = MutableStateFlow(ShutdownMode.BANK_SAFE_SLEEP)
    val selectedMode: StateFlow<ShutdownMode> = _selectedMode.asStateFlow()

    private val _fadeAudio = MutableStateFlow(true)
    val fadeAudio: StateFlow<Boolean> = _fadeAudio.asStateFlow()

    private val _playWarningSound = MutableStateFlow(true)
    val playWarningSound: StateFlow<Boolean> = _playWarningSound.asStateFlow()

    // Mặc định TẮT để tránh cựa mình / đặt máy xuống đệm khi ngủ vô tình cộng thêm 10 phút cả đêm
    private val _shakeToExtend = MutableStateFlow(false)
    val shakeToExtend: StateFlow<Boolean> = _shakeToExtend.asStateFlow()

    private val _permissions = MutableStateFlow(PermissionStatusState())
    val permissions: StateFlow<PermissionStatusState> = _permissions.asStateFlow()

    // Combined active timer state
    val timerState: StateFlow<TimerState> = TimerForegroundService.timerFlow

    init {
        refreshPermissions()
    }

    fun refreshPermissions() {
        _permissions.value = PermissionStatusState(
            hasNotification = permissionManager.hasNotificationPermission(),
            isAccessibilityEnabled = permissionManager.isAccessibilityServiceEnabled(),
            isBatteryOptimizationIgnored = permissionManager.isIgnoringBatteryOptimizations(),
            canScheduleExactAlarm = permissionManager.canScheduleExactAlarms(),
            isDeviceAdminActive = permissionManager.isDeviceAdminActive(),
            canWriteSettings = permissionManager.canWriteSystemSettings()
        )
    }

    fun setTimeInMinutes(minutes: Long) {
        if (!timerState.value.isRunning) {
            val secs = minutes * 60
            _selectedSeconds.value = secs
            TimerForegroundService.updatePresetSeconds(getApplication(), secs, _selectedMode.value)
        }
    }

    fun setCustomSeconds(seconds: Long) {
        if (!timerState.value.isRunning) {
            _selectedSeconds.value = seconds
            TimerForegroundService.updatePresetSeconds(getApplication(), seconds, _selectedMode.value)
        }
    }

    fun setMode(mode: ShutdownMode) {
        val safeMode = if (mode.requiresAccessibility) ShutdownMode.BANK_SAFE_SLEEP else mode
        _selectedMode.value = safeMode
        TimerForegroundService.updatePresetSeconds(getApplication(), _selectedSeconds.value, safeMode)
    }

    fun disableAccessibilityForBanking() {
        permissionManager.disableAccessibilityForBanking()
        if (_selectedMode.value.requiresAccessibility) {
            _selectedMode.value = ShutdownMode.BANK_SAFE_SLEEP
        }
        refreshPermissions()
    }

    fun deactivateDeviceAdmin() {
        val ok = permissionManager.deactivateDeviceAdmin()
        if (_selectedMode.value == ShutdownMode.DEVICE_ADMIN) {
            _selectedMode.value = ShutdownMode.BANK_SAFE_SLEEP
            TimerForegroundService.updatePresetSeconds(
                getApplication(),
                _selectedSeconds.value,
                ShutdownMode.BANK_SAFE_SLEEP
            )
        }
        refreshPermissions()
        Toast.makeText(
            getApplication(),
            if (ok) {
                "Đã tắt quyền Quản trị thiết bị! Bạn có thể vào App Ngân hàng hoặc gỡ ứng dụng bình thường."
            } else {
                "Không thể tắt tự động, hãy tắt trong Cài đặt > Ứng dụng quản trị thiết bị."
            },
            Toast.LENGTH_LONG
        ).show()
    }

    fun toggleFadeAudio(enabled: Boolean) {
        _fadeAudio.value = enabled
    }

    fun toggleWarningSound(enabled: Boolean) {
        _playWarningSound.value = enabled
    }

    fun toggleShakeToExtend(enabled: Boolean) {
        _shakeToExtend.value = enabled
    }

    fun startTimer() {
        TimerForegroundService.startTimer(
            context = getApplication(),
            seconds = _selectedSeconds.value,
            mode = _selectedMode.value,
            fadeAudio = _fadeAudio.value,
            playWarning = _playWarningSound.value,
            shakeToExtend = _shakeToExtend.value
        )
    }

    fun stopTimer() {
        TimerForegroundService.stopTimer(getApplication())
    }

    fun addTenMinutes() {
        TimerForegroundService.addTenMinutes(getApplication())
    }

    // Permission navigation helpers
    fun openAccessibilitySettings() = permissionManager.openAccessibilitySettings()
    fun openWriteSettingsPermission() = permissionManager.openWriteSettingsPermission()
    fun requestBatteryOptimization() = permissionManager.requestIgnoreBatteryOptimizations()
    fun openExactAlarmSettings() = permissionManager.openExactAlarmSettings()
    fun requestDeviceAdmin() = permissionManager.requestDeviceAdmin()
}
