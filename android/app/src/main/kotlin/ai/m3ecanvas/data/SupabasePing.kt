package ai.m3ecanvas.data

import java.net.HttpURLConnection
import java.net.URL

/** one real request: does this URL answer with this key? Nothing is stored, nothing is guessed. */
object SupabasePing {

    fun test(url: String, anonKey: String): String {
        val endpoint = url.trimEnd('/') + "/rest/v1/"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("apikey", anonKey)
            setRequestProperty("Authorization", "Bearer $anonKey")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = connection.responseCode
            when {
                code in 200..299 -> "الاتصال ناجح: الخادم رد بـ $code"
                code == 401 || code == 403 -> "الخادم رد بـ $code: المفتاح العام غير مقبول"
                code == 404 -> "الخادم رد بـ 404: الرابط صحيح لكن لا توجد قاعدة rest/v1"
                else -> "الخادم رد بـ $code"
            }
        } catch (t: Throwable) {
            "لم يصل الطلب: ${t.message ?: "لا شبكة"}"
        } finally {
            runCatching { connection.disconnect() }
        }
    }
}
