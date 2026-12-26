package com.st.player.network

import com.google.gson.Gson
import com.st.player.model.XtreamCredentials
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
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
    private val port: Int = 8787,
    private val payloadProvider: () -> SharePayload,
    private val onPayloadReceived: ((SharePayload) -> Unit)? = null
) {
    private val gson = Gson()
    private val running = AtomicBoolean(false)
    private val executor = Executors.newCachedThreadPool()
    private var serverSocket: ServerSocket? = null
    private val lastReceived = AtomicReference<SharePayload?>(null)

    val shareUrl: String?
        get() {
            val ip = getLocalIpv4Address() ?: return null
            return "http://$ip:$port/"
        }

    val jsonUrl: String?
        get() {
            val ip = getLocalIpv4Address() ?: return null
            return "http://$ip:$port/playlist.json"
        }

    fun consumeReceivedPayload(): SharePayload? = lastReceived.getAndSet(null)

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
            val rawIn = BufferedInputStream(sock.getInputStream())
            val headerReader = BufferedReader(InputStreamReader(rawIn, Charsets.UTF_8))
            val requestLine = headerReader.readLine() ?: return

            var contentLength = 0
            var contentTypeHeader = ""
            while (true) {
                val line = headerReader.readLine() ?: break
                if (line.isEmpty()) break
                val lower = line.lowercase()
                if (lower.startsWith("content-length:")) {
                    contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
                } else if (lower.startsWith("content-type:")) {
                    contentTypeHeader = line.substringAfter(":").trim().lowercase()
                }
            }

            val parts = requestLine.split(" ")
            val method = parts.getOrElse(0) { "GET" }
            val path = parts.getOrElse(1) { "/" }

            if (method.equals("POST", ignoreCase = true) && path.startsWith("/api/push")) {
                val bodyBytes = readBodyBytes(rawIn, contentLength)
                val bodyText = String(bodyBytes, Charsets.UTF_8)
                val parsed = parseIncomingPayload(bodyText, contentTypeHeader)
                if (parsed != null) {
                    lastReceived.set(parsed)
                    onPayloadReceived?.invoke(parsed)
                    writeResponse(
                        sock = sock,
                        status = "200 OK",
                        contentType = "application/json; charset=utf-8",
                        body = """{"ok":true,"message":"TV'ye gönderildi"}"""
                    )
                } else {
                    writeResponse(
                        sock = sock,
                        status = "400 Bad Request",
                        contentType = "application/json; charset=utf-8",
                        body = """{"ok":false,"message":"Geçersiz veri"}"""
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

    private fun readBodyBytes(input: BufferedInputStream, length: Int): ByteArray {
        if (length <= 0) return ByteArray(0)
        val out = ByteArrayOutputStream(length)
        val buf = ByteArray(1024)
        var remaining = length
        while (remaining > 0) {
            val read = input.read(buf, 0, minOf(buf.size, remaining))
            if (read <= 0) break
            out.write(buf, 0, read)
            remaining -= read
        }
        return out.toByteArray()
    }

    private fun parseIncomingPayload(body: String, contentType: String): SharePayload? {
        if (body.isBlank()) return null
        if (contentType.contains("application/json") || body.trimStart().startsWith("{")) {
            val p = runCatching { gson.fromJson(body, SharePayload::class.java) }.getOrNull() ?: return null
            return normalizePayload(p)
        }
        val map = mutableMapOf<String, String>()
        body.split("&").forEach { pair ->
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
        val m3u = p.m3uUrl.trim()
        val type = if (p.type == "xtream" || (server.isNotEmpty() && user.isNotEmpty())) "xtream" else "m3u"
        if (type == "xtream" && (server.isEmpty() || user.isEmpty())) return null
        if (type == "m3u" && m3u.isEmpty()) return null
        return SharePayload(
            type = type,
            serverUrl = server,
            username = user,
            password = pass,
            m3uUrl = m3u
        )
    }

    private fun writeResponse(sock: Socket, status: String, contentType: String, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val writer = OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8)
        writer.write("HTTP/1.1 $status\r\n")
        writer.write("Content-Type: $contentType\r\n")
        writer.write("Content-Length: ${bytes.size}\r\n")
        writer.write("Access-Control-Allow-Origin: *\r\n")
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
<title>ST PLAYER • TV'ye Gönder</title>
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
  <h2>ST PLAYER • TV'ye Gönder</h2>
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
