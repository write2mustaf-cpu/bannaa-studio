package ai.m3ecanvas.build

import ai.m3ecanvas.core.Action
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.Libraries
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Palette
import ai.m3ecanvas.core.Theme
import ai.m3ecanvas.core.estimatedWidths
import ai.m3ecanvas.core.frameOfGroup
import ai.m3ecanvas.core.frameSizeOf
import ai.m3ecanvas.core.layoutOf
import ai.m3ecanvas.core.paletteOf
import ai.m3ecanvas.core.spec
import ai.m3ecanvas.core.variantColors
import java.io.File

/**
 * Writes the design out as a buildable Kotlin project: a manifest, the Gradle files, the design as
 * data, and one Activity that draws each screen with Material 3 and moves between them on the taps
 * the design carries. The output is the source half of an in-app build, and it is also what the app
 * shares when a device has no toolchain of its own.
 */
object DesignSourceGen {

    fun generate(root: File, doc: Doc, variant: String): File {
        val app = File(root, "app/src/main").apply { mkdirs() }
        val pkgDir = File(app, "kotlin/ai/m3ecanvas/design").apply { mkdirs() }
        val resValues = File(app, "res/values").apply { mkdirs() }
        val assets = File(app, "assets").apply { mkdirs() }

        val palette = paletteOf(doc.paletteKey, doc.customPalette, doc.themeOrDefault)
        val theme = doc.themeOrDefault
        val widths = estimatedWidths(doc.groups, theme.emphasized)
        val safeName = doc.title.trim().ifBlank { "design" }
        val applicationId = "ai.m3ecanvas.design." + slug(safeName)
        val libs = Libraries.chosen(doc.libraries)

        File(root, "settings.gradle.kts").writeText(
            """
            pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
            dependencyResolutionManagement { repositories { google(); mavenCentral() } }
            rootProject.name = "${safeName.replace("\"", "")}"
            include(":app")
            """.trimIndent(),
        )
        File(root, "build.gradle.kts").writeText(
            """
            plugins {
                id("com.android.application") version "8.13.2" apply false
                id("org.jetbrains.kotlin.android") version "2.2.21" apply false
                id("org.jetbrains.kotlin.plugin.compose") version "2.2.21" apply false
            }
            """.trimIndent(),
        )
        File(root, "gradle.properties").writeText(
            "org.gradle.jvmargs=-Xmx2048m\nandroid.useAndroidX=true\nkotlin.code.style=official\n" +
                "android.enableR8.fullMode=true\n",
        )
        File(root, "app/build.gradle.kts").writeText(
            """
            plugins {
                id("com.android.application")
                id("org.jetbrains.kotlin.android")
                id("org.jetbrains.kotlin.plugin.compose")
            ${libs.joinToString("") { it.plugins.joinToString("") { p -> "\n    $p" }}
                .takeIf { it.isNotBlank() } ?: ""}
            }

            android {
                namespace = "$applicationId"
                compileSdk = 36

                defaultConfig {
                    applicationId = "$applicationId"
                    minSdk = 29
                    targetSdk = 36
                    versionCode = 1
                    versionName = "1.0"
                }

                buildTypes {
                    release {
                        isMinifyEnabled = ${if (variant == "release") "true" else "false"}
                        isShrinkResources = ${if (variant == "release") "true" else "false"}
                        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
                        signingConfig = signingConfigs.getByName("debug")
                    }
                }

                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }
                kotlinOptions { jvmTarget = "17" }
                buildFeatures { compose = true }
            }

            dependencies {
                val composeBom = platform("androidx.compose:compose-bom:2025.09.00")
                implementation(composeBom)
                implementation("androidx.core:core-ktx:1.17.0")
                implementation("androidx.activity:activity-compose:1.12.0")
                implementation("androidx.compose.ui:ui")
                implementation("androidx.compose.foundation:foundation")
                implementation("androidx.compose.material3:material3:1.4.0")
                implementation("androidx.compose.material:material-icons-extended")
            ${libs.joinToString("") { it.dependencies.joinToString("") { d -> "\n    $d" }}
                .takeIf { it.isNotBlank() } ?: ""}
            }
            """.trimIndent(),
        )
        File(File(root, "app").apply { mkdirs() }, "proguard-rules.pro").writeText(
            """
            # Bannaa Studio writes these rules. R8 full mode renames everything it can; these are the
            # names that must survive because something reaches them by string.
            -keepattributes *Annotation*, InnerClasses, Signature, RuntimeVisibleAnnotations
            -keepclassmembers class ${applicationId}.design.** { *; }
            -keep class ${applicationId}.MainActivity { *; }
            -keepnames class ${applicationId}.design.** { *; }
            # kotlinx.serialization reads the design through generated serializers
            -keepclassmembers @kotlinx.serialization.Serializable class ** { *** Companion; }
            -dontwarn org.jetbrains.annotations.**
            """.trimIndent(),
        )
        File(app, "AndroidManifest.xml").writeText(
            """
            <?xml version="1.0" encoding="utf-8"?>
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
            ${libs.flatMap { it.permissions }.distinct().joinToString("") { p -> "\n    <uses-permission android:name=\"$p\" />" }}
                <application
                    android:allowBackup="true"
                    android:label="@string/app_name"
                    android:supportsRtl="true"
                    android:theme="@android:style/Theme.Material.Light.NoActionBar">
                    <activity
                        android:name=".MainActivity"
                        android:exported="true"
                        android:configChanges="orientation|screenSize|screenLayout|keyboardHidden|uiMode"
                        android:windowSoftInputMode="adjustResize">
                        <intent-filter>
                            <action android:name="android.intent.action.MAIN" />
                            <category android:name="android.intent.category.LAUNCHER" />
                        </intent-filter>
                    </activity>
            ${libs.flatMap { it.metaData }.joinToString("") { m -> "\n        $m" }}
                </application>
            </manifest>
            """.trimIndent(),
        )
        File(resValues, "strings.xml").writeText(
            """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <string name="app_name">${safeName.replace("&", "&amp;").replace("<", "&lt;")}</string>
            </resources>
            """.trimIndent(),
        )
        File(resValues, "colors.xml").writeText(
            """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <color name="m3e_primary">${palette.primary}</color>
                <color name="m3e_surface">${palette.surface}</color>
            </resources>
            """.trimIndent(),
        )
        File(assets, "design.json").writeText(DocJson.encodeToString(Doc.serializer(), doc))

        File(pkgDir, "DesignData.kt").writeText(dataFile(doc, palette, theme, widths))
        File(pkgDir, "DesignTheme.kt").writeText(themeFile(palette, theme))
        File(pkgDir, "MainActivity.kt").writeText(activityFile(doc))
        File(root, "DESIGN.md").writeText(
            """
            # ${safeName}

            Generated by Bannaa Studio from a ${doc.frames.size}-screen design.

            * palette: ${palette.label} (primary ${palette.primary})
            * shape: ${theme.shape.name.lowercase()}, type: ${theme.font.name.lowercase()}, motion: ${theme.motion.name.lowercase()}
            * screens: ${doc.frames.joinToString(", ") { it.name }}

            Build with `./gradlew assembleDebug` on a machine with the Android SDK, or from inside
            Bannaa Studio on a device that has the bundled toolchain.

            ${if (libs.isEmpty()) "" else libs.joinToString("\n") { l ->
                "* ${l.name} — ${l.adds}" + (l.assetFile?.let { " Put $it in app/." } ?: "")
            } + "\n"}
            A release build shrinks with R8 in full mode and reads `app/proguard-rules.pro`. After
            `./gradlew assembleRelease` the name mapping lands in
            `app/build/outputs/mapping/release/mapping.txt` — keep it beside the APK, it is the only
            way to read a crash report from a shrunk build.
            """.trimIndent(),
        )
        return root
    }

    private fun slug(name: String): String =
        name.lowercase().replace(Regex("[^a-z0-9]+"), ".").trim('.').ifBlank { "canvas" }

    private fun dataFile(doc: Doc, palette: Palette, theme: Theme, widths: Map<String, Int>): String {
        val sb = StringBuilder()
        sb.appendLine("package ai.m3ecanvas.design")
        sb.appendLine()
        sb.appendLine("/* the design, as data: one entry per part, in the design's own order */")
        sb.appendLine("data class Part(")
        sb.appendLine("    val id: String,")
        sb.appendLine("    val kind: String,")
        sb.appendLine("    val label: String = \"\",")
        sb.appendLine("    val supporting: String = \"\",")
        sb.appendLine("    val icon: String? = null,")
        sb.appendLine("    val variant: String = \"filled\",")
        sb.appendLine("    val x: Int, val y: Int, val w: Int, val h: Int,")
        sb.appendLine("    val radius: Int = 0,")
        sb.appendLine("    val checked: Boolean = false,")
        sb.appendLine("    val value: Int = 60,")
        sb.appendLine("    val tabs: List<String> = emptyList(),")
        sb.appendLine("    val selected: Int = 0,")
        sb.appendLine("    val action: String? = null,")
        sb.appendLine(")")
        sb.appendLine()
        sb.appendLine("data class Screen(val name: String, val w: Int, val h: Int, val parts: List<Part>)")
        sb.appendLine()
        sb.appendLine("val screens: List<Screen> = listOf(")
        doc.frames.forEach { frame ->
            val (w, h) = frameSizeOf(frame)
            val groups = doc.groups.filter { frameOfGroup(it, doc.frames, widths)?.id == frame.id }
            sb.appendLine("    Screen(\"${esc(frame.name)}\", $w, $h, listOf(")
            groups.forEach { g ->
                layoutOf(g, widths).forEach { pl ->
                    val it = pl.item
                    val radii = ai.m3ecanvas.core.baseRadii(it, theme)
                    val tabs = it.tabs.joinToString(", ") { t -> "\"${esc(t.label)}\"" }
                    sb.appendLine(
                        "        Part(id = \"${it.id}\", kind = \"${it.kind.specName}\", label = \"${esc(it.label)}\", supporting = \"${esc(it.supporting ?: "")}\", " +
                            "icon = ${it.icon?.let { i -> "\"${esc(i)}\"" }}, variant = \"${it.variant.name.lowercase()}\", " +
                            "x = ${pl.x - frame.x}, y = ${pl.y - frame.y}, w = ${pl.w}, h = ${pl.h}, radius = ${radii.tl}, " +
                            "checked = ${it.checked}, value = ${it.value ?: 60}, tabs = listOf($tabs), selected = ${it.selected ?: 0}, " +
                            "action = ${it.action?.let { a -> "\"${esc(a.to)}\"" }}),",
                    )
                }
            }
            sb.appendLine("    )),")
        }
        sb.appendLine(")")
        sb.appendLine()
        sb.appendLine("val screenIds: Map<String, Int> = mapOf(")
        doc.frames.forEachIndexed { i, f -> sb.appendLine("    \"${esc(f.id)}\" to $i,") }
        sb.appendLine(")")
        return sb.toString()
    }

    private fun themeFile(palette: Palette, theme: Theme): String = """
        package ai.m3ecanvas.design

        import androidx.compose.material3.MaterialTheme
        import androidx.compose.material3.Typography
        import androidx.compose.material3.darkColorScheme
        import androidx.compose.material3.lightColorScheme
        import androidx.compose.runtime.Composable
        import androidx.compose.ui.graphics.Color
        import androidx.compose.ui.text.font.FontFamily
        import androidx.compose.ui.text.font.FontWeight

        private fun c(hex: String) = Color(0xFF000000L or hex.removePrefix("#").toLong(16))

        private val scheme = ${if (theme.dark) "darkColorScheme" else "lightColorScheme"}(
            primary = c("${palette.primary}"),
            onPrimary = c("${palette.onPrimary}"),
            primaryContainer = c("${palette.primaryContainer}"),
            onPrimaryContainer = c("${palette.onPrimaryContainer}"),
            secondary = c("${palette.secondary}"),
            secondaryContainer = c("${palette.secondaryContainer}"),
            onSecondaryContainer = c("${palette.onSecondaryContainer}"),
            tertiaryContainer = c("${palette.tertiaryContainer}"),
            onTertiaryContainer = c("${palette.onTertiaryContainer}"),
            background = c("${palette.surface}"),
            surface = c("${palette.surface}"),
            surfaceVariant = c("${palette.surfaceContainerHighest}"),
            onSurface = c("${palette.onSurface}"),
            onSurfaceVariant = c("${palette.onSurfaceVariant}"),
            outline = c("${palette.outline}"),
            outlineVariant = c("${palette.outlineVariant}"),
            inverseSurface = c("${palette.inverseSurface}"),
            inverseOnSurface = c("${palette.inverseOnSurface}"),
            error = c("${palette.error}"),
        )

        @Composable
        fun DesignTheme(content: @Composable () -> Unit) {
            MaterialTheme(
                colorScheme = scheme,
                typography = Typography().let { t ->
                    if (${theme.emphasized}) t.copy(
                        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        labelLarge = t.labelLarge.copy(fontWeight = FontWeight.Bold),
                    ) else t
                },
                content = content,
            )
        }
    """.trimIndent()

    private fun activityFile(doc: Doc): String = """
        package ai.m3ecanvas.design

        import android.os.Bundle
        import androidx.activity.ComponentActivity
        import androidx.activity.compose.setContent
        import androidx.activity.enableEdgeToEdge
        import androidx.compose.foundation.background
        import androidx.compose.foundation.clickable
        import androidx.compose.foundation.layout.*
        import androidx.compose.foundation.rememberScrollState
        import androidx.compose.foundation.text.BasicTextField
        import androidx.compose.foundation.shape.CircleShape
        import androidx.compose.foundation.shape.RoundedCornerShape
        import androidx.compose.foundation.verticalScroll
        import androidx.compose.material3.*
        import androidx.compose.runtime.*
        import androidx.compose.ui.Alignment
        import androidx.compose.ui.Modifier
        import androidx.compose.ui.draw.clip
        import androidx.compose.ui.graphics.SolidColor
        import androidx.compose.ui.text.font.FontWeight
        import androidx.compose.ui.text.style.TextOverflow
        import androidx.compose.ui.unit.dp
        import androidx.compose.ui.unit.sp

        /* one screen at a time, moved by the taps the design carries */
        class MainActivity : ComponentActivity() {
            override fun onCreate(savedInstanceState: Bundle?) {
                super.onCreate(savedInstanceState)
                enableEdgeToEdge()
                setContent {
                    DesignTheme {
                        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                            var index by remember { mutableStateOf(0) }
                            var stack by remember { mutableStateOf(listOf<Int>()) }
                            /* what the person using the app has changed, so a control answers */
                            val texts = remember { mutableStateMapOf<String, String>() }
                            val toggles = remember { mutableStateMapOf<String, Boolean>() }
                            val picks = remember { mutableStateMapOf<String, Int>() }
                            val values = remember { mutableStateMapOf<String, Int>() }
                            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TextButton(onClick = {
                                        val prev = stack.lastOrNull()
                                        if (prev != null) { stack = stack.dropLast(1); index = prev }
                                    }, enabled = stack.isNotEmpty()) { Text("Back") }
                                    Text(
                                        screens[index].name,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                    )
                                }
                                Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                                    DesignSurface(
                                        screen = screens[index],
                                        texts = texts,
                                        toggles = toggles,
                                        picks = picks,
                                        values = values,
                                        onText = { id, text -> texts[id] = text },
                                        onToggle = { id, on -> toggles[id] = on },
                                        onPick = { id, tab -> picks[id] = tab },
                                        onValue = { id, v -> values[id] = v },
                                        onAction = { target ->
                                            val to = screenIds[target]
                                            if (to != null && to != index) { stack = stack + index; index = to }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        @Composable
        fun DesignSurface(
            screen: Screen,
            texts: Map<String, String>,
            toggles: Map<String, Boolean>,
            picks: Map<String, Int>,
            values: Map<String, Int>,
            onText: (String, String) -> Unit,
            onToggle: (String, Boolean) -> Unit,
            onPick: (String, Int) -> Unit,
            onValue: (String, Int) -> Unit,
            onAction: (String) -> Unit,
        ) {
            Box(Modifier.fillMaxWidth().height(screen.h.dp)) {
                screen.parts.forEach { base ->
                    val part = base.copy(
                        label = texts[base.id] ?: base.label,
                        checked = toggles[base.id] ?: base.checked,
                        selected = picks[base.id] ?: base.selected,
                        value = values[base.id] ?: base.value,
                    )
                    Box(
                        Modifier
                            .offset(x = part.x.dp, y = part.y.dp)
                            .size(part.w.dp.coerceAtLeast(48.dp), part.h.dp.coerceAtLeast(48.dp))
                            .clip(RoundedCornerShape(part.radius.dp))
                            .then(if (part.action != null) Modifier.clickable { onAction(part.action) } else Modifier),
                    ) {
                        PartView(
                            part = part,
                            onText = { onText(part.id, it) },
                            onToggle = { onToggle(part.id, it) },
                            onPick = { onPick(part.id, it) },
                            onValue = { onValue(part.id, it) },
                        )
                    }
                }
            }
        }

        @Composable
        fun PartView(
            part: Part,
            onText: (String) -> Unit,
            onToggle: (Boolean) -> Unit,
            onPick: (Int) -> Unit,
            onValue: (Int) -> Unit,
        ) {
            val scheme = MaterialTheme.colorScheme
            Box(Modifier.fillMaxSize()) {
            when (part.kind) {
                "text" -> Text(
                    part.label,
                    fontSize = 28.sp,
                    fontWeight = if (part.kind == "text") FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                "button", "extendedFab", "splitButton" -> Box(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp))
                        .background(if (part.variant == "outlined") scheme.surface else scheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        part.label,
                        color = if (part.variant == "outlined") scheme.onSurface else scheme.onPrimary,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }
                "iconButton", "fab" -> Box(
                    Modifier.fillMaxSize().clip(CircleShape)
                        .background(if (part.variant == "outlined") scheme.surfaceContainerHighest else scheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) { Text(part.icon ?: part.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                "chip" -> Box(
                    Modifier.fillMaxSize().clip(CircleShape).clickable { onToggle(!part.checked) }
                        .background(if (part.checked) scheme.secondaryContainer else scheme.surface),
                    contentAlignment = Alignment.Center,
                ) { Text(part.label, style = MaterialTheme.typography.labelMedium, maxLines = 1) }
                "card", "box", "bottomSheet" -> Box(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(part.radius.dp))
                        .background(scheme.surfaceContainerHigh).padding(16.dp),
                ) {
                    Column {
                        Text(part.label, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        if (part.supporting.isNotBlank()) Text(
                            part.supporting,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 2,
                        )
                    }
                }
                "listItem" -> Row(
                    Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(scheme.secondaryContainer))
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(part.label, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                        if (part.supporting.isNotBlank()) Text(part.supporting, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                }
                "topAppBar" -> Row(
                    Modifier.fillMaxSize().background(scheme.surface).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) { Text(part.label, style = MaterialTheme.typography.titleLarge, maxLines = 1) }
                "bottomNav", "tabs", "navRail" -> Row(
                    Modifier.fillMaxSize().background(scheme.surfaceContainer),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    part.tabs.forEachIndexed { i, tab ->
                        Text(
                            tab,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (i == part.selected) scheme.primary else scheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.clickable { onPick(i) }.padding(horizontal = 8.dp, vertical = 12.dp),
                        )
                    }
                }
                "searchBar", "textField", "select" -> Box(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp))
                        .background(scheme.surfaceContainerHigh).padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    val empty = part.label.isEmpty()
                    BasicTextField(
                        value = part.label,
                        onValueChange = onText,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                        cursorBrush = SolidColor(scheme.primary),
                        decorationBox = { inner ->
                            if (empty) Text(
                                part.supporting.ifBlank { "Search" },
                                style = MaterialTheme.typography.bodyLarge,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                            ) else inner()
                        },
                    )
                }
                "switch" -> Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Text(part.label, modifier = Modifier.weight(1f), maxLines = 1)
                    Switch(checked = part.checked, onCheckedChange = { onToggle(it) })
                }
                "checkbox", "radio" -> Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    if (part.kind == "checkbox") Checkbox(checked = part.checked, onCheckedChange = { onToggle(it) })
                    else RadioButton(selected = part.checked, onClick = { onToggle(!part.checked) })
                    Spacer(Modifier.width(8.dp))
                    Text(part.label, maxLines = 1)
                }
                "slider" -> Slider(
                    value = part.value / 100f,
                    onValueChange = { onValue((it * 100).toInt().coerceIn(0, 100)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                "linearProgress" -> LinearProgressIndicator(
                    progress = { part.value / 100f },
                    modifier = Modifier.fillMaxWidth().align(Alignment.CenterStart),
                )
                "circularProgress", "loadingIndicator" -> CircularProgressIndicator(
                    modifier = Modifier.size(40.dp).align(Alignment.Center),
                )
                "image", "camera", "map", "carousel" -> Box(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(part.radius.dp))
                        .background(scheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) { Text(part.icon ?: "", style = MaterialTheme.typography.labelSmall) }
                "divider" -> Divider(Modifier.fillMaxWidth().align(Alignment.Center))
                "dialog" -> Box(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(scheme.surfaceContainerHigh).padding(24.dp),
                ) {
                    Column {
                        Text(part.label, style = MaterialTheme.typography.headlineSmall)
                        if (part.supporting.isNotBlank()) Text(part.supporting, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                "snackbar" -> Box(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(scheme.inverseSurface).padding(16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) { Text(part.label, color = scheme.inverseOnSurface, style = MaterialTheme.typography.bodyMedium) }
                else -> Box(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(part.radius.dp))
                        .background(scheme.surfaceContainerHighest.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center,
                ) { Text(part.label, style = MaterialTheme.typography.labelSmall) }
            }
            }
        }
    """.trimIndent()

    private fun esc(v: String) = v.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ")
}
