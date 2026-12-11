package com.example.media

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.example.data.model.CastDeviceItem
import com.example.data.model.CastProtocol
import com.example.data.model.VideoItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.TimeUnit

data class CastSessionState(
    val isScanning: Boolean = false,
    val devices: List<CastDeviceItem> = listOf(localPhoneDevice(true)),
    val connectedDevice: CastDeviceItem? = null,
    val isCasting: Boolean = false,
    val remotePlaying: Boolean = false,
    val remotePositionMs: Long = 0L,
    val remoteDurationMs: Long = 0L,
    val remoteVolume: Float = 0.75f,
    val remoteSubtitleEnabled: Boolean = true,
    val statusMessage: String = "Ready"
)

private fun localPhoneDevice(connected: Boolean) = CastDeviceItem(
    id = "local_phone",
    name = "This phone",
    protocol = CastProtocol.LOCAL,
    signalStrength = 4,
    isConnected = connected,
    isLocalPhone = true
)

class LumioCastManager(
    private val context: Context,
    private val httpServer: LocalMediaHttpServer
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    private val _state = MutableStateFlow(CastSessionState())
    val state: StateFlow<CastSessionState> = _state.asStateFlow()

    private var discoveryListeners = mutableListOf<NsdManager.DiscoveryListener>()
    private var scanJob: Job? = null
    private var dlnaControlUrl: String? = null

    fun startDiscovery() {
        stopDiscovery()
        _state.update { it.copy(isScanning = true, statusMessage = "Scanning for devices on your Wi-Fi...") }
        val discoveredMap = linkedMapOf<String, CastDeviceItem>()

        // 1. NSD mDNS Discovery for Google Cast (_googlecast._tcp.)
        listOf("_googlecast._tcp.", "_airplay._tcp.").forEach { serviceType ->
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}
                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    @Suppress("DEPRECATION")
                    nsdManager?.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                            @Suppress("DEPRECATION")
                            val host = resolved.host?.hostAddress ?: return
                            val protocol = if (serviceType.contains("googlecast")) {
                                CastProtocol.CHROMECAST
                            } else {
                                CastProtocol.GOOGLE_CAST
                            }
                            val item = CastDeviceItem(
                                id = "${protocol.name}_$host:${resolved.port}",
                                name = resolved.serviceName.ifBlank { "Smart Display ($host)" },
                                protocol = protocol,
                                host = host,
                                port = resolved.port,
                                isConnected = _state.value.connectedDevice?.host == host
                            )
                            discoveredMap[item.id] = item
                            publishDiscovered(discoveredMap.values.toList())
                        }
                    })
                }

                override fun onServiceLost(serviceInfo: NsdServiceInfo) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            }
            runCatching {
                nsdManager?.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
                discoveryListeners.add(listener)
            }
        }

        // 2. SSDP UDP multicast scan for DLNA/UPnP MediaRenderers
        scanJob = scope.launch {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val lock = wifiManager?.createMulticastLock("lumio_ssdp_lock")
            runCatching { lock?.acquire() }
            runCatching {
                val query = (
                    "M-SEARCH * HTTP/1.1\r\n" +
                        "HOST: 239.255.255.250:1900\r\n" +
                        "MAN: \"ssdp:discover\"\r\n" +
                        "MX: 2\r\n" +
                        "ST: urn:schemas-upnp-org:device:MediaRenderer:1\r\n\r\n"
                    ).toByteArray(Charsets.UTF_8)
                DatagramSocket().use { sock ->
                    sock.soTimeout = 2500
                    val group = InetAddress.getByName("239.255.255.250")
                    sock.send(DatagramPacket(query, query.size, group, 1900))
                    val buffer = ByteArray(2048)
                    val endAt = System.currentTimeMillis() + 3000L
                    while (System.currentTimeMillis() < endAt) {
                        val packet = DatagramPacket(buffer, buffer.size)
                        val received = runCatching { sock.receive(packet); true }.getOrDefault(false)
                        if (!received) break
                        val payload = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        val location = payload.lines()
                            .firstOrNull { it.startsWith("LOCATION:", true) }
                            ?.substringAfter(":")?.trim()
                        val host = packet.address?.hostAddress ?: continue
                        val friendlyName = location?.let { fetchDlnaFriendlyName(it) } ?: "DLNA TV ($host)"
                        val item = CastDeviceItem(
                            id = "DLNA_$host",
                            name = friendlyName,
                            protocol = CastProtocol.DLNA,
                            host = host,
                            port = 1900,
                            isConnected = _state.value.connectedDevice?.host == host
                        )
                        discoveredMap[item.id] = item
                        publishDiscovered(discoveredMap.values.toList())
                    }
                }
            }
            runCatching { lock?.release() }
            delay(1500)
            _state.update { current ->
                current.copy(
                    isScanning = false,
                    statusMessage = if (discoveredMap.isEmpty()) {
                        "No external Cast/DLNA receivers found on Wi-Fi"
                    } else {
                        "${discoveredMap.size} receiver(s) ready"
                    }
                )
            }
        }
    }

    private fun publishDiscovered(external: List<CastDeviceItem>) {
        val connectedId = _state.value.connectedDevice?.id
        val list = external.map { it.copy(isConnected = it.id == connectedId) } +
            localPhoneDevice(connectedId == null || connectedId == "local_phone")
        _state.update { it.copy(devices = list) }
    }

    fun enableVirtualPreviewReceivers() {
        val currentId = _state.value.connectedDevice?.id
        val previews = listOf(
            CastDeviceItem("preview_cast_lr", "Living Room TV", CastProtocol.CHROMECAST, "127.0.0.1", 8009, isConnected = currentId == "preview_cast_lr"),
            CastDeviceItem("preview_cast_bd", "Bedroom Display", CastProtocol.GOOGLE_CAST, "127.0.0.1", 8009, isConnected = currentId == "preview_cast_bd"),
            CastDeviceItem("preview_dlna_sam", "Samsung Smart TV", CastProtocol.DLNA, "127.0.0.1", 7676, isConnected = currentId == "preview_dlna_sam"),
            localPhoneDevice(currentId == null || currentId == "local_phone")
        )
        _state.update {
            it.copy(
                isScanning = false,
                devices = previews,
                statusMessage = "Virtual Cast receivers ready for preview"
            )
        }
    }

    fun connectToDevice(
        device: CastDeviceItem,
        video: VideoItem?,
        currentPositionMs: Long,
        onTransferToRemote: () -> Unit,
        onResumeOnPhone: (Long) -> Unit
    ) {
        if (device.isLocalPhone) {
            val resumePos = _state.value.remotePositionMs
            disconnect(onResumeOnPhone)
            if (resumePos > 0L) onResumeOnPhone(resumePos)
            return
        }

        httpServer.start()
        val updatedDevices = _state.value.devices.map { it.copy(isConnected = it.id == device.id) }
        _state.update {
            it.copy(
                devices = updatedDevices,
                connectedDevice = device.copy(isConnected = true),
                isCasting = true,
                remotePlaying = true,
                remotePositionMs = currentPositionMs,
                remoteDurationMs = video?.durationMs ?: 0L,
                statusMessage = "Connected to ${device.name}"
            )
        }
        onTransferToRemote()

        if (video != null && device.protocol == CastProtocol.DLNA && device.host != "127.0.0.1") {
            val mediaUrl = httpServer.getStreamUrlForVideo(video)
            scope.launch {
                sendDlnaSetUriAndPlay(device.host, mediaUrl, video.title)
            }
        }
    }

    fun toggleRemotePlayPause() {
        val next = !_state.value.remotePlaying
        _state.update { it.copy(remotePlaying = next) }
        val dev = _state.value.connectedDevice
        if (dev != null && dev.protocol == CastProtocol.DLNA && dev.host != "127.0.0.1") {
            scope.launch {
                sendDlnaAction(if (next) "Play" else "Pause", "<InstanceID>0</InstanceID><Speed>1</Speed>")
            }
        }
    }

    fun seekRemote(positionMs: Long) {
        _state.update { it.copy(remotePositionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun setRemoteVolume(volume: Float) {
        _state.update { it.copy(remoteVolume = volume.coerceIn(0f, 1f)) }
    }

    fun toggleRemoteSubtitle() {
        _state.update { it.copy(remoteSubtitleEnabled = !it.remoteSubtitleEnabled) }
    }

    fun disconnect(onResumeOnPhone: (Long) -> Unit) {
        val resumePos = _state.value.remotePositionMs
        val updated = _state.value.devices.map { it.copy(isConnected = it.isLocalPhone) }
        _state.update {
            it.copy(
                devices = updated,
                connectedDevice = null,
                isCasting = false,
                remotePlaying = false,
                statusMessage = "Playing on this phone"
            )
        }
        onResumeOnPhone(resumePos)
    }

    fun stopDiscovery() {
        scanJob?.cancel()
        scanJob = null
        discoveryListeners.forEach { listener ->
            runCatching { nsdManager?.stopServiceDiscovery(listener) }
        }
        discoveryListeners.clear()
    }

    private fun fetchDlnaFriendlyName(locationUrl: String): String? {
        return runCatching {
            val req = Request.Builder().url(locationUrl).build()
            httpClient.newCall(req).execute().use { resp ->
                val xml = resp.body?.string().orEmpty()
                val match = Regex("<friendlyName>(.*?)</friendlyName>").find(xml)
                val controlPath = Regex("<controlURL>(.*?)</controlURL>").find(xml)?.groupValues?.getOrNull(1)
                if (!controlPath.isNullOrBlank()) {
                    val base = locationUrl.substringBefore("/", locationUrl)
                    val uri = java.net.URI(locationUrl)
                    dlnaControlUrl = "${uri.scheme}://${uri.host}:${uri.port}${if (controlPath.startsWith("/")) controlPath else "/$controlPath"}"
                }
                match?.groupValues?.getOrNull(1)
            }
        }.getOrNull()
    }

    private fun sendDlnaSetUriAndPlay(host: String, mediaUrl: String, title: String) {
        sendDlnaAction(
            "SetAVTransportURI",
            "<InstanceID>0</InstanceID><CurrentURI>$mediaUrl</CurrentURI><CurrentURIMetaData></CurrentURIMetaData>"
        )
        sendDlnaAction("Play", "<InstanceID>0</InstanceID><Speed>1</Speed>")
    }

    private fun sendDlnaAction(action: String, innerBody: String) {
        val control = dlnaControlUrl ?: return
        val soap = """
            <?xml version="1.0" encoding="utf-8"?>
            <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
              <s:Body>
                <u:$action xmlns:u="urn:schemas-upnp-org:service:AVTransport:1">
                  $innerBody
                </u:$action>
              </s:Body>
            </s:Envelope>
        """.trimIndent()
        runCatching {
            val req = Request.Builder()
                .url(control)
                .header("SOAPAction", "\"urn:schemas-upnp-org:service:AVTransport:1#$action\"")
                .post(soap.toRequestBody("text/xml; charset=utf-8".toMediaType()))
                .build()
            httpClient.newCall(req).execute().close()
        }
    }
}
