package com.st.player.network

import com.google.gson.Gson
import com.st.player.model.XtreamCredentials
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

data class SharePayload(
    val type: String, // "xtream" | "m3u"
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val m3uUrl: String = ""
)

class LanPlaylistServer(
    private val port: Int = 8787,
    private val payloadProvider: () -> SharePayload
) {
    private val gson = Gson()
    private val running = AtomicBoolean(false)
    private val executor = Executors.newCachedThreadPool()
    private var serverSocket: ServerSocket? = null

    val shareUrl: String?
        get() {
            val ip = getLocalIpv4Address() ?: return null
            return "http://$ip:$port/playlist.json"
        }

    fun start(): String? {
        if (running.get()) return shareUrl
        return runCatching {
            val socket = ServerSocket(port)
            serverSocket = socket
            running.set(true)
            executor.execute {
                while (running.get()) {
                    val client = runCatching { socket.accept() }.getOrNull() ?: break
                    executor.execute { handleClient(client) }
                }
            }
            shareUrl
        }.getOrNull()
    }

    fun stop() {
        running.set(false)
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun handleClient(client: Socket) {
        client.use { sock ->
            val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
            val requestLine = reader.readLine() ?: return
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isEmpty()) break
            }
            val isJson = requestLine.contains("/playlist.json")
            val payload = payloadProvider()
            val body = if (isJson) {
                gson.toJson(payload)
            } else {
                val label = if (payload.type == "m3u") "M3U: ${payload.m3uUrl}" else "Xtream: ${payload.username}@${payload.serverUrl}"
                "<html><body style='background:#0a0f1a;color:#00e5ff;font-family:sans-serif;padding:24px'><h2>ST PLAYER LAN</h2><p>$label</p></body></html>"
            }
            val contentType = if (isJson) "application/json; charset=utf-8" else "text/html; charset=utf-8"
            val bytes = body.toByteArray(Charsets.UTF_8)
            val writer = OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8)
            writer.write("HTTP/1.1 200 OK\r\n")
            writer.write("Content-Type: $contentType\r\n")
            writer.write("Content-Length: ${bytes.size}\r\n")
            writer.write("Access-Control-Allow-Origin: *\r\n")
            writer.write("Connection: close\r\n\r\n")
            writer.write(body)
            writer.flush()
        }
    }

    companion object {
        fun getLocalIpv4Address(): String? {
            val interfaces = runCatching { NetworkInterface.getNetworkInterfaces() }.getOrNull() ?: return null
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                val addrs = intf.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val host = addr.hostAddress ?: continue
                        if (host.startsWith("192.168.") || host.startsWith("10.") || host.startsWith("172.")) {
                            return host
                        }
                    }
                }
            }
            return null
        }

        fun fetchPayloadFromUrl(url: String): SharePayload {
            val clean = url.trim()
            val target = if (clean.endsWith("/playlist.json")) clean else "${clean.trimEnd('/')}/playlist.json"
            val conn = (java.net.URL(target).openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
            }
            return conn.inputStream.bufferedReader().use { reader ->
                Gson().fromJson(reader.readText(), SharePayload::class.java)
            }
        }

        fun fromCredentials(creds: XtreamCredentials?, m3uUrl: String): SharePayload {
            return if (creds != null && creds.serverUrl.isNotBlank()) {
                SharePayload(
                    type = "xtream",
                    serverUrl = creds.serverUrl,
                    username = creds.username,
                    password = creds.password,
                    m3uUrl = m3uUrl
                )
            } else {
                SharePayload(type = "m3u", m3uUrl = m3uUrl)
            }
        }
    }
}
