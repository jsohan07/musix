package com.musix.app.data.repository

import android.content.Context
import com.musix.app.data.model.Audiobook
import com.musix.app.data.model.AudiobookChapter
import com.musix.app.data.remote.LibriVoxApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Abstraction for discovering, streaming, and optionally downloading public-domain audiobooks.
 */
interface AudiobookRepository {
    suspend fun browseAudiobooks(query: String, category: String?): List<Audiobook>
    suspend fun getBookDetailsWithChapters(book: Audiobook): Audiobook
    suspend fun downloadChapter(
        book: Audiobook,
        chapter: AudiobookChapter,
        onProgress: (Float) -> Unit
    ): File
    fun deleteDownloadedChapter(bookId: String, fileName: String)
    fun getDownloadedChapterFile(bookId: String, fileName: String): File?
    fun getDownloadedBooks(): List<Audiobook>
}

class LibriVoxAudiobookRepository(
    private val apiClient: LibriVoxApiClient,
    context: Context
) : AudiobookRepository {

    private val booksRootDir = File(context.applicationContext.filesDir, "audiobooks")

    override suspend fun browseAudiobooks(query: String, category: String?): List<Audiobook> {
        return apiClient.searchAudiobooks(query = query, category = category)
    }

    override suspend fun getBookDetailsWithChapters(book: Audiobook): Audiobook {
        val chapters = apiClient.fetchBookChapters(book)
        return book.copy(chapters = chapters)
    }

    override suspend fun downloadChapter(
        book: Audiobook,
        chapter: AudiobookChapter,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val bookDir = bookDirectory(book.id).apply { mkdirs() }
        val targetFile = chapterFile(book.id, chapter.fileName)
        val tempFile = File(bookDir, "${targetFile.name}.part")

        var connection: HttpURLConnection? = null
        try {
            connection = openFollowingRedirects(chapter.streamUrl)
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Download failed with HTTP $code")
            }

            val totalBytes = connection.contentLengthLong.takeIf { it > 0L } ?: chapter.sizeBytes
            var downloadedBytes = 0L

            connection.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        if (totalBytes > 0L) {
                            onProgress((downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                    output.flush()
                }
            }

            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            persistBookMetadata(book, chapter)
            onProgress(1f)
            targetFile
        } catch (e: Exception) {
            if (tempFile.exists()) {
                tempFile.delete()
            }
            throw e
        } finally {
            connection?.disconnect()
        }
    }

    override fun deleteDownloadedChapter(bookId: String, fileName: String) {
        val target = chapterFile(bookId, fileName)
        if (target.exists()) {
            target.delete()
        }
        val bookDir = bookDirectory(bookId)
        val remainingMp3 = bookDir.listFiles()?.any { it.extension.equals("mp3", ignoreCase = true) } == true
        if (!remainingMp3 && bookDir.exists()) {
            bookDir.deleteRecursively()
        }
    }

    override fun getDownloadedChapterFile(bookId: String, fileName: String): File? {
        val file = chapterFile(bookId, fileName)
        return if (file.exists() && file.length() > 0L) file else null
    }

    override fun getDownloadedBooks(): List<Audiobook> {
        if (!booksRootDir.exists()) return emptyList()
        val dirs = booksRootDir.listFiles()?.filter { it.isDirectory } ?: return emptyList()
        return dirs.mapNotNull { dir ->
            val metaFile = File(dir, "book.json")
            if (!metaFile.exists()) return@mapNotNull null
            try {
                val json = JSONObject(metaFile.readText())
                val bookId = json.getString("id")
                val chaptersArr = json.optJSONArray("chapters") ?: JSONArray()
                val chapters = mutableListOf<AudiobookChapter>()
                for (i in 0 until chaptersArr.length()) {
                    val chObj = chaptersArr.getJSONObject(i)
                    val fileName = chObj.getString("fileName")
                    if (getDownloadedChapterFile(bookId, fileName) != null) {
                        chapters.add(
                            AudiobookChapter(
                                id = chObj.getLong("id"),
                                bookId = bookId,
                                chapterNumber = chObj.getInt("chapterNumber"),
                                title = chObj.getString("title"),
                                author = chObj.getString("author"),
                                bookTitle = chObj.getString("bookTitle"),
                                durationMs = chObj.getLong("durationMs"),
                                streamUrl = chObj.getString("streamUrl"),
                                coverArtUrl = chObj.getString("coverArtUrl"),
                                fileName = fileName,
                                sizeBytes = chObj.optLong("sizeBytes", 0L)
                            )
                        )
                    }
                }
                if (chapters.isEmpty()) return@mapNotNull null
                Audiobook(
                    id = bookId,
                    title = json.getString("title"),
                    author = json.getString("author"),
                    description = json.optString("description", ""),
                    coverArtUrl = json.optString("coverArtUrl", "https://archive.org/services/img/$bookId"),
                    downloads = json.optLong("downloads", 0L),
                    chapters = chapters.sortedBy { it.chapterNumber }
                )
            } catch (_: Exception) {
                null
            }
        }.sortedBy { it.title }
    }

    private fun openFollowingRedirects(urlString: String, maxRedirects: Int = 5): HttpURLConnection {
        var currentUrl = urlString
        repeat(maxRedirects) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "MusixAndroid/1.0")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Redirect missing Location header")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many redirects while downloading chapter")
    }

    private fun persistBookMetadata(book: Audiobook, downloadedChapter: AudiobookChapter) {
        val bookDir = bookDirectory(book.id).apply { mkdirs() }
        val metaFile = File(bookDir, "book.json")
        val existingChapters = mutableMapOf<String, AudiobookChapter>()
        if (metaFile.exists()) {
            try {
                val prev = JSONObject(metaFile.readText())
                val arr = prev.optJSONArray("chapters") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val c = arr.getJSONObject(i)
                    val fn = c.getString("fileName")
                    existingChapters[fn] = AudiobookChapter(
                        id = c.getLong("id"),
                        bookId = book.id,
                        chapterNumber = c.getInt("chapterNumber"),
                        title = c.getString("title"),
                        author = c.getString("author"),
                        bookTitle = c.getString("bookTitle"),
                        durationMs = c.getLong("durationMs"),
                        streamUrl = c.getString("streamUrl"),
                        coverArtUrl = c.getString("coverArtUrl"),
                        fileName = fn,
                        sizeBytes = c.optLong("sizeBytes", 0L)
                    )
                }
            } catch (_: Exception) {
            }
        }
        existingChapters[downloadedChapter.fileName] = downloadedChapter

        val chaptersJson = JSONArray()
        existingChapters.values.sortedBy { it.chapterNumber }.forEach { ch ->
            chaptersJson.put(
                JSONObject().apply {
                    put("id", ch.id)
                    put("chapterNumber", ch.chapterNumber)
                    put("title", ch.title)
                    put("author", ch.author)
                    put("bookTitle", ch.bookTitle)
                    put("durationMs", ch.durationMs)
                    put("streamUrl", ch.streamUrl)
                    put("coverArtUrl", ch.coverArtUrl)
                    put("fileName", ch.fileName)
                    put("sizeBytes", ch.sizeBytes)
                }
            )
        }

        val root = JSONObject().apply {
            put("id", book.id)
            put("title", book.title)
            put("author", book.author)
            put("description", book.description)
            put("coverArtUrl", book.coverArtUrl)
            put("downloads", book.downloads)
            put("chapters", chaptersJson)
        }
        metaFile.writeText(root.toString())
    }

    private fun bookDirectory(bookId: String): File {
        val safeId = bookId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(booksRootDir, safeId)
    }

    private fun chapterFile(bookId: String, fileName: String): File {
        val baseName = fileName.substringAfterLast("/").replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(bookDirectory(bookId), baseName)
    }
}
