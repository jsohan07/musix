package com.musix.app

import android.content.Context
import android.content.SharedPreferences
import com.google.common.truth.Truth.assertThat
import com.musix.app.data.model.Playlist
import com.musix.app.data.preferences.PlaylistPreferences
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock

class PlaylistPreferencesTest {

    private lateinit var context: Context
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var editor: SharedPreferences.Editor
    private val memoryStorage = mutableMapOf<String, String?>()

    @Before
    fun setup() {
        context = mock(Context::class.java)
        sharedPreferences = mock(SharedPreferences::class.java)
        editor = mock(SharedPreferences.Editor::class.java)
        memoryStorage.clear()

        `when`(context.getSharedPreferences(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyInt())).thenReturn(sharedPreferences)
        `when`(sharedPreferences.edit()).thenReturn(editor)
        `when`(editor.putString(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any())).thenAnswer { invocation ->
            val key = invocation.arguments[0] as String
            val value = invocation.arguments[1] as? String
            memoryStorage[key] = value
            editor
        }
        `when`(sharedPreferences.getString(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any())).thenAnswer { invocation ->
            val key = invocation.arguments[0] as String
            val defaultVal = invocation.arguments[1] as? String
            memoryStorage[key] ?: defaultVal
        }
    }

    @Test
    fun createAndGetPlaylists() {
        val prefs = PlaylistPreferences(context)
        assertThat(prefs.getPlaylists()).isEmpty()

        val playlist1 = prefs.createPlaylist("Chill Beats")
        assertThat(playlist1.name).isEqualTo("Chill Beats")
        assertThat(playlist1.songIds).isEmpty()

        val playlists = prefs.getPlaylists()
        assertThat(playlists).hasSize(1)
        assertThat(playlists[0].id).isEqualTo(playlist1.id)
        assertThat(playlists[0].name).isEqualTo("Chill Beats")
    }

    @Test
    fun addAndRemoveSongsFromPlaylist() {
        val prefs = PlaylistPreferences(context)
        val playlist = prefs.createPlaylist("Favorites")

        // Add songs
        val added1 = prefs.addSongToPlaylist(playlist.id, 101L)
        val added2 = prefs.addSongToPlaylist(playlist.id, 102L)
        val duplicateAdd = prefs.addSongToPlaylist(playlist.id, 101L)

        assertThat(added1).isTrue()
        assertThat(added2).isTrue()
        assertThat(duplicateAdd).isFalse() // duplicate should not be added

        val updated = prefs.getPlaylists().first { it.id == playlist.id }
        assertThat(updated.songIds).containsExactly(101L, 102L).inOrder()

        // Remove song
        val removed = prefs.removeSongFromPlaylist(playlist.id, 101L)
        assertThat(removed).isTrue()

        val afterRemove = prefs.getPlaylists().first { it.id == playlist.id }
        assertThat(afterRemove.songIds).containsExactly(102L)
    }

    @Test
    fun deletePlaylist() {
        val prefs = PlaylistPreferences(context)
        val p1 = prefs.createPlaylist("P1")
        val p2 = prefs.createPlaylist("P2")

        assertThat(prefs.getPlaylists()).hasSize(2)

        prefs.deletePlaylist(p1.id)
        val remaining = prefs.getPlaylists()
        assertThat(remaining).hasSize(1)
        assertThat(remaining[0].id).isEqualTo(p2.id)
    }

    @Test
    fun renamePlaylist() {
        val prefs = PlaylistPreferences(context)
        val p = prefs.createPlaylist("Old Name")

        val renamed = prefs.renamePlaylist(p.id, "New Name")
        assertThat(renamed).isTrue()

        val updated = prefs.getPlaylists().first { it.id == p.id }
        assertThat(updated.name).isEqualTo("New Name")
    }
}
