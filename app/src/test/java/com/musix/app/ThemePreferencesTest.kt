package com.musix.app

import android.content.Context
import android.content.SharedPreferences
import com.google.common.truth.Truth.assertThat
import com.musix.app.data.preferences.ThemeMode
import com.musix.app.data.preferences.ThemePreferences
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock

class ThemePreferencesTest {

    private lateinit var context: Context
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var editor: SharedPreferences.Editor
    private val memoryStorage = mutableMapOf<String, String>()

    @Before
    fun setup() {
        context = mock(Context::class.java)
        sharedPreferences = mock(SharedPreferences::class.java)
        editor = mock(SharedPreferences.Editor::class.java)

        `when`(context.getSharedPreferences(anyString(), anyInt())).thenReturn(sharedPreferences)
        `when`(sharedPreferences.edit()).thenReturn(editor)
        `when`(editor.putString(anyString(), anyString())).thenAnswer { invocation ->
            val key = invocation.arguments[0] as String
            val value = invocation.arguments[1] as String
            memoryStorage[key] = value
            editor
        }
        `when`(sharedPreferences.getString(anyString(), anyString())).thenAnswer { invocation ->
            val key = invocation.arguments[0] as String
            val defaultVal = invocation.arguments[1] as String
            memoryStorage[key] ?: defaultVal
        }
    }

    @Test
    fun defaultThemeMode_isSystem() {
        val prefs = ThemePreferences(context)
        assertThat(prefs.getThemeMode()).isEqualTo(ThemeMode.SYSTEM)
    }

    @Test
    fun setThemeMode_persistsLightAndDark() {
        val prefs = ThemePreferences(context)

        prefs.setThemeMode(ThemeMode.LIGHT)
        assertThat(prefs.getThemeMode()).isEqualTo(ThemeMode.LIGHT)

        prefs.setThemeMode(ThemeMode.DARK)
        assertThat(prefs.getThemeMode()).isEqualTo(ThemeMode.DARK)

        prefs.setThemeMode(ThemeMode.SYSTEM)
        assertThat(prefs.getThemeMode()).isEqualTo(ThemeMode.SYSTEM)
    }
}
