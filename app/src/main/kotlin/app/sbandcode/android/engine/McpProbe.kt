package app.sbandcode.android.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI

/** MCP initialize handshake only. Never invokes tools or persists a server configuration. */
object McpProbe {
    suspend fun check(server: JSONObject, environment: Map<String, String>): String = withContext(Dispatchers.IO) {
        val request = JSONObject().put("jsonrpc", "2.0").put("id", 1).put("method", "initialize")
            .put("params", JSONObject().put("protocolVersion", "2024-11-05").put("capabilities", JSONObject())
                .put("clientInfo", JSONObject().put("name", "SbandCode connection check").put("version", "1")))
        val response = if (server.getString("type") == "remote") {
            val uri = URI(server.getString("url"))
            require(uri.scheme in setOf("http", "https") && uri.host != null && uri.userInfo == null) { "Invalid MCP HTTP(S) URL" }
            val c = uri.toURL().openConnection() as HttpURLConnection
            val deadline = System.nanoTime() + 15_000_000_000L
            c.instanceFollowRedirects = false
            c.connectTimeout = 8000; c.readTimeout = 10000
            c.requestMethod = "POST"; c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.setRequestProperty("Accept", "application/json, text/event-stream")
            server.optJSONObject("headers")?.let { headers -> for (name in headers.keys()) c.setRequestProperty(name, headers.getString(name)) }
            try {
                c.outputStream.use { it.write(request.toString().toByteArray()) }
                check(c.responseCode in 200..299) { "MCP HTTP ${c.responseCode}" }
                c.inputStream.bufferedReader().use { reader ->
                    if (c.contentType?.contains("text/event-stream") == true) {
                        var answer: String? = null
                        var total = 0
                        while (answer == null && total < 65536) {
                            check(System.nanoTime() < deadline) { "MCP initialize timed out" }
                            val line = reader.readLine() ?: break
                            total += line.length
                            if (line.startsWith("data:")) {
                                val value = line.removePrefix("data:").trim()
                                if (runCatching { JSONObject(value).optInt("id") == 1 }.getOrDefault(false)) answer = value
                            }
                        }
                        answer ?: error("MCP did not return initialize response")
                    } else {
                        val chars = CharArray(65537)
                        var count = 0
                        while (count < chars.size) {
                            check(System.nanoTime() < deadline) { "MCP initialize timed out" }
                            val n = reader.read(chars, count, chars.size - count)
                            if (n < 0) break
                            count += n
                        }
                        check(count <= 65536) { "MCP response too large" }
                        String(chars, 0, count)
                    }
                }
            } finally {
                val session = c.getHeaderField("Mcp-Session-Id")
                c.disconnect()
                if (!session.isNullOrBlank() && session.length < 1024 && session.none { it == '\r' || it == '\n' }) runCatching {
                    val close = uri.toURL().openConnection() as HttpURLConnection
                    close.instanceFollowRedirects = false; close.connectTimeout = 2000; close.readTimeout = 2000
                    close.requestMethod = "DELETE"
                    close.setRequestProperty("Mcp-Session-Id", session)
                    close.setRequestProperty("MCP-Protocol-Version", "2024-11-05")
                    server.optJSONObject("headers")?.let { headers -> for (name in headers.keys()) close.setRequestProperty(name, headers.getString(name)) }
                    try { close.responseCode } finally { close.disconnect() }
                }
            }
        } else {
            val args = server.getJSONArray("command")
            val command = (0 until args.length()).map { args.getString(it) }
            require(command.isNotEmpty()) { "Empty MCP command" }
            val builder = ProcessBuilder(command).redirectError(java.io.File("/dev/null"))
            builder.environment().putAll(environment)
            val process = builder.start()
            try {
                process.outputStream.write((request.toString() + "\n").toByteArray()); process.outputStream.flush()
                val deadline = System.nanoTime() + 10_000_000_000L
                val output = StringBuilder()
                var total = 0
                var answer: String? = null
                while (answer == null && System.nanoTime() < deadline && output.length < 65536) {
                    while (process.inputStream.available() > 0) {
                        check(System.nanoTime() < deadline && total++ < 65536) { "MCP handshake limit exceeded" }
                        val b = process.inputStream.read()
                        if (b < 0) break
                        if (b == 10) {
                            val line = output.toString(); output.clear()
                            if (runCatching { JSONObject(line).optInt("id") == 1 }.getOrDefault(false)) { answer = line; break }
                        } else output.append(b.toChar())
                    }
                    if (answer == null) { check(process.isAlive) { "MCP process exited before handshake" }; delay(30) }
                }
                answer ?: error("MCP initialize timed out")
            } finally { process.outputStream.close(); process.destroy(); if (process.isAlive) process.destroyForcibly() }
        }
        val json = JSONObject(response)
        check(json.optInt("id") == 1 && json.optJSONObject("result")?.optString("protocolVersion")?.isNotBlank() == true) { "MCP initialize failed" }
        json.getJSONObject("result").optJSONObject("serverInfo")?.optString("name")?.take(100) ?: "MCP"
    }
}
