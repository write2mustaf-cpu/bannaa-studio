package ai.m3ecanvas.core

/**
 * A library a design asked for, in one shape.
 *
 * Two things reach this file. The Libraries screen writes a plain Maven coordinate
 * (`group:artifact:version`), which needs nothing but a dependency line. A design saved before that
 * screen existed carries a short id (`firebase`, `admob`, …), which still resolves to the same row it
 * always did, so nobody's earlier choices are lost. Everything else — the exported project and
 * the build log — reads only [resolve].
 */
data class LibrarySpec(
    val id: String,
    val name: String,
    val group: String,
    val artifact: String,
    val version: String,
    val category: String = "other",
    val adds: String = "",
    val plugins: List<String> = emptyList(),
    val dependencies: List<String> = emptyList(),
    val permissions: List<String> = emptyList(),
    val metaData: List<String> = emptyList(),
    val assetFile: String? = null,
    val inApp: Boolean = false,
) {
    val coordinate: String get() = "$group:$artifact:$version"
}

object Libraries {
    const val FIREBASE = "firebase"
    const val SUPABASE = "supabase"
    const val ADMOB = "admob"
    const val UNITY = "unity"
    const val MAPS = "maps"

    /** the five rows an older design may still name; the coordinates are the current ones */
    val LEGACY = listOf(
        LibrarySpec(
            id = FIREBASE, name = "Firebase", group = "com.google.firebase", artifact = "firebase-analytics",
            version = "22.1.2", category = "analytics",
            adds = "التحليلات وتقارير الأعطال. يحتاج google-services.json.",
            plugins = listOf("id(\"com.google.gms.google-services\")"),
            dependencies = listOf(
                "implementation(platform(\"com.google.firebase:firebase-bom:33.7.0\"))",
                "implementation(\"com.google.firebase:firebase-analytics\")",
                "implementation(\"com.google.firebase:firebase-crashlytics\")",
            ),
            permissions = listOf("android.permission.INTERNET"),
            assetFile = "google-services.json",
        ),
        LibrarySpec(
            id = SUPABASE, name = "Supabase", group = "io.github.jan-tennert.supabase", artifact = "postgrest-kt",
            version = "3.1.3", category = "database",
            adds = "قاعدة بيانات ومصادقة عبر HTTPS. يعمل أيضاً داخل التطبيق الذي يبنيه الهاتف.",
            dependencies = listOf("implementation(\"io.github.jan-tennert.supabase:postgrest-kt:3.1.3\")"),
            permissions = listOf("android.permission.INTERNET"),
            inApp = true,
        ),
        LibrarySpec(
            id = ADMOB, name = "AdMob", group = "com.google.android.gms", artifact = "play-services-ads",
            version = "24.2.0", category = "ads",
            adds = "إعلانات بانر وبينية. يحتاج معرّف التطبيق في البيان.",
            dependencies = listOf("implementation(\"com.google.android.gms:play-services-ads:24.2.0\")"),
            permissions = listOf("android.permission.INTERNET", "com.google.android.gms.permission.AD_ID"),
            metaData = listOf(
                "<meta-data android:name=\"com.google.android.gms.ads.APPLICATION_ID\" android:value=\"ca-app-pub-0000000000000000\" />",
            ),
        ),
        LibrarySpec(
            id = UNITY, name = "Unity Ads", group = "com.unity3d.ads", artifact = "unity-ads",
            version = "4.12.0", category = "ads",
            adds = "شبكة إعلانات يونتي. يحتاج معرّف اللعبة.",
            dependencies = listOf("implementation(\"com.unity3d.ads:unity-ads:4.12.0\")"),
            permissions = listOf("android.permission.INTERNET"),
        ),
        LibrarySpec(
            id = MAPS, name = "Google Maps", group = "com.google.android.gms", artifact = "play-services-maps",
            version = "19.0.0", category = "maps",
            adds = "خريطة. يحتاج مفتاح API في البيان.",
            dependencies = listOf("implementation(\"com.google.android.gms:play-services-maps:19.0.0\")"),
            permissions = listOf(
                "android.permission.INTERNET",
                "android.permission.ACCESS_FINE_LOCATION",
                "android.permission.ACCESS_COARSE_LOCATION",
            ),
            metaData = listOf(
                "<meta-data android:name=\"com.google.android.gms.version\" android:value=\"1\" />",
                "<meta-data android:name=\"com.google.maps.API_KEY\" android:value=\"YOUR_KEY_HERE\" />",
            ),
        ),
    )

    /** a coordinate is `group:artifact:version`; anything else is one of the old short ids */
    fun resolve(entry: String): LibrarySpec? {
        LEGACY.firstOrNull { it.id == entry }?.let { return it }
        val parts = entry.split(":")
        if (parts.size != 3 || parts.any { it.isBlank() }) return null
        return LibrarySpec(
            id = "${parts[0]}:${parts[1]}",
            name = parts[1],
            group = parts[0],
            artifact = parts[1],
            version = parts[2],
            dependencies = listOf("implementation(\"$entry\")"),
        )
    }

    fun chosen(ids: List<String>): List<LibrarySpec> = ids.mapNotNull { resolve(it) }.distinctBy { it.id }

    fun of(id: String): LibrarySpec? = LEGACY.firstOrNull { it.id == id }

    fun inAppNote(spec: LibrarySpec): String = if (spec.inApp) {
        "${spec.name}: included in the APK through its REST API."
    } else {
        "${spec.name}: configured for the exported project; the APK built on this phone does not include the SDK."
    }
}
