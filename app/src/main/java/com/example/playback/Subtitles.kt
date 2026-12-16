package com.example.playback

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import com.example.library.SubtitleEncoding
import com.example.library.SubtitleTrackInfo
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

object SubtitleParser {
    private val htmlTagRegex = Regex("<[^>]+>")
    private val srtTimestampRegex = Regex(
        """(\d{1,2}):(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{1,2}):(\d{2}):(\d{2})[,.](\d{3})"""
    )
    private val vttTimestampRegex = Regex(
        """(?:(\d{1,2}):)?(\d{2}):(\d{2})\.(\d{3})\s*-->\s*(?:(\d{1,2}):)?(\d{2}):(\d{2})\.(\d{3})"""
    )

    fun detectCharset(bytes: ByteArray, override: SubtitleEncoding = SubtitleEncoding.AUTO): Charset {
        override.charsetName?.let { name ->
            return runCatching { Charset.forName(name) }.getOrDefault(Charsets.UTF_8)
        }
        if (bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()
        ) {
            return Charsets.UTF_8
        }
        if (bytes.size >= 2) {
            if (bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
                return Charsets.UTF_16BE
            }
            if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
                return Charsets.UTF_16LE
            }
        }
        // Check if valid UTF-8
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return try {
            decoder.decode(ByteBuffer.wrap(bytes))
            Charsets.UTF_8
        } catch (_: Exception) {
            runCatching { Charset.forName("windows-1252") }.getOrDefault(Charsets.ISO_8859_1)
        }
    }

    fun decodeBytes(bytes: ByteArray, override: SubtitleEncoding = SubtitleEncoding.AUTO): String {
        val charset = detectCharset(bytes, override)
        val raw = String(bytes, charset)
        return raw.removePrefix("\uFEFF")
    }

    fun parse(content: String, isVtt: Boolean): List<SubtitleCue> {
        val normalized = content.replace("\r\n", "\n").replace('\r', '\n')
        val blocks = normalized.split(Regex("\n\\s*\n"))
        val cues = mutableListOf<SubtitleCue>()

        for (block in blocks) {
            val lines = block.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
            if (lines.isEmpty()) continue
            val first = lines.first().trim()
            if (isVtt && (first.startsWith("WEBVTT") || first.startsWith("NOTE") || first.startsWith("STYLE"))) {
                continue
            }

            var timeLineIndex = -1
            var startMs = -1L
            var endMs = -1L

            for (i in lines.indices) {
                val line = lines[i].trim()
                val srtMatch = srtTimestampRegex.find(line)
                if (srtMatch != null) {
                    val g = srtMatch.groupValues
                    startMs = toMs(g[1].toLong(), g[2].toLong(), g[3].toLong(), g[4].toLong())
                    endMs = toMs(g[5].toLong(), g[6].toLong(), g[7].toLong(), g[8].toLong())
                    timeLineIndex = i
                    break
                }
                val vttMatch = vttTimestampRegex.find(line)
                if (vttMatch != null) {
                    val g = vttMatch.groupValues
                    val h1 = g[1].ifEmpty { "0" }.toLong()
                    val h2 = g[5].ifEmpty { "0" }.toLong()
                    startMs = toMs(h1, g[2].toLong(), g[3].toLong(), g[4].toLong())
                    endMs = toMs(h2, g[6].toLong(), g[7].toLong(), g[8].toLong())
                    timeLineIndex = i
                    break
                }
            }

            if (timeLineIndex >= 0 && endMs > startMs) {
                val textLines = lines.drop(timeLineIndex + 1)
                val cleanText = htmlTagRegex.replace(textLines.joinToString("\n"), "").trim()
                if (cleanText.isNotEmpty()) {
                    cues.add(SubtitleCue(startMs, endMs, cleanText))
                }
            }
        }
        return cues.sortedBy { it.startMs }
    }

    fun activeCuesText(cues: List<SubtitleCue>, positionMs: Long, delayMs: Long): String {
        if (cues.isEmpty()) return ""
        val effectivePos = positionMs - delayMs
        return cues
            .filter { effectivePos in it.startMs..it.endMs }
            .joinToString("\n") { it.text }
    }

    private fun toMs(h: Long, m: Long, s: Long, ms: Long): Long {
        return (h * 3600L + m * 60L + s) * 1000L + ms
    }
}

class SubtitleRepository(private val context: Context) {

    private fun subtitlesDir(): File = File(context.filesDir, "subtitles").apply { mkdirs() }

    /**
     * Discovers external subtitle files (.srt, .vtt, .ass, .ssa) in SAF folder or app subtitles storage
     * matching the video base name. ASS/SSA are listed as "Not supported yet" per D9.
     */
    fun discoverExternalSubtitles(videoUri: Uri, videoDisplayName: String, folderPath: String): List<SubtitleTrackInfo> {
        val baseName = videoDisplayName.substringBeforeLast('.').lowercase()
        val found = mutableListOf<SubtitleTrackInfo>()

        // 1. Check SAF parent folder if video is from SAF
        if (folderPath.startsWith("content://")) {
            val treeUri = runCatching { Uri.parse(folderPath) }.getOrNull()
            val dir = treeUri?.let { DocumentFile.fromTreeUri(context, it) }
            dir?.listFiles()?.forEach { child ->
                val name = child.name ?: return@forEach
                val ext = name.substringAfterLast('.', "").lowercase()
                if (ext in ALL_SUB_EXTENSIONS && name.substringBeforeLast('.').lowercase().startsWith(baseName)) {
                    val supported = ext in SUPPORTED_SUB_EXTENSIONS
                    found.add(
                        SubtitleTrackInfo(
                            id = "ext:${child.uri}",
                            label = if (supported) name else "$name",
                            language = null,
                            isExternal = true,
                            uri = child.uri.toString(),
                            isSupported = supported
                        )
                    )
                }
            }
        }

        // 2. Check copied subtitles in app storage for this video
        val videoSubDir = File(subtitlesDir(), baseName.hashCode().toString())
        if (videoSubDir.exists()) {
            videoSubDir.listFiles()?.forEach { file ->
                val ext = file.extension.lowercase()
                if (ext in ALL_SUB_EXTENSIONS) {
                    val supported = ext in SUPPORTED_SUB_EXTENSIONS
                    found.add(
                        SubtitleTrackInfo(
                            id = "ext:${Uri.fromFile(file)}",
                            label = file.name,
                            language = null,
                            isExternal = true,
                            uri = Uri.fromFile(file).toString(),
                            isSupported = supported
                        )
                    )
                }
            }
        }
        return found.distinctBy { it.uri }
    }

    /**
     * Copies a user-selected subtitle file via SAF into app-private storage (never moves the user's file).
     */
    fun importSubtitleFile(sourceUri: Uri, videoDisplayName: String): SubtitleTrackInfo? {
        val name = queryDisplayName(sourceUri) ?: "subtitle.srt"
        val ext = name.substringAfterLast('.', "srt").lowercase()
        val baseHash = videoDisplayName.substringBeforeLast('.').lowercase().hashCode().toString()
        val destDir = File(subtitlesDir(), baseHash).apply { mkdirs() }
        val destFile = File(destDir, name)

        return try {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null

            val supported = ext in SUPPORTED_SUB_EXTENSIONS
            SubtitleTrackInfo(
                id = "ext:${Uri.fromFile(destFile)}",
                label = name,
                language = null,
                isExternal = true,
                uri = Uri.fromFile(destFile).toString(),
                isSupported = supported
            )
        } catch (_: Exception) {
            null
        }
    }

    fun loadExternalCues(uriString: String, encoding: SubtitleEncoding): List<SubtitleCue> {
        val uri = Uri.parse(uriString)
        val isVtt = uriString.lowercase().endsWith(".vtt")
        val bytes = try {
            if (uri.scheme == "file") {
                File(uri.path ?: return emptyList()).readBytes()
            } else {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return emptyList()
            }
        } catch (_: Exception) {
            return emptyList()
        }
        val text = SubtitleParser.decodeBytes(bytes, encoding)
        return SubtitleParser.parse(text, isVtt = isVtt)
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    companion object {
        private val SUPPORTED_SUB_EXTENSIONS = setOf("srt", "vtt")
        private val ALL_SUB_EXTENSIONS = setOf("srt", "vtt", "ass", "ssa")
    }
}
