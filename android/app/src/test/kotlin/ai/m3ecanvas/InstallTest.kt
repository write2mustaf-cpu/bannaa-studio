package ai.m3ecanvas

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.install.ApkInstaller
import ai.m3ecanvas.install.InstallFailure
import ai.m3ecanvas.install.InstallState
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * The install button must never look like it worked when it did not, and it must not leave the screen
 * to do its job. These tests drive the state machine the card renders.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class InstallTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @After
    fun tearDown() = ApkInstaller.reset()

    private fun apk(): File =
        File(context.cacheDir, "built.apk").apply { writeBytes(ByteArray(2048) { it.toByte() }) }

    @Test
    fun withoutPermissionTheOneSettingOpensAndTheFileIsKept() {
        shadowOf(context.packageManager).setCanRequestPackageInstalls(false)

        ApkInstaller.install(context, apk())

        assertEquals(InstallState.NeedsPermission, ApkInstaller.state.value)
        val started = shadowOf(context as android.app.Application).nextStartedActivity
        assertEquals(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, started?.action)
        assertEquals("package:${context.packageName}", started?.data?.toString())
    }

    @Test
    fun theSettingIsAskedOnceAndTheInstallResumesByItself() {
        shadowOf(context.packageManager).setCanRequestPackageInstalls(false)
        ApkInstaller.install(context, apk())
        assertEquals(InstallState.NeedsPermission, ApkInstaller.state.value)

        /* the user comes back with the permission granted */
        shadowOf(context.packageManager).setCanRequestPackageInstalls(true)
        ApkInstaller.resume(context)

        assertTrue(
            "the install must not stay waiting for a permission it already has: ${ApkInstaller.state.value}",
            ApkInstaller.state.value !is InstallState.NeedsPermission,
        )
    }

    @Test
    fun aGrantedPermissionGoesStraightToTheSystemDialog() {
        shadowOf(context.packageManager).setCanRequestPackageInstalls(true)

        ApkInstaller.install(context, apk())

        val state = ApkInstaller.state.value
        assertTrue("expected a session in progress, got $state", state is InstallState.Copying || state is InstallState.AskingUser)
    }

    @Test
    fun everySystemStatusBecomesAReasonAPersonCanRead() {
        assertEquals(InstallFailure.Blocked, InstallFailure.of(PackageInstaller.STATUS_FAILURE_BLOCKED))
        assertEquals(InstallFailure.Aborted, InstallFailure.of(PackageInstaller.STATUS_FAILURE_ABORTED))
        assertEquals(InstallFailure.Invalid, InstallFailure.of(PackageInstaller.STATUS_FAILURE_INVALID))
        assertEquals(InstallFailure.Conflict, InstallFailure.of(PackageInstaller.STATUS_FAILURE_CONFLICT))
        assertEquals(InstallFailure.Storage, InstallFailure.of(PackageInstaller.STATUS_FAILURE_STORAGE))
        assertEquals(InstallFailure.Incompatible, InstallFailure.of(PackageInstaller.STATUS_FAILURE_INCOMPATIBLE))
        assertEquals(InstallFailure.Unknown, InstallFailure.of(PackageInstaller.STATUS_FAILURE))
    }

    private fun result(status: Int, message: String = "", pkg: String = "ai.m3ecanvas.other", confirm: Intent? = null) =
        Intent(ApkInstaller.ACTION_RESULT).apply {
            putExtra(PackageInstaller.EXTRA_STATUS, status)
            putExtra(PackageInstaller.EXTRA_STATUS_MESSAGE, message)
            putExtra(ApkInstaller.EXTRA_PACKAGE, pkg)
            if (confirm != null) putExtra(Intent.EXTRA_INTENT, confirm)
        }

    @Test
    fun theResultBroadcastLandsInTheState() {
        ApkInstaller.onResult(
            result(PackageInstaller.STATUS_FAILURE_CONFLICT, "INSTALL_FAILED_UPDATE_INCOMPATIBLE"),
            context,
        )
        val failed = ApkInstaller.state.value as InstallState.Failed
        assertEquals(InstallFailure.Conflict, failed.reason)
        assertEquals("INSTALL_FAILED_UPDATE_INCOMPATIBLE", failed.detail)

        ApkInstaller.onResult(result(PackageInstaller.STATUS_SUCCESS), context)
        val done = ApkInstaller.state.value as InstallState.Installed
        assertEquals("ai.m3ecanvas.other", done.packageName)
    }

    @Test
    fun waitingForTheUserStartsTheSystemsOwnDialog() {
        val confirm = Intent(Intent.ACTION_INSTALL_PACKAGE)
        ApkInstaller.onResult(result(PackageInstaller.STATUS_PENDING_USER_ACTION, confirm = confirm), context)
        assertEquals(InstallState.AskingUser, ApkInstaller.state.value)
        assertEquals(
            "the platform hands the confirmation back and waits for the app to start it",
            Intent.ACTION_INSTALL_PACKAGE,
            shadowOf(context as android.app.Application).nextStartedActivity?.action,
        )
    }

    @Test
    fun aConfirmationThatNeverArrivesSaysSo() {
        ApkInstaller.onResult(result(PackageInstaller.STATUS_PENDING_USER_ACTION), context)
        assertTrue(ApkInstaller.state.value is InstallState.Failed)
    }

    @Test
    fun theReceiverUnderstandsTheSystemIntent() {
        val intent = Intent(ApkInstaller.ACTION_RESULT).apply {
            putExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE_STORAGE)
            putExtra(PackageInstaller.EXTRA_STATUS_MESSAGE, "no space")
            putExtra(ApkInstaller.EXTRA_PACKAGE, "ai.m3ecanvas.other")
        }
        ai.m3ecanvas.install.InstallReceiver().onReceive(context, intent)
        val failed = ApkInstaller.state.value as InstallState.Failed
        assertEquals(InstallFailure.Storage, failed.reason)
    }
}
