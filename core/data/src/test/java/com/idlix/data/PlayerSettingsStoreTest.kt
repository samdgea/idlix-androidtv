package com.idlix.data

import android.content.SharedPreferences
import com.idlix.data.local.PlayerSettingsStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PlayerSettingsStoreTest {

    private lateinit var backingMap: MutableMap<String, Any?>
    private lateinit var fakePrefs: InMemorySharedPreferences

    @Before
    fun setUp() {
        backingMap = mutableMapOf()
        fakePrefs = InMemorySharedPreferences(backingMap)
        PlayerSettingsStore.initWithPreferencesForTest(fakePrefs)
    }

    @After
    fun tearDown() {
        PlayerSettingsStore.resetInMemoryForTest()
    }

    @Test
    fun defaultSpeedIsNormalSpeed() {
        assertEquals(1.0f, PlayerSettingsStore.playbackSpeed.value, 0.0f)
    }

    @Test
    fun setSpeedPersistsAcrossRestart() {
        PlayerSettingsStore.setPlaybackSpeed(1.5f)
        assertTrue(fakePrefs.commitCount >= 1)

        PlayerSettingsStore.resetInMemoryForTest()
        PlayerSettingsStore.initWithPreferencesForTest(InMemorySharedPreferences(backingMap))

        assertEquals(1.5f, PlayerSettingsStore.playbackSpeed.value, 0.0f)
    }

    @Test
    fun setSpeedClampsToAllowedRange() {
        PlayerSettingsStore.setPlaybackSpeed(0.1f)
        assertEquals(0.25f, PlayerSettingsStore.playbackSpeed.value, 0.0f)

        PlayerSettingsStore.setPlaybackSpeed(9.0f)
        assertEquals(5.0f, PlayerSettingsStore.playbackSpeed.value, 0.0f)
    }

    @Test
    fun storedSpeedSurvivesRestartWhenClamped() {
        PlayerSettingsStore.setPlaybackSpeed(9.0f)

        PlayerSettingsStore.resetInMemoryForTest()
        PlayerSettingsStore.initWithPreferencesForTest(InMemorySharedPreferences(backingMap))

        assertEquals(5.0f, PlayerSettingsStore.playbackSpeed.value, 0.0f)
    }

    @Test
    fun defaultQualityIsAuto() {
        assertEquals(PlayerSettingsStore.QUALITY_AUTO, PlayerSettingsStore.qualityHeight.value)
    }

    @Test
    fun setQualityHeightPersistsAcrossRestart() {
        PlayerSettingsStore.setQualityHeight(720)

        PlayerSettingsStore.resetInMemoryForTest()
        PlayerSettingsStore.initWithPreferencesForTest(InMemorySharedPreferences(backingMap))

        assertEquals(720, PlayerSettingsStore.qualityHeight.value)
    }

    @Test
    fun setQualityHeightRejectsNegativeValues() {
        PlayerSettingsStore.setQualityHeight(-1080)
        assertEquals(PlayerSettingsStore.QUALITY_AUTO, PlayerSettingsStore.qualityHeight.value)
    }

    @Test
    fun defaultAudioLanguageIsNull() {
        assertEquals(null, PlayerSettingsStore.audioLanguage.value)
    }

    @Test
    fun setAudioLanguagePersistsAcrossRestart() {
        PlayerSettingsStore.setAudioLanguage("en")

        PlayerSettingsStore.resetInMemoryForTest()
        PlayerSettingsStore.initWithPreferencesForTest(InMemorySharedPreferences(backingMap))

        assertEquals("en", PlayerSettingsStore.audioLanguage.value)
    }

    @Test
    fun clearingAudioLanguagePersistsAcrossRestart() {
        PlayerSettingsStore.setAudioLanguage("en")
        PlayerSettingsStore.setAudioLanguage(null)

        PlayerSettingsStore.resetInMemoryForTest()
        PlayerSettingsStore.initWithPreferencesForTest(InMemorySharedPreferences(backingMap))

        assertEquals(null, PlayerSettingsStore.audioLanguage.value)
    }

    @Test
    fun blankAudioLanguageIsStoredAsNull() {
        PlayerSettingsStore.setAudioLanguage("   ")
        assertEquals(null, PlayerSettingsStore.audioLanguage.value)
    }

    @Test
    fun defaultAutoHideDelayIsFiveSeconds() {
        assertEquals(5000, PlayerSettingsStore.autoHideDelayMs.value)
    }

    @Test
    fun setAutoHideDelayPersistsAcrossRestart() {
        PlayerSettingsStore.setAutoHideDelayMs(8000)

        PlayerSettingsStore.resetInMemoryForTest()
        PlayerSettingsStore.initWithPreferencesForTest(InMemorySharedPreferences(backingMap))

        assertEquals(8000, PlayerSettingsStore.autoHideDelayMs.value)
    }

    @Test
    fun setAutoHideDelaySnapsToNearestOfferedValue() {
        PlayerSettingsStore.setAutoHideDelayMs(3000)
        assertEquals(3000, PlayerSettingsStore.autoHideDelayMs.value)

        PlayerSettingsStore.setAutoHideDelayMs(4000)
        assertEquals(3000, PlayerSettingsStore.autoHideDelayMs.value)

        PlayerSettingsStore.setAutoHideDelayMs(6000)
        assertEquals(5000, PlayerSettingsStore.autoHideDelayMs.value)

        PlayerSettingsStore.setAutoHideDelayMs(99999)
        assertEquals(8000, PlayerSettingsStore.autoHideDelayMs.value)
    }

    @Test
    fun defaultDoubleTapIntervalIsTenSeconds() {
        assertEquals(10, PlayerSettingsStore.doubleTapIntervalSec.value)
    }

    @Test
    fun setDoubleTapIntervalPersistsAcrossRestart() {
        PlayerSettingsStore.setDoubleTapIntervalSec(30)

        PlayerSettingsStore.resetInMemoryForTest()
        PlayerSettingsStore.initWithPreferencesForTest(InMemorySharedPreferences(backingMap))

        assertEquals(30, PlayerSettingsStore.doubleTapIntervalSec.value)
    }

    @Test
    fun setDoubleTapIntervalSnapsToNearestOfferedValue() {
        PlayerSettingsStore.setDoubleTapIntervalSec(5)
        assertEquals(5, PlayerSettingsStore.doubleTapIntervalSec.value)

        PlayerSettingsStore.setDoubleTapIntervalSec(12)
        assertEquals(10, PlayerSettingsStore.doubleTapIntervalSec.value)

        PlayerSettingsStore.setDoubleTapIntervalSec(20)
        assertEquals(15, PlayerSettingsStore.doubleTapIntervalSec.value)

        PlayerSettingsStore.setDoubleTapIntervalSec(100)
        assertEquals(30, PlayerSettingsStore.doubleTapIntervalSec.value)
    }

    @Test
    fun defaultBackgroundPlayPipAndRefreshRateAreOn() {
        assertEquals(true, PlayerSettingsStore.backgroundPlayEnabled.value)
        assertEquals(true, PlayerSettingsStore.pipButtonEnabled.value)
        assertEquals(true, PlayerSettingsStore.matchRefreshRate.value)
    }

    @Test
    fun setPlaybackTogglesPersistsAcrossRestart() {
        PlayerSettingsStore.setBackgroundPlayEnabled(false)
        PlayerSettingsStore.setPipButtonEnabled(false)
        PlayerSettingsStore.setMatchRefreshRate(false)

        PlayerSettingsStore.resetInMemoryForTest()
        PlayerSettingsStore.initWithPreferencesForTest(InMemorySharedPreferences(backingMap))

        assertEquals(false, PlayerSettingsStore.backgroundPlayEnabled.value)
        assertEquals(false, PlayerSettingsStore.pipButtonEnabled.value)
        assertEquals(false, PlayerSettingsStore.matchRefreshRate.value)
    }

    private class InMemorySharedPreferences(
        private val disk: MutableMap<String, Any?>
    ) : SharedPreferences {
        var commitCount: Int = 0
            private set

        override fun getAll(): MutableMap<String, *> = disk.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? =
            (disk[key] as? String) ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (disk[key] as? Set<String>)?.toMutableSet() ?: defValues
        override fun getInt(key: String?, defValue: Int): Int =
            (disk[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long =
            (disk[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float =
            (disk[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean =
            (disk[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = disk.containsKey(key)

        override fun edit(): SharedPreferences.Editor = EditorImpl()

        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        private inner class EditorImpl : SharedPreferences.Editor {
            private val staged = mutableMapOf<String, Any?>()
            private var clearAll = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply {
                if (key != null) staged[key] = value
            }
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = apply {
                if (key != null) staged[key] = values?.toSet()
            }
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply {
                if (key != null) staged[key] = value
            }
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply {
                if (key != null) staged[key] = value
            }
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply {
                if (key != null) staged[key] = value
            }
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply {
                if (key != null) staged[key] = value
            }
            override fun remove(key: String?): SharedPreferences.Editor = apply {
                if (key != null) staged[key] = null
            }
            override fun clear(): SharedPreferences.Editor = apply { clearAll = true }

            override fun commit(): Boolean {
                flush()
                commitCount++
                return true
            }

            override fun apply() {
                flush()
            }

            private fun flush() {
                if (clearAll) disk.clear()
                for ((k, v) in staged) {
                    if (v == null) disk.remove(k) else disk[k] = v
                }
            }
        }
    }
}
