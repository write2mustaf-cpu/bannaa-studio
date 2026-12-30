package ai.m3ecanvas.build

import android.content.Context
import java.io.File
import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.Date
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder

data class SigningKeyInfo(
    val alias: String,
    val created: Long,
    val fingerprint: String,
    val isDebug: Boolean,
)

/**
 * Signing keys live on the device: one debug key made on first use, and any number of release keys
 * the user creates. Each is a PKCS#12 file in the app's private storage; the certificate is made here
 * with BouncyCastle's ASN.1 writers and the platform's own SHA256withRSA implementation, so no
 * external tool and no extra provider is involved.
 */
object SigningKeys {

    private const val DEBUG_ALIAS = "debug"
    private const val DEBUG_PASSWORD = "m3ecanvas-debug"

    fun dir(context: Context): File = File(context.filesDir, "keys").apply { mkdirs() }

    private fun file(context: Context, alias: String) = File(dir(context), "$alias.p12")

    fun list(context: Context): List<SigningKeyInfo> =
        dir(context).listFiles { f -> f.extension == "p12" }.orEmpty().mapNotNull { f ->
            val alias = f.nameWithoutExtension
            val password = if (alias == DEBUG_ALIAS) DEBUG_PASSWORD else null
            val cert = password?.let { runCatching { load(context, alias, it) }.getOrNull()?.second?.firstOrNull() }
            SigningKeyInfo(
                alias = alias,
                created = f.lastModified(),
                fingerprint = cert?.let { fingerprintOf(it) } ?: "",
                isDebug = alias == DEBUG_ALIAS,
            )
        }.sortedBy { it.alias }

    fun debug(context: Context): Pair<PrivateKey, List<X509Certificate>> {
        val existing = runCatching { load(context, DEBUG_ALIAS, DEBUG_PASSWORD) }.getOrNull()
        if (existing != null) return existing
        create(context, DEBUG_ALIAS, DEBUG_PASSWORD, "Bannaa Studio Debug")
        return load(context, DEBUG_ALIAS, DEBUG_PASSWORD)
    }

    fun create(context: Context, alias: String, password: String, commonName: String = "Bannaa Studio $alias"): SigningKeyInfo {
        require(alias.matches(Regex("[A-Za-z0-9._-]{1,32}"))) { "alias must be 1–32 letters, digits, dots or dashes" }
        require(password.length >= 6) { "password must be at least 6 characters" }
        val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048, SecureRandom()) }.generateKeyPair()
        val now = System.currentTimeMillis()
        val name = X500Name("CN=$commonName, O=Bannaa Studio, C=US")
        val builder = JcaX509v3CertificateBuilder(
            name, BigInteger.valueOf(now), Date(now), Date(now + 30L * 365 * 24 * 3600 * 1000), name, pair.public,
        )
        // No provider is named here on purpose. Android already ships a provider called "BC" (a cut
        // down BouncyCastle), so the real one cannot register under that name and asking it for
        // SHA256withRSA fails with "no such algorithm: SHA256WITHRSA for provider BC". The platform's
        // own providers (AndroidOpenSSL on a phone, SunRsaSign on the JVM) implement SHA256withRSA.
        val signer = JcaContentSignerBuilder("SHA256withRSA").build(pair.private)
        val cert = JcaX509CertificateConverter().getCertificate(builder.build(signer))
        val ks = KeyStore.getInstance("PKCS12").apply { load(null, null) }
        ks.setKeyEntry(alias, pair.private, password.toCharArray(), arrayOf(cert))
        file(context, alias).outputStream().use { ks.store(it, password.toCharArray()) }
        return SigningKeyInfo(alias, now, fingerprintOf(cert), alias == DEBUG_ALIAS)
    }

    fun load(context: Context, alias: String, password: String): Pair<PrivateKey, List<X509Certificate>> {
        val f = file(context, alias)
        require(f.exists()) { "no key named $alias" }
        val ks = KeyStore.getInstance("PKCS12")
        f.inputStream().use { ks.load(it, password.toCharArray()) }
        val key = ks.getKey(alias, password.toCharArray()) as PrivateKey
        val cert = ks.getCertificate(alias) as X509Certificate
        return key to listOf(cert)
    }

    fun delete(context: Context, alias: String): Boolean = file(context, alias).delete()

    fun fingerprintOf(cert: X509Certificate): String =
        java.security.MessageDigest.getInstance("SHA-256").digest(cert.encoded)
            .joinToString(":") { "%02X".format(it.toInt() and 0xFF) }
            .take(47) + "…"

    fun pem(cert: X509Certificate): String =
        "-----BEGIN CERTIFICATE-----\n" +
            java.util.Base64.getEncoder().encodeToString(cert.encoded).chunked(64).joinToString("\n") +
            "\n-----END CERTIFICATE-----\n"
}
