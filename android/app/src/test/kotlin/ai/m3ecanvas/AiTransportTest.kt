package ai.m3ecanvas

import ai.m3ecanvas.data.AiClient
import ai.m3ecanvas.data.AiSettings
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

/**
 * The assistant's transport, exercised against a real socket on localhost: the request the app sends,
 * the answer it reads back, and the provider's own words when the provider says no. Only the provider
 * is stood in for; the client, the JSON, the headers and the error reading are the app's own code.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AiTransportTest {

    private lateinit var server: ServerSocket
    private var port = 0

    @Volatile private var replyBody = ""
    @Volatile private var replyCode = 200
    @Volatile private var replyReason = "OK"

    /** what the last request carried, so the test can read the body the app really sent */
    @Volatile private var lastPath = ""
    @Volatile private var lastBody = ""
    @Volatile private var lastAuth = ""

    @Before
    fun start() {
        server = ServerSocket(0, 4, InetAddress.getByName("127.0.0.1"))
        port = server.localPort
        thread(isDaemon = true) {
            while (!server.isClosed) {
                val socket = runCatching { server.accept() }.getOrNull() ?: break
                runCatching { serve(socket) }
                runCatching { socket.close() }
            }
        }
    }

    @After
    fun stop() {
        runCatching { server.close() }
    }

    private fun serve(socket: Socket) {
        val input = BufferedReader(InputStreamReader(socket.getInputStream()))
        val requestLine = input.readLine().orEmpty()
        lastPath = requestLine.split(" ").getOrNull(1).orEmpty()
        var length = 0
        var auth = ""
        while (true) {
            val line = input.readLine() ?: break
            if (line.isEmpty()) break
            val lower = line.lowercase()
            if (lower.startsWith("content-length:")) length = line.substringAfter(":").trim().toIntOrNull() ?: 0
            if (lower.startsWith("authorization:")) auth = line.substringAfter(":").trim()
        }
        val body = CharArray(length)
        var read = 0
        while (read < length) {
            val n = input.read(body, read, length - read)
            if (n <= 0) break
            read += n
        }
        lastBody = String(body, 0, read)
        lastAuth = auth

        val bytes = replyBody.toByteArray()
        val head = "HTTP/1.1 $replyCode $replyReason\r\n" +
            "content-type: application/json\r\n" +
            "content-length: ${bytes.size}\r\n" +
            "connection: close\r\n\r\n"
        socket.getOutputStream().apply {
            write(head.toByteArray())
            write(bytes)
            flush()
        }
    }

    private fun answersOk() {
        replyCode = 200
        replyReason = "OK"
        replyBody = JSONObject()
            .put("choices", org.json.JSONArray().put(JSONObject().put("message", JSONObject().put("content", "ok"))))
            .toString()
    }

    private fun refusesTheKey() {
        replyCode = 401
        replyReason = "Unauthorized"
        replyBody = JSONObject().put("error", JSONObject().put("message", "Incorrect API key provided")).toString()
    }

    private fun settings(base: String = "http://127.0.0.1:$port/v1") = AiSettings(
        provider = "openai",
        baseUrl = base,
        model = "test-model",
        key = "sk-test",
    )

    @Test
    fun theTestButtonGetsAnAnswerAndTimesIt() = runBlocking {
        answersOk()
        val r = AiClient().test(settings())
        assertTrue("the test should pass: ${r.message}", r.ok)
        assertTrue("it should echo the answer, got '${r.message}'", r.message.contains("ok"))
        assertEquals("/v1/chat/completions", lastPath)
        assertTrue("the key must travel as a bearer token", lastAuth.startsWith("Bearer sk-test"))
        val sent = JSONObject(lastBody)
        assertEquals("test-model", sent.getString("model"))
        assertFalse("a test never streams", sent.getBoolean("stream"))
    }

    @Test
    fun theProvidersOwnWordsComeBackWhenItRefuses() = runBlocking {
        refusesTheKey()
        val r = AiClient().test(settings())
        assertFalse(r.ok)
        assertTrue("the status must be named: ${r.message}", r.message.contains("401"))
        assertTrue("the provider's reason must survive: ${r.message}", r.message.contains("Incorrect API key"))
        assertEquals("", r.code)
    }

    @Test
    fun whatTheAppIsMissingIsNamedInsteadOfGuessed() = runBlocking {
        answersOk()
        val client = AiClient()
        /* localhost is allowed without a key, so the key check needs a remote endpoint */
        assertEquals("key", client.test(settings("https://api.example.com/v1").copy(key = "")).code)
        assertEquals("model", client.test(settings().copy(model = "")).code)
        assertEquals("endpoint", client.test(settings().copy(baseUrl = "")).code)
        assertEquals("insecure", client.test(settings("http://api.example.com/v1")).code)
    }

    @Test
    fun aChatTurnReadsTheAnswerAndSendsTheWholeThread() = runBlocking {
        answersOk()
        val client = AiClient()
        val text = client.chat(settings(), "be brief", listOf(AiClient.Message("user", "hi")))
        assertEquals("ok", text.trim())
        val messages = JSONObject(lastBody).getJSONArray("messages")
        assertEquals("system", messages.getJSONObject(0).getString("role"))
        assertEquals("hi", messages.getJSONObject(1).getString("content"))
    }
}
