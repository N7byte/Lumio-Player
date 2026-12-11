package com.example.media

import android.content.Context
import android.net.Uri
import android.net.wifi.WifiManager
import com.example.data.model.VideoItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder

/**
 * Embedded HTTP/1.1 server for:
 * 1) Serving local/SAF videos with HTTP Range (206 Partial Content) to Chromecast/DLNA receivers.
 * 2) Wi-Fi Transfer web UI allowing PC browsers on LAN to stream phone videos or upload new videos.
 */
class LocalMediaHttpServer(
    private val context: Context,
    private val onUploadedVideo: suspend (Uri, String) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var currentVideos: List<VideoItem> = emptyList()

    var port: Int = 0
        private set

    val isRunning: Boolean
        get() = serverSocket != null && !(serverSocket?.isClosed ?: true)

    fun updateCatalog(videos: List<VideoItem>) {
        currentVideos = videos
    }

    fun start(): Int {
        if (isRunning) return port
        val socket = ServerSocket(0)
        serverSocket = socket
        port = socket.localPort
        acceptJob = scope.launch {
            while (isActive && !socket.isClosed) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                launch { handleClient(client) }
            }
        }
        return port
    }

    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        port = 0
    }

    fun getServerBaseUrl(): String {
        val ip = getLocalIpAddress() ?: "127.0.0.1"
        val activePort = if (isRunning) port else start()
        return "http://$ip:$activePort"
    }

    fun getStreamUrlForVideo(video: VideoItem): String {
        if (video.uri.startsWith("http://") || video.uri.startsWith("https://")) {
            return video.uri
        }
        return "${getServerBaseUrl()}/stream/${video.id}"
    }

    private suspend fun handleClient(socket: Socket) {
        socket.use { sock ->
            sock.soTimeout = 15_000
            val input = BufferedInputStream(sock.getInputStream())
            val output = sock.getOutputStream()

            val headerBytes = ByteArrayOutputStream()
            var prev = -1
            var lineBreaks = 0
            while (headerBytes.size() < 32_768) {
                val b = input.read()
                if (b == -1) break
                headerBytes.write(b)
                if (b == '\n'.code) {
                    if (prev == '\r'.code || lineBreaks > 0) {
                        val str = headerBytes.toString(Charsets.UTF_8.name())
                        if (str.endsWith("\r\n\r\n") || str.endsWith("\n\n")) break
                    }
                    lineBreaks++
                } else if (b != '\r'.code) {
                    lineBreaks = 0
                }
                prev = b
            }

            val rawHeaders = headerBytes.toString(Charsets.UTF_8.name())
            val lines = rawHeaders.split("\r\n", "\n").filter { it.isNotBlank() }
            if (lines.isEmpty()) return
            val requestParts = lines[0].split(" ")
            if (requestParts.size < 2) return
            val method = requestParts[0].uppercase()
            val path = requestParts[1]
            val headers = lines.drop(1).associate { line ->
                val idx = line.indexOf(':')
                if (idx > 0) line.substring(0, idx).trim().lowercase() to line.substring(idx + 1).trim()
                else "" to ""
            }

            when {
                method == "GET" && path == "/" -> servePortalHtml(output)
                method == "GET" && path.startsWith("/stream/") -> {
                    val videoId = URLDecoder.decode(path.removePrefix("/stream/"), "UTF-8")
                    val video = currentVideos.firstOrNull { it.id == videoId }
                    if (video == null) {
                        sendSimpleResponse(output, 404, "Not Found", "Video not found")
                    } else {
                        serveVideoStream(video, headers["range"], output)
                    }
                }
                method == "POST" && path == "/upload" -> {
                    handleUpload(input, headers, output)
                }
                else -> sendSimpleResponse(output, 404, "Not Found", "Unknown endpoint")
            }
        }
    }

    private fun servePortalHtml(output: OutputStream) {
        val listItems = currentVideos.joinToString("\n") { v ->
            val url = "/stream/${v.id}"
            """
            <div class="card">
              <div>
                <div class="title">${escapeHtml(v.title)}</div>
                <div class="meta">${escapeHtml(v.technicalSummary)}</div>
              </div>
              <a class="btn" href="$url" target="_blank">Play / Download</a>
            </div>
            """.trimIndent()
        }
        val html = """
            <!doctype html>
            <html>
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width,initial-scale=1" />
              <title>Lumio Wi-Fi Transfer</title>
              <style>
                body { font-family: system-ui, sans-serif; background: linear-gradient(160deg,#3D358A,#141132); color: #fff; margin: 0; padding: 28px; min-height: 100vh; }
                .wrap { max-width: 720px; margin: 0 auto; }
                h1 { margin: 0 0 8px; }
                p { color: rgba(255,255,255,0.75); }
                .card { background: rgba(255,255,255,0.1); border: 1px solid rgba(255,255,255,0.2); border-radius: 18px; padding: 16px 20px; margin: 12px 0; display: flex; justify-content: space-between; align-items: center; gap: 16px; }
                .title { font-weight: 600; font-size: 16px; }
                .meta { font-size: 13px; color: rgba(255,255,255,0.7); margin-top: 4px; }
                .btn { background: #8A7BFF; color: #fff; text-decoration: none; padding: 10px 16px; border-radius: 999px; font-weight: 600; font-size: 13px; border: none; cursor: pointer; }
              </style>
            </head>
            <body>
              <div class="wrap">
                <h1>Lumio Wi-Fi Transfer</h1>
                <p>Stream phone videos directly in your browser or upload MP4 files to Lumio.</p>
                <form class="card" action="/upload" method="post" enctype="application/octet-stream">
                  <div>
                    <div class="title">Upload video from PC</div>
                    <div class="meta">Select a video file to transfer to Lumio</div>
                  </div>
                  <input type="file" id="f" accept="video/*" style="color:#fff" />
                  <button type="button" class="btn" onclick="uploadFile()">Send</button>
                </form>
                <div id="status"></div>
                $listItems
              </div>
              <script>
                async function uploadFile() {
                  const input = document.getElementById('f');
                  if (!input.files.length) return;
                  const file = input.files[0];
                  document.getElementById('status').innerText = 'Uploading ' + file.name + '...';
                  const res = await fetch('/upload', {
                    method: 'POST',
                    headers: { 'X-File-Name': encodeURIComponent(file.name) },
                    body: file
                  });
                  document.getElementById('status').innerText = res.ok ? 'Uploaded! Reloading...' : 'Upload failed';
                  if (res.ok) setTimeout(() => location.reload(), 900);
                }
              </script>
            </body>
            </html>
        """.trimIndent()
        val bytes = html.toByteArray(Charsets.UTF_8)
        val head = "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
        output.write(head.toByteArray(Charsets.US_ASCII))
        output.write(bytes)
        output.flush()
    }

    private fun serveVideoStream(video: VideoItem, rangeHeader: String?, output: OutputStream) {
        val uri = Uri.parse(video.uri)
        val pfd = runCatching { context.contentResolver.openAssetFileDescriptor(uri, "r") }.getOrNull()
        val totalLen = pfd?.length?.takeIf { it > 0 } ?: video.sizeBytes
        val mime = context.contentResolver.getType(uri) ?: "video/mp4"

        val input: InputStream = pfd?.createInputStream()
            ?: context.contentResolver.openInputStream(uri)
            ?: run {
                sendSimpleResponse(output, 404, "Not Found", "Unable to open stream")
                return
            }

        input.use { stream ->
            var start = 0L
            var end = if (totalLen > 0) totalLen - 1 else -1L
            var isPartial = false
            if (!rangeHeader.isNullOrBlank() && rangeHeader.startsWith("bytes=")) {
                val rangeVal = rangeHeader.removePrefix("bytes=").split("-")
                start = rangeVal.getOrNull(0)?.toLongOrNull() ?: 0L
                val reqEnd = rangeVal.getOrNull(1)?.toLongOrNull()
                if (reqEnd != null && (end < 0 || reqEnd < end)) end = reqEnd
                isPartial = true
            }
            if (start > 0) {
                stream.skip(start)
            }
            val head = buildString {
                if (isPartial && totalLen > 0) {
                    val contentLen = (end - start + 1).coerceAtLeast(0L)
                    append("HTTP/1.1 206 Partial Content\r\n")
                    append("Content-Range: bytes $start-$end/$totalLen\r\n")
                    append("Content-Length: $contentLen\r\n")
                } else {
                    append("HTTP/1.1 200 OK\r\n")
                    if (totalLen > 0) append("Content-Length: $totalLen\r\n")
                }
                append("Accept-Ranges: bytes\r\n")
                append("Content-Type: $mime\r\n")
                append("Connection: close\r\n\r\n")
            }
            output.write(head.toByteArray(Charsets.US_ASCII))
            val buf = ByteArray(16 * 1024)
            var remaining = if (totalLen > 0 && isPartial) (end - start + 1) else Long.MAX_VALUE
            while (remaining > 0) {
                val toRead = minOf(buf.size.toLong(), remaining).toInt()
                val read = stream.read(buf, 0, toRead)
                if (read == -1) break
                output.write(buf, 0, read)
                if (remaining != Long.MAX_VALUE) remaining -= read
            }
            output.flush()
        }
    }

    private suspend fun handleUpload(
        input: BufferedInputStream,
        headers: Map<String, String>,
        output: OutputStream
    ) {
        val contentLength = headers["content-length"]?.toLongOrNull() ?: 0L
        val rawName = headers["x-file-name"]?.let { URLDecoder.decode(it, "UTF-8") }
            ?: "wifi_upload_${System.currentTimeMillis()}.mp4"
        val safeName = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val dir = File(context.getExternalFilesDir(null), "WifiTransfers").apply { mkdirs() }
        val file = File(dir, safeName)

        file.outputStream().use { fos ->
            val buf = ByteArray(16 * 1024)
            var remaining = contentLength
            while (remaining > 0) {
                val read = input.read(buf, 0, minOf(buf.size.toLong(), remaining).toInt())
                if (read == -1) break
                fos.write(buf, 0, read)
                remaining -= read
            }
        }
        onUploadedVideo(Uri.fromFile(file), safeName.substringBeforeLast('.'))
        sendSimpleResponse(output, 200, "OK", "Uploaded")
    }

    private fun sendSimpleResponse(output: OutputStream, code: Int, status: String, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val resp = "HTTP/1.1 $code $status\r\nContent-Type: text/plain\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
        output.write(resp.toByteArray(Charsets.US_ASCII))
        output.write(bytes)
        output.flush()
    }

    private fun escapeHtml(text: String): String =
        text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    fun getLocalIpAddress(): String? {
        runCatching {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val ipInt = wifiManager?.connectionInfo?.ipAddress ?: 0
            if (ipInt != 0) {
                return String.format(
                    "%d.%d.%d.%d",
                    ipInt and 0xff,
                    ipInt shr 8 and 0xff,
                    ipInt shr 16 and 0xff,
                    ipInt shr 24 and 0xff
                )
            }
        }
        return runCatching {
            NetworkInterface.getNetworkInterfaces().toList()
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { !it.isLoopbackAddress && it is Inet4Address }
                ?.hostAddress
        }.getOrNull()
    }
}
