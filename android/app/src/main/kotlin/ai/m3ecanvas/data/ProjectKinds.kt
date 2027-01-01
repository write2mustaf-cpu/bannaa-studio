package ai.m3ecanvas.data

/**
 * The six things a person can start from. Each names what it produces, because a library is not an
 * app and a console program is not an APK, and saying so before the files appear is the point.
 */
enum class ProjectKind(
    val key: String,
    val title: String,
    val body: String,
    val output: String,
    val icon: String,
) {
    Compose(
        "compose", "Kotlin + Jetpack Compose",
        "MainActivity وTheme وNavigation وشاشة مثال، بأحدث أسلوب Compose.", "APK", "layers",
    ),
    AndroidXml(
        "androidXml", "Android App",
        "Activity وتخطيطات XML ومجلد res كامل وAndroidManifest.", "APK", "phone_android",
    ),
    MaterialYou(
        "materialYou", "Material You App",
        "ألوان ديناميكية على Android 12+، ولوحة بديلة للأقدم، ووضع داكن.", "APK", "palette",
    ),
    LibraryAar(
        "libraryAar", "Android Library",
        "وحدة مكتبة مع Manifest وموارد وصنف عام ومثال استخدام.", "AAR", "inventory_2",
    ),
    JavaLib(
        "javaLib", "Java Library",
        "حزم وأصناف وملف اختبار، بلا واجهة.", "JAR", "code",
    ),
    JavaConsole(
        "javaConsole", "Java Console",
        "صنف فيه main، ونافذة طرفية داخل التطبيق تعرض المخرجات والأخطاء وتقبل الإدخال.",
        "console", "terminal",
    ),
    ;

    companion object {
        fun fromKey(key: String): ProjectKind? = entries.firstOrNull { it.key == key }
    }
}

data class GeneratedFile(val path: String, val text: String)

/** what a package name may and may not be, in words a person can act on */
fun packageProblem(pkg: String): String? {
    val p = pkg.trim()
    if (p.isEmpty()) return "اسم الحزمة فارغ: اكتب شيئاً مثل com.example.app"
    if (p.any { it.isWhitespace() }) return "اسم الحزمة لا يحتوي مسافات"
    val parts = p.split('.')
    if (parts.size < 2) return "اسم الحزمة يحتاج نقطتين على الأقل، مثل com.example.app"
    parts.forEach { part ->
        if (part.isEmpty()) return "اسم الحزمة فيه نقطتان متتاليتان"
        if (!(part.first().isLetter() || part.first() == '_')) return "كل جزء يبدأ بحرف أو _"
        if (!part.all { it.isLetterOrDigit() || it == '_' }) return "اسم الحزمة يقبل الحروف والأرقام و_ فقط"
    }
    return null
}

fun projectNameProblem(name: String): String? = if (name.isBlank()) "اسم المشروع فارغ" else null

/** the files a kind starts with, so the editor opens a project that is already a project */
object ProjectKinds {

    private fun dir(pkg: String) = pkg.replace('.', '/')

    private fun manifest(app: String) = """
        |<?xml version="1.0" encoding="utf-8"?>
        |<manifest xmlns:android="http://schemas.android.com/apk/res/android">
        |    <application android:label="$app" android:theme="@style/Theme.App">
        |        <activity android:name=".MainActivity" android:exported="true">
        |            <intent-filter>
        |                <action android:name="android.intent.action.MAIN" />
        |                <category android:name="android.intent.category.LAUNCHER" />
        |            </intent-filter>
        |        </activity>
        |    </application>
        |</manifest>
    """.trimMargin()

    private fun theme() = """
        |<?xml version="1.0" encoding="utf-8"?>
        |<resources>
        |    <style name="Theme.App" parent="android:Theme.Material.Light.NoActionBar" />
        |</resources>
    """.trimMargin()

    fun files(kind: ProjectKind, name: String, pkg: String, minSdk: Int = 24): List<GeneratedFile> {
        val app = name.ifBlank { "App" }
        val path = dir(pkg)
        return when (kind) {
            ProjectKind.Compose -> listOf(
                GeneratedFile("settings.gradle.kts", "rootProject.name = \"$app\"\n"),
                GeneratedFile(
                    "build.gradle.kts",
                    """
                    |plugins {
                    |    id("com.android.application")
                    |    kotlin("android")
                    |}
                    |android {
                    |    namespace = "$pkg"
                    |    compileSdk = 35
                    |    defaultConfig {
                    |        applicationId = "$pkg"
                    |        minSdk = $minSdk
                    |        targetSdk = 35
                    |        versionCode = 1
                    |        versionName = "1.0"
                    |    }
                    |}
                    |dependencies {
                    |    implementation("androidx.activity:activity-compose:1.9.3")
                    |    implementation("androidx.compose.material3:material3:1.3.1")
                    |}
                    """.trimMargin(),
                ),
                GeneratedFile("app/src/main/AndroidManifest.xml", manifest(app)),
                GeneratedFile(
                    "app/src/main/java/$path/MainActivity.kt",
                    """
                    |package $pkg
                    |
                    |import android.os.Bundle
                    |import androidx.activity.ComponentActivity
                    |import androidx.activity.compose.setContent
                    |
                    |class MainActivity : ComponentActivity() {
                    |    override fun onCreate(savedInstanceState: Bundle?) {
                    |        super.onCreate(savedInstanceState)
                    |        setContent { AppTheme { Home() } }
                    |    }
                    |}
                    """.trimMargin(),
                ),
                GeneratedFile(
                    "app/src/main/java/$path/Home.kt",
                    """
                    |package $pkg
                    |
                    |import androidx.compose.foundation.layout.padding
                    |import androidx.compose.material3.Scaffold
                    |import androidx.compose.material3.Text
                    |import androidx.compose.runtime.Composable
                    |import androidx.compose.ui.Modifier
                    |import androidx.compose.ui.unit.dp
                    |
                    |@Composable
                    |fun Home() {
                    |    Scaffold { pad -> Text("$app", modifier = Modifier.padding(pad).padding(24.dp)) }
                    |}
                    """.trimMargin(),
                ),
                GeneratedFile(
                    "app/src/main/java/$path/Theme.kt",
                    """
                    |package $pkg
                    |
                    |import androidx.compose.material3.MaterialTheme
                    |import androidx.compose.material3.darkColorScheme
                    |import androidx.compose.material3.lightColorScheme
                    |import androidx.compose.runtime.Composable
                    |
                    |@Composable
                    |fun AppTheme(dark: Boolean = false, content: @Composable () -> Unit) {
                    |    MaterialTheme(if (dark) darkColorScheme() else lightColorScheme(), content = content)
                    |}
                    """.trimMargin(),
                ),
                GeneratedFile(
                    "app/src/main/java/$path/Navigation.kt",
                    """
                    |package $pkg
                    |
                    |/** the two places the example can go, and the one that goes back */
                    |object Navigation {
                    |    const val HOME = "home"
                    |    const val DETAIL = "detail"
                    |    fun routeFor(index: Int): String = if (index == 0) HOME else DETAIL
                    |}
                    """.trimMargin(),
                ),
                GeneratedFile("app/src/main/res/values/themes.xml", theme()),
            )

            ProjectKind.AndroidXml -> listOf(
                GeneratedFile("settings.gradle.kts", "rootProject.name = \"$app\"\n"),
                GeneratedFile(
                    "app/build.gradle.kts",
                    """
                    |plugins { id("com.android.application") }
                    |android {
                    |    namespace = "$pkg"
                    |    compileSdk = 35
                    |    defaultConfig { applicationId = "$pkg"; minSdk = $minSdk; targetSdk = 35 }
                    |}
                    """.trimMargin(),
                ),
                GeneratedFile("app/src/main/AndroidManifest.xml", manifest(app)),
                GeneratedFile(
                    "app/src/main/java/$path/MainActivity.java",
                    """
                    |package $pkg;
                    |
                    |import android.app.Activity;
                    |import android.os.Bundle;
                    |
                    |public class MainActivity extends Activity {
                    |    @Override protected void onCreate(Bundle saved) {
                    |        super.onCreate(saved);
                    |        setContentView(R.layout.activity_main);
                    |    }
                    |}
                    """.trimMargin(),
                ),
                GeneratedFile(
                    "app/src/main/res/layout/activity_main.xml",
                    """
                    |<?xml version="1.0" encoding="utf-8"?>
                    |<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                    |    android:layout_width="match_parent"
                    |    android:layout_height="match_parent"
                    |    android:orientation="vertical"
                    |    android:padding="24dp">
                    |    <TextView
                    |        android:layout_width="wrap_content"
                    |        android:layout_height="wrap_content"
                    |        android:text="$app" />
                    |</LinearLayout>
                    """.trimMargin(),
                ),
                GeneratedFile(
                    "app/src/main/res/values/strings.xml",
                    """
                    |<?xml version="1.0" encoding="utf-8"?>
                    |<resources>
                    |    <string name="app_name">$app</string>
                    |</resources>
                    """.trimMargin(),
                ),
                GeneratedFile("app/src/main/res/values/themes.xml", theme()),
            )

            ProjectKind.MaterialYou -> files(ProjectKind.Compose, name, pkg, 31) + listOf(
                GeneratedFile(
                    "app/src/main/java/$path/Dynamic.kt",
                    """
                    |package $pkg
                    |
                    |import android.os.Build
                    |import androidx.compose.material3.MaterialTheme
                    |import androidx.compose.material3.dynamicDarkColorScheme
                    |import androidx.compose.material3.dynamicLightColorScheme
                    |import androidx.compose.runtime.Composable
                    |import androidx.compose.ui.platform.LocalContext
                    |
                    |/** Android 12 and up takes the wallpaper colours; below that the fixed palette stays */
                    |@Composable
                    |fun YouTheme(dark: Boolean = false, content: @Composable () -> Unit) {
                    |    val context = LocalContext.current
                    |    val scheme = when {
                    |        Build.VERSION.SDK_INT >= 31 && dark -> dynamicDarkColorScheme(context)
                    |        Build.VERSION.SDK_INT >= 31 -> dynamicLightColorScheme(context)
                    |        dark -> androidx.compose.material3.darkColorScheme()
                    |        else -> androidx.compose.material3.lightColorScheme()
                    |    }
                    |    MaterialTheme(colorScheme = scheme, content = content)
                    |}
                    """.trimMargin(),
                ),
            )

            ProjectKind.LibraryAar -> listOf(
                GeneratedFile("settings.gradle.kts", "rootProject.name = \"$app\"\n"),
                GeneratedFile(
                    "build.gradle.kts",
                    """
                    |plugins {
                    |    id("com.android.library")
                    |    kotlin("android")
                    |}
                    |android {
                    |    namespace = "$pkg"
                    |    compileSdk = 35
                    |    defaultConfig { minSdk = $minSdk }
                    |}
                    """.trimMargin(),
                ),
                GeneratedFile(
                    "src/main/AndroidManifest.xml",
                    """<?xml version="1.0" encoding="utf-8"?>
                    |<manifest xmlns:android="http://schemas.android.com/apk/res/android" />
                    """.trimMargin(),
                ),
                GeneratedFile(
                    "src/main/java/$path/Greeter.kt",
                    """
                    |package $pkg
                    |
                    |/** the one public thing this library offers */
                    |class Greeter(private val name: String = "$app") {
                    |    fun greet(): String = "مرحباً من " + name
                    |}
                    """.trimMargin(),
                ),
                GeneratedFile(
                    "src/main/res/values/strings.xml",
                    """
                    |<?xml version="1.0" encoding="utf-8"?>
                    |<resources>
                    |    <string name="library_name">$app</string>
                    |</resources>
                    """.trimMargin(),
                ),
                GeneratedFile(
                    "README.md",
                    """
                    |# $app
                    |
                    |```kotlin
                    |val greeter = $pkg.Greeter("عالم")
                    |println(greeter.greet())
                    |```
                    """.trimMargin(),
                ),
            )

            ProjectKind.JavaLib -> listOf(
                GeneratedFile("settings.gradle.kts", "rootProject.name = \"$app\"\n"),
                GeneratedFile(
                    "build.gradle.kts",
                    """
                    |plugins { `java-library` }
                    |java { sourceCompatibility = JavaVersion.VERSION_17 }
                    """.trimMargin(),
                ),
                GeneratedFile(
                    "src/main/java/$path/Greeter.java",
                    """
                    |package $pkg;
                    |
                    |public class Greeter {
                    |    private final String name;
                    |    public Greeter(String name) { this.name = name; }
                    |    public String greet() { return "مرحباً من " + name; }
                    |}
                    """.trimMargin(),
                ),
                GeneratedFile(
                    "src/test/java/$path/GreeterTest.java",
                    """
                    |package $pkg;
                    |
                    |public class GreeterTest {
                    |    public static void main(String[] args) {
                    |        String said = new Greeter("$app").greet();
                    |        if (said == null || said.isEmpty()) throw new AssertionError("empty greeting");
                    |        System.out.println("ok: " + said);
                    |    }
                    |}
                    """.trimMargin(),
                ),
            )

            ProjectKind.JavaConsole -> listOf(
                GeneratedFile(
                    "src/main/java/$path/Main.java",
                    """
                    |package $pkg;
                    |
                    |import java.util.Scanner;
                    |
                    |public class Main {
                    |    public static void main(String[] args) {
                    |        Scanner in = new Scanner(System.in);
                    |        System.out.println("$app جاهز. اكتب اسماً:");
                    |        if (in.hasNextLine()) System.out.println("مرحباً " + in.nextLine());
                    |    }
                    |}
                    """.trimMargin(),
                ),
            )
        }
    }

    /** the file the editor opens first, so a new project starts at its own front door */
    fun entry(kind: ProjectKind, pkg: String): String {
        val path = dir(pkg)
        return when (kind) {
            ProjectKind.Compose, ProjectKind.MaterialYou -> "app/src/main/java/$path/MainActivity.kt"
            ProjectKind.AndroidXml -> "app/src/main/res/layout/activity_main.xml"
            ProjectKind.LibraryAar -> "src/main/java/$path/Greeter.kt"
            ProjectKind.JavaLib -> "src/main/java/$path/Greeter.java"
            ProjectKind.JavaConsole -> "src/main/java/$path/Main.java"
        }
    }

    const val KIND_FILE = "project.kind.json"

    /** the kind travels with the project, so the editor knows later how it is meant to be built */
    fun kindFile(kind: ProjectKind, name: String, pkg: String): String =
        "{\"kind\":\"${kind.key}\",\"output\":\"${kind.output}\",\"name\":\"$name\",\"package\":\"$pkg\"}\n"
}
