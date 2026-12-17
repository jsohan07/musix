package com.musix.app.data.repository

import com.musix.app.data.model.Playlist
import com.musix.app.data.preferences.PlaylistPreferences

/**
 * Abstraction for creating, updating, and querying user playlists.
 */
interface PlaylistRepository {
    fun getPlaylists(): List<Playlist>
    fun createPlaylist(name: String): Playlist
    fun deletePlaylist(playlistId: String)
    fun addSongToPlaylist(playlistId: String, songId: Long): Boolean
    fun removeSongFromPlaylist(playlistId: String, songId: Long): Boolean
    fun renamePlaylist(playlistId: String, newName: String): Boolean
}

/**
 * SharedPreferences-backed implementation of [PlaylistRepository].
 */
class LocalPlaylistRepository(
    private val preferences: PlaylistPreferences
) : PlaylistRepository {
    override fun getPlaylists(): List<Playlist> = preferences.getPlaylists()
    override fun createPlaylist(name: String): Playlist = preferences.createPlaylist(name)
    override fun deletePlaylist(playlistId: String) = preferences.deletePlaylist(playlistId)
    override fun addSongToPlaylist(playlistId: String, songId: Long): Boolean =
        preferences.addSongToPlaylist(playlistId, songId)
    override fun removeSongFromPlaylist(playlistId: String, songId: Long): Boolean =
        preferences.removeSongFromPlaylist(playlistId, songId)
    override fun renamePlaylist(playlistId: String, newName: String): Boolean =
        preferences.renamePlaylist(playlistId, newName)
}
