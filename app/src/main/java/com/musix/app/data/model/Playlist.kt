package com.musix.app.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Data model representing a user-created playlist.
 */
data class Playlist(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val songIds: List<Long> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject {
        return JSONObject().apply {
            put("id", id)
            put("name", name)
            put("createdAt", createdAt)
            val idsArray = JSONArray()
            songIds.forEach { idsArray.put(it) }
            put("songIds", idsArray)
        }
    }

    companion object {
        fun fromJson(json: JSONObject): Playlist {
            val id = json.optString("id", UUID.randomUUID().toString())
            val name = json.optString("name", "Untitled Playlist")
            val createdAt = json.optLong("createdAt", System.currentTimeMillis())
            val idsArray = json.optJSONArray("songIds")
            val songIds = mutableListOf<Long>()
            if (idsArray != null) {
                for (i in 0 until idsArray.length()) {
                    songIds.add(idsArray.getLong(i))
                }
            }
            return Playlist(
                id = id,
                name = name,
                songIds = songIds,
                createdAt = createdAt
            )
        }
    }
}
