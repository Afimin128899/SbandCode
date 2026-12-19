package app.sbandcode.android.tests

import app.sbandcode.android.engine.ApiError
import app.sbandcode.android.engine.SteeringDelivery
import java.io.IOException
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject

fun main() = runBlocking {
    val finishResponse = CompletableDeferred<Unit>()
    val activeResponse = launch { finishResponse.await() }
    val admitted = mutableSetOf<String>()
    var posts = 0
    var dropAcknowledgement = false
    var reject = false
    var inboxOnly = true
    val sender = SteeringDelivery { method, path, body ->
        when {
            method == "GET" && path.contains("/message/") -> {
                if (inboxOnly || path.substringAfterLast('/') !in admitted) throw ApiError(404, "not promoted yet")
                JSONObject().put("data", JSONObject())
            }
            method == "GET" && path.endsWith("/inbox") -> JSONObject().put("data", JSONArray(admitted.map { JSONObject().put("id", it) }))
            method == "POST" -> {
                check(activeResponse.isActive) { "Input was held until the response ended" }
                check(body?.getString("delivery") == "steer")
                check(body.getString("text").isNotBlank())
                posts++
                if (reject) throw ApiError(401, "test rejection")
                admitted += body.getString("id")
                if (dropAcknowledgement) throw IOException("connection lost after admission")
                JSONObject().put("data", JSONObject().put("id", body.getString("id")))
            }
            else -> error("Unexpected route $method $path")
        }
    }
    withTimeout(1000) { sender.send("ses_test", "msg_first", "  Add authentication  ") }
    check(posts == 1 && activeResponse.isActive && "msg_first" in admitted)
    sender.send("ses_test", "msg_first", "Add authentication")
    check(posts == 1) { "Duplicate message was posted" }
    inboxOnly = false
    sender.send("ses_test", "msg_first", "Add authentication")
    check(posts == 1)
    inboxOnly = true
    dropAcknowledgement = true
    sender.send("ses_test", "msg_second", "Another detail")
    sender.send("ses_test", "msg_second", "Another detail")
    check(posts == 2) { "Lost acknowledgement caused duplicate submission" }
    reject = true
    check(runCatching { sender.send("ses_test", "msg_rejected", "Keep this draft") }.exceptionOrNull() is ApiError)
    check("msg_rejected" !in admitted)
    finishResponse.complete(Unit); activeResponse.join()
    println("PASS: steering posts during an active response, stable IDs suppress duplicates, lost acknowledgement reconciles, rejection is surfaced")
}
