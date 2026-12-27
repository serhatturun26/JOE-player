package com.st.player.network

import com.google.gson.Gson
import com.st.player.model.XtreamCredentials
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

data class SharePayload(
    val type: String, // "xtream" | "m3u"
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val m3uUrl: String = ""
)

class LanPlaylistServer(
    private val preferredPort: Int = 8787,
    private val payloadProvider: () -> SharePayload,
    private val onPayloadReceived: ((SharePayload) -> Unit)? = null
) {
    private val gson = Gson()
    private val running = AtomicBoolean(false)
    private val executor = Executors.newCachedThreadPool()
    private var serverSocket: ServerSocket? = null
    private var activePort: Int = preferredPort
    private val lastReceived = AtomicReference<SharePayload?>(null)

    val shareUrl: String?
        get() {
            if (!running.get()) return null
            val ip = getLocalIpv4Address() ?: return null
            return "http://$ip:$activePort/"
        }

    val jsonUrl: String?
        get() {
            if (!running.get()) return null
            val ip = getLocalIpv4Address() ?: return null
            return "http://$ip:$activePort/playlist.json"
        }

    fun consumeReceivedPayload(): SharePayload? = lastReceived.getAndSet(null)

    fun start(): String? {
        if (running.get()) return shareUrl
        val candidatePorts = listOf(preferredPort, preferredPort + 1, preferredPort + 2, 0)
        val socket = bindFirstAvailable(candidatePorts) ?: return null

        activePort = socket.localPort
        serverSocket = socket
        running.set(true)
        executor.execute {
            while (running.get()) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                executor.execute { handleClient(client) }
            }
        }
        return shareUrl
    }

    fun stop() {
        running.set(false)
        runCatching { serverSocket?.close() }
        serverSocket = null
        activePort = preferredPort
    }

    private fun bindFirstAvailable(ports: List<Int>): ServerSocket? {
        for (port in ports) {
            val bound = runCatching {
                ServerSocket(port).apply { reuseAddress = true }
            }.getOrNull()
            if (bound != null) return bound
        }
        return null
    }

    private fun handleClient(client: Socket) {
        client.use { sock ->
            val input = sock.getInputStream()
            val rawRequest = readHttpRequest(input) ?: return
            val headerEnd = rawRequest.indexOf("\r\n\r\n")
            val headerPart = if (headerEnd >= 0) rawRequest.substring(0, headerEnd) else rawRequest
            val bodyPart = if (headerEnd >= 0) rawRequest.substring(headerEnd + 4) else ""

            val lines = headerPart.split("\r\n")
            val requestLine = lines.firstOrNull().orEmpty()
            val parts = requestLine.split(" ")
            val method = parts.getOrElse(0) { "GET" }
            val path = parts.getOrElse(1) { "/" }

            if (method.equals("OPTIONS", ignoreCase = true)) {
                writeResponse(
                    sock = sock,
                    status = "204 No Content",
                    contentType = "text/plain; charset=utf-8",
                    body = ""
                )
                return
            }

            val contentTypeHeader = lines
                .firstOrNull { it.lowercase().startsWith("content-type:") }
                ?.substringAfter(":")
                ?.trim()
                ?.lowercase()
                .orEmpty()

            if (method.equals("POST", ignoreCase = true) && path.startsWith("/api/push")) {
                val parsed = parseIncomingPayload(bodyPart, contentTypeHeader)
                if (parsed != null) {
                    lastReceived.set(parsed)
                    onPayloadReceived?.invoke(parsed)
                    writeResponse(
                        sock = sock,
                        status = "200 OK",
                        contentType = "application/json; charset=utf-8",
                        body = """{"ok":true,"message":"TV'ye gönderildi."}"""
                    )
                } else {
                    writeResponse(
                        sock = sock,
                        status = "400 Bad Request",
                        contentType = "application/json; charset=utf-8",
                        body = """{"ok":false,"message":"Geçerli Xtream (URL + kullanıcı) veya M3U8 URL girin."}"""
                    )
                }
                return
            }

            if (path.startsWith("/playlist.json")) {
                val current = lastReceived.get() ?: payloadProvider()
                writeResponse(
                    sock = sock,
                    status = "200 OK",
                    contentType = "application/json; charset=utf-8",
                    body = gson.toJson(current)
                )
                return
            }

            val current = lastReceived.get() ?: payloadProvider()
            writeResponse(
                sock = sock,
                status = "200 OK",
                contentType = "text/html; charset=utf-8",
                body = buildFormHtml(current)
            )
        }
    }

    private fun readHttpRequest(input: InputStream): String? {
        val buffer = ByteArrayOutputStream()
        val chunk = ByteArray(1024)
        var headerEndIdx = -1
        var expectedContentLength = 0

        while (true) {
            val read = runCatching { input.read(chunk) }.getOrDefault(-1)
            if (read <= 0) break
            buffer.write(chunk, 0, read)
            val currentBytes = buffer.toByteArray()
            val asString = String(currentBytes, Charsets.ISO_8859_1)

            if (headerEndIdx < 0) {
                headerEndIdx = asString.indexOf("\r\n\r\n")
                if (headerEndIdx >= 0) {
                    val headers = asString.substring(0, headerEndIdx)
                    val lenLine = headers.split("\r\n")
                        .firstOrNull { it.lowercase().startsWith("content-length:") }
                    expectedContentLength = lenLine?.substringAfter(":")?.trim()?.toIntOrNull() ?: 0
                }
            }

            if (headerEndIdx >= 0) {
                val bodyStart = headerEndIdx + 4
                val receivedBodyLen = currentBytes.size - bodyStart
                if (receivedBodyLen >= expectedContentLength) {
                    break
                }
            }
        }

        val total = buffer.toByteArray()
        if (total.isEmpty()) return null
        return String(total, Charsets.UTF_8)
    }

    private fun parseIncomingPayload(body: String, contentType: String): SharePayload? {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return null
        if (contentType.contains("application/json") || trimmed.startsWith("{")) {
            val p = runCatching { gson.fromJson(trimmed, SharePayload::class.java) }.getOrNull() ?: return null
            return normalizePayload(p)
        }
        val map = mutableMapOf<String, String>()
        trimmed.split("&").forEach { pair ->
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val k = URLDecoder.decode(pair.substring(0, idx), "UTF-8")
                val v = URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
                map[k] = v
            }
        }
        val rawType = map["type"].orEmpty().ifBlank {
            if (map["serverUrl"].orEmpty().isNotBlank()) "xtream" else "m3u"
        }
        return normalizePayload(
            SharePayload(
                type = rawType,
                serverUrl = map["serverUrl"].orEmpty(),
                username = map["username"].orEmpty(),
                password = map["password"].orEmpty(),
                m3uUrl = map["m3uUrl"].orEmpty()
            )
        )
    }

    private fun normalizePayload(p: SharePayload): SharePayload? {
        val server = p.serverUrl.trim().trimEnd('/').let {
            if (it.isNotEmpty() && !it.startsWith("http://") && !it.startsWith("https://")) "http://$it" else it
        }
        val user = p.username.trim()
        val pass = p.password.trim()
        val m3u = p.m3uUrl.trim().let {
            if (it.isNotEmpty() && !it.startsWith("http://") && !it.startsWith("https://")) "http://$it" else it
        }
        val type = when {
            p.type.equals("xtream", ignoreCase = true) -> "xtream"
            p.type.equals("m3u", ignoreCase = true) -> "m3u"
            server.isNotEmpty() && user.isNotEmpty() -> "xtream"
            else -> "m3u"
        }
        if (type == "xtream") {
            if (server.isEmpty() || user.isEmpty() || !isValidHttpUrl(server)) return null
        } else {
            if (m3u.isEmpty() || !isValidHttpUrl(m3u)) return null
        }
        return SharePayload(
            type = type,
            serverUrl = server,
            username = user,
            password = pass,
            m3uUrl = m3u
        )
    }

    private fun isValidHttpUrl(raw: String): Boolean {
        val parsed = runCatching { java.net.URI(raw) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase()
        return (scheme == "http" || scheme == "https") && !parsed.host.isNullOrBlank()
    }

    private fun writeResponse(sock: Socket, status: String, contentType: String, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val writer = OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8)
        writer.write("HTTP/1.1 $status\r\n")
        writer.write("Content-Type: $contentType\r\n")
        writer.write("Content-Length: ${bytes.size}\r\n")
        writer.write("Access-Control-Allow-Origin: *\r\n")
        writer.write("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
        writer.write("Access-Control-Allow-Headers: Content-Type\r\n")
        writer.write("Connection: close\r\n\r\n")
        writer.write(body)
        writer.flush()
    }

    private fun buildFormHtml(initial: SharePayload): String {
        fun esc(s: String) = s
            .replace("&", "&amp;")
            .replace("\"", "&quot;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")

        val isXtream = initial.type == "xtream"
        return """
<!doctype html>
<html lang="tr">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>JOE PLAYER • TV'ye Gönder</title>
<style>
  body{margin:0;background:#0a0f1a;color:#e6f1ff;font-family:system-ui,sans-serif;padding:20px}
  .card{max-width:480px;margin:0 auto;background:#121b2b;border:1px solid #00e5ff;border-radius:12px;padding:20px}
  h2{margin:0 0 14px;color:#00e5ff;font-size:20px}
  .tabs{display:flex;gap:8px;margin-bottom:14px}
  .tab{flex:1;padding:10px;border-radius:8px;border:1px solid #263248;background:#162236;color:#fff;font-weight:700;cursor:pointer}
  .tab.active{background:#1e3a5f;border-color:#00e5ff;color:#00e5ff}
  label{display:block;font-size:12px;color:#9fb3c8;margin:10px 0 4px}
  input{width:100%;box-sizing:border-box;padding:12px;border-radius:8px;border:1px solid #263248;background:#0a0f1a;color:#fff;font-size:15px}
  button.send{width:100%;margin-top:16px;padding:13px;border:0;border-radius:8px;background:#00e5ff;color:#06111c;font-size:16px;font-weight:800;cursor:pointer}
  .status{margin-top:12px;font-size:14px;color:#ffd54f;min-height:20px}
  .hide{display:none}
</style>
</head>
<body>
<div class="card">
  <h2>JOE PLAYER • TV'ye Gönder</h2>
  <div class="tabs">
    <button id="t-xtream" class="tab ${if (isXtream) "active" else ""}" onclick="setMode('xtream')">Xtream</button>
    <button id="t-m3u" class="tab ${if (!isXtream) "active" else ""}" onclick="setMode('m3u')">M3U / M3U8</button>
  </div>
  <div id="f-xtream" class="${if (isXtream) "" else "hide"}">
    <label>Sunucu URL</label>
    <input id="serverUrl" type="text" placeholder="http://panel.ornek.com:8080" value="${esc(initial.serverUrl)}">
    <label>Kullanıcı Adı</label>
    <input id="username" type="text" placeholder="kullanici" value="${esc(initial.username)}">
    <label>Şifre</label>
    <input id="password" type="password" placeholder="sifre" value="${esc(initial.password)}">
  </div>
  <div id="f-m3u" class="${if (!isXtream) "" else "hide"}">
    <label>M3U / M3U8 URL</label>
    <input id="m3uUrl" type="url" placeholder="http://.../playlist.m3u8" value="${esc(initial.m3uUrl)}">
  </div>
  <button class="send" onclick="sendToTv()">TV'ye Gönder</button>
  <div id="status" class="status"></div>
</div>
<script>
let mode = "${if (isXtream) "xtream" else "m3u"}";
function setMode(m){
  mode = m;
  document.getElementById("t-xtream").classList.toggle("active", m === "xtream");
  document.getElementById("t-m3u").classList.toggle("active", m === "m3u");
  document.getElementById("f-xtream").classList.toggle("hide", m !== "xtream");
  document.getElementById("f-m3u").classList.toggle("hide", m !== "m3u");
}
async function sendToTv(){
  const st = document.getElementById("status");
  const payload = {
    type: mode,
    serverUrl: document.getElementById("serverUrl").value.trim(),
    username: document.getElementById("username").value.trim(),
    password: document.getElementById("password").value.trim(),
    m3uUrl: document.getElementById("m3uUrl").value.trim()
  };
  st.textContent = "Gönderiliyor...";
  try{
    const r = await fetch("/api/push", {
      method: "POST",
      headers: {"Content-Type": "application/json"},
      body: JSON.stringify(payload)
    });
    const d = await r.json();
    st.textContent = d.message || (r.ok ? "Gönderildi." : "Hata oluştu.");
  }catch(e){
    st.textContent = "Bağlantı hatası: " + e;
  }
}
</script>
</body>
</html>
        """.trimIndent()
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
            val clean = url.trim().removeSuffix("/")
            val target = if (clean.endsWith("/playlist.json")) clean else "$clean/playlist.json"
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
