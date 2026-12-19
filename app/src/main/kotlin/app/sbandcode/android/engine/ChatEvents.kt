package app.sbandcode.android.engine

import org.json.JSONObject
import java.io.Reader

/** Large durable events (e.g. 14 photos) trigger a streamed history read instead of a giant string. */
object ChatEvents {
    fun read(reader: Reader, on: (JSONObject) -> Unit) {
        val input = reader.buffered()
        val line = StringBuilder()
        val data = StringBuilder()
        var overflow = false
        fun completeLine() {
            if (line.isEmpty()) {
                if (overflow) on(JSONObject().put("type", "sbandcode.history.refresh"))
                else if (data.isNotEmpty()) runCatching { JSONObject(data.toString()) }.getOrNull()?.let(on)
                data.setLength(0)
                overflow = false
            } else if (!overflow && line.startsWith("data:")) {
                if (data.isNotEmpty()) data.append('\n')
                data.append(line.substring(5).removePrefix(" "))
                if (data.length > 256 * 1024) { overflow = true; data.setLength(0) }
            }
            line.setLength(0)
        }
        var nonEmptyLine = false
        while (true) {
            if (Thread.currentThread().isInterrupted) throw java.io.InterruptedIOException()
            val c = input.read()
            if (c < 0) break
            if (c == 10) {
                // An overflowing line must not be mistaken for an empty event separator.
                if (nonEmptyLine && overflow) line.append('!')
                completeLine()
                nonEmptyLine = false
            } else if (c != 13) {
                nonEmptyLine = true
                if (!overflow) {
                    line.append(c.toChar())
                    if (line.length > 256 * 1024) { overflow = true; line.setLength(0); data.setLength(0) }
                }
            }
        }
    }
}
