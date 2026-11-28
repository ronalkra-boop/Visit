package com.example.visits.util

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("visits_prefs", Context.MODE_PRIVATE)

    private val _churchName = MutableStateFlow(
        prefs.getString(KEY_CHURCH_NAME, DEFAULT_CHURCH_NAME) ?: DEFAULT_CHURCH_NAME
    )
    val churchName: StateFlow<String> = _churchName.asStateFlow()

    private val _countryCode = MutableStateFlow(
        prefs.getString(KEY_COUNTRY_CODE, DEFAULT_COUNTRY_CODE) ?: DEFAULT_COUNTRY_CODE
    )
    val countryCode: StateFlow<String> = _countryCode.asStateFlow()

    private val _themeMode = MutableStateFlow(
        runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, ThemeMode.LIGHT.name) ?: ThemeMode.LIGHT.name)
        }.getOrDefault(ThemeMode.LIGHT)
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    var loggedUsername: String?
        get() = prefs.getString(KEY_LOGGED_USERNAME, null)
        set(value) {
            if (value == null) {
                prefs.edit().remove(KEY_LOGGED_USERNAME).apply()
            } else {
                prefs.edit().putString(KEY_LOGGED_USERNAME, value).apply()
            }
        }

    fun updateChurchName(name: String) {
        val clean = name.trim().ifBlank { DEFAULT_CHURCH_NAME }
        prefs.edit().putString(KEY_CHURCH_NAME, clean).apply()
        _churchName.value = clean
    }

    fun updateCountryCode(code: String) {
        val digits = code.filter { it.isDigit() }
        val formatted = if (digits.isEmpty()) DEFAULT_COUNTRY_CODE else "+$digits"
        prefs.edit().putString(KEY_COUNTRY_CODE, formatted).apply()
        _countryCode.value = formatted
    }

    fun updateThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    companion object {
        private const val KEY_LOGGED_USERNAME = "logged_username"
        private const val KEY_CHURCH_NAME = "church_name"
        private const val KEY_COUNTRY_CODE = "country_code"
        private const val KEY_THEME_MODE = "theme_mode"

        const val DEFAULT_CHURCH_NAME = "Ministerio de Recepción"
        const val DEFAULT_COUNTRY_CODE = "+57"
    }
}
