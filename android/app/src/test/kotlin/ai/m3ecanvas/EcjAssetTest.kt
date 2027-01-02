package ai.m3ecanvas

import ai.m3ecanvas.build.EcjCompiler
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The compiler is inside the APK as dex, ready to be loaded, and it is a real dex. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EcjAssetTest {

    @Test
    fun theCompilerIsShippedAsDexAndCanBeCopiedOut() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dex = EcjCompiler(context).dex()
        assertTrue("the dex was not copied out", dex.isFile)
        assertTrue("the dex is too small to be a compiler: " + dex.length(), dex.length() > 1_000_000L)
        val magic = dex.inputStream().use { input -> ByteArray(4).also { input.read(it) } }
        assertTrue(
            "the file is not a dex: " + String(magic),
            String(magic, Charsets.US_ASCII).startsWith("dex"),
        )
    }
}
