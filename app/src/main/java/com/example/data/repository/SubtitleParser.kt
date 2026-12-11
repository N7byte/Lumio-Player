package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.model.SubtitleCueItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class OnlineSubtitleResult(
    val id: String,
    val title: String,
    val language: String,
    val downloadUrl: String,
    val format: String
)

object SubtitleParser {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun loadFromUri(context: Context, uriString: String): List<SubtitleCueItem> =
        withContext(Dispatchers.IO) {
            val raw = runCatching {
                if (uriString.startsWith("http://") || uriString.startsWith("https://")) {
                    val req = Request.Builder().url(uriString).build()
                    client.newCall(req).execute().use { it.body?.string() ?: "" }
                } else {
                    context.contentResolver.openInputStream(Uri.parse(uriString))
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        ?: ""
                }
            }.getOrDefault("")
            if (raw.isBlank()) return@withContext emptyList()
            parseContent(raw)
        }

    fun parseContent(raw: String): List<SubtitleCueItem> {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("WEBVTT", ignoreCase = true) -> parseSrtOrVtt(trimmed)
            trimmed.contains("[Script Info]", ignoreCase = true) ||
                trimmed.contains("Dialogue:", ignoreCase = true) -> parseAss(trimmed)
            else -> parseSrtOrVtt(trimmed)
        }
    }

    private fun parseSrtOrVtt(raw: String): List<SubtitleCueItem> {
        val cues = mutableListOf<SubtitleCueItem>()
        val blocks = raw.replace("\r\n", "\n").split("\n\n")
        val timeRegex = Regex(
            """(\d{1,2}:)?(\d{2}):(\d{2})[.,](\d{3})\s*-->\s*(\d{1,2}:)?(\d{2}):(\d{2})[.,](\d{3})"""
        )
        for (block in blocks) {
            val lines = block.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
            val timeLineIndex = lines.indexOfFirst { timeRegex.containsMatchIn(it) }
            if (timeLineIndex >= 0) {
                val match = timeRegex.find(lines[timeLineIndex]) ?: continue
                val startMs = toMillis(
                    hours = match.groupValues[1].trimEnd(':').toLongOrNull() ?: 0L,
                    minutes = match.groupValues[2].toLong(),
                    seconds = match.groupValues[3].toLong(),
                    millis = match.groupValues[4].toLong()
                )
                val endMs = toMillis(
                    hours = match.groupValues[5].trimEnd(':').toLongOrNull() ?: 0L,
                    minutes = match.groupValues[6].toLong(),
                    seconds = match.groupValues[7].toLong(),
                    millis = match.groupValues[8].toLong()
                )
                val text = lines.drop(timeLineIndex + 1)
                    .joinToString("\n")
                    .replace(Regex("<[^>]+>"), "")
                    .trim()
                if (text.isNotBlank()) {
                    cues.add(SubtitleCueItem(startMs, endMs, text))
                }
            }
        }
        return cues
    }

    private fun parseAss(raw: String): List<SubtitleCueItem> {
        val cues = mutableListOf<SubtitleCueItem>()
        for (line in raw.lines()) {
            if (!line.startsWith("Dialogue:", ignoreCase = true)) continue
            val parts = line.substringAfter("Dialogue:").split(",", limit = 10)
            if (parts.size < 10) continue
            val startMs = parseAssTime(parts[1].trim())
            val endMs = parseAssTime(parts[2].trim())
            val text = parts[9]
                .replace(Regex("""\{[^}]*\}"""), "")
                .replace("\\N", "\n")
                .replace("\\n", "\n")
                .trim()
            if (text.isNotBlank() && endMs > startMs) {
                cues.add(SubtitleCueItem(startMs, endMs, text))
            }
        }
        return cues
    }

    private fun parseAssTime(value: String): Long {
        val p = value.split(":", ".")
        if (p.size < 4) return 0L
        val h = p[0].toLongOrNull() ?: 0L
        val m = p[1].toLongOrNull() ?: 0L
        val s = p[2].toLongOrNull() ?: 0L
        val cs = p[3].toLongOrNull() ?: 0L
        return ((h * 3600L) + (m * 60L) + s) * 1000L + cs * 10L
    }

    private fun toMillis(hours: Long, minutes: Long, seconds: Long, millis: Long): Long {
        return ((hours * 3600L) + (minutes * 60L) + seconds) * 1000L + millis
    }

    suspend fun searchOpenSubtitles(query: String, apiKey: String = ""): Result<List<OnlineSubtitleResult>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val encoded = URLEncoder.encode(query.trim(), "UTF-8")
                val url = "https://api.opensubtitles.com/api/v1/subtitles?query=$encoded"
                val reqBuilder = Request.Builder()
                    .url(url)
                    .header("User-Agent", "LumioPlayer v1.0")
                    .header("Accept", "application/json")
                if (apiKey.isNotBlank()) {
                    reqBuilder.header("Api-Key", apiKey)
                }
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        error("OpenSubtitles HTTP ${resp.code}: add an API key or import a local .srt/.vtt/.ass file.")
                    }
                    val body = resp.body?.string().orEmpty()
                    val root = JSONObject(body)
                    val data = root.optJSONArray("data") ?: return@runCatching emptyList()
                    val results = mutableListOf<OnlineSubtitleResult>()
                    for (i in 0 until data.length()) {
                        val item = data.optJSONObject(i) ?: continue
                        val attrs = item.optJSONObject("attributes") ?: continue
                        val files = attrs.optJSONArray("files")
                        val fileId = files?.optJSONObject(0)?.optInt("file_id") ?: continue
                        results.add(
                            OnlineSubtitleResult(
                                id = item.optString("id"),
                                title = attrs.optString("release", query),
                                language = attrs.optString("language", "en"),
                                downloadUrl = "https://api.opensubtitles.com/api/v1/download?file_id=$fileId",
                                format = "SRT"
                            )
                        )
                    }
                    results
                }
            }
        }
}
