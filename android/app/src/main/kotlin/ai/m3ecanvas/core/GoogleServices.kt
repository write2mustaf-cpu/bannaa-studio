package ai.m3ecanvas.core

import org.json.JSONObject

/**
 * The file Firebase hands out is the only thing that makes Firebase work, and the one mistake people
 * make is downloading it for a different application id. So it is opened here, before it is saved,
 * and the answer is an Arabic sentence — not a failure six hours later inside a release build.
 */
object GoogleServices {

    /** Firebase writes `client` as an array of clients; older files use one object. Both are read. */
    fun packageNameOf(json: String): String? = runCatching {
        val root = JSONObject(json)
        val client = root.optJSONArray("client")?.optJSONObject(0) ?: root.optJSONObject("client")
        client?.getJSONObject("client_info")?.getJSONObject("android_client_info")?.getString("package_name")
    }.getOrNull()

    fun check(json: String, expected: String): String? {
        val trimmed = json.trim()
        if (trimmed.isEmpty()) return "الملف فارغ"
        if (!trimmed.startsWith("{")) return "هذا ليس ملف JSON: انسخ الملف كما نزّلته من Firebase"
        val parsed = runCatching { JSONObject(trimmed) }.getOrNull()
            ?: return "الملف ليس JSON صالحاً: نزّله مرة أخرى من لوحة Firebase"
        val inFile = packageNameOf(trimmed)
            ?: return "الملف لا يحتوي package_name: تأكد أنه google-services.json لا ملفاً آخر"
        if (expected.isNotBlank() && inFile != expected) {
            return "اسم الحزمة في الملف ($inFile) لا يطابق حزمة التطبيق ($expected). نزّل الملف للتطبيق الصحيح"
        }
        if (parsed.optJSONObject("project_info") == null) return "الملف ناقص: لا يحتوي project_info"
        return null
    }

    /** what the exported project needs: the file at its root, unchanged */
    fun assetName(): String = "google-services.json"
}
