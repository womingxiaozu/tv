package com.zhuiju.tv.data

import android.content.Context

enum class UserAgentPreset(val label: String, val value: String) {
    CHROME_DESKTOP(
        "桌面 Chrome (推荐)",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
    ),
    ANDROID_TV(
        "Android TV 原生",
        "Mozilla/5.0 (Linux; Android 12; TCL 85Q10L) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
    ),
    IPHONE_SAFARI(
        "移动端 Safari",
        "Mozilla/5.0 (iPhone; CPU iPhone OS 17_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.5 Mobile/15E148 Safari/604.1"
    )
}

enum class BufferProfile(
    val label: String,
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val playbackMs: Int,
    val rebufferMs: Int
) {
    HIGH_4K("4K 大缓冲 (15s~60s · 推荐 85Q10L)", 15_000, 60_000, 1_500, 3_000),
    FAST_START("极速起播 (5s~30s · 弱网省流)", 5_000, 30_000, 800, 1_800)
}

object TvRuntimeConfig {
    @Volatile
    var userAgent: String = UserAgentPreset.CHROME_DESKTOP.value

    @Volatile
    var bufferProfile: BufferProfile = BufferProfile.HIGH_4K

    @Volatile
    var lightweightUi: Boolean = false
}

class TvSettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("zhuiju_tv_settings", Context.MODE_PRIVATE)

    fun loadIntoRuntime() {
        TvRuntimeConfig.userAgent = getUserAgentPreset().value
        TvRuntimeConfig.bufferProfile = getBufferProfile()
        TvRuntimeConfig.lightweightUi = isLightweightUi()
    }

    fun getUserAgentPreset(): UserAgentPreset {
        val name = prefs.getString(KEY_UA_PRESET, UserAgentPreset.CHROME_DESKTOP.name)
        return UserAgentPreset.entries.firstOrNull { it.name == name } ?: UserAgentPreset.CHROME_DESKTOP
    }

    fun setUserAgentPreset(preset: UserAgentPreset) {
        prefs.edit().putString(KEY_UA_PRESET, preset.name).apply()
        TvRuntimeConfig.userAgent = preset.value
    }

    fun getBufferProfile(): BufferProfile {
        val name = prefs.getString(KEY_BUFFER_PROFILE, BufferProfile.HIGH_4K.name)
        return BufferProfile.entries.firstOrNull { it.name == name } ?: BufferProfile.HIGH_4K
    }

    fun setBufferProfile(profile: BufferProfile) {
        prefs.edit().putString(KEY_BUFFER_PROFILE, profile.name).apply()
        TvRuntimeConfig.bufferProfile = profile
    }

    fun isLightweightUi(): Boolean = prefs.getBoolean(KEY_LIGHTWEIGHT_UI, false)

    fun setLightweightUi(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LIGHTWEIGHT_UI, enabled).apply()
        TvRuntimeConfig.lightweightUi = enabled
    }

    companion object {
        private const val KEY_UA_PRESET = "ua_preset"
        private const val KEY_BUFFER_PROFILE = "buffer_profile"
        private const val KEY_LIGHTWEIGHT_UI = "lightweight_ui"
    }
}
