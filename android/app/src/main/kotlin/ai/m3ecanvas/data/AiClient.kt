package ai.m3ecanvas.data

import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.DocJson
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Talks to the model provider the author picked, straight from the device with the author's own
 * key. Nineteen providers plus a custom one, and two request shapes: the OpenAI chat shape that
 * almost everybody imitates, and Anthropic's messages shape which does not.
 */
data class ChatMessage(
    val role: String,
    val text: String,
    val design: Doc? = null,
    val applied: Boolean = false,
    /** the tool calls this turn asked for, each shown as its own card with its input and result */
    val calls: List<ToolCallCard> = emptyList(),
    /** stable for the life of the message: a streaming answer is updated by id, never by position */
    val id: String = "",
    val status: ChatStatus = ChatStatus.Done,
    /** what went wrong, in the reader's words; empty unless [status] is Failed */
    val error: String = "",
    /** the provider body, shown folded away under the error so the cause can be read */
    val detail: String = "",
    /** the request this answer belongs to, so a late answer lands in its own turn */
    val requestId: String = "",
    /** the model that answered, which may differ from the one now selected */
    val model: String = "",
    /** what the operations did, counted by kind so the card can say it plainly */
    val added: Int = 0,
    val updated: Int = 0,
    val deleted: Int = 0,
    val moved: Int = 0,
    /** the answer said, honestly, that it changed nothing */
    val noChange: Boolean = false,
) {
    val changes: Int get() = added + updated + deleted + moved
    /** only a finished answer with words in it may be drawn as a reply */
    val hasContent: Boolean get() = text.isNotBlank() || design != null || calls.isNotEmpty()
}

/** where a turn stands: the five states the conversation shows, and nothing in between */
enum class ChatStatus { Sending, Streaming, Done, Failed, Cancelled }

/**
 * Which models a chat request may be sent to. Some ids a provider lists are agents that answer only
 * on an interactions endpoint; sending them a chat body is what returns 400, so they never reach the
 * picker for this screen.
 */
object ModelCompat {
    private val agents = listOf("antigravity", "interactions", "computer-use", "browser-use")

    fun isChatModel(id: String): Boolean {
        val k = id.trim().lowercase()
        if (k.isEmpty()) return false
        return agents.none { k.contains(it) }
    }

    /** the reason a model is left out of the conversation, or null when it may be used */
    fun exclusion(id: String): String? = if (isChatModel(id)) null else "agent"

    /** true when the provider is telling us the model itself is the problem, not the request */
    fun isModelRejection(code: Int, body: String): Boolean {
        if (code != 400 && code != 404 && code != 422) return false
        val b = body.lowercase()
        return listOf("not supported", "unsupported", "does not support", "invalid model", "model_not_found", "not a chat").any { b.contains(it) }
    }
}

/** a refusal kept whole: the status, the provider's words, and the body it sent them in */
class ProviderError(
    val code: Int,
    val detail: String,
    val body: String,
    val model: String,
) : IllegalStateException("$code $detail")

/** one tool call as the chat shows it: what was asked, what came back, and whether it ran */
data class ToolCallCard(
    val serverId: String,
    val server: String,
    val tool: String,
    val input: String,
    val output: String = "",
    val running: Boolean = false,
)

/** a tool the assistant may call, in the provider's own shape once [bodies] has run */
data class ToolSpec(val wireName: String, val title: String, val description: String, val schema: String)

/** one tool the model asked for */
data class ToolInvocation(val wireName: String, val arguments: String)

/** one turn of the conversation: what it said, and what it wants to call */
data class Turn(val text: String, val calls: List<ToolInvocation> = emptyList())

/** a model the provider lists, with whatever capabilities it publishes about it */
data class RemoteModel(
    val id: String,
    val context: Int? = null,
    val vision: Boolean? = null,
    val tools: Boolean? = null,
)

/**
 * What a connection test found: the round trip in milliseconds, or the reason it failed. [code] names
 * the four things the app itself can be missing, so the screen can say them in the reader's language;
 * an empty code means the message came from the provider and is shown as it arrived.
 */
data class ConnResult(val ok: Boolean, val millis: Long, val message: String, val code: String = "")

class AiClient {

    data class Message(val role: String, val text: String)

    /** the body arrived but is not the JSON the protocol promises (an HTML page, a plain sentence) */
    private fun parseObject(text: String, model: String): JSONObject =
        runCatching { JSONObject(text) }.getOrElse {
            throw ProviderError(0, "notjson", text.trim().take(2000), model)
        }

    private fun trim(u: String) = u.trim().trimEnd('/')


    /** the one provider that names its own formats instead of taking a model and a stream */
    internal fun isIntelligence(s: AiSettings) = s.provider == "intelligence"

    fun hasKey(s: AiSettings) = s.key.isNotBlank() || isLocal(s.baseUrl) || !provider(s.provider).needsKey

    fun isSecure(u: String) = u.trim().startsWith("https://", true) || isLocal(u)

    /** "400 Bad Request: ..." back into a refusal the screen can classify */
    fun asProviderError(message: String, model: String): ProviderError {
        val code = message.take(3).toIntOrNull() ?: 0
        val detail = message.substringAfter(' ', "").substringAfter(": ", "").ifBlank { message }
        return ProviderError(code, detail, message, model)
    }

    private fun readError(code: Int, message: String, body: String): String {
        val detail = try {
            val j = JSONObject(body)
            j.optJSONObject("error")?.optString("message").orEmpty()
                .ifBlank { j.optJSONArray("errors")?.optJSONObject(0)?.optString("message").orEmpty() }
                .ifBlank { j.optString("message") }
        } catch (e: Exception) {
            body.take(300)
        }
        return "$code $message" + if (detail.isNotBlank()) ": ${detail.take(300)}" else ""
    }

    /* ---------- the two request shapes ---------- */

    private fun anthropicHeaders(s: AiSettings) = mapOf(
        "x-api-key" to s.key.trim(),
        "anthropic-version" to "2023-06-01",
    )

    private fun openAiHeaders(s: AiSettings): Map<String, String> {
        val h = mutableMapOf<String, String>()
        if (provider(s.provider).kind == Kind.Azure) {
            if (s.key.isNotBlank()) h["api-key"] = s.key.trim()
        } else if (s.key.isNotBlank()) {
            h["authorization"] = "Bearer ${s.key.trim()}"
        }
        if (s.provider == "openrouter") {
            h["HTTP-Referer"] = "https://github.com/write2mustaf-cpu/m3e-canvas"
            h["X-Title"] = "Bannaa Studio"
        }
        return h
    }

    private fun toolsJson(s: AiSettings, tools: List<ToolSpec>): JSONArray? {
        if (tools.isEmpty()) return null
        val anthropic = provider(s.provider).kind == Kind.Anthropic
        return JSONArray().apply {
            tools.forEach { t ->
                val schema = runCatching { JSONObject(t.schema.ifBlank { "{}" }) }.getOrElse { JSONObject().put("type", "object") }
                put(
                    if (anthropic) JSONObject()
                        .put("name", t.wireName)
                        .put("description", t.description)
                        .put("input_schema", schema)
                    else JSONObject()
                        .put("type", "function")
                        .put("function", JSONObject()
                            .put("name", t.wireName)
                            .put("description", t.description)
                            .put("parameters", schema)),
                )
            }
        }
    }

    private fun bodies(s: AiSettings, system: String, messages: List<Message>, tools: List<ToolSpec> = emptyList()): String {
        val a = s.advanced
        if (isIntelligence(s)) {
            /* the shape the endpoint documents: an input format, an output format, and turns */
            return JSONObject().apply {
                put("input_format", "text")
                put("output_format", "website")
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "user").put("content", system))
                    messages.forEach { m ->
                        put(JSONObject().put("role", if (m.role == "assistant") "assistant" else "user").put("content", m.text))
                    }
                })
            }.toString()
        }
        return if (provider(s.provider).kind == Kind.Anthropic) {
            JSONObject().apply {
                put("model", s.model)
                put("max_tokens", a.maxTokens.coerceIn(1, 64_000))
                put("temperature", a.temperature.toDouble())
                put("system", system)
                toolsJson(s, tools)?.let { put("tools", it) }
                put("messages", JSONArray().apply {
                    messages.forEach { m ->
                        /* anthropic takes user and assistant turns only */
                        put(JSONObject().put("role", if (m.role == "assistant") "assistant" else "user").put("content", m.text))
                    }
                })
            }.toString()
        } else {
            JSONObject().apply {
                put("model", s.model)
                put("max_tokens", a.maxTokens.coerceIn(1, 64_000))
                put("temperature", a.temperature.toDouble())
                put("stream", a.stream)
                toolsJson(s, tools)?.let { put("tools", it) }
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", system))
                    messages.forEach { m -> put(JSONObject().put("role", m.role).put("content", m.text)) }
                })
            }.toString()
        }
    }

    internal fun endpoint(s: AiSettings): String {
        val base = trim(s.baseUrl)
        if (isIntelligence(s)) return if (base.endsWith("/generate")) base else "$base/generate"
        if (base.endsWith("/chat/completions") || base.endsWith("/v1/messages")) return base
        val tail = if (provider(s.provider).kind == Kind.Anthropic) "/v1/messages" else "/chat/completions"
        val url = "$base$tail"
        /* Azure answers a deployment through an api-version, and takes it in the query */
        if (provider(s.provider).kind != Kind.Azure || url.contains("api-version")) return url
        val version = s.apiVersion.ifBlank { "2024-10-21" }
        return if (url.contains('?')) "$url&api-version=$version" else "$url?api-version=$version"
    }

    /** the text out of a completed (non-streamed) answer */
    private fun answer(s: AiSettings, text: String): String =
        if (provider(s.provider).kind == Kind.Anthropic) {
            val j = parseObject(text, s.model)
            if (j.optString("stop_reason") == "refusal") throw IllegalStateException("refusal")
            val content = j.optJSONArray("content") ?: JSONArray()
            buildString {
                for (i in 0 until content.length()) {
                    val b = content.optJSONObject(i) ?: continue
                    if (b.optString("type") == "text") append(b.optString("text"))
                }
            }
        } else {
            parseObject(text, s.model).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content").orEmpty()
        }

    suspend fun complete(s: AiSettings, system: String, user: String, maxTokens: Int = 0): String = withContext(Dispatchers.IO) {
        val use = if (maxTokens > 0) s.copy(advanced = s.advanced.copy(maxTokens = maxTokens, stream = false)) else s.copy(advanced = s.advanced.copy(stream = false))
        chat(use, system, listOf(Message("user", user)))
    }

    /**
     * a chat turn: the whole conversation goes along, so the assistant keeps the thread. When the
     * person asked for streaming, each delta is handed to [onDelta] as it arrives.
     */
    suspend fun chat(
        s: AiSettings,
        system: String,
        messages: List<Message>,
        onDelta: ((String) -> Unit)? = null,
    ): String = withContext(Dispatchers.IO) {
        val plain = isIntelligence(s)
        if (!plain && s.model.isBlank()) throw IllegalStateException("model")
        if (!plain && !ModelCompat.isChatModel(s.model)) throw ProviderError(0, "agent", s.model, s.model)
        val base = trim(s.baseUrl)
        if (base.isBlank()) throw IllegalStateException("endpoint")
        if (!isSecure(base)) throw IllegalStateException("insecure")
        val headers = if (provider(s.provider).kind == Kind.Anthropic) anthropicHeaders(s) else openAiHeaders(s)
        val body = bodies(s, system, messages)
        try {
            /* no streaming on this endpoint, and its read window is the 300 seconds it documents */
            if (!plain && s.advanced.stream && onDelta != null) {
                stream(endpoint(s), body, headers, s.advanced.timeoutSeconds, s.provider, onDelta)
            } else {
                val window = if (plain) maxOf(s.advanced.timeoutSeconds, 300) else s.advanced.timeoutSeconds
                answer(s, post(endpoint(s), body, headers, window))
            }
        } catch (e: IllegalStateException) {
            throw asProviderError(e.message.orEmpty(), s.model)
        }
    }

    /** one round trip that may come back with tool calls instead of (or as well as) words */
    suspend fun chatTurn(
        s: AiSettings,
        system: String,
        messages: List<Message>,
        tools: List<ToolSpec>,
        onDelta: ((String) -> Unit)? = null,
    ): Turn = withContext(Dispatchers.IO) {
        try {
            turnOnce(s, system, messages, tools, onDelta)
        } catch (e: ProviderError) {
            val spare = s.advanced.fallbackModel.trim()
            if (spare.isBlank() || spare == s.model || !ModelCompat.isChatModel(spare)) throw e
            val modelBroke = e.code == 0 || ModelCompat.isModelRejection(e.code, e.body)
            val overloaded = e.code == 429 || e.code >= 500
            if (!modelBroke && !overloaded) throw e
            turnOnce(s.copy(model = spare), system, messages, tools, onDelta)
        }
    }

    /** one turn, with the retries the settings allow for the failures a second attempt can cure */
    private fun turnOnce(
        s: AiSettings,
        system: String,
        messages: List<Message>,
        tools: List<ToolSpec>,
        onDelta: ((String) -> Unit)? = null,
    ): Turn {
        if (s.model.isBlank()) throw IllegalStateException("model")
        if (!ModelCompat.isChatModel(s.model)) throw ProviderError(0, "agent", s.model, s.model)
        val base = trim(s.baseUrl)
        if (base.isBlank()) throw IllegalStateException("endpoint")
        if (!isSecure(base)) throw IllegalStateException("insecure")
        val headers = if (provider(s.provider).kind == Kind.Anthropic) anthropicHeaders(s) else openAiHeaders(s)
        val text = retrying(s.advanced.retries) {
            try {
                post(endpoint(s), bodies(s, system, messages, tools), headers, s.advanced.timeoutSeconds)
            } catch (e: IllegalStateException) {
                throw asProviderError(e.message.orEmpty(), s.model)
            }
        }
        val json = parseObject(text, s.model)
        return if (provider(s.provider).kind == Kind.Anthropic) {
            val content = json.optJSONArray("content") ?: JSONArray()
            val words = StringBuilder()
            val calls = mutableListOf<ToolInvocation>()
            for (i in 0 until content.length()) {
                val block = content.optJSONObject(i) ?: continue
                when (block.optString("type")) {
                    "text" -> words.append(block.optString("text"))
                    "tool_use" -> calls += ToolInvocation(block.optString("name"), block.optJSONObject("input")?.toString() ?: "{}")
                }
            }
            Turn(words.toString(), calls)
        } else {
            val message = json.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
            val calls = message?.optJSONArray("tool_calls")?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    val f = arr.optJSONObject(i)?.optJSONObject("function") ?: return@mapNotNull null
                    ToolInvocation(f.optString("name"), f.optString("arguments").ifBlank { "{}" })
                }
            }.orEmpty()
            Turn(message?.optString("content").orEmpty(), calls)
        }
    }

    /** a second attempt is worth making for a dropped socket, a rate limit, or a provider hiccup */
    private fun <T> retrying(times: Int, block: () -> T): T {
        var left = times.coerceIn(0, 5)
        var last: Exception? = null
        while (true) {
            try {
                return block()
            } catch (e: Exception) {
                val curable = e is java.io.IOException || (e is ProviderError && (e.code == 429 || e.code >= 500))
                if (!curable || left <= 0) throw e
                left--
                last = e
                Thread.sleep(500L * (times.coerceIn(0, 5) - left))
            }
        }
    }

    /* ---------- models ---------- */

    suspend fun models(s: AiSettings): List<RemoteModel> = withContext(Dispatchers.IO) {
        val base = trim(s.baseUrl)
        if (base.isBlank()) throw IllegalStateException("endpoint")
        val p = provider(s.provider)
        val (url, headers) = when (p.kind) {
            Kind.Anthropic -> "$base/v1/models?limit=100" to anthropicHeaders(s)
            Kind.Azure -> "$base/models?api-version=${s.apiVersion.ifBlank { "2024-10-21" }}" to
                (if (s.key.isBlank()) emptyMap() else mapOf("api-key" to s.key.trim()))
            Kind.Ollama -> "${base.removeSuffix("/v1")}/api/tags" to emptyMap()
            else -> "$base/models" to openAiHeaders(s)
        }
        val text = get(url, headers, s.advanced.timeoutSeconds)
        parseModels(text)
    }

    private fun parseModels(text: String): List<RemoteModel> {
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return emptyList()
        val arr = root.optJSONArray("data") ?: root.optJSONArray("models") ?: root.optJSONArray("deployments")
        if (arr == null) return emptyList()
        val out = mutableListOf<RemoteModel>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").ifBlank { o.optString("name") }.ifBlank { o.optString("model") }
            if (id.isBlank()) continue
            val ctx = listOf("context_length", "context_window", "max_context_length", "max_model_len", "input_token_limit")
                .firstNotNullOfOrNull { key -> o.optInt(key, 0).takeIf { it > 0 } }
            val mods = o.optJSONArray("capabilities") ?: o.optJSONArray("modalities")
            val vision = when {
                o.has("vision") -> o.optBoolean("vision")
                mods != null -> (0 until mods.length()).any {
                    mods.optString(it).contains("image", true) || mods.optString(it).contains("vision", true)
                }
                else -> null
            }
            val tools = when {
                o.has("tool_call") -> o.optBoolean("tool_call")
                o.has("tools") -> o.optBoolean("tools")
                mods != null -> (0 until mods.length()).any { mods.optString(it).contains("tool", true) }
                else -> null
            }
            out += RemoteModel(id, ctx, vision, tools)
        }
        return out.sortedBy { it.id.lowercase() }
    }

    /* ---------- the connection test ---------- */

    /** one short round trip, timed, with the provider's own error text when it fails */
    suspend fun test(s: AiSettings): ConnResult = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        missing(s)?.let { (code, note) -> return@withContext ConnResult(false, 0, note, code) }
        if (isIntelligence(s)) {
            return@withContext try {
                val health = trim(s.baseUrl) + "/health"
                val body = get(health, mapOf("Authorization" to "Bearer " + s.key), 30)
                ConnResult(true, System.currentTimeMillis() - started, body.trim().take(120).ifBlank { "ok" })
            } catch (e: Exception) {
                ConnResult(false, System.currentTimeMillis() - started, e.message ?: e::class.java.simpleName)
            }
        }
        try {
            val reply = chat(
                s.copy(advanced = s.advanced.copy(stream = false, maxTokens = 16)),
                "You are a test.",
                listOf(Message("user", "Reply with the single word: ok")),
            )
            ConnResult(true, System.currentTimeMillis() - started, reply.trim().take(80))
        } catch (e: Exception) {
            val raw = e.message ?: e::class.java.simpleName
            val spoke = raw.firstOrNull()?.isDigit() == true   // "401: ..." means the server answered
            val code = when {
                raw in setOf("model", "endpoint", "insecure") -> raw
                !spoke && isLoopback(s.baseUrl) -> "lan"
                else -> ""
            }
            ConnResult(false, System.currentTimeMillis() - started, raw, code)
        }
    }

    /** what is missing before a call can even be made: a code and a plain sentence for the log */
    private fun missing(s: AiSettings): Pair<String, String>? = when {
        !hasKey(s) -> "key" to "no key"
        s.model.isBlank() && !isIntelligence(s) -> "model" to "model"
        s.baseUrl.isBlank() -> "endpoint" to "endpoint"
        !isSecure(s.baseUrl) -> "insecure" to "insecure"
        else -> null
    }

    /* ---------- transport ---------- */

    private fun post(url: String, body: String, headers: Map<String, String>, timeoutSeconds: Int): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 20_000
            conn.readTimeout = timeoutSeconds.coerceIn(5, 600) * 1000
            conn.doOutput = true
            conn.setRequestProperty("content-type", "application/json")
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            conn.outputStream.use { it.write(body.toByteArray()) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let { reader -> BufferedReader(InputStreamReader(reader)).use { it.readText() } } ?: ""
            if (code !in 200..299) throw IllegalStateException(readError(code, conn.responseMessage ?: "", text))
            return text
        } finally {
            conn.disconnect()
        }
    }

    private fun get(url: String, headers: Map<String, String>, timeoutSeconds: Int): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "GET"
            conn.connectTimeout = 20_000
            conn.readTimeout = timeoutSeconds.coerceIn(5, 600) * 1000
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let { reader -> BufferedReader(InputStreamReader(reader)).use { it.readText() } } ?: ""
            if (code !in 200..299) throw IllegalStateException(readError(code, conn.responseMessage ?: "", text))
            return text
        } finally {
            conn.disconnect()
        }
    }

    /** server-sent events: `data: {...}` lines until `[DONE]`, each carrying one piece of the answer */
    private fun stream(
        url: String,
        body: String,
        headers: Map<String, String>,
        timeoutSeconds: Int,
        providerKey: String,
        onDelta: (String) -> Unit,
    ): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 20_000
            conn.readTimeout = timeoutSeconds.coerceIn(5, 600) * 1000
            conn.doOutput = true
            conn.setRequestProperty("content-type", "application/json")
            conn.setRequestProperty("accept", "text/event-stream")
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            conn.outputStream.use { it.write(body.toByteArray()) }
            val code = conn.responseCode
            if (code !in 200..299) {
                val err = conn.errorStream?.let { reader -> BufferedReader(InputStreamReader(reader)).use { it.readText() } }.orEmpty()
                throw IllegalStateException(readError(code, conn.responseMessage ?: "", err))
            }
            val anthropic = provider(providerKey).kind == Kind.Anthropic
            val sb = StringBuilder()
            BufferedReader(InputStreamReader(conn.inputStream)).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    /* a stream may carry comments and keep-alives ("data: : OPENROUTER PROCESSING"),
                       and those are not JSON: anything that is not an object is passed over */
                    if (!line.startsWith("data:")) continue
                    val payload = line.removePrefix("data:").trim()
                    if (payload.isEmpty()) continue
                    if (payload.equals("[DONE]", true)) break
                    if (!payload.startsWith("{")) continue
                    val obj = runCatching { JSONObject(payload) }.getOrNull() ?: continue
                    obj.optJSONObject("error")?.let { e ->
                        val said = e.optString("message").ifBlank { e.toString() }
                        throw IllegalStateException(said)
                    }
                    val piece = if (anthropic) {
                        if (obj.optString("type") == "content_block_delta") obj.optJSONObject("delta")?.optString("text").orEmpty() else ""
                    } else {
                        obj.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("delta")?.optString("content").orEmpty()
                    }
                    if (piece.isNotEmpty()) {
                        sb.append(piece)
                        onDelta(piece)
                    }
                }
            }
            return sb.toString()
        } finally {
            conn.disconnect()
        }
    }

    /** a design the model wrote: the document between the first { and the last } */
    fun parseDoc(text: String): Doc? {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        val doc = try {
            DocJson.decodeFromString(Doc.serializer(), text.substring(start, end + 1))
        } catch (e: Exception) {
            return null
        }
        /* a document with screens but no parts is a half-written answer, not a design: applying it
           used to empty the project while the card said it was ready */
        if (doc.frames.isEmpty()) return null
        if (doc.groups.none { it.items.isNotEmpty() }) return null
        return doc
    }

    companion object {
    /** the host part of an address, without scheme, port or path */
    fun hostOf(u: String): String {
        val t = u.trim()
        val afterScheme = t.substringAfter("://", t)
        val hostPort = afterScheme.substringBefore('/')
        if (hostPort.startsWith("[")) return hostPort.substringBefore(']').removePrefix("[").lowercase()
        return hostPort.substringBefore(':').lowercase()
    }

    /**
     * A server on the same machine or the same network. Plain http is tolerated there and nowhere
     * else: the phone's own loopback, the emulator's host alias, and the private ranges a Wi-Fi
     * network hands out — the addresses LM Studio and Ollama actually listen on.
     */
    fun isLocal(u: String): Boolean {
        val host = hostOf(u)
        if (host.isEmpty()) return false
        if (host == "localhost" || host == "::1" || host.endsWith(".local")) return true
        val parts = host.split('.')
        if (parts.size == 4 && parts.all { it.toIntOrNull() != null }) {
            val a = parts[0].toInt()
            val b = parts[1].toInt()
            return when {
                a == 127 -> true
                a == 10 -> true
                a == 192 && b == 168 -> true
                a == 172 && b in 16..31 -> true
                a == 169 && b == 254 -> true
                else -> false
            }
        }
        return false
    }

    /** a phone's "localhost" is the phone: the computer is somewhere else on the Wi-Fi */
    fun isLoopback(u: String): Boolean {
        val host = hostOf(u)
        return host == "localhost" || host == "::1" || host == "127.0.0.1" || host.startsWith("127.")
    }
        val PROVIDERS = listOf(
            Provider("openai", "OpenAI", "https://api.openai.com/v1", "gpt-4.1", "https://platform.openai.com/api-keys"),
            Provider("claude", "Anthropic Claude", "https://api.anthropic.com", "claude-sonnet-4-5", "https://console.anthropic.com/settings/keys", Kind.Anthropic),
            Provider("gemini", "Google Gemini", "https://generativelanguage.googleapis.com/v1beta/openai", "gemini-2.5-flash", "https://aistudio.google.com/apikey"),
            Provider("deepseek", "DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat", "https://platform.deepseek.com/api_keys"),
            Provider("xai", "xAI", "https://api.x.ai/v1", "grok-4", "https://console.x.ai"),
            Provider("mistral", "Mistral", "https://api.mistral.ai/v1", "mistral-large-latest", "https://console.mistral.ai/api-keys"),
            Provider("groq", "Groq", "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile", "https://console.groq.com/keys"),
            Provider("openrouter", "OpenRouter", "https://openrouter.ai/api/v1", "openrouter/auto", "https://openrouter.ai/settings/keys"),
            Provider("together", "Together", "https://api.together.xyz/v1", "meta-llama/Llama-3.3-70B-Instruct-Turbo", "https://api.together.ai/settings/api-keys"),
            Provider("fireworks", "Fireworks", "https://api.fireworks.ai/inference/v1", "accounts/fireworks/models/llama-v3p3-70b-instruct", "https://fireworks.ai/account/api-keys"),
            Provider("cohere", "Cohere", "https://api.cohere.ai/compatibility/v1", "command-a-03-2025", "https://dashboard.cohere.com/api-keys"),
            Provider("perplexity", "Perplexity", "https://api.perplexity.ai", "sonar", "https://www.perplexity.ai/settings/api"),
            Provider("qwen", "Qwen", "https://dashscope-intl.aliyuncs.com/compatible-mode/v1", "qwen3-max", "https://bailian.console.aliyun.com/"),
            Provider("moonshot", "Moonshot (Kimi)", "https://api.moonshot.ai/v1", "kimi-k2-0905-preview", "https://platform.moonshot.ai/console/api-keys"),
            Provider("zhipu", "Zhipu (GLM)", "https://open.bigmodel.cn/api/paas/v4", "glm-4.6", "https://open.bigmodel.cn/usercenter/proj-mgmt/apikeys"),
            Provider("nvidia", "NVIDIA NIM", "https://integrate.api.nvidia.com/v1", "meta/llama-3.3-70b-instruct", "https://build.nvidia.com/settings/api-keys"),
            Provider("azure", "Azure OpenAI", "https://YOUR-RESOURCE.openai.azure.com/openai/v1", "", "https://portal.azure.com", Kind.Azure),
            Provider("ollama", "Ollama", "http://localhost:11434/v1", "llama3.2", "https://ollama.com/download", Kind.Ollama, needsKey = false),
            Provider("lmstudio", "LM Studio", "http://localhost:1234/v1", "local-model", "https://lmstudio.ai", Kind.Ollama, needsKey = false),
            Provider(
                "openhands", "OpenHands Cloud", "https://llm-proxy.app.all-hands.dev/v1", "claude-sonnet-4-5",
                "https://app.all-hands.dev/settings/api-keys", kind = Kind.OpenAI,
            ),
            Provider(
                "intelligence", "Intelligence", "https://api.arcada.dev/api/v1", "",
                "https://router.intelligence.ai/docs/reference",
            ),
            Provider("custom", "Custom", "https://", "", "", Kind.OpenAI, needsKey = false),
        )

        fun provider(key: String) = PROVIDERS.firstOrNull { it.key == key } ?: PROVIDERS[0]
    }
}

enum class Kind { OpenAI, Anthropic, Azure, Ollama }

data class Provider(
    val key: String,
    val label: String,
    val baseUrl: String,
    val model: String,
    val keysUrl: String,
    val kind: Kind = Kind.OpenAI,
    /** local runtimes take no key at all */
    val needsKey: Boolean = true,
)
