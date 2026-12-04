package com.idlix.data.local

import android.content.Context
import android.content.SharedPreferences
import com.idlix.data.player.PlaybackSpeed
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object PlayerSettingsStore {

    private const val PREFS_NAME = "idlix_player_settings"

    private const val KEY_PLAYBACK_SPEED = "playback_speed"
    private const val KEY_QUALITY_HEIGHT = "quality_height"
    private const val KEY_AUDIO_LANGUAGE = "audio_language"
    private const val KEY_AUTO_HIDE_DELAY_MS = "auto_hide_delay_ms"
    private const val KEY_DOUBLE_TAP_INTERVAL_SEC = "double_tap_interval_sec"
    private const val KEY_BACKGROUND_PLAY_ENABLED = "background_play_enabled"
    private const val KEY_PIP_BUTTON_ENABLED = "pip_button_enabled"
    private const val KEY_MATCH_REFRESH_RATE = "match_refresh_rate"

    const val QUALITY_AUTO = 0

    val AUTO_HIDE_DELAY_OPTIONS_MS: List<Int> = listOf(3000, 5000, 8000)
    const val DEFAULT_AUTO_HIDE_DELAY_MS = 5000

    val DOUBLE_TAP_INTERVAL_OPTIONS_SEC: List<Int> = listOf(5, 10, 15, 30)
    const val DEFAULT_DOUBLE_TAP_INTERVAL_SEC = 10

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _playbackSpeedFlow = MutableStateFlow(PlaybackSpeed.DEFAULT_SPEED)
    val playbackSpeed: StateFlow<Float> = _playbackSpeedFlow.asStateFlow()

    private val _qualityHeightFlow = MutableStateFlow(QUALITY_AUTO)
    val qualityHeight: StateFlow<Int> = _qualityHeightFlow.asStateFlow()

    private val _audioLanguageFlow = MutableStateFlow<String?>(null)
    val audioLanguage: StateFlow<String?> = _audioLanguageFlow.asStateFlow()

    private val _autoHideDelayMsFlow = MutableStateFlow(DEFAULT_AUTO_HIDE_DELAY_MS)
    val autoHideDelayMs: StateFlow<Int> = _autoHideDelayMsFlow.asStateFlow()

    private val _doubleTapIntervalSecFlow = MutableStateFlow(DEFAULT_DOUBLE_TAP_INTERVAL_SEC)
    val doubleTapIntervalSec: StateFlow<Int> = _doubleTapIntervalSecFlow.asStateFlow()

    private val _backgroundPlayEnabledFlow = MutableStateFlow(true)
    val backgroundPlayEnabled: StateFlow<Boolean> = _backgroundPlayEnabledFlow.asStateFlow()

    private val _pipButtonEnabledFlow = MutableStateFlow(true)
    val pipButtonEnabled: StateFlow<Boolean> = _pipButtonEnabledFlow.asStateFlow()

    private val _matchRefreshRateFlow = MutableStateFlow(true)
    val matchRefreshRate: StateFlow<Boolean> = _matchRefreshRateFlow.asStateFlow()

    fun init(context: Context) {
        if (prefs == null) {
            synchronized(this) {
                if (prefs == null) {
                    val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    prefs = p
                    _playbackSpeedFlow.value = loadSpeed(p)
                    _qualityHeightFlow.value = loadQualityHeight(p)
                    _audioLanguageFlow.value = loadAudioLanguage(p)
                    _autoHideDelayMsFlow.value = loadAutoHideDelay(p)
                    _doubleTapIntervalSecFlow.value = loadDoubleTapInterval(p)
                    _backgroundPlayEnabledFlow.value = loadBackgroundPlayEnabled(p)
                    _pipButtonEnabledFlow.value = loadPipButtonEnabled(p)
                    _matchRefreshRateFlow.value = loadMatchRefreshRate(p)
                }
            }
        }
    }

    internal fun initWithPreferencesForTest(sharedPreferences: SharedPreferences) {
        synchronized(this) {
            prefs = sharedPreferences
            _playbackSpeedFlow.value = loadSpeed(sharedPreferences)
            _qualityHeightFlow.value = loadQualityHeight(sharedPreferences)
            _audioLanguageFlow.value = loadAudioLanguage(sharedPreferences)
            _autoHideDelayMsFlow.value = loadAutoHideDelay(sharedPreferences)
            _doubleTapIntervalSecFlow.value = loadDoubleTapInterval(sharedPreferences)
            _backgroundPlayEnabledFlow.value = loadBackgroundPlayEnabled(sharedPreferences)
            _pipButtonEnabledFlow.value = loadPipButtonEnabled(sharedPreferences)
            _matchRefreshRateFlow.value = loadMatchRefreshRate(sharedPreferences)
        }
    }

    internal fun resetInMemoryForTest() {
        synchronized(this) {
            prefs = null
            _playbackSpeedFlow.value = PlaybackSpeed.DEFAULT_SPEED
            _qualityHeightFlow.value = QUALITY_AUTO
            _audioLanguageFlow.value = null
            _autoHideDelayMsFlow.value = DEFAULT_AUTO_HIDE_DELAY_MS
            _doubleTapIntervalSecFlow.value = DEFAULT_DOUBLE_TAP_INTERVAL_SEC
            _backgroundPlayEnabledFlow.value = true
            _pipButtonEnabledFlow.value = true
            _matchRefreshRateFlow.value = true
        }
    }

    private fun loadSpeed(p: SharedPreferences): Float =
        PlaybackSpeed.clamp(p.getFloat(KEY_PLAYBACK_SPEED, PlaybackSpeed.DEFAULT_SPEED))

    private fun loadQualityHeight(p: SharedPreferences): Int =
        p.getInt(KEY_QUALITY_HEIGHT, QUALITY_AUTO).coerceAtLeast(QUALITY_AUTO)

    private fun loadAudioLanguage(p: SharedPreferences): String? =
        p.getString(KEY_AUDIO_LANGUAGE, null)?.takeIf { it.isNotBlank() }

    private fun loadAutoHideDelay(p: SharedPreferences): Int =
        snapAutoHideDelay(p.getInt(KEY_AUTO_HIDE_DELAY_MS, DEFAULT_AUTO_HIDE_DELAY_MS))

    private fun loadDoubleTapInterval(p: SharedPreferences): Int =
        snapDoubleTapInterval(p.getInt(KEY_DOUBLE_TAP_INTERVAL_SEC, DEFAULT_DOUBLE_TAP_INTERVAL_SEC))

    private fun loadBackgroundPlayEnabled(p: SharedPreferences): Boolean =
        p.getBoolean(KEY_BACKGROUND_PLAY_ENABLED, true)

    private fun loadPipButtonEnabled(p: SharedPreferences): Boolean =
        p.getBoolean(KEY_PIP_BUTTON_ENABLED, true)

    private fun loadMatchRefreshRate(p: SharedPreferences): Boolean =
        p.getBoolean(KEY_MATCH_REFRESH_RATE, true)

    fun snapAutoHideDelay(valueMs: Int): Int =
        AUTO_HIDE_DELAY_OPTIONS_MS.minByOrNull { kotlin.math.abs(it - valueMs) }
            ?: DEFAULT_AUTO_HIDE_DELAY_MS

    fun snapDoubleTapInterval(valueSec: Int): Int =
        DOUBLE_TAP_INTERVAL_OPTIONS_SEC.minByOrNull { kotlin.math.abs(it - valueSec) }
            ?: DEFAULT_DOUBLE_TAP_INTERVAL_SEC

    fun setPlaybackSpeed(speed: Float) {
        val clamped = PlaybackSpeed.clamp(speed)
        synchronized(this) {
            _playbackSpeedFlow.value = clamped
            prefs?.edit()?.putFloat(KEY_PLAYBACK_SPEED, clamped)?.commit()
        }
    }

    fun setQualityHeight(height: Int) {
        val capped = height.coerceAtLeast(QUALITY_AUTO)
        synchronized(this) {
            _qualityHeightFlow.value = capped
            prefs?.edit()?.putInt(KEY_QUALITY_HEIGHT, capped)?.commit()
        }
    }

    fun setAudioLanguage(language: String?) {
        val cleaned = language?.trim()?.takeIf { it.isNotBlank() }
        synchronized(this) {
            _audioLanguageFlow.value = cleaned
            val editor = prefs?.edit()
            if (cleaned == null) {
                editor?.remove(KEY_AUDIO_LANGUAGE)
            } else {
                editor?.putString(KEY_AUDIO_LANGUAGE, cleaned)
            }
            editor?.commit()
        }
    }

    fun setAutoHideDelayMs(delayMs: Int) {
        val snapped = snapAutoHideDelay(delayMs)
        synchronized(this) {
            _autoHideDelayMsFlow.value = snapped
            prefs?.edit()?.putInt(KEY_AUTO_HIDE_DELAY_MS, snapped)?.commit()
        }
    }

    fun setDoubleTapIntervalSec(intervalSec: Int) {
        val snapped = snapDoubleTapInterval(intervalSec)
        synchronized(this) {
            _doubleTapIntervalSecFlow.value = snapped
            prefs?.edit()?.putInt(KEY_DOUBLE_TAP_INTERVAL_SEC, snapped)?.commit()
        }
    }

    fun setBackgroundPlayEnabled(enabled: Boolean) {
        synchronized(this) {
            _backgroundPlayEnabledFlow.value = enabled
            prefs?.edit()?.putBoolean(KEY_BACKGROUND_PLAY_ENABLED, enabled)?.commit()
        }
    }

    fun setPipButtonEnabled(enabled: Boolean) {
        synchronized(this) {
            _pipButtonEnabledFlow.value = enabled
            prefs?.edit()?.putBoolean(KEY_PIP_BUTTON_ENABLED, enabled)?.commit()
        }
    }

    fun setMatchRefreshRate(enabled: Boolean) {
        synchronized(this) {
            _matchRefreshRateFlow.value = enabled
            prefs?.edit()?.putBoolean(KEY_MATCH_REFRESH_RATE, enabled)?.commit()
        }
    }
}
