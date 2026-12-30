package ai.m3ecanvas

import android.content.Context
import android.content.pm.PackageManager
import java.security.MessageDigest

/**
 * Whether the copy that is running is the copy that was signed. Android refuses to install an update
 * under a different certificate, so a mismatch here means the APK was rebuilt and re-signed by
 * somebody else — a repackaged "mod". [BuildConfig.SIGNING_SHA256] is written by Gradle from the key
 * that signs the build, so no certificate is hard-coded and no secret travels in the APK.
 */
object Integrity {

    /** SHA-256 of the certificate this copy was signed with, lowercase hex, or "" if unreadable */
    fun certDigest(context: Context): String = try {
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        val signers = info.signingInfo?.apkContentsSigners
        val bytes = signers?.firstOrNull()?.toByteArray() ?: return ""
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    } catch (e: Exception) {
        ""
    }

    /** an unknown expectation is not a verdict: the check stays quiet rather than crying wolf */
    fun matches(cert: String, expected: String): Boolean =
        expected.isBlank() || cert.isBlank() || cert.equals(expected, true)

    fun isTampered(context: Context): Boolean = !matches(certDigest(context), BuildConfig.SIGNING_SHA256)
}
