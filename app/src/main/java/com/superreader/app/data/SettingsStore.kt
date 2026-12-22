package com.superreader.app.data

import android.content.Context

enum class ThemeMode(val display: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色");

    companion object {
        fun from(value: String?): ThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

enum class ThemeStyle(val display: String, val tagline: String) {
    BRAND("松岚", "默认 · 松绿与琥珀"),
    BUSINESS("墨檀", "深绿与黄铜"),
    TECH("曜石", "深色底与青色高光"),
    AZURE("霁青", "浅蓝与薄荷");

    companion object {
        fun from(value: String?): ThemeStyle =
            if (value == "DEEPSEEK") AZURE
            else entries.firstOrNull { it.name == value } ?: BRAND
    }
}

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun themeMode(): ThemeMode = ThemeMode.from(prefs.getString(KEY_THEME, null))

    fun saveThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    fun themeStyle(): ThemeStyle = ThemeStyle.from(prefs.getString(KEY_THEME_STYLE, null))

    fun saveThemeStyle(style: ThemeStyle) {
        prefs.edit().putString(KEY_THEME_STYLE, style.name).apply()
    }

    fun autoSaveHistory(): Boolean = prefs.getBoolean(KEY_AUTO_SAVE_HISTORY, true)

    fun saveAutoSaveHistory(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SAVE_HISTORY, enabled).apply()
    }

    fun promptedUpdateCode(): Int = prefs.getInt(KEY_PROMPTED_UPDATE, 0)

    fun savePromptedUpdateCode(code: Int) {
        prefs.edit().putInt(KEY_PROMPTED_UPDATE, code).apply()
    }

    fun promptedUpdateKey(): String? = prefs.getString(KEY_PROMPTED_UPDATE_KEY, null)

    fun savePromptedUpdateKey(key: String) {
        prefs.edit().putString(KEY_PROMPTED_UPDATE_KEY, key).apply()
    }

    fun startupNoticeBuildId(): String? = prefs.getString(KEY_STARTUP_NOTICE_BUILD, null)

    fun saveStartupNoticeBuildId(buildId: String) {
        prefs.edit().putString(KEY_STARTUP_NOTICE_BUILD, buildId).apply()
    }

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_THEME_STYLE = "theme_style"
        const val KEY_AUTO_SAVE_HISTORY = "auto_save_history"
        const val KEY_PROMPTED_UPDATE = "prompted_update_code"
        const val KEY_PROMPTED_UPDATE_KEY = "prompted_update_key"
        const val KEY_STARTUP_NOTICE_BUILD = "startup_notice_build_id"
    }
}
