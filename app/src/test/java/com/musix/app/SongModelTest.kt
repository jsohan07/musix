package com.musix.app

import android.net.Uri
import com.google.common.truth.Truth.assertThat
import com.musix.app.data.model.Song
import org.junit.Test
import org.mockito.Mockito.mock

class SongModelTest {

    @Test
    fun song_instantiation_holdsCorrectValues() {
        val dummyUri = mock(Uri::class.java)
        val song = Song(
            id = 42L,
            title = "Midnight City",
            artist = "M83",
            album = "Hurry Up, We're Dreaming",
            duration = 243000L,
            contentUri = dummyUri,
            albumArtUri = null
        )

        assertThat(song.id).isEqualTo(42L)
        assertThat(song.title).isEqualTo("Midnight City")
        assertThat(song.artist).isEqualTo("M83")
        assertThat(song.album).isEqualTo("Hurry Up, We're Dreaming")
        assertThat(song.duration).isEqualTo(243000L)
        assertThat(song.albumArtUri).isNull()
    }

    @Test
    fun song_toMediaItem_preservesMetadata() {
        val dummyUri = mock(Uri::class.java)
        val song = Song(
            id = 101L,
            title = "Starboy",
            artist = "The Weeknd",
            album = "Starboy",
            duration = 230000L,
            contentUri = dummyUri,
            albumArtUri = null
        )

        val mediaItem = song.toMediaItem()
        assertThat(mediaItem.mediaId).isEqualTo("101")
        assertThat(mediaItem.mediaMetadata.title.toString()).isEqualTo("Starboy")
        assertThat(mediaItem.mediaMetadata.artist.toString()).isEqualTo("The Weeknd")
        assertThat(mediaItem.mediaMetadata.albumTitle.toString()).isEqualTo("Starboy")
    }
}
