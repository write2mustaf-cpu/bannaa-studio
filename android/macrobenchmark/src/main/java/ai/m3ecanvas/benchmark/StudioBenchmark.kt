package ai.m3ecanvas.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * What the phone feels: cold start to the first frame, then a scroll through the library with
 * frame timings. It needs a device or an emulator; the numbers are the point, not the assertion.
 */
@RunWith(AndroidJUnit4::class)
class StudioBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    private val pkg = "ai.m3ecanvas.app.benchmark"

    @Test
    fun coldStartup() = rule.measureRepeated(
        packageName = pkg,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        startupMode = StartupMode.COLD,
        iterations = 5,
    ) {
        pressHome()
        startActivityAndWait()
        device.wait(Until.hasObject(By.pkg(pkg).depth(0)), 5_000)
    }

    @Test
    fun scrollTheLibrary() = rule.measureRepeated(
        packageName = pkg,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        startupMode = StartupMode.WARM,
        iterations = 5,
    ) {
        pressHome()
        startActivityAndWait()
        val list = device.findObject(By.scrollable(true))
        repeat(3) { list?.fling(androidx.test.uiautomator.Direction.DOWN) }
    }
}
