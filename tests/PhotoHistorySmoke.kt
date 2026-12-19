package app.sbandcode.android.tests

import app.sbandcode.android.engine.AttachmentResponse
import app.sbandcode.android.engine.ChatEvents
import org.json.JSONObject
import java.io.File
import java.io.Reader
import java.io.StringReader
import java.nio.file.Files

private class Repeated(private var count: Int, private val char: Char = 'A') : Reader() {
    override fun read(buffer: CharArray, offset: Int, length: Int): Int {
        if (count == 0) return -1
        val n = minOf(length, count)
        buffer.fill(char, offset, offset + n)
        count -= n
        return n
    }
    override fun close() {}
}

private class Joined(private val readers: List<Reader>) : Reader() {
    private var index = 0
    override fun read(buffer: CharArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        while (index < readers.size) {
            val n = readers[index].read(buffer, offset, length)
            if (n >= 0) return n
            index++
        }
        return -1
    }
    override fun close() { readers.forEach { it.close() } }
}

fun main() {
    val directory = Files.createTempDirectory(File("/dev/shm").toPath(), "sband-photo-test-").toFile()
    try {
        // 56 MiB response, generated incrementally: must pass with a 48 MiB JVM heap.
        val pieces = mutableListOf<Reader>(StringReader("""{"data":[{"id":"msg_test","type":"user","text":"14 photos","files":["""))
        repeat(14) { i ->
            if (i > 0) pieces += StringReader(",")
            pieces += StringReader("{\"name\":\"photo$i.jpg\",\"data\":\"")
            pieces += Repeated(4 * 1024 * 1024, 'A' + i)
            pieces += StringReader("""","mime":"image/jpeg"}""")
        }
        pieces += StringReader("]}]}")
        val parser = AttachmentResponse(directory)
        val response = Joined(pieces).use(parser::read)
        val message = response.getJSONArray("data").getJSONObject(0)
        check(message.getString("text") == "14 photos")
        val files = message.getJSONArray("files")
        check(files.length() == 14)
        repeat(14) { i ->
            val attachment = files.getJSONObject(i)
            check(!attachment.has("data"))
            val saved = File(attachment.getString("_localAttachment"))
            check(saved.extension == "jpg" && saved.length() == 3L * 1024 * 1024)
        }
        check(directory.listFiles()!!.size == 14)
        Joined(listOf(StringReader("{\"data\":[{\"files\":[{\"data\":\""), Repeated(4 * 1024 * 1024),
            StringReader("\",\"mime\":\"image/jpeg\"}]}]}"))).use(parser::read)
        check(directory.listFiles()!!.size == 14) { "Identical photos were not deduplicated" }
        val escaped = parser.read(StringReader("""{"data":[{"files":[{"data":"aGVs\/G8=","name":"test.bin"}]}]}"""))
        check(File(escaped.getJSONArray("data").getJSONObject(0).getJSONArray("files").getJSONObject(0)
            .getString("_localAttachment")).length() == 5L)
        val ordinary = """{"data":[{"content":[{"type":"tool","state":{"input":{"data":"keep me","files":[{"data":"also keep me"}]}}}],"text":"Привет\nмир"}],"cursor":{"next":"abc"},"n":1.25,"b":true,"nil":null}"""
        val expected = JSONObject(ordinary)
        val actual = parser.read(StringReader(ordinary))
        check(actual.toString() == expected.toString()) { "Normal response changed" }
        for (envelope in listOf(
            """{"data":{"id":"msg_single","files":[{"data":"aGVsbG8=","mime":"image/png"}]}}""",
            """{"data":[{"id":"msg_inbox","payload":{"files":[{"data":"aGVsbG8=","mime":"image/png"}]}}]}""",
        )) {
            val parsed = parser.read(StringReader(envelope))
            val message = parsed.optJSONObject("data") ?: parsed.getJSONArray("data").getJSONObject(0).getJSONObject("payload")
            check(File(message.getJSONArray("files").getJSONObject(0).getString("_localAttachment")).readText() == "hello")
        }
        check(runCatching { parser.read(StringReader("""{"data":[{"files":[{"data":"broken!"}]}]}""")) }.isFailure)
        check(directory.listFiles()!!.none { it.extension == "part" }) { "Partial files leaked" }
        val events = mutableListOf<JSONObject>()
        Joined(listOf(StringReader("data: {\"photo\":\""), Repeated(20 * 1024 * 1024),
            StringReader("\"}\n\ndata: {\"type\":\"session.execution.succeeded\"}\n\n"))).use { ChatEvents.read(it, events::add) }
        check(events.map { it.getString("type") } == listOf("sbandcode.history.refresh", "session.execution.succeeded"))
        println("PASS: 14-photo history under a 48 MiB heap; binary extraction, deduplication, escaped base64, normal metadata, partial cleanup and oversized SSE recovery")
    } finally { directory.deleteRecursively() }
}
