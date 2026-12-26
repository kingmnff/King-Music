package com.kingmusic.player.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Finds the "original" cover art for a track, without any network:
 * 1. art embedded in the audio file itself (ID3 APIC, FLAC PICTURE, MP4 covr)
 * 2. images sitting in the same folder with a similar name (cover.jpg, folder.png,
 *    <song name>.jpg, ...)
 * 3. MediaStore's album art as the last fallback.
 *
 * Results are ordered best-first so the picker can show the most likely
 * original cover as the first card.
 */
object CoverFinder {

    data class Candidate(
        val source: Source,
        val bytes: ByteArray,
        val label: String
    ) {
        val mime: String? = sniffImageMime(bytes)
    }

    enum class Source { EMBEDDED, FOLDER_IMAGE, ALBUM_ART }

    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")
    private val GENERIC_NAMES = listOf(
        "cover", "folder", "front", "album", "art", "albumart", "thumb"
    )
    private val MAX_CANDIDATE_BYTES = 8 * 1024 * 1024
    private val MAX_FOLDER_SCAN = 24

    /** Best-first list of original covers for this song. */
    suspend fun find(context: Context, song: Song): List<Candidate> = kotlinx.coroutines.withContext(
        kotlinx.coroutines.Dispatchers.IO
    ) {
        val found = LinkedHashMap<String, Candidate>()

        runCatching { embeddedCandidates(context, song) }.getOrNull()?.forEach { c ->
            found.putIfAbsent(c.label.lowercase() + c.bytes.size, c)
        }
        runCatching { folderCandidates(song) }.getOrNull()?.forEach { c ->
            found.putIfAbsent(c.label.lowercase() + c.bytes.size, c)
        }
        runCatching { albumArtCandidate(context, song) }.getOrNull()?.let { c ->
            found.putIfAbsent(c.label.lowercase() + c.bytes.size, c)
        }

        found.values.toList()
    }

    /** Reads a candidate content/file Uri as decoded bytes (bounded). */
    fun loadBytes(context: Context, candidate: Candidate): ByteArray? = runCatching {
        candidate.bytes
    }.getOrNull()

    // ---- 1. embedded art ----

    private fun embeddedCandidates(context: Context, song: Song): List<Candidate> {
        val bytes = readLimited(context, song.uri) ?: return emptyList()
        val results = mutableListOf<Candidate>()

        extractId3Pictures(bytes, results)
        if (results.isEmpty()) extractFlacPicture(bytes, results)
        if (results.isEmpty()) extractMp4Covr(bytes, results)

        return results.take(3).mapIndexed { i, b ->
            Candidate(
                source = Source.EMBEDDED,
                bytes = b,
                label = if (i == 0) "In this file" else "In this file #${i + 1}"
            )
        }
    }

    private fun readLimited(context: Context, uri: Uri): ByteArray? {
        val input = context.contentResolver.openInputStream(uri) ?: return null
        input.use {
            val out = ByteArrayOutputStream()
            val buf = ByteArray(64 * 1024)
            var total = 0
            while (true) {
                val n = it.read(buf)
                if (n < 0) break
                total += n
                if (total > 64 * 1024 * 1024) return null
                out.write(buf, 0, n)
            }
            return out.toByteArray()
        }
    }

    // ---- ID3v2 APIC ----

    private fun extractId3Pictures(data: ByteArray, out: MutableList<ByteArray>) {
        if (data.size < 10) return
        if (!(data[0] == 'I'.code.toByte() && data[1] == 'D'.code.toByte() && data[2] == '3'.code.toByte())) return
        val major = data[3].toInt() and 0xFF
        if (major < 3 || major > 4) return
        val flags = data[5].toInt() and 0xFF
        val size = syncSafe(data, 6) ?: return
        if (size <= 10 || size > data.size - 10) return

        var pos = 10
        val end = 10 + size
        // Skip extended header if present.
        if (flags and 0x40 != 0 && pos + 4 <= end) {
            val ext = if (major == 4) syncSafe(data, pos) ?: 0 else beInt(data, pos) + 4
            pos += ext.coerceAtLeast(4)
        }

        val frameIdLen = 4
        while (pos + frameIdLen + 4 <= end && out.size < 4) {
            val id = String(data, pos, frameIdLen, Charsets.ISO_8859_1)
            if (id.none { it in 'A'..'Z' }) break
            val frameSize = if (major == 4) {
                syncSafe(data, pos + 4) ?: break
            } else {
                beInt(data, pos + 4)
            }
            if (frameSize <= 0 || pos + 10 + frameSize > end) break
            val body = pos + 10
            if (id == "APIC" || id == "PIC") {
                val pic = parseApic(data, body, frameSize, id == "PIC")
                if (pic != null) out += pic
            }
            pos += 10 + frameSize
        }
    }

    private fun parseApic(data: ByteArray, start: Int, size: Int, isV2: Boolean): ByteArray? {
        var p = start
        val bodyEnd = start + size
        if (p >= bodyEnd) return null
        p++ // text encoding
        if (isV2) {
            p += 3 // 3-char image format
        } else {
            while (p < bodyEnd && data[p] != 0.toByte()) p++
            p++ // mime null
        }
        if (p >= bodyEnd) return null
        p++ // picture type
        // description, terminated per encoding (utf16 -> double null)
        val encoding = data[start].toInt() and 0xFF
        if (encoding == 1 || encoding == 2) {
            while (p + 1 < bodyEnd && !(data[p] == 0.toByte() && data[p + 1] == 0.toByte())) p++
            p += 2
        } else {
            while (p < bodyEnd && data[p] != 0.toByte()) p++
            p++
        }
        if (p >= bodyEnd) return null
        val artLen = bodyEnd - p
        if (artLen !in 64..MAX_CANDIDATE_BYTES) return null
        return data.copyOfRange(p, bodyEnd)
    }

    private fun syncSafe(data: ByteArray, off: Int): Int? {
        if (off + 4 > data.size) return null
        val b0 = data[off].toInt() and 0x7F
        val b1 = data[off + 1].toInt() and 0x7F
        val b2 = data[off + 2].toInt() and 0x7F
        val b3 = data[off + 3].toInt() and 0x7F
        return (b0 shl 21) or (b1 shl 14) or (b2 shl 7) or b3
    }

    private fun beInt(data: ByteArray, off: Int): Int {
        if (off + 4 > data.size) return 0
        return ((data[off].toInt() and 0xFF) shl 24) or
            ((data[off + 1].toInt() and 0xFF) shl 16) or
            ((data[off + 2].toInt() and 0xFF) shl 8) or
            (data[off + 3].toInt() and 0xFF)
    }

    // ---- FLAC PICTURE block ----

    private fun extractFlacPicture(data: ByteArray, out: MutableList<ByteArray>) {
        if (data.size < 8) return
        if (!(data[0] == 'f'.code.toByte() && data[1] == 'L'.code.toByte() &&
                data[2] == 'a'.code.toByte() && data[3] == 'C'.code.toByte())
        ) return
        var pos = 4
        while (pos + 4 <= data.size && out.isEmpty()) {
            val header = data[pos].toInt() and 0xFF
            val type = (header and 0x7F)
            val blockLen = ((data[pos + 1].toInt() and 0xFF) shl 16) or
                ((data[pos + 2].toInt() and 0xFF) shl 8) or
                (data[pos + 3].toInt() and 0xFF)
            val body = pos + 4
            if (type == 6 && body + blockLen <= data.size) {
                val buf = ByteBuffer.wrap(data, body, blockLen).order(ByteOrder.BIG_ENDIAN)
                buf.int // type
                val mimeLen = buf.int
                buf.position(buf.position() + mimeLen)
                val descLen = buf.int
                buf.position(buf.position() + descLen)
                buf.int; buf.int; buf.int; buf.int // dims, depth, colors
                val dataLen = buf.int
                if (dataLen in 64..MAX_CANDIDATE_BYTES && buf.position() + dataLen <= body + blockLen) {
                    val art = ByteArray(dataLen)
                    buf.get(art)
                    out += art
                }
            }
            if (header and 0x80 != 0) break
            pos = body + blockLen
        }
    }

    // ---- MP4 covr atom ----

    private fun extractMp4Covr(data: ByteArray, out: MutableList<ByteArray>) {
        var pos = 0
        findCovr(data, 0, data.size, out, depth = 0)
    }

    private fun findCovr(
        data: ByteArray,
        start: Int,
        end: Int,
        out: MutableList<ByteArray>,
        depth: Int
    ) {
        if (depth > 6 || out.isNotEmpty()) return
        var pos = start
        while (pos + 8 <= end && out.isEmpty()) {
            val size = beInt(data, pos)
            if (size < 8 || pos + size > end) break
            val type = String(data, pos + 4, 4, Charsets.ISO_8859_1)
            if (type == "covr") {
                // ilst data atoms follow
                var p = pos + 8
                while (p + 8 <= pos + size && out.isEmpty()) {
                    val dSize = beInt(data, p)
                    if (dSize < 8 || p + dSize > pos + size) break
                    val dType = beInt(data, p + 8)
                    if (dType == 13 || dType == 14) { // png or jpeg
                        val artStart = p + 16
                        val artLen = dSize - 16
                        if (artLen in 64..MAX_CANDIDATE_BYTES && artStart + artLen <= data.size) {
                            out += data.copyOfRange(artStart, artStart + artLen)
                        }
                    }
                    p += dSize
                }
            } else if (type in CONTAINER_ATOMS) {
                findCovr(data, pos + 8, pos + size, out, depth + 1)
            }
            pos += size
        }
    }

    private val CONTAINER_ATOMS = setOf("moov", "udta", "meta", "ilst")

    // ---- 2. images next to the file ----

    private fun folderCandidates(song: Song): List<Candidate> {
        val dir = song.folderPath.takeIf { it.isNotBlank() }?.let { java.io.File(it) } ?: return emptyList()
        val files = dir.listFiles() ?: return emptyList()
        val images = files.filter {
            it.isFile && it.extension.lowercase() in IMAGE_EXTENSIONS &&
                it.length() in 1024..MAX_CANDIDATE_BYTES
        }
        if (images.isEmpty()) return emptyList()

        val titleKey = song.title.lowercase().replace(Regex("[^a-z0-9\\p{L}\\p{N}]+"), " ").trim()
        val albumKey = song.album.lowercase().replace(Regex("[^a-z0-9\\p{L}\\p{N}]+"), " ").trim()

        val scored = images.map { f ->
            val name = f.nameWithoutExtension.lowercase()
                .replace(Regex("[^a-z0-9\\p{L}\\p{N}]+"), " ").trim()
            val score = when {
                GENERIC_NAMES.any { name.startsWith(it) } -> 3
                titleKey.isNotBlank() && name.contains(titleKey) -> 2
                albumKey.isNotBlank() && name.contains(albumKey) -> 2
                else -> 0
            }
            score to f
        }.sortedByDescending { it.first }.take(MAX_FOLDER_SCAN)

        return scored.filter { it.first > 0 }
            .take(3)
            .mapIndexed { i, (_, f) ->
                Candidate(
                    source = Source.FOLDER_IMAGE,
                    bytes = f.readBytes(),
                    label = f.name
                )
            }
    }

    // ---- 3. MediaStore album art ----

    private fun albumArtCandidate(context: Context, song: Song): Candidate? {
        if (song.albumId <= 0L) return null
        val uri = ContentUris.withAppendedId(
            Uri.parse("content://media/external/audio/albumart"),
            song.albumId
        )
        val bytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(32 * 1024)
                var total = 0
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > MAX_CANDIDATE_BYTES) return@use null
                    out.write(buf, 0, n)
                }
                out.toByteArray()
            }
        }.getOrNull() ?: return null
        if (bytes.size < 64) return null
        return Candidate(
            source = Source.ALBUM_ART,
            bytes = bytes,
            label = "Album art"
        )
    }

    fun sniffImageMime(bytes: ByteArray): String? {
        if (bytes.size < 4) return null
        return when {
            bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() -> "image/jpeg"
            bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte() &&
                bytes[2] == 'N'.code.toByte() && bytes[3] == 'G'.code.toByte() -> "image/png"
            bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
                bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() -> "image/webp"
            else -> null
        }
    }

    private fun <K, V> MutableMap<K, V>.putIfAbsent(key: K, value: V) {
        if (!containsKey(key)) put(key, value)
    }
}
