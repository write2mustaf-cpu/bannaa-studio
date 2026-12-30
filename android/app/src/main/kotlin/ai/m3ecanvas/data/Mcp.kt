package ai.m3ecanvas.data

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Model Context Protocol, both transports. A server is a JSON-RPC endpoint; the modern one answers
 * a POST with JSON or with a stream of events, and the older one keeps a GET stream open and hands
 * the client a POST url on it. Both end up in the same place: a session that can list tools,
 * resources and prompts, and call a tool.
 */

enum class McpTransport(val key: String) { Http("http"), Sse("sse") }

enum class McpAuth(val key: String) { None("none"), Bearer("bearer"), Headers("headers"), OAuth("oauth") }

/** one extra header a server needs, kept as a pair so a list survives a round trip through JSON */
@kotlinx.serialization.Serializable
data class HeaderPair(val name: String, val value: String)

/** the OAuth 2.1 pieces a server needs before it will talk: where to get a token, and for what */
@kotlinx.serialization.Serializable
data class OAuthConfig(
    val tokenUrl: String = "",
    val clientId: String = "",
    val clientSecret: String = "",
    val scope: String = "",
    val audience: String = "",
)

@kotlinx.serialization.Serializable
data class McpServer(
    val id: String,
    val name: String,
    val url: String,
    val transport: McpTransport = McpTransport.Http,
    val auth: McpAuth = McpAuth.None,
    val bearer: String = "",
    val headers: List<HeaderPair> = emptyList(),
    val oauth: OAuthConfig = OAuthConfig(),
    /** the token an OAuth exchange produced, refreshed when it runs out */
    val accessToken: String = "",
    val refreshToken: String = "",
    val expiresAt: Long = 0,
    val enabled: Boolean = true,
    /** tools that run without asking; everything else asks first */
    val autoApprove: List<String> = emptyList(),
)

data class McpTool(
    val name: String,
    val title: String,
    val description: String,
    val schema: String,
)

data class McpResource(val uri: String, val name: String, val mime: String, val description: String)
data class McpPrompt(val name: String, val description: String, val args: String)

/** the protocol's own health, as the card's dot shows it */
sealed interface McpStatus {
    data object Off : McpStatus
    data object Connecting : McpStatus
    data class Ready(val tools: Int, val resources: Int, val prompts: Int) : McpStatus
    data class Failed(val reason: String) : McpStatus
}

/** one line of the shared log: who was called, with what, and what came back */
data class McpLogLine(
    val at: Long,
    val server: String,
    val what: String,
    val input: String,
    val output: String,
    val ok: Boolean,
)

class McpException(message: String) : Exception(message)

class McpClient(
    private val server: McpServer,
    private val version: String = "1.3.0",
) {
    private var sessionId: String? = null
    private var protocol: String = "2025-06-18"
    private var nextId = 0
    private var postUrl: String = server.url
    private var sse: SseStream? = null
    private val waiting = ConcurrentHashMap<Int, CompletableDeferred<JSONObject>>()

    private fun authHeaders(): MutableMap<String, String> {
        val h = mutableMapOf(
            "content-type" to "application/json",
            "accept" to "application/json, text/event-stream",
            "mcp-protocol-version" to protocol,
        )
        sessionId?.let { h["mcp-session-id"] = it }
        when (server.auth) {
            McpAuth.None -> Unit
            McpAuth.Bearer -> if (server.bearer.isNotBlank()) h["authorization"] = "Bearer ${server.bearer.trim()}"
            McpAuth.Headers -> server.headers.filter { it.name.isNotBlank() }.forEach { h[it.name.trim()] = it.value }
            McpAuth.OAuth -> if (server.accessToken.isNotBlank()) h["authorization"] = "Bearer ${server.accessToken}"
        }
        return h
    }

    /* ---------- session ---------- */

    suspend fun connect(): McpStatus.Ready = withContext(Dispatchers.IO) {
        close()
        if (server.url.isBlank()) throw McpException("no endpoint")
        sessionId = null
        postUrl = server.url
        if (server.transport == McpTransport.Sse) {
            val stream = SseStream(server.url, authHeaders())
            stream.answers = { obj -> obj.optInt("id", -1).takeIf { it > 0 }?.let { waiting[it]?.complete(obj) } }
            stream.failure = { reason -> waiting.values.forEach { it.completeExceptionally(McpException(reason)) } }
            sse = stream
            postUrl = stream.open()
        }
        val init = call("initialize", JSONObject().apply {
            put("protocolVersion", protocol)
            put("capabilities", JSONObject())
            put("clientInfo", JSONObject().put("name", "Bannaa Studio").put("version", version))
        })
        protocol = init.optString("protocolVersion", protocol)
        runCatching { notify("notifications/initialized", JSONObject()) }
        val tools = tools().size
        val resources = resources().size
        val prompts = prompts().size
        McpStatus.Ready(tools, resources, prompts)
    }

    fun close() {
        sse?.close()
        sse = null
        sessionId = null
    }

    /* ---------- what the server offers ---------- */

    suspend fun tools(): List<McpTool> = withContext(Dispatchers.IO) {
        val res = call("tools/list", JSONObject())
        val arr = res.optJSONArray("tools") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val name = o.optString("name")
            if (name.isBlank()) return@mapNotNull null
            McpTool(
                name = name,
                title = o.optJSONObject("annotations")?.optString("title").orEmpty().ifBlank { o.optString("title", name) },
                description = o.optString("description"),
                schema = o.optJSONObject("inputSchema")?.toString().orEmpty(),
            )
        }
    }

    suspend fun resources(): List<McpResource> = withContext(Dispatchers.IO) {
        val res = runCatching { call("resources/list", JSONObject()) }.getOrNull() ?: return@withContext emptyList()
        val arr = res.optJSONArray("resources") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            McpResource(o.optString("uri"), o.optString("name"), o.optString("mimeType"), o.optString("description"))
        }
    }

    suspend fun prompts(): List<McpPrompt> = withContext(Dispatchers.IO) {
        val res = runCatching { call("prompts/list", JSONObject()) }.getOrNull() ?: return@withContext emptyList()
        val arr = res.optJSONArray("prompts") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val args = o.optJSONArray("arguments")?.let { a ->
                (0 until a.length()).mapNotNull { k -> a.optJSONObject(k)?.optString("name") }.joinToString(", ")
            }.orEmpty()
            McpPrompt(o.optString("name"), o.optString("description"), args)
        }
    }

    suspend fun readResource(uri: String): String = withContext(Dispatchers.IO) {
        val res = call("resources/read", JSONObject().put("uri", uri))
        res.optJSONArray("contents")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                o.optString("text").ifBlank { o.optString("blob") }
            }.joinToString("\n")
        }.orEmpty()
    }

    suspend fun callTool(name: String, arguments: String): String = withContext(Dispatchers.IO) {
        val args = runCatching { JSONObject(arguments.ifBlank { "{}" }) }.getOrElse { JSONObject() }
        val res = call("tools/call", JSONObject().put("name", name).put("arguments", args))
        if (res.optBoolean("isError")) {
            throw McpException(textOf(res).ifBlank { "tool error" })
        }
        textOf(res)
    }

    private fun textOf(res: JSONObject): String {
        val content = res.optJSONArray("content") ?: return res.toString()
        val sb = StringBuilder()
        for (i in 0 until content.length()) {
            val o = content.optJSONObject(i) ?: continue
            when (o.optString("type")) {
                "text" -> sb.append(o.optString("text"))
                "resource" -> sb.append(o.optJSONObject("resource")?.optString("text").orEmpty())
                "image" -> sb.append("[image ").append(o.optString("mimeType")).append("]")
                else -> sb.append(o.toString())
            }
            if (i != content.length() - 1) sb.append('\n')
        }
        return sb.toString()
    }

    /* ---------- JSON-RPC ---------- */

    private fun notify(method: String, params: JSONObject) {
        val body = JSONObject().put("jsonrpc", "2.0").put("method", method).put("params", params)
        send(body.toString())
    }

    private suspend fun call(method: String, params: JSONObject): JSONObject {
        val id = ++nextId
        val body = JSONObject().put("jsonrpc", "2.0").put("id", id).put("method", method).put("params", params)
        val slot = CompletableDeferred<JSONObject>()
        val overStream = sse != null
        if (overStream) waiting[id] = slot
        val answer = try {
            val text = send(body.toString())
            if (!overStream) {
                runCatching { JSONObject(text) }.getOrNull()
                    ?: throw McpException("the server answered nothing for $method")
            } else {
                withContext(Dispatchers.IO) { slot.await() }
            }
        } finally {
            if (overStream) waiting.remove(id)
        }
        answer.optJSONObject("error")?.let { err ->
            throw McpException(err.optString("message").ifBlank { err.toString() })
        }
        return answer.optJSONObject("result") ?: JSONObject()
    }

    /** a POST; the answer may be JSON, or an event stream carrying it */
    private fun send(body: String): String {
        val conn = URL(postUrl).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 20_000
            conn.readTimeout = 120_000
            conn.doOutput = true
            authHeaders().forEach { (k, v) -> conn.setRequestProperty(k, v) }
            conn.outputStream.use { it.write(body.toByteArray()) }
            val code = conn.responseCode
            if (code == 202 || code == 204) return "{}"
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val type = conn.contentType.orEmpty()
            val text = stream?.let { reader -> BufferedReader(InputStreamReader(reader)).use { it.readText() } }.orEmpty()
            if (code !in 200..299) throw McpException("$code ${conn.responseMessage}: ${text.take(300)}")
            conn.headerFields.get("mcp-session-id")?.firstOrNull()?.let { sessionId = it }
            if (type.contains("text/event-stream")) {
                /* the reply is the last data line that carries a result for this call */
                var last = ""
                text.lineSequence().filter { it.startsWith("data:") }.forEach { line ->
                    val payload = line.removePrefix("data:").trim()
                    if (payload.isNotEmpty() && payload != "[DONE]") last = payload
                }
                return last.ifBlank { "{}" }
            }
            return text
        } finally {
            conn.disconnect()
        }
    }

    /**
     * The transport the first half of the protocol used: one long GET stream, and a POST url the
     * server writes to it. The reader thread answers whatever the app is waiting for.
     */
    private class SseStream(private val url: String, private val headers: Map<String, String>) {
        private var conn: HttpURLConnection? = null
        private var reader: Thread? = null

        var answers: (JSONObject) -> Unit = {}
        var failure: (String) -> Unit = {}

        suspend fun open(): String {
            val c = URL(url).openConnection() as HttpURLConnection
            c.requestMethod = "GET"
            c.connectTimeout = 20_000
            c.readTimeout = 0
            c.setRequestProperty("accept", "text/event-stream")
            headers.filterKeys { it != "content-type" }.forEach { (k, v) -> c.setRequestProperty(k, v) }
            conn = c
            val postUrl = CompletableDeferred<String>()
            reader = Thread {
                try {
                    BufferedReader(InputStreamReader(c.inputStream)).use { r ->
                        var event = ""
                        while (true) {
                            val line = r.readLine() ?: break
                            when {
                                line.startsWith("event:") -> event = line.removePrefix("event:").trim()
                                line.startsWith("data:") -> {
                                    val payload = line.removePrefix("data:").trim()
                                    if (event == "endpoint") {
                                        postUrl.complete(absolute(payload))
                                    } else if (payload.isNotEmpty()) {
                                        runCatching { JSONObject(payload) }.getOrNull()?.let { answers(it) }
                                    }
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    if (!postUrl.isCompleted) postUrl.completeExceptionally(e) else failure(e.message ?: "stream closed")
                }
            }.apply { isDaemon = true; start() }
            return kotlinx.coroutines.withTimeout(30_000) { postUrl.await() }
        }

        private fun absolute(path: String): String =
            if (path.startsWith("http")) path else URL(URL(url), path).toString()

        fun close() {
            runCatching { conn?.disconnect() }
            runCatching { reader?.interrupt() }
        }
    }
}
