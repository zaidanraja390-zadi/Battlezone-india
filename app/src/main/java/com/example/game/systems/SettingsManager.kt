package com.example.game.systems

import com.example.game.model.ControlLayout
import com.example.game.model.GameSettings
import com.example.game.model.GraphicsQuality
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsManager(private val storage: StorageManager) {
    private val _settings = MutableStateFlow(storage.loadSettings())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    val availableLanguages = listOf("English", "Hindi (Roman)", "Tamil", "Telugu", "Bengali")

    private fun update(block: (GameSettings) -> GameSettings) {
        val updated = block(_settings.value)
        _settings.value = updated
        storage.saveSettings(updated)
    }

    fun setGraphicsQuality(quality: GraphicsQuality) = update { it.copy(graphicsQuality = quality) }
    fun setTargetFps(fps: Int) = update { it.copy(targetFps = if (fps == 30) 30 else 60) }
    fun setCameraSensitivity(value: Float) = update { it.copy(cameraSensitivity = value.coerceIn(0.3f, 2.2f)) }
    fun setAimSensitivity(value: Float) = update { it.copy(aimSensitivity = value.coerceIn(0.2f, 1.5f)) }
    fun setMasterVolume(value: Float) = update { it.copy(masterVolume = value.coerceIn(0f, 1f)) }
    fun setMusicVolume(value: Float) = update { it.copy(musicVolume = value.coerceIn(0f, 1f)) }
    fun setSfxVolume(value: Float) = update { it.copy(sfxVolume = value.coerceIn(0f, 1f)) }
    fun setLanguage(lang: String) = update { it.copy(language = lang) }
    fun setVibration(enabled: Boolean) = update { it.copy(vibrationEnabled = enabled) }
    fun setNotifications(enabled: Boolean) = update { it.copy(notificationsEnabled = enabled) }
    fun setShareMatchStats(enabled: Boolean) = update { it.copy(shareMatchStats = enabled) }
    fun setDebugRigOverlay(enabled: Boolean) = update { it.copy(debugRigOverlay = enabled) }
    fun updateControlLayout(layout: ControlLayout) = update { it.copy(controlLayout = layout) }

    fun resetSettings() {
        val defaults = GameSettings()
        _settings.value = defaults
        storage.saveSettings(defaults)
    }
}
