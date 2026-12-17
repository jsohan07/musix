package com.musix.app

import com.google.common.truth.Truth.assertThat
import com.musix.app.data.model.Audiobook
import com.musix.app.data.remote.LibriVoxApiClient
import org.junit.Test

class LibriVoxApiClientTest {

    private val client = LibriVoxApiClient()

    @Test
    fun parseSearchResponse_parsesBooksArrayCreatorAndHtmlDescription() {
        val json = """
            {
              "response": {
                "docs": [
                  {
                    "identifier": "art_of_war_librivox",
                    "title": "The Art of War",
                    "creator": ["Sun Tzu", "Lionel Giles"],
                    "description": "<p>Classic military treatise &amp; philosophy.</p>",
                    "downloads": 24495013
                  }
                ]
              }
            }
        """.trimIndent()

        val books = client.parseSearchResponse(json)
        assertThat(books).hasSize(1)
        val book = books.first()
        assertThat(book.id).isEqualTo("art_of_war_librivox")
        assertThat(book.title).isEqualTo("The Art of War")
        assertThat(book.author).isEqualTo("Sun Tzu, Lionel Giles")
        assertThat(book.description).isEqualTo("Classic military treatise & philosophy.")
        assertThat(book.coverArtUrl).isEqualTo("https://archive.org/services/img/art_of_war_librivox")
        assertThat(book.downloads).isEqualTo(24495013L)
    }

    @Test
    fun parseChaptersResponse_prefersPrimaryMp3AndSortsByTrack() {
        val book = Audiobook(
            id = "art_of_war_librivox",
            title = "The Art of War",
            author = "Sun Tzu"
        )
        val json = """
            {
              "files": [
                {
                  "name": "art_of_war_02_sun_tzu.mp3",
                  "format": "VBR MP3",
                  "source": "original",
                  "track": "2/10",
                  "title": "02 Waging War",
                  "length": "465.5",
                  "size": "7448000"
                },
                {
                  "name": "art_of_war_02_sun_tzu_64kb.mp3",
                  "format": "64Kbps MP3",
                  "source": "derivative",
                  "title": "02 Waging War",
                  "length": "07:45"
                },
                {
                  "name": "art_of_war_01_sun_tzu.mp3",
                  "format": "VBR MP3",
                  "source": "original",
                  "track": "1/10",
                  "title": "01 Laying Plans",
                  "length": "08:27",
                  "size": "8112000"
                },
                {
                  "name": "art_of_war_cover.jpg",
                  "format": "JPEG"
                }
              ]
            }
        """.trimIndent()

        val chapters = client.parseChaptersResponse(book, json)
        assertThat(chapters).hasSize(2)
        assertThat(chapters[0].chapterNumber).isEqualTo(1)
        assertThat(chapters[0].title).isEqualTo("01 Laying Plans")
        assertThat(chapters[0].durationMs).isEqualTo(507_000L)
        assertThat(chapters[0].streamUrl)
            .isEqualTo("https://archive.org/download/art_of_war_librivox/art_of_war_01_sun_tzu.mp3")
        assertThat(chapters[0].id).isLessThan(-1L)

        assertThat(chapters[1].chapterNumber).isEqualTo(2)
        assertThat(chapters[1].title).isEqualTo("02 Waging War")
        assertThat(chapters[1].durationMs).isEqualTo(465_500L)
        assertThat(chapters[1].id).isNotEqualTo(chapters[0].id)
    }

    @Test
    fun stableChapterId_isDeterministicAndAlwaysNegativeNonSentinel() {
        val idA1 = LibriVoxApiClient.stableChapterId("book_a", "ch1.mp3")
        val idA2 = LibriVoxApiClient.stableChapterId("book_a", "ch1.mp3")
        val idB = LibriVoxApiClient.stableChapterId("book_a", "ch2.mp3")

        assertThat(idA1).isEqualTo(idA2)
        assertThat(idA1).isLessThan(-1L)
        assertThat(idB).isLessThan(-1L)
        assertThat(idA1).isNotEqualTo(idB)
    }
}
