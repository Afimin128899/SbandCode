package app.sbandcode.android

import app.sbandcode.android.engine.McpProbe
import app.sbandcode.android.data.CustomApi
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.json.JSONArray
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress

// Host-only translation shim; this file is not included in the Android application.
fun tr(ru: String, en: String): String = en

fun main() = runBlocking {
    val success = """{"jsonrpc":"2.0","id":1,"result":{"protocolVersion":"2024-11-05","capabilities":{},"serverInfo":{"name":"smoke","version":"1"}}}"""
    val http = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    var initialized = 0
    var closed = 0
    http.createContext("/mcp") { exchange ->
        if (exchange.requestMethod == "DELETE") {
            check(exchange.requestHeaders.getFirst("Mcp-Session-Id") == "test-session")
            closed++; exchange.sendResponseHeaders(204, -1)
        } else {
            val request = JSONObject(exchange.requestBody.bufferedReader().readText())
            check(request.getString("method") == "initialize")
            initialized++
            exchange.responseHeaders.set("Content-Type", "application/json")
            exchange.responseHeaders.set("Mcp-Session-Id", "test-session")
            exchange.sendResponseHeaders(200, success.length.toLong())
            exchange.responseBody.use { it.write(success.toByteArray()) }
        }
        exchange.close()
    }
    http.createContext("/sse") { exchange ->
        val body = "data: $success\n\n".toByteArray()
        exchange.responseHeaders.set("Content-Type", "text/event-stream")
        exchange.sendResponseHeaders(200, body.size.toLong())
        exchange.responseBody.use { it.write(body) }; exchange.close()
    }
    http.createContext("/denied") { exchange -> exchange.sendResponseHeaders(401, -1); exchange.close() }
    http.createContext("/invalid") { exchange ->
        val data = """{"jsonrpc":"2.0","id":1,"error":{"code":-1}}""".toByteArray()
        exchange.sendResponseHeaders(200, data.size.toLong())
        exchange.responseBody.use { it.write(data) }; exchange.close()
    }
    http.start()
    try {
        fun remote(path: String) = JSONObject().put("type", "remote").put("url", "http://127.0.0.1:${http.address.port}$path")
        check(McpProbe.check(remote("/mcp"), emptyMap()) == "smoke")
        check(initialized == 1 && closed == 1)
        check(McpProbe.check(remote("/sse"), emptyMap()) == "smoke")
        check(runCatching { McpProbe.check(remote("/denied"), emptyMap()) }.isFailure)
        check(runCatching { McpProbe.check(remote("/invalid"), emptyMap()) }.isFailure)
        val script = "import sys,json; q=json.loads(sys.stdin.readline()); assert q['method']=='initialize'; print(" + JSONObject.quote(success) + ",flush=True)"
        val local = JSONObject().put("type", "local").put("command", JSONArray(listOf("python3", "-c", script)))
        check(McpProbe.check(local, emptyMap()) == "smoke")
        val ids = (0..9).map(CustomApi::slotId)
        check(ids.toSet().size == 10 && ids.first() == "sbandcode-custom")
        for (protocol in listOf("@opencode/ai/providers/openai-compatible", "@opencode/ai/providers/openai-compatible/responses", "@opencode/ai/providers/anthropic")) {
            val profile = CustomApi("Saved connection", "https://example.com/v1", "dummy-test-key", listOf("test-model"),
                64000, 8000, true, true, responses = protocol.endsWith("/responses"), anthropic = protocol.endsWith("/anthropic"))
            val config = profile.config(null)
            check(config.getString("package") == protocol)
            check(CustomApi.from(config) == profile)
        }
        check(runCatching { CustomApi(models = listOf("m"), address = "https://example.com/v1", context = 1000).config(null) }.isFailure)
        println("PASS: HTTP initialize, SSE initialize, session cleanup, auth failure, protocol failure, stdio initialize, 10 IDs and API round trips")
    } finally { http.stop(0) }
}
