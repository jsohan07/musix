package com.musix.app.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.musix.app.data.model.Playlist
import org.json.JSONArray
import org.json.JSONObject

/**
 * Manages persistence of custom playlists using SharedPreferences and JSON.
 */
class PlaylistPreferences(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun getPlaylists(): List<Playlist> {
        val rawJson = prefs.getString(KEY_PLAYLISTS, null) ?: return emptyList()
        return try {
            val jsonArray = JSONArray(rawJson)
            val list = mutableListOf<Playlist>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(Playlist.fromJson(obj))
            }
            list
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    @Synchronized
    fun createPlaylist(name: String): Playlist {
        val cleanName = name.trim().ifEmpty { "New Playlist" }
        val currentList = getPlaylists().toMutableList()
        val newPlaylist = Playlist(name = cleanName)
        currentList.add(newPlaylist)
        savePlaylists(currentList)
        return newPlaylist
    }

    @Synchronized
    fun deletePlaylist(playlistId: String) {
        val currentList = getPlaylists().filter { it.id != playlistId }
        savePlaylists(currentList)
    }

    @Synchronized
    fun addSongToPlaylist(playlistId: String, songId: Long): Boolean {
        val currentList = getPlaylists().toMutableList()
        val index = currentList.indexOfFirst { it.id == playlistId }
        if (index != -1) {
            val playlist = currentList[index]
            if (!playlist.songIds.contains(songId)) {
                val updatedSongs = playlist.songIds + songId
                currentList[index] = playlist.copy(songIds = updatedSongs)
                savePlaylists(currentList)
                return true
            }
        }
        return false
    }

    @Synchronized
    fun removeSongFromPlaylist(playlistId: String, songId: Long): Boolean {
        val currentList = getPlaylists().toMutableList()
        val index = currentList.indexOfFirst { it.id == playlistId }
        if (index != -1) {
            val playlist = currentList[index]
            val updatedSongs = playlist.songIds.filter { it != songId }
            currentList[index] = playlist.copy(songIds = updatedSongs)
            savePlaylists(currentList)
            return true
        }
        return false
    }

    @Synchronized
    fun renamePlaylist(playlistId: String, newName: String): Boolean {
        val cleanName = newName.trim().ifEmpty { return false }
        val currentList = getPlaylists().toMutableList()
        val index = currentList.indexOfFirst { it.id == playlistId }
        if (index != -1) {
            currentList[index] = currentList[index].copy(name = cleanName)
            savePlaylists(currentList)
            return true
        }
        return false
    }

    @Synchronized
    private fun savePlaylists(playlists: List<Playlist>) {
        val jsonArray = JSONArray()
        playlists.forEach { playlist ->
            jsonArray.put(playlist.toJson())
        }
        prefs.edit().putString(KEY_PLAYLISTS, jsonArray.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "musix_playlists_prefs"
        private const val KEY_PLAYLISTS = "custom_playlists"
    }
}
