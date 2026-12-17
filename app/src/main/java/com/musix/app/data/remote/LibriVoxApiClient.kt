package com.musix.app.data.remote

import com.musix.app.data.model.Audiobook
import com.musix.app.data.model.AudiobookChapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/**
 * Lightweight HTTP + JSON client for browsing and streaming free public-domain
 * LibriVox audiobooks hosted on Internet Archive.
 */
class LibriVoxApiClient {

    companion object {
        private const val SEARCH_BASE_URL = "https://archive.org/advancedsearch.php"
        private const val METADATA_BASE_URL = "https://archive.org/metadata"
        private const val USER_AGENT = "MusixAndroid/1.0"
        private const val CONNECT_TIMEOUT_MS = 12_000
        private const val READ_TIMEOUT_MS = 15_000
        private const val MAX_REDIRECTS = 3

        /**
         * Builds a stable negative Long ID (never -1L) so audiobook chapters
         * never collide with local MediaStore IDs while preserving resume bookmarks.
         */
        fun stableChapterId(bookId: String, fileName: String): Long {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("$bookId/$fileName".toByteArray(StandardCharsets.UTF_8))
            var value = 0L
            for (i in 0 until 8) {
                value = (value shl 8) or (digest[i].toLong() and 0xFFL)
            }
            val negative = if (value > 0L) -value else if (value == 0L) -2L else value
            return if (negative == -1L || negative == Long.MIN_VALUE) -2L else negative
        }

        internal fun parseDurationMs(rawLength: String?): Long {
            if (rawLength.isNullOrBlank()) return 0L
            val trimmed = rawLength.trim()
            if (trimmed.contains(":")) {
                val parts = trimmed.split(":").mapNotNull { it.toDoubleOrNull() }
                return when (parts.size) {
                    2 -> ((parts[0] * 60 + parts[1]) * 1000).toLong()
                    3 -> ((parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000).toLong()
                    else -> 0L
                }
            }
            return ((trimmed.toDoubleOrNull() ?: 0.0) * 1000).toLong()
        }

        internal fun parseTrackNumber(rawTrack: String?, fallbackIndex: Int): Int {
            if (rawTrack.isNullOrBlank()) return fallbackIndex
            val firstPart = rawTrack.trim().substringBefore("/").trim()
            return firstPart.toIntOrNull() ?: fallbackIndex
        }

        internal fun cleanDescription(raw: String): String {
            if (raw.isBlank()) return ""
            return raw
                .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
                .replace(Regex("<[^>]*>"), " ")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&apos;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&nbsp;", " ")
                .replace(Regex("[ \\t]+"), " ")
                .replace(Regex("\\n{3,}"), "\n\n")
                .trim()
        }

        private fun encodeUrlPath(path: String): String {
            return path.split("/").joinToString("/") { segment ->
                URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
            }
        }
    }

    suspend fun searchAudiobooks(
        query: String,
        category: String? = null,
        limit: Int = 25
    ): List<Audiobook> = withContext(Dispatchers.IO) {
        val clauses = mutableListOf("collection:(librivoxaudio)", "mediatype:(audio)")

        val cleanQuery = query.trim()
            .replace("\"", "")
            .replace("(", " ")
            .replace(")", " ")
            .trim()
        if (cleanQuery.isNotEmpty()) {
            val terms = cleanQuery.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (terms.isNotEmpty()) {
                val joined = terms.joinToString(" AND ")
                clauses.add("(title:($joined) OR creator:($joined) OR subject:($joined))")
            }
        }

        val cleanCategory = category?.trim()
        if (!cleanCategory.isNullOrEmpty() && !cleanCategory.equals("All", ignoreCase = true)) {
            clauses.add("subject:(\"$cleanCategory\")")
        }

        val luceneQuery = URLEncoder.encode(clauses.joinToString(" AND "), "UTF-8")
        val url = "$SEARCH_BASE_URL?q=$luceneQuery" +
            "&fl[]=identifier,title,creator,description,downloads" +
            "&sort[]=downloads+desc" +
            "&rows=$limit" +
            "&output=json"

        val body = getJsonString(url)
        parseSearchResponse(body)
    }

    suspend fun fetchBookChapters(book: Audiobook): List<AudiobookChapter> = withContext(Dispatchers.IO) {
        val encodedId = URLEncoder.encode(book.id, "UTF-8").replace("+", "%20")
        val url = "$METADATA_BASE_URL/$encodedId"
        val body = getJsonString(url)
        parseChaptersResponse(book, body)
    }

    internal fun parseSearchResponse(jsonBody: String): List<Audiobook> {
        val root = JSONObject(jsonBody)
        val response = root.optJSONObject("response") ?: return emptyList()
        val docs = response.optJSONArray("docs") ?: return emptyList()

        val books = mutableListOf<Audiobook>()
        for (i in 0 until docs.length()) {
            val doc = docs.optJSONObject(i) ?: continue
            val id = doc.optString("identifier").trim()
            if (id.isEmpty()) continue

            val title = readStringOrFirst(doc, "title").ifBlank { "Untitled Audiobook" }
            val author = readStringOrJoined(doc, "creator").ifBlank { "LibriVox Community" }
            val description = cleanDescription(readStringOrJoined(doc, "description"))
            val downloads = doc.optLong("downloads", 0L)

            books.add(
                Audiobook(
                    id = id,
                    title = title,
                    author = author,
                    description = description,
                    coverArtUrl = "https://archive.org/services/img/$id",
                    downloads = downloads
                )
            )
        }
        return books
    }

    internal fun parseChaptersResponse(book: Audiobook, jsonBody: String): List<AudiobookChapter> {
        val root = JSONObject(jsonBody)
        val files = root.optJSONArray("files") ?: return emptyList()

        val allMp3 = mutableListOf<JSONObject>()
        for (i in 0 until files.length()) {
            val fileObj = files.optJSONObject(i) ?: continue
            val name = fileObj.optString("name")
            if (name.endsWith(".mp3", ignoreCase = true)) {
                allMp3.add(fileObj)
            }
        }
        if (allMp3.isEmpty()) return emptyList()

        // Prefer standard/high-quality MP3s over 64kbps derivatives when available
        val primaryMp3 = allMp3.filter { fileObj ->
            val format = fileObj.optString("format")
            val name = fileObj.optString("name")
            val source = fileObj.optString("source")
            !name.endsWith("_64kb.mp3", ignoreCase = true) &&
                !format.equals("64Kbps MP3", ignoreCase = true) &&
                (source.equals("original", ignoreCase = true) ||
                    format.equals("VBR MP3", ignoreCase = true) ||
                    format.equals("128Kbps MP3", ignoreCase = true) ||
                    format.isBlank())
        }
        val selectedFiles = if (primaryMp3.isNotEmpty()) primaryMp3 else allMp3

        val chapters = selectedFiles.mapIndexed { index, fileObj ->
            val fileName = fileObj.optString("name")
            val trackNumber = parseTrackNumber(fileObj.optString("track"), index + 1)
            val rawTitle = fileObj.optString("title").trim()
            val chapterTitle = if (rawTitle.isNotEmpty()) {
                rawTitle
            } else {
                fileName.substringAfterLast("/").substringBeforeLast(".").replace("_", " ")
            }
            val durationMs = parseDurationMs(fileObj.optString("length"))
            val sizeBytes = fileObj.optString("size").toLongOrNull() ?: 0L
            val streamUrl = "https://archive.org/download/${encodeUrlPath(book.id)}/${encodeUrlPath(fileName)}"

            AudiobookChapter(
                id = stableChapterId(book.id, fileName),
                bookId = book.id,
                chapterNumber = trackNumber,
                title = chapterTitle,
                author = book.author,
                bookTitle = book.title,
                durationMs = durationMs,
                streamUrl = streamUrl,
                coverArtUrl = book.coverArtUrl,
                fileName = fileName,
                sizeBytes = sizeBytes
            )
        }.sortedWith(compareBy<AudiobookChapter> { it.chapterNumber }.thenBy { it.fileName })

        return chapters
    }

    private fun readStringOrFirst(obj: JSONObject, key: String): String {
        val raw = obj.opt(key) ?: return ""
        return when (raw) {
            is JSONArray -> if (raw.length() > 0) raw.optString(0).trim() else ""
            else -> raw.toString().trim()
        }
    }

    private fun readStringOrJoined(obj: JSONObject, key: String): String {
        val raw = obj.opt(key) ?: return ""
        return when (raw) {
            is JSONArray -> (0 until raw.length())
                .mapNotNull { idx -> raw.optString(idx).trim().takeIf { it.isNotEmpty() } }
                .joinToString(", ")
            else -> raw.toString().trim()
        }
    }

    private fun getJsonString(urlString: String): String {
        var currentUrl = urlString
        repeat(MAX_REDIRECTS + 1) {
            val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = connection.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val location = connection.getHeaderField("Location")
                    if (location.isNullOrBlank()) {
                        throw AudiobookServiceException(code, "Redirect missing Location header")
                    }
                    currentUrl = URL(URL(currentUrl), location).toString()
                } else if (code !in 200..299) {
                    throw AudiobookServiceException(code, "HTTP $code from audiobook service")
                } else {
                    return connection.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
                }
            } finally {
                connection.disconnect()
            }
        }
        throw AudiobookServiceException(310, "Too many redirects from audiobook service")
    }
}

class AudiobookServiceException(
    val statusCode: Int,
    message: String
) : IllegalStateException(message)
