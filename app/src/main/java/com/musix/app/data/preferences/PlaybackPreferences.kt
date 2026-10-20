package com.musix.app.data.preferences

import android.content.Context
import android.content.SharedPreferences

class PlaybackPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("musix_playback_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_LAST_SONG_ID = "last_song_id"
        private const val KEY_LAST_POSITION_MS = "last_position_ms"
        private const val PREFIX_TRACK_POS = "pos_"
    }

    fun saveTrackPosition(songId: Long, positionMs: Long) {
        prefs.edit().putLong("$PREFIX_TRACK_POS$songId", positionMs).apply()
    }

    fun getTrackPosition(songId: Long): Long {
        return prefs.getLong("$PREFIX_TRACK_POS$songId", 0L)
    }

    fun clearTrackPosition(songId: Long) {
        prefs.edit().remove("$PREFIX_TRACK_POS$songId").apply()
    }

    fun saveLastPlayedTrack(songId: Long, positionMs: Long) {
        prefs.edit()
            .putLong(KEY_LAST_SONG_ID, songId)
            .putLong(KEY_LAST_POSITION_MS, positionMs)
            .apply()
    }

    fun getLastPlayedSongId(): Long? {
        val id = prefs.getLong(KEY_LAST_SONG_ID, -1L)
        return if (id != -1L) id else null
    }

    fun getLastPlayedPosition(): Long {
        return prefs.getLong(KEY_LAST_POSITION_MS, 0L)
    }

    fun getAllSavedPositions(): Map<Long, Long> {
        val result = mutableMapOf<Long, Long>()
        prefs.all.forEach { (key, value) ->
            if (key.startsWith(PREFIX_TRACK_POS) && value is Long) {
                key.removePrefix(PREFIX_TRACK_POS).toLongOrNull()?.let { songId ->
                    result[songId] = value
                }
            }
        }
        return result
    }
}
