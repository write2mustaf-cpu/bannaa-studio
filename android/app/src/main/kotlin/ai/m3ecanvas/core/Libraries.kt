package ai.m3ecanvas.core

/**
 * A third-party library a design can ask for.
 *
 * The studio builds two different things from one design, and they are not equally able to carry a
 * library. An exported Gradle project can: the dependency goes in `build.gradle.kts`, the plugin in
 * `plugins`, the permission and the meta-data in the manifest, and Android Studio compiles it.
 * The APK the phone assembles itself cannot: there is no compiler on the device, only a pre-built
 * runtime dex, so a library's own code and resources can never be merged into it. [inApp] says which
 * of the two is true, and the build log repeats it, because a switch that quietly does nothing is
 * worse than no switch.
 */
data class LibrarySpec(
    val id: String,
    val name: String,
    val adds: String,
    val plugins: List<String> = emptyList(),
    val dependencies: List<String> = emptyList(),
    val permissions: List<String> = emptyList(),
    val metaData: List<String> = emptyList(),
    val assetFile: String? = null,
    val inApp: Boolean = false,
)

object Libraries {
    const val FIREBASE = "firebase"
    const val SUPABASE = "supabase"
    const val ADMOB = "admob"
    const val UNITY = "unity"
    const val MAPS = "maps"

    val ALL = listOf(
        LibrarySpec(
            id = FIREBASE, name = "Firebase",
            adds = "Analytics, crash reports and remote config. Needs your google-services.json.",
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
            id = SUPABASE, name = "Supabase",
            adds = "A REST database and auth over HTTPS. No SDK needed, so this one also works in the app the phone builds.",
            dependencies = listOf("implementation(\"io.supabase-kt:supabase-kt:3.1.3\")"),
            permissions = listOf("android.permission.INTERNET"),
            inApp = true,
        ),
        LibrarySpec(
            id = ADMOB, name = "AdMob",
            adds = "Banner and interstitial ads. Needs your app id in the manifest.",
            dependencies = listOf("implementation(\"com.google.android.gms:play-services-ads:24.2.0\")"),
            permissions = listOf("android.permission.INTERNET", "com.google.android.gms.permission.AD_ID"),
            metaData = listOf(
                "<meta-data android:name=\"com.google.android.gms.ads.APPLICATION_ID\" android:value=\"ca-app-pub-0000000000000000\" />",
            ),
        ),
        LibrarySpec(
            id = UNITY, name = "Unity Ads",
            adds = "Unity's ad network. Needs the game id from your Unity dashboard.",
            dependencies = listOf("implementation(\"com.unity3d.ads:unity-ads:4.12.0\")"),
            permissions = listOf("android.permission.INTERNET"),
        ),
        LibrarySpec(
            id = MAPS, name = "Google Maps",
            adds = "A map view. Needs your API key in the manifest.",
            dependencies = listOf("implementation(\"com.google.maps.android:play-services-maps:19.0.0\")"),
            permissions = listOf(
                "android.permission.INTERNET",
                "android.permission.ACCESS_FINE_LOCATION",
                "android.permission.ACCESS_COARSE_LOCATION",
            ),
            metaData = listOf(
                "<meta-data android:name=\"com.google.android.gms.version\" android:value=\"1\" />",
                "<meta-data android:name=\"com.google.android.maps.API_KEY\" android:value=\"YOUR_KEY_HERE\" />",
            ),
        ),
    )

    fun of(id: String): LibrarySpec? = ALL.firstOrNull { it.id == id }

    /** the libraries a design asked for, in catalog order, with unknown ids dropped */
    fun chosen(ids: List<String>): List<LibrarySpec> = ALL.filter { it.id in ids }

    /** what the phone's own assembler can really do with this list, line by line */
    fun inAppNote(spec: LibrarySpec): String = if (spec.inApp) {
        "${spec.name}: included in the APK through its REST API."
    } else {
        "${spec.name}: configured for the exported project; the APK built on this phone does not include the SDK."
    }
}
