package com.musix.app

import android.content.Context
import android.content.SharedPreferences
import com.google.common.truth.Truth.assertThat
import com.musix.app.data.preferences.PlaybackPreferences
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.anyLong
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock

class PlaybackPreferencesTest {

    private lateinit var context: Context
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var editor: SharedPreferences.Editor
    private val memoryStorage = mutableMapOf<String, Any>()

    @Before
    fun setup() {
        context = mock(Context::class.java)
        sharedPreferences = mock(SharedPreferences::class.java)
        editor = mock(SharedPreferences.Editor::class.java)

        `when`(context.getSharedPreferences(anyString(), anyInt())).thenReturn(sharedPreferences)
        `when`(sharedPreferences.edit()).thenReturn(editor)
        `when`(editor.putLong(anyString(), anyLong())).thenAnswer { invocation ->
            val key = invocation.arguments[0] as String
            val value = invocation.arguments[1] as Long
            memoryStorage[key] = value
            editor
        }
        `when`(editor.remove(anyString())).thenAnswer { invocation ->
            val key = invocation.arguments[0] as String
            memoryStorage.remove(key)
            editor
        }
        `when`(sharedPreferences.getLong(anyString(), anyLong())).thenAnswer { invocation ->
            val key = invocation.arguments[0] as String
            val defaultVal = invocation.arguments[1] as Long
            (memoryStorage[key] as? Long) ?: defaultVal
        }
    }

    @Test
    fun saveAndGetTrackPosition() {
        val prefs = PlaybackPreferences(context)
        prefs.saveTrackPosition(101L, 45000L)

        assertThat(prefs.getTrackPosition(101L)).isEqualTo(45000L)
        assertThat(prefs.getTrackPosition(999L)).isEqualTo(0L)

        prefs.clearTrackPosition(101L)
        assertThat(prefs.getTrackPosition(101L)).isEqualTo(0L)
    }

    @Test
    fun saveAndGetLastPlayedTrack() {
        val prefs = PlaybackPreferences(context)
        prefs.saveLastPlayedTrack(202L, 120000L)

        assertThat(prefs.getLastPlayedSongId()).isEqualTo(202L)
        assertThat(prefs.getLastPlayedPosition()).isEqualTo(120000L)
    }
}
