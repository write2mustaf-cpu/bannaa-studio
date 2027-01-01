package ai.m3ecanvas

import ai.m3ecanvas.data.ProjectKind
import ai.m3ecanvas.data.ProjectKinds
import ai.m3ecanvas.data.packageProblem
import ai.m3ecanvas.data.projectNameProblem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The six kinds each bring a project that is already a project, and the entry file is always real. */
class ProjectKindsTest {

    private val pkg = "com.example.app"
    private val name = "Pantry"

    private fun paths(kind: ProjectKind) = ProjectKinds.files(kind, name, pkg).map { it.path }

    @Test
    fun thereAreSixKindsAndEachNamesWhatItProduces() {
        assertEquals(6, ProjectKind.entries.size)
        assertEquals("APK", ProjectKind.Compose.output)
        assertEquals("APK", ProjectKind.AndroidXml.output)
        assertEquals("APK", ProjectKind.MaterialYou.output)
        assertEquals("AAR", ProjectKind.LibraryAar.output)
        assertEquals("JAR", ProjectKind.JavaLib.output)
        assertEquals("console", ProjectKind.JavaConsole.output)
    }

    @Test
    fun composeHasActivityThemeNavigationAndASampleScreen() {
        val p = paths(ProjectKind.Compose)
        listOf(
            "build.gradle.kts",
            "app/src/main/AndroidManifest.xml",
            "app/src/main/java/com/example/app/MainActivity.kt",
            "app/src/main/java/com/example/app/Theme.kt",
            "app/src/main/java/com/example/app/Navigation.kt",
            "app/src/main/java/com/example/app/Home.kt",
            "app/src/main/res/values/themes.xml",
        ).forEach { assertTrue("$it is missing", p.contains(it)) }
        val activity = ProjectKinds.files(ProjectKind.Compose, name, pkg).first { it.path.endsWith("MainActivity.kt") }
        assertTrue(activity.text.contains("class MainActivity"))
        assertTrue(activity.text.contains("package $pkg"))
    }

    @Test
    fun androidXmlHasLayoutsAndResourcesAndAManifest() {
        val p = paths(ProjectKind.AndroidXml)
        listOf(
            "app/src/main/AndroidManifest.xml",
            "app/src/main/java/com/example/app/MainActivity.java",
            "app/src/main/res/layout/activity_main.xml",
            "app/src/main/res/values/strings.xml",
            "app/src/main/res/values/themes.xml",
        ).forEach { assertTrue("$it is missing", p.contains(it)) }
    }

    @Test
    fun materialYouStartsAtTwelveAndCarriesTheDynamicScheme() {
        val files = ProjectKinds.files(ProjectKind.MaterialYou, name, pkg)
        val build = files.first { it.path == "build.gradle.kts" }.text
        assertTrue("minSdk is not 31: $build", build.contains("minSdk = 31"))
        val dynamic = files.firstOrNull { it.path.endsWith("Dynamic.kt") }
        assertNotNull("Dynamic.kt is missing", dynamic)
        assertTrue(dynamic!!.text.contains("dynamicLightColorScheme"))
        assertTrue(dynamic.text.contains("darkColorScheme"))
    }

    @Test
    fun theLibraryIsAUnitWithAManifestResourcesAndAPublicClass() {
        val files = ProjectKinds.files(ProjectKind.LibraryAar, name, pkg)
        val p = files.map { it.path }
        assertTrue(files.first { it.path == "build.gradle.kts" }.text.contains("com.android.library"))
        listOf(
            "src/main/AndroidManifest.xml",
            "src/main/java/com/example/app/Greeter.kt",
            "src/main/res/values/strings.xml",
            "README.md",
        ).forEach { assertTrue("$it is missing", p.contains(it)) }
    }

    @Test
    fun theJavaLibraryHasClassesAndATest() {
        val files = ProjectKinds.files(ProjectKind.JavaLib, name, pkg)
        val p = files.map { it.path }
        assertTrue(files.first { it.path == "build.gradle.kts" }.text.contains("java-library"))
        assertTrue(p.contains("src/main/java/com/example/app/Greeter.java"))
        assertTrue(p.contains("src/test/java/com/example/app/GreeterTest.java"))
    }

    @Test
    fun theConsoleHasAMain() {
        val files = ProjectKinds.files(ProjectKind.JavaConsole, name, pkg)
        val main = files.first { it.path.endsWith("Main.java") }
        assertTrue(main.text.contains("public static void main"))
        assertTrue(main.text.contains("System.out.println"))
    }

    @Test
    fun everyKindOpensAFileItActuallyWrote() {
        ProjectKind.entries.forEach { kind ->
            val files = ProjectKinds.files(kind, name, pkg).map { it.path }
            val entry = ProjectKinds.entry(kind, pkg)
            assertTrue("$kind opens $entry, which it never wrote", files.contains(entry))
        }
    }

    @Test
    fun theKindIsWrittenWithTheProject() {
        val text = ProjectKinds.kindFile(ProjectKind.LibraryAar, name, pkg)
        assertTrue(text.contains("\"kind\":\"libraryAar\""))
        assertTrue(text.contains("\"output\":\"AAR\""))
        assertEquals(ProjectKind.LibraryAar, ProjectKind.fromKey("libraryAar"))
        assertNull(ProjectKind.fromKey("nope"))
    }

    @Test
    fun aPackageNameIsCheckedBeforeItIsUsed() {
        assertNull(packageProblem("com.example.app"))
        assertNull(packageProblem("a.b_c.d1"))
        assertNotNull(packageProblem(""))
        assertNotNull(packageProblem("com"))
        assertNotNull(packageProblem("com..app"))
        assertNotNull(packageProblem("com.1app"))
        assertNotNull(packageProblem("com.exa mple"))
        assertNotNull(packageProblem("com.example-1"))
        assertNotNull(projectNameProblem("  "))
        assertNull(projectNameProblem("Pantry"))
    }
}
