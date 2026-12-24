package com.kingmusic.player.data

import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset

/**
 * Writes title/artist/album (and optionally the cover) into the audio file
 * itself: ID3v2 for MP3, Vorbis comments for FLAC and the iTunes ilst atom for
 * MP4/M4A. Everything is validated and a backup is kept until the write
 * succeeds; on failure the original bytes are restored.
 */
object TagWriter {

    data class Result(val ok: Boolean, val message: String)

    private const val MAX_FILE_BYTES = 64 * 1024 * 1024
    private const val MAX_ART_BYTES = 8 * 1024 * 1024

    fun createWriteRequest(context: Context, uri: Uri): IntentSender? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return runCatching {
            MediaStore.createWriteRequest(context.contentResolver, listOf(uri)).intentSender
        }.getOrNull()
    }

    suspend fun write(
        context: Context,
        song: Song,
        title: String,
        artist: String,
        album: String,
        artworkPath: String?
    ): Result = withContext(Dispatchers.IO) {
        val original = runCatching { readLimited(context, song.uri) }.getOrNull()
            ?: return@withContext Result(false, "Could not read this file.")
        if (original.size > MAX_FILE_BYTES) {
            return@withContext Result(false, "This file is too large to edit safely.")
        }
        val art = artworkPath?.let { path ->
            runCatching {
                val f = File(path)
                if (f.exists() && f.length() in 1..MAX_ART_BYTES) f.readBytes() else null
            }.getOrNull()
        }?.takeIf { it.isNotEmpty() }
        val artMime = art?.let { sniffImageMime(it) }

        val mime = runCatching { context.contentResolver.getType(song.uri) }.getOrNull()
        val kind = detectKind(original, mime)
        val updated: ByteArray? = try {
            when (kind) {
                Kind.MP3 -> Mp3Tags.rewrite(original, title, artist, album, art, artMime)
                Kind.FLAC -> FlacTags.rewrite(original, title, artist, album, art, artMime)
                Kind.MP4 -> Mp4Tags.rewrite(original, title, artist, album, art, artMime)
                Kind.UNKNOWN -> null
            }
        } catch (e: Throwable) {
            return@withContext Result(false, e.message ?: "Could not build the updated tag.")
        }
        if (updated == null) {
            return@withContext Result(
                false,
                "This file format is not supported for in-file tags yet. The edit is still saved inside KING MUSIC."
            )
        }
        if (updated.isEmpty() || updated.size > MAX_FILE_BYTES) {
            return@withContext Result(false, "The updated file was not valid.")
        }

        val backup = File(context.cacheDir, "tag_write_backup.bin")
        runCatching {
            backup.parentFile?.mkdirs()
            backup.writeBytes(original)
        }

        val written = runCatching {
            context.contentResolver.openOutputStream(song.uri, "wt")?.use { out ->
                out.write(updated)
                out.flush()
            } ?: error("write access was not granted")
        }
        if (written.isSuccess) {
            runCatching { backup.delete() }
            Result(true, "Title, artist, album${if (art != null) " and cover" else ""} written into the file.")
        } else {
            // Put the original bytes back so a failed write never leaves a broken song.
            runCatching {
                context.contentResolver.openOutputStream(song.uri, "wt")?.use { out ->
                    out.write(original)
                    out.flush()
                }
            }
            runCatching { backup.delete() }
            Result(false, written.exceptionOrNull()?.message ?: "The file could not be written.")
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
                if (total > MAX_FILE_BYTES) return null
                out.write(buf, 0, n)
            }
            return out.toByteArray()
        }
    }

    private enum class Kind { MP3, FLAC, MP4, UNKNOWN }

    private fun detectKind(data: ByteArray, mime: String?): Kind {
        if (data.size >= 10 && data[0] == 'I'.code.toByte() && data[1] == 'D'.code.toByte() &&
            data[2] == '3'.code.toByte()
        ) return Kind.MP3
        if (data.size >= 4 && data[0] == 'f'.code.toByte() && data[1] == 'L'.code.toByte() &&
            data[2] == 'a'.code.toByte() && data[3] == 'C'.code.toByte()
        ) return Kind.FLAC
        if (data.size >= 12 && data[4] == 'f'.code.toByte() && data[5] == 't'.code.toByte() &&
            data[6] == 'y'.code.toByte() && data[7] == 'p'.code.toByte()
        ) return Kind.MP4
        val m = mime?.lowercase().orEmpty()
        return when {
            m.contains("mpeg") || m.contains("mp3") -> Kind.MP3
            m.contains("flac") -> Kind.FLAC
            m.contains("mp4") || m.contains("m4a") -> Kind.MP4
            else -> Kind.UNKNOWN
        }
    }

    private fun sniffImageMime(data: ByteArray): String {
        if (data.size >= 8 && data[0] == 0x89.toByte() && data[1] == 'P'.code.toByte() &&
            data[2] == 'N'.code.toByte() && data[3] == 'G'.code.toByte()
        ) return "image/png"
        return "image/jpeg"
    }

    // ------------------------------------------------------------------ MP3

    private object Mp3Tags {

        private data class Frame(val id: String, val payload: ByteArray)

        fun rewrite(
            original: ByteArray,
            title: String,
            artist: String,
            album: String,
            art: ByteArray?,
            artMime: String?
        ): ByteArray {
            var audioStart = 0
            var frames = ArrayList<Frame>()
            if (original.size >= 10 && original[0] == 'I'.code.toByte() &&
                original[1] == 'D'.code.toByte() && original[2] == '3'.code.toByte()
            ) {
                val major = original[3].toInt() and 0xFF
                val flags = original[5].toInt() and 0xFF
                val tagSize = syncSafe(original, 6)
                audioStart = (10 + tagSize + if ((flags and 0x10) != 0) 10 else 0)
                    .coerceAtMost(original.size)
                if (major == 3 || major == 4) {
                    val end = (10 + tagSize).coerceAtMost(original.size)
                    var pos = 10
                    while (pos + 10 <= end) {
                        val id = String(original, pos, 4, Charsets.ISO_8859_1)
                        if (id[0].code == 0 || id.isBlank()) break
                        val size = if (major == 4) syncSafe(original, pos + 4)
                        else original.beInt(pos + 4)
                        if (size <= 0 || pos + 10 + size > end) break
                        val payload = original.copyOfRange(pos + 10, pos + 10 + size)
                        frames.add(Frame(id, convertIfNeeded(id, payload, major)))
                        pos += 10 + size
                    }
                }
            }

            val rebuilt = ArrayList<Frame>()
            for (f in frames) {
                val replace = f.id == "TIT2" || f.id == "TPE1" || f.id == "TALB" ||
                    (art != null && f.id == "APIC")
                if (!replace) rebuilt.add(f)
            }
            rebuilt.add(Frame("TIT2", textPayload(title)))
            rebuilt.add(Frame("TPE1", textPayload(artist)))
            rebuilt.add(Frame("TALB", textPayload(album)))
            if (art != null) {
                rebuilt.add(Frame("APIC", apicPayload(art, artMime ?: "image/jpeg")))
            }

            val out = ByteArrayOutputStream()
            for (f in rebuilt) {
                out.write(f.id.toByteArray(Charsets.ISO_8859_1))
                out.write(intBytes(f.payload.size))
                out.write(byteArrayOf(0, 0))
                out.write(f.payload)
            }
            val framesBytes = out.toByteArray()
            val result = ByteArrayOutputStream()
            result.write(byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), 3, 0, 0))
            result.write(syncSafeBytes(framesBytes.size))
            result.write(framesBytes)
            if (audioStart < original.size) {
                result.write(original, audioStart, original.size - audioStart)
            }
            return result.toByteArray()
        }

        private fun convertIfNeeded(id: String, payload: ByteArray, major: Int): ByteArray {
            if (major != 4 || !id.startsWith("T") || payload.isEmpty() || payload[0] != 3.toByte()) {
                return payload
            }
            val text = runCatching { String(payload, 1, payload.size - 1, Charsets.UTF_8) }
                .getOrNull() ?: return payload
            return textPayload(text)
        }

        private fun textPayload(text: String): ByteArray {
            val out = ByteArrayOutputStream()
            out.write(1) // UTF-16 with BOM
            out.write(0xFE)
            out.write(0xFF)
            out.write(text.toByteArray(Charsets.UTF_16BE))
            return out.toByteArray()
        }

        private fun apicPayload(art: ByteArray, mime: String): ByteArray {
            val out = ByteArrayOutputStream()
            out.write(0) // ISO-8859-1 description
            out.write(mime.toByteArray(Charsets.ISO_8859_1))
            out.write(0)
            out.write(3) // front cover
            out.write(0) // empty description
            out.write(art)
            return out.toByteArray()
        }
    }

    // ----------------------------------------------------------------- FLAC

    private object FlacTags {

        private data class Block(val type: Int, val data: ByteArray)

        fun rewrite(
            original: ByteArray,
            title: String,
            artist: String,
            album: String,
            art: ByteArray?,
            artMime: String?
        ): ByteArray {
            val blocks = ArrayList<Block>()
            var pos = 4
            var audioStart = -1
            while (pos + 4 <= original.size) {
                val header = original[pos].toInt() and 0xFF
                val last = (header and 0x80) != 0
                val type = header and 0x7F
                val length = original.beInt24(pos + 1)
                if (length < 0 || pos + 4 + length > original.size) break
                blocks.add(Block(type, original.copyOfRange(pos + 4, pos + 4 + length)))
                pos += 4 + length
                if (last) {
                    audioStart = pos
                    break
                }
            }
            if (audioStart < 0 || audioStart > original.size) {
                error("The FLAC metadata block is damaged.")
            }
            if (blocks.none { it.type == 0 }) error("The FLAC stream has no audio description block.")

            var comment = blocks.firstOrNull { it.type == 4 }?.data
            val kept = ArrayList<Block>()
            for (b in blocks) {
                when {
                    b.type == 4 -> Unit
                    b.type == 6 && art != null -> Unit
                    else -> kept.add(b)
                }
            }
            val newComment = buildComment(comment, title, artist, album)
            val outBlocks = ArrayList<Block>()
            val streamInfo = kept.first { it.type == 0 }
            outBlocks.add(streamInfo)
            kept.filter { it.type != 0 }.forEach { outBlocks.add(it) }
            outBlocks.add(Block(4, newComment))
            if (art != null) outBlocks.add(Block(6, pictureBlock(art, artMime ?: "image/jpeg")))

            val out = ByteArrayOutputStream()
            out.write("fLaC".toByteArray(Charsets.ISO_8859_1))
            for (i in outBlocks.indices) {
                val b = outBlocks[i]
                val isLast = i == outBlocks.lastIndex
                out.write((if (isLast) 0x80 else 0) or (b.type and 0x7F))
                val len = b.data.size
                out.write(byteArrayOf((len shr 16).toByte(), (len shr 8).toByte(), len.toByte()))
                out.write(b.data)
            }
            out.write(original, audioStart, original.size - audioStart)
            return out.toByteArray()
        }

        private fun buildComment(old: ByteArray?, title: String, artist: String, album: String): ByteArray {
            var vendor = "KING MUSIC"
            val preserved = ArrayList<String>()
            if (old != null && old.size >= 8) {
                runCatching {
                    var p = 0
                    val vendorLen = old.leInt(p)
                    p += 4
                    if (vendorLen >= 0 && p + vendorLen <= old.size) {
                        vendor = String(old, p, vendorLen, Charsets.UTF_8)
                        p += vendorLen
                    }
                    if (p + 4 <= old.size) {
                        val count = old.leInt(p)
                        p += 4
                        var i = 0
                        while (i < count && p + 4 <= old.size) {
                            val len = old.leInt(p)
                            p += 4
                            if (len < 0 || p + len > old.size) break
                            val line = String(old, p, len, Charsets.UTF_8)
                            p += len
                            val key = line.substringBefore('=', "").uppercase()
                            if (key != "TITLE" && key != "ARTIST" && key != "ALBUM") {
                                preserved.add(line)
                            }
                            i++
                        }
                    }
                }
            }
            val out = ByteArrayOutputStream()
            val vendorBytes = vendor.toByteArray(Charsets.UTF_8)
            out.write(intLe(vendorBytes.size))
            out.write(vendorBytes)
            val comments = ArrayList<String>()
            comments.addAll(preserved)
            comments.add("TITLE=$title")
            comments.add("ARTIST=$artist")
            comments.add("ALBUM=$album")
            out.write(intLe(comments.size))
            for (c in comments) {
                val bytes = c.toByteArray(Charsets.UTF_8)
                out.write(intLe(bytes.size))
                out.write(bytes)
            }
            return out.toByteArray()
        }

        private fun pictureBlock(art: ByteArray, mime: String): ByteArray {
            val out = ByteArrayOutputStream()
            out.write(intBytes(3)) // front cover
            val mimeBytes = mime.toByteArray(Charsets.ISO_8859_1)
            out.write(intBytes(mimeBytes.size))
            out.write(mimeBytes)
            out.write(intBytes(0)) // description
            out.write(intBytes(0)) // width
            out.write(intBytes(0)) // height
            out.write(intBytes(0)) // depth
            out.write(intBytes(0)) // colors
            out.write(intBytes(art.size))
            out.write(art)
            return out.toByteArray()
        }
    }

    // ------------------------------------------------------------------ MP4

    private object Mp4Tags {

        private data class Atom(
            val type: String,
            val payload: ByteArray,
            val headerSize: Int = 8
        ) {
            val bytes: ByteArray
                get() {
                    val out = ByteArrayOutputStream()
                    out.write(intBytes(8 + payload.size))
                    out.write(type.toByteArray(Charsets.ISO_8859_1))
                    out.write(payload)
                    return out.toByteArray()
                }
        }

        private fun parseAtoms(data: ByteArray, start: Int, end: Int): List<Atom> {
            val list = ArrayList<Atom>()
            var pos = start
            while (pos + 8 <= end) {
                var size = data.beInt(pos)
                val type = String(data, pos + 4, 4, Charsets.ISO_8859_1)
                var header = 8
                if (size == 1) {
                    if (pos + 16 > end) break
                    val hi = data.beInt(pos + 8).toLong() and 0xFFFFFFFFL
                    val lo = data.beInt(pos + 12).toLong() and 0xFFFFFFFFL
                    val large = (hi shl 32) or lo
                    if (large <= 16 || large > Int.MAX_VALUE) break
                    size = large.toInt()
                    header = 16
                } else if (size == 0) {
                    size = end - pos
                }
                if (size < header || pos + size > end) break
                list.add(Atom(type, data.copyOfRange(pos + header, pos + size), header))
                pos += size
            }
            return list
        }

        private val CONTAINERS = setOf(
            "moov", "trak", "mdia", "minf", "stbl", "edts", "dinf", "udta", "ilst", "mvex", "moof", "traf"
        )

        fun rewrite(
            original: ByteArray,
            title: String,
            artist: String,
            album: String,
            art: ByteArray?,
            artMime: String?
        ): ByteArray {
            val top = parseAtoms(original, 0, original.size)
            val moovIndex = top.indexOfFirst { it.type == "moov" }
            if (moovIndex < 0) error("The MP4 file has no movie header.")
            val moov = top[moovIndex]
            val mdatBeforeMoov = top.take(moovIndex).any { it.type == "mdat" }

            val moovChildren = parseAtoms(moov.payload, 0, moov.payload.size)
            val updatedChildren = ArrayList<Atom>()
            var foundUdta = false
            for (child in moovChildren) {
                if (child.type == "udta") {
                    foundUdta = true
                    updatedChildren.add(rewriteUdta(child, title, artist, album, art, artMime))
                } else {
                    updatedChildren.add(child)
                }
            }
            if (!foundUdta) {
                updatedChildren.add(makeUdta(title, artist, album, art, artMime))
            }
            val moovPayload = concat(updatedChildren.map { it.bytes })
            val newMoovAtom = Atom("moov", moovPayload)
            var newMoovBytes = newMoovAtom.bytes

            if (!mdatBeforeMoov) {
                val oldMoovSize = moov.headerSize + moov.payload.size
                val delta = newMoovBytes.size - oldMoovSize
                if (delta != 0) {
                    newMoovBytes = patchChunkOffsets(newMoovBytes, delta)
                }
            }

            val out = ByteArrayOutputStream()
            top.forEachIndexed { index, atom ->
                if (index == moovIndex) out.write(newMoovBytes) else out.write(atom.bytes)
            }
            return out.toByteArray()
        }

        private fun rewriteUdta(
            udta: Atom,
            title: String,
            artist: String,
            album: String,
            art: ByteArray?,
            artMime: String?
        ): Atom {
            val children = parseAtoms(udta.payload, 0, udta.payload.size)
            val out = ArrayList<Atom>()
            var foundMeta = false
            for (child in children) {
                if (child.type == "meta") {
                    foundMeta = true
                    out.add(rewriteMeta(child, title, artist, album, art, artMime))
                } else out.add(child)
            }
            if (!foundMeta) out.add(makeMeta(title, artist, album, art, artMime))
            return Atom("udta", concat(out.map { it.bytes }))
        }

        private fun makeUdta(
            title: String,
            artist: String,
            album: String,
            art: ByteArray?,
            artMime: String?
        ): Atom = Atom("udta", makeMeta(title, artist, album, art, artMime).bytes)

        private fun rewriteMeta(
            meta: Atom,
            title: String,
            artist: String,
            album: String,
            art: ByteArray?,
            artMime: String?
        ): Atom {
            if (meta.payload.size < 4) return makeMeta(title, artist, album, art, artMime)
            val fullBox = meta.payload.copyOfRange(0, 4)
            val children = parseAtoms(meta.payload, 4, meta.payload.size)
            val out = ArrayList<ByteArray>()
            out.add(fullBox)
            var foundIlst = false
            var hasHdlr = false
            for (child in children) {
                when (child.type) {
                    "ilst" -> {
                        foundIlst = true
                        out.add(rewriteIlst(child, title, artist, album, art, artMime).bytes)
                    }
                    "hdlr" -> {
                        hasHdlr = true
                        out.add(child.bytes)
                    }
                    else -> out.add(child.bytes)
                }
            }
            if (!hasHdlr) out.add(1, handlerAtom())
            if (!foundIlst) out.add(rewriteIlst(Atom("ilst", ByteArray(0)), title, artist, album, art, artMime).bytes)
            return Atom("meta", concat(out))
        }

        private fun makeMeta(
            title: String,
            artist: String,
            album: String,
            art: ByteArray?,
            artMime: String?
        ): Atom {
            val out = ByteArrayOutputStream()
            out.write(byteArrayOf(0, 0, 0, 0))
            out.write(handlerAtom())
            out.write(rewriteIlst(Atom("ilst", ByteArray(0)), title, artist, album, art, artMime).bytes)
            return Atom("meta", out.toByteArray())
        }

        private fun handlerAtom(): ByteArray {
            val payload = ByteArray(24)
            // version/flags = 0, pre_defined = 0, handler_type = 'mdir', reserved = 0
            "mdir".toByteArray(Charsets.ISO_8859_1).copyInto(payload, 8)
            return Atom("hdlr", payload).bytes
        }

        private fun rewriteIlst(
            ilst: Atom,
            title: String,
            artist: String,
            album: String,
            art: ByteArray?,
            artMime: String?
        ): Atom {
            val items = parseAtoms(ilst.payload, 0, ilst.payload.size)
            val out = ByteArrayOutputStream()
            for (item in items) {
                val replace = item.type == "\u00A9nam" || item.type == "\u00A9ART" ||
                    item.type == "\u00A9alb" || (item.type == "covr" && art != null)
                if (!replace) out.write(item.bytes)
            }
            out.write(textItem("\u00A9nam", title))
            out.write(textItem("\u00A9ART", artist))
            out.write(textItem("\u00A9alb", album))
            if (art != null) out.write(coverItem(art, artMime ?: "image/jpeg"))
            return Atom("ilst", out.toByteArray())
        }

        private fun textItem(type: String, text: String): ByteArray {
            val dataPayload = concat(
                listOf(
                    intBytes(1), // UTF-8
                    intBytes(0), // locale
                    text.toByteArray(Charsets.UTF_8)
                )
            )
            return Atom(type, Atom("data", dataPayload).bytes).bytes
        }

        private fun coverItem(art: ByteArray, mime: String): ByteArray {
            val kind = if (mime == "image/png") 14 else 13
            val dataPayload = concat(listOf(intBytes(kind), intBytes(0), art))
            return Atom("covr", Atom("data", dataPayload).bytes).bytes
        }

        private fun patchChunkOffsets(atomBytes: ByteArray, delta: Int): ByteArray {
            val atoms = parseAtoms(atomBytes, 0, atomBytes.size)
            return concat(atoms.map { patchAtom(it, delta) })
        }

        private fun patchAtom(atom: Atom, delta: Int): ByteArray {
            if (atom.type == "stco" || atom.type == "co64") {
                if (atom.payload.size < 8) return atom.bytes
                val version = atom.payload.copyOfRange(0, 4)
                val count = atom.payload.beInt(4)
                val entrySize = if (atom.type == "stco") 4 else 8
                if (count < 0 || 8 + count * entrySize > atom.payload.size) return atom.bytes
                val out = ByteArrayOutputStream()
                out.write(version)
                out.write(intBytes(count))
                for (i in 0 until count) {
                    val off = 8 + i * entrySize
                    if (entrySize == 4) {
                        val old = atom.payload.beInt(off)
                        out.write(intBytes(old + delta))
                    } else {
                        val hi = (atom.payload.beInt(off).toLong() and 0xFFFFFFFFL) shl 32
                        val lo = atom.payload.beInt(off + 4).toLong() and 0xFFFFFFFFL
                        val updated = ((hi or lo) + delta)
                        out.write(intBytes((updated shr 32).toInt()))
                        out.write(intBytes(updated.toInt()))
                    }
                }
                return Atom(atom.type, out.toByteArray()).bytes
            }
            if (atom.type in CONTAINERS) {
                val prefix = if (atom.type == "meta") 4 else 0
                if (atom.payload.size < prefix) return atom.bytes
                val childStart = prefix
                val children = parseAtoms(atom.payload, childStart, atom.payload.size)
                if (children.isEmpty()) return atom.bytes
                val payload = ByteArrayOutputStream()
                if (prefix > 0) payload.write(atom.payload, 0, prefix)
                children.forEach { payload.write(patchAtom(it, delta)) }
                return Atom(atom.type, payload.toByteArray()).bytes
            }
            return atom.bytes
        }

        private fun concat(parts: List<ByteArray>): ByteArray {
            val out = ByteArrayOutputStream()
            parts.forEach { out.write(it) }
            return out.toByteArray()
        }
    }
}



private fun ByteArray.beInt(offset: Int): Int =
    ((this[offset].toInt() and 0xFF) shl 24) or
        ((this[offset + 1].toInt() and 0xFF) shl 16) or
        ((this[offset + 2].toInt() and 0xFF) shl 8) or
        (this[offset + 3].toInt() and 0xFF)

private fun ByteArray.beInt24(offset: Int): Int =
    ((this[offset].toInt() and 0xFF) shl 16) or
        ((this[offset + 1].toInt() and 0xFF) shl 8) or
        (this[offset + 2].toInt() and 0xFF)

private fun ByteArray.leInt(offset: Int): Int =
    (this[offset].toInt() and 0xFF) or
        ((this[offset + 1].toInt() and 0xFF) shl 8) or
        ((this[offset + 2].toInt() and 0xFF) shl 16) or
        ((this[offset + 3].toInt() and 0xFF) shl 24)

private fun syncSafe(data: ByteArray, offset: Int): Int =
    ((data[offset].toInt() and 0x7F) shl 21) or
        ((data[offset + 1].toInt() and 0x7F) shl 14) or
        ((data[offset + 2].toInt() and 0x7F) shl 7) or
        (data[offset + 3].toInt() and 0x7F)

private fun syncSafeBytes(size: Int): ByteArray = byteArrayOf(
    ((size shr 21) and 0x7F).toByte(),
    ((size shr 14) and 0x7F).toByte(),
    ((size shr 7) and 0x7F).toByte(),
    (size and 0x7F).toByte()
)

private fun intBytes(value: Int): ByteArray = byteArrayOf(
    (value shr 24).toByte(), (value shr 16).toByte(),
    (value shr 8).toByte(), value.toByte()
)

private fun intLe(value: Int): ByteArray = byteArrayOf(
    value.toByte(), (value shr 8).toByte(),
    (value shr 16).toByte(), (value shr 24).toByte()
)
