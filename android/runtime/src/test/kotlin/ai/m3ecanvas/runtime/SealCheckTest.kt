package ai.m3ecanvas.runtime

import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Group
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.Seal
import ai.m3ecanvas.core.SealEntry
import ai.m3ecanvas.core.SealManifest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Base64

/**
 * What a sealed app does with itself: it compares the files it runs from with the digests it was
 * built with, and it maps the pictures out of the payload onto real files.
 */
class SealCheckTest {

    private fun manifest(entries: List<SealEntry>) = SealManifest(
        salt = Base64.getEncoder().encodeToString(Seal.randomBytes(32)),
        iv = Base64.getEncoder().encodeToString(Seal.newIv()),
        certSha256 = "ab".repeat(32),
        entries = entries,
    )

    @Test
    fun anAppThatIsItselfHasNoProblems() {
        val dex = byteArrayOf(0x64, 0x65, 0x78, 0x0a)
        val m = manifest(listOf(SealEntry("classes.dex", Seal.sha256Hex(dex), dex.size.toLong())))

        assertTrue(SealedDesign.problemsFor(m, m.certSha256, mapOf("classes.dex" to dex)).isEmpty())
    }

    @Test
    fun aPatchedDexIsNamed() {
        val dex = byteArrayOf(0x64, 0x65, 0x78, 0x0a)
        val m = manifest(listOf(SealEntry("classes.dex", Seal.sha256Hex(dex), dex.size.toLong())))
        val patched = dex.copyOf().also { it[1] = 0x00 }

        assertEquals(
            listOf("classes.dex was changed"),
            SealedDesign.problemsFor(m, m.certSha256, mapOf("classes.dex" to patched)),
        )
    }

    @Test
    fun aCopySignedBySomeoneElseIsNamed() {
        val dex = byteArrayOf(1)
        val m = manifest(listOf(SealEntry("classes.dex", Seal.sha256Hex(dex), 1)))

        assertEquals(
            listOf("signed by another key"),
            SealedDesign.problemsFor(m, "cd".repeat(32), mapOf("classes.dex" to dex)),
        )
    }

    @Test
    fun thePicturesComeOutOfThePayloadAsFiles() {
        val item = Item(id = "i1", kind = Kind.Image, label = "", src = "asset:m3e/images/img0_a.png")
        val doc = Doc(groups = listOf(Group(id = "g", x = 0, y = 0, items = listOf(item))), frames = listOf(Frame(id = "f", name = "Home", x = 0, y = 0)))
        val opened = SealedDesign.Opened(doc, mapOf("m3e/images/img0_a.png" to File("/tmp/img0_a.png")))

        val out = SealedDesign.designWithPictures(opened)

        assertEquals("/tmp/img0_a.png", out.groups.first().items.first().src)
    }

    @Test
    fun aPictureThePayloadDoesNotHoldIsLeftAlone() {
        val item = Item(id = "i1", kind = Kind.Image, label = "", src = "asset:m3e/images/missing.png")
        val doc = Doc(groups = listOf(Group(id = "g", x = 0, y = 0, items = listOf(item))), frames = listOf(Frame(id = "f", name = "Home", x = 0, y = 0)))

        val out = SealedDesign.designWithPictures(SealedDesign.Opened(doc, emptyMap()))

        assertEquals("asset:m3e/images/missing.png", out.groups.first().items.first().src)
    }
}
