package app.sbandcode.android.engine

import java.io.IOException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

/** Durable, idempotent steering submission. It never waits for a model response to finish. */
class SteeringDelivery(private val call: suspend (String, String, JSONObject?) -> JSONObject) {
    private suspend fun admitted(session: String, key: String): Boolean {
        try { call("GET", "/api/session/$session/message/$key", null); return true }
        catch (e: ApiError) { if (e.code != 404) throw e }
        val inbox = call("GET", "/api/session/$session/inbox", null).optJSONArray("data") ?: return false
        return (0 until inbox.length()).any { inbox.optJSONObject(it)?.optString("id") == key }
    }

    suspend fun send(session: String, key: String, text: String, files: JSONArray = JSONArray()) {
        require(session.matches(Regex("ses_[A-Za-z0-9_-]+")) && key.matches(Regex("msg_[A-Za-z0-9_-]+")))
        if (admitted(session, key)) return
        val request = JSONObject().put("id", key).put("text", text.trim()).put("delivery", "steer")
        if (files.length() > 0) request.put("files", files)
        try { call("POST", "/api/session/$session/prompt", request) }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            val uncertain = (e is IOException && e !is LocalConnectionError) || (e is ApiError && e.code == 409)
            if (!uncertain) throw e
            val found = try { admitted(session, key) }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { false }
            if (!found) throw e
        }
    }
}
