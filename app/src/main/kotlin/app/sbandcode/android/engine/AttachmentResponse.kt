package app.sbandcode.android.engine

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.Reader
import java.security.DigestOutputStream
import java.security.MessageDigest
import java.util.Base64

/** History can contain many original photos as base64. Never assemble that response in RAM. */
class AttachmentResponse(private val directory: File) {
    fun read(reader: Reader): JSONObject = Parser(reader.buffered(), directory).read()

    private class Parser(private val input: Reader, private val directory: File) {
        private var next = input.read()
        private var metadata = 0
        private var values = 0
        private fun take(): Int = next.also { next = input.read() }
        private fun fail(): Nothing = throw IOException("Invalid or oversized chat response")
        private fun whitespace(c: Int) = c == 9 || c == 10 || c == 13 || c == 32
        private fun space() { while (whitespace(next)) take() }
        private fun expect(c: Char) { space(); if (take() != c.code) fail() }

        fun read(): JSONObject {
            val result = value(0) as? JSONObject ?: fail()
            space()
            if (next != -1) fail()
            return result
        }

        private fun value(depth: Int, files: Boolean = false, message: Boolean = false): Any {
            if (depth > 64 || ++values > 100_000) fail()
            space()
            return when (next) {
                '{'.code -> obj(depth + 1, files, message)
                '['.code -> array(depth + 1, files, message)
                '"'.code -> string()
                else -> {
                    val token = StringBuilder()
                    while (next != -1 && !whitespace(next) && next != 44 && next != 93 && next != 125) {
                        if (token.length > 128) fail()
                        token.append(take().toChar())
                    }
                    if (token.isEmpty()) fail()
                    val literal = token.toString()
                    if (literal !in listOf("true", "false", "null") &&
                        !literal.matches(Regex("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?"))) fail()
                    JSONTokener(literal).nextValue()
                }
            }
        }

        private fun array(depth: Int, files: Boolean, messages: Boolean): JSONArray {
            expect('[')
            val result = JSONArray()
            space()
            if (next == ']'.code) { take(); return result }
            do {
                if (result.length() > 100_000) fail()
                result.put(value(depth, files, messages))
                space()
                if (next == ']'.code) { take(); return result }
                expect(',')
            } while (true)
        }

        private fun obj(depth: Int, attachment: Boolean, message: Boolean): JSONObject {
            expect('{')
            val result = JSONObject()
            var stored: File? = null
            try {
                space()
                if (next == '}'.code) { take(); return result }
                do {
                    val key = string()
                    expect(':')
                    space()
                    if (attachment && key == "data" && next == '"'.code) stored = binary()
                    else result.put(key, value(depth,
                        files = message && key == "files" && next == '['.code,
                        message = (depth == 1 && key == "data") || (message && key == "payload")))
                    space()
                    if (next == '}'.code) { take(); break }
                    expect(',')
                } while (true)
                stored?.let { temp ->
                    // Extension is only for the viewer; display names and original sources stay intact.
                    val ext = when (result.optString("mime").substringBefore(';')) {
                        "image/png" -> "png"
                        "image/webp" -> "webp"
                        "image/gif" -> "gif"
                        "image/jpeg" -> "jpg"
                        else -> result.optString("name").substringAfterLast('.', "bin")
                            .lowercase().takeIf { it.matches(Regex("[a-z0-9]{1,8}")) } ?: "bin"
                    }
                    val target = File(directory, "${temp.name.substringBefore('.')}.$ext")
                    if (target.exists()) temp.delete()
                    else if (!temp.renameTo(target)) throw IOException("Cannot save attachment")
                    result.put("_localAttachment", target.absolutePath)
                }
                return result
            } finally { stored?.delete() }
        }

        /** One decoded JSON character, or -1 at the closing quote. No base64 string allocation. */
        private fun character(): Int {
            val c = take()
            if (c == '"'.code) return -1
            if (c < 32) fail()
            if (c != '\\'.code) return c
            return when (val escaped = take()) {
                '"'.code, '\\'.code, '/'.code -> escaped
                'b'.code -> 8
                'f'.code -> 12
                'n'.code -> 10
                'r'.code -> 13
                't'.code -> 9
                'u'.code -> {
                    var n = 0
                    repeat(4) { n = n * 16 + (take().toChar().digitToIntOrNull(16) ?: fail()) }
                    n
                }
                else -> fail()
            }
        }

        private fun string(): String {
            expect('"')
            val result = StringBuilder()
            while (true) {
                val c = character()
                if (c < 0) return result.toString()
                if (++metadata > 8 * 1024 * 1024) fail()
                result.append(c.toChar())
            }
        }

        private fun binary(): File {
            expect('"')
            if (!directory.exists() && !directory.mkdirs()) throw IOException("Cannot save attachment")
            val temp = File.createTempFile("incoming-", ".part", directory)
            val digest = MessageDigest.getInstance("SHA-256")
            var ended = false
            val encoded = object : InputStream() {
                override fun read(): Int {
                    if (ended) return -1
                    var c: Int
                    do { c = character() } while (whitespace(c))
                    if (c < 0) ended = true
                    if (c > 127) fail()
                    return c
                }
            }
            try {
                DigestOutputStream(temp.outputStream().buffered(), digest).use { output ->
                    val decoded = Base64.getDecoder().wrap(encoded)
                    val buffer = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val n = decoded.read(buffer)
                        if (n < 0) break
                        total += n
                        if (total > 64L * 1024 * 1024) fail()
                        output.write(buffer, 0, n)
                    }
                    // Decoder stops at padding, before consuming the JSON closing quote.
                    if (encoded.read() != -1) fail()
                }
                val name = digest.digest().joinToString("") { "%02x".format(it) }
                val hashed = File(directory, "$name.${temp.name}.part")
                if (!temp.renameTo(hashed)) throw IOException("Cannot save attachment")
                return hashed
            } finally { temp.delete() }
        }
    }
}
