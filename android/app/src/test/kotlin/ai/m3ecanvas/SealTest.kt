package ai.m3ecanvas

import ai.m3ecanvas.core.Seal
import ai.m3ecanvas.core.SealEntry
import ai.m3ecanvas.core.SealManifest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

/**
 * The seal itself: the key comes from the signer, the payload opens only with that key, and one
 * changed byte anywhere is noticed.
 */
class SealTest {

    private fun manifest(keySource: String = Seal.KEY_SIGNATURE, cert: String = "aa".repeat(32)): SealManifest {
        val salt = Seal.randomBytes(32)
        return SealManifest(
            keySource = keySource,
            salt = Base64.getEncoder().encodeToString(salt),
            iv = Base64.getEncoder().encodeToString(Seal.newIv()),
            certSha256 = cert,
        )
    }

    @Test
    fun theSameSecretAndSaltMakeTheSameKey() {
        val m = manifest()
        assertArrayEquals(Seal.key(m, m.certSha256), Seal.key(m, m.certSha256))
        assertEquals(32, Seal.key(m, m.certSha256).size)
    }

    @Test
    fun anotherSignerCannotOpenThePayload() {
        val m = manifest()
        val iv = Base64.getDecoder().decode(m.iv)
        val sealed = Seal.seal(Seal.key(m, m.certSha256), "the design".toByteArray(), iv)

        assertNotNull("the signer opens it", Seal.open(Seal.key(m, m.certSha256), sealed, iv))
        assertNull("another signer does not", Seal.open(Seal.key(m, "bb".repeat(32)), sealed, iv))
    }

    @Test
    fun anEmbeddedKeyIgnoresTheSignerButTheSaltStillCounts() {
        val m = manifest(Seal.KEY_EMBEDDED)
        val iv = Base64.getDecoder().decode(m.iv)
        val sealed = Seal.seal(Seal.key(m, m.certSha256), "x".toByteArray(), iv)

        assertNotNull(Seal.open(Seal.key(m, "cc".repeat(32)), sealed, iv))
        assertNull(Seal.open(Seal.key(manifest(Seal.KEY_EMBEDDED), m.certSha256), sealed, iv))
    }

    @Test
    fun oneFlippedByteIsEnoughToRefuseThePayload() {
        val m = manifest()
        val iv = Base64.getDecoder().decode(m.iv)
        val key = Seal.key(m, m.certSha256)
        val sealed = Seal.seal(key, "a design that matters".toByteArray(), iv).copyOf()
        sealed[sealed.size / 2] = (sealed[sealed.size / 2] + 1).toByte()

        assertNull(Seal.open(key, sealed, iv))
    }

    @Test
    fun thePayloadIsAZipOfTheDesignAndItsPictures() {
        val zip = Seal.packPayload("{\"title\":\"Pantry\"}", mapOf("m3e/images/img0_a.png" to byteArrayOf(1, 2, 3)))
        val (design, images) = Seal.unpackPayload(zip)!!

        assertEquals("{\"title\":\"Pantry\"}", design)
        assertArrayEquals(byteArrayOf(1, 2, 3), images["m3e/images/img0_a.png"])
    }

    @Test
    fun theManifestSurvivesTheRoundTripToJson() {
        val m = manifest().copy(entries = listOf(SealEntry("classes.dex", "ff".repeat(32), 12)))
        val back = Seal.manifestFromJson(Seal.manifestToJson(m))!!

        assertEquals(m.certSha256, back.certSha256)
        assertEquals(1, back.entries.size)
        assertEquals("classes.dex", back.entries.first().path)
    }

    @Test
    fun aChangedFileIsNamed() {
        val bytes = "dex".toByteArray()
        val m = manifest().copy(entries = listOf(SealEntry("classes.dex", Seal.sha256Hex(bytes), bytes.size.toLong())))

        fun digests(vararg pairs: Pair<String, ByteArray>) =
            pairs.associate { (path, data) -> path to Seal.sha256Hex(data) }

        assertTrue(Seal.problems(m, m.certSha256, digests("classes.dex" to bytes)).isEmpty())
        assertEquals(
            listOf("classes.dex was changed"),
            Seal.problems(m, m.certSha256, digests("classes.dex" to "dey".toByteArray())),
        )
        assertEquals(listOf("classes.dex is missing"), Seal.problems(m, m.certSha256, emptyMap()))
        assertEquals(
            listOf("signed by another key"),
            Seal.problems(m, "bb".repeat(32), digests("classes.dex" to bytes)),
        )
    }

    @Test
    fun hkdfFollowsTheSpecification() {
        /* RFC 5869, test case 1: the numbers are the check, not the implementation */
        val ikm = ByteArray(22) { 0x0b }
        val salt = ByteArray(13) { it.toByte() }
        val info = ByteArray(10) { (it + 0xf0).toByte() }
        val okm = Seal.hkdf(ikm, salt, info, 42)

        assertEquals(
            "3cb25f25faacd57a90434f64d0362f2a2d2d0a90cf1a5a4c5db02d56ecc4c5bf34007208d5b887185865",
            okm.joinToString("") { "%02x".format(it) },
        )
    }
}
