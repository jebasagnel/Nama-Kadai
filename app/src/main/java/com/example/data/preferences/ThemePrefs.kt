package com.example.data.preferences

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode(val storageValue: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system");

    companion object {
        fun fromStorage(raw: String?): AppThemeMode =
            entries.firstOrNull { it.storageValue == raw } ?: LIGHT
    }
}

interface ThemePrefs {
    fun getThemeMode(): AppThemeMode
    fun setThemeMode(mode: AppThemeMode)
}

class SharedPrefsThemePrefs(
    context: Context
) : ThemePrefs {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    override fun getThemeMode(): AppThemeMode =
        AppThemeMode.fromStorage(prefs.getString(KEY_THEME_MODE, AppThemeMode.LIGHT.storageValue))

    override fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.storageValue).apply()
    }

    companion object {
        const val PREFS_NAME = "kadai_theme_prefs"
        const val KEY_THEME_MODE = "app_theme_mode"
    }
}

object AppThemeController {
    private val _themeMode = MutableStateFlow(AppThemeMode.LIGHT)
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    @Volatile
    private var initialized = false

    fun ensureLoaded(context: Context) {
        ensureLoaded(SharedPrefsThemePrefs(context))
    }

    internal fun ensureLoaded(prefs: ThemePrefs) {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    _themeMode.value = prefs.getThemeMode()
                    initialized = true
                }
            }
        }
    }

    fun setThemeMode(context: Context, mode: AppThemeMode) {
        setThemeMode(SharedPrefsThemePrefs(context), mode)
    }

    internal fun setThemeMode(prefs: ThemePrefs, mode: AppThemeMode) {
        prefs.setThemeMode(mode)
        _themeMode.value = mode
        initialized = true
    }

    internal fun resetForTest(mode: AppThemeMode = AppThemeMode.LIGHT) {
        _themeMode.value = mode
        initialized = false
    }
}
