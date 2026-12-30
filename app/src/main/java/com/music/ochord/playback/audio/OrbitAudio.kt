package com.music.ochord.playback.audio

import android.content.SharedPreferences
import android.media.AudioDeviceInfo
import kotlinx.coroutines.flow.MutableStateFlow

object OrbitAudio {
    val settings = MutableStateFlow(OrbitSettings())
    val headphones = MutableStateFlow(false)
    val stereo = MutableStateFlow(false)
    private lateinit var prefs: SharedPreferences

    fun init(store: SharedPreferences) {
        prefs = store
        settings.value = runCatching {
            OrbitSettings(
                store.getBoolean("orbit_on", false),
                store.getBoolean("orbit_headset", true),
                OrbitPreset.valueOf(store.getString("orbit_preset", null) ?: "SOFT"),
                OrbitSpeed.valueOf(store.getString("orbit_speed", null) ?: "SLOW"),
                store.getFloat("orbit_seconds",16f).takeIf { it.isFinite() }?.coerceIn(3f,60f) ?: 16f,
                OrbitDirection.valueOf(store.getString("orbit_direction",null) ?: "CLOCKWISE"),
                store.getInt("orbit_depth",35).coerceIn(0,100),
                OrbitDistance.valueOf(store.getString("orbit_distance",null) ?: "NEAR"),
                store.getInt("orbit_reverb",8).coerceIn(0,100)
            )
        }.getOrDefault(OrbitSettings())
    }

    fun save(value: OrbitSettings) {
        settings.value = value
        prefs.edit().putBoolean("orbit_on",value.enabled).putBoolean("orbit_headset",value.headphonesOnly)
            .putString("orbit_preset",value.preset.name).putString("orbit_speed",value.speed.name)
            .putFloat("orbit_seconds",value.seconds).putString("orbit_direction",value.direction.name)
            .putInt("orbit_depth",value.intensity).putString("orbit_distance",value.distance.name)
            .putInt("orbit_reverb",value.reverb).apply()
    }

    fun route(type: Int?) {
        headphones.value = when(type) {
            AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_HEARING_AID -> true
            else -> false
        }
    }
}
