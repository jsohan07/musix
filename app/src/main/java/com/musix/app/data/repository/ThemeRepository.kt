package com.musix.app.data.repository

import com.musix.app.data.preferences.ThemeMode
import com.musix.app.data.preferences.ThemePreferences

/**
 * Abstraction for persisting user theme preferences.
 */
interface ThemeRepository {
    fun getThemeMode(): ThemeMode
    fun setThemeMode(mode: ThemeMode)
}

/**
 * SharedPreferences-backed implementation of [ThemeRepository].
 */
class LocalThemeRepository(
    private val preferences: ThemePreferences
) : ThemeRepository {
    override fun getThemeMode(): ThemeMode = preferences.getThemeMode()
    override fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)
}
