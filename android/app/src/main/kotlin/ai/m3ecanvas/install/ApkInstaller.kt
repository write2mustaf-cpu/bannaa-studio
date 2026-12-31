package ai.m3ecanvas.install

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/** what the install button is doing, so the screen can show it without leaving */
sealed interface InstallState {
    data object Idle : InstallState

    /** "install unknown apps" is not granted; that one setting is open over the app */
    data object NeedsPermission : InstallState
    data class Copying(val progress: Float) : InstallState

    /** the session is committed and the system's own install dialog is on screen */
    data object AskingUser : InstallState
    data class Installed(val packageName: String, val label: String) : InstallState
    data class Failed(val reason: InstallFailure, val detail: String = "") : InstallState
}

/** every way an install can be refused, in words a person can act on */
enum class InstallFailure {
    Blocked, Aborted, Invalid, Conflict, Storage, Incompatible, Unknown;

    companion object {
        fun of(status: Int): InstallFailure = when (status) {
            PackageInstaller.STATUS_FAILURE_BLOCKED -> Blocked
            PackageInstaller.STATUS_FAILURE_ABORTED -> Aborted
            PackageInstaller.STATUS_FAILURE_INVALID -> Invalid
            PackageInstaller.STATUS_FAILURE_CONFLICT -> Conflict
            PackageInstaller.STATUS_FAILURE_STORAGE -> Storage
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> Incompatible
            else -> Unknown
        }
    }
}

/**
 * Installs a built APK without leaving the app.
 *
 * The APK is streamed into a [PackageInstaller] session; Android draws its own confirmation dialog
 * over whatever is on screen, so the build screen stays where it is. The result comes back through a
 * broadcast to [InstallReceiver] and lands in [state]. When "install unknown apps" is missing the
 * installer opens that one setting, remembers the file, and carries on by itself once it is granted.
 */
object ApkInstaller {

    const val ACTION_RESULT = "ai.m3ecanvas.INSTALL_RESULT"
    const val EXTRA_PACKAGE = "ai.m3ecanvas.INSTALL_PACKAGE"

    private const val SESSION_NAME = "bannaa-studio.apk"

    private val _state = MutableStateFlow<InstallState>(InstallState.Idle)
    val state: StateFlow<InstallState> = _state

    /** the file waiting for permission, and the package it carries */
    private var waiting: File? = null

    private var receiver: BroadcastReceiver? = null

    fun isPermissionGranted(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun packageNameOf(context: Context, apk: File): String =
        context.packageManager.getPackageArchiveInfo(apk.absolutePath, 0)?.packageName ?: ""

    fun install(context: Context, apk: File) {
        if (!isPermissionGranted(context)) {
            waiting = apk
            _state.value = InstallState.NeedsPermission
            openPermissionScreen(context)
            return
        }
        copyIntoSession(context.applicationContext, apk)
    }

    /** called when the app comes back to the front: if permission was just granted, carry on */
    fun resume(context: Context) {
        val pending = waiting ?: return
        if (_state.value !is InstallState.NeedsPermission) return
        if (!isPermissionGranted(context)) return
        waiting = null
        copyIntoSession(context.applicationContext, pending)
    }

    /** what came of pressing "open", so the screen can say it instead of doing nothing */
    enum class OpenResult {
        Started,

        /** the installer has not reported success yet: the app may still be confirming */
        NotInstalled,

        /** installed, but the package has no activity to start */
        NoLauncher,

        /** installed, and the system refused to start it */
        Refused,
    }

    fun openInstalled(context: Context): OpenResult {
        val done = _state.value as? InstallState.Installed ?: return OpenResult.NotInstalled
        val launch = context.packageManager.getLaunchIntentForPackage(done.packageName)
            ?: return OpenResult.NoLauncher
        return try {
            context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            OpenResult.Started
        } catch (e: Exception) {
            OpenResult.Refused
        }
    }

    fun reset() {
        waiting = null
        _state.value = InstallState.Idle
    }

    private fun openPermissionScreen(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private fun copyIntoSession(context: Context, apk: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        val pkg = packageNameOf(context, apk)
        if (pkg.isNotEmpty()) params.setAppPackageName(pkg)
        try {
            val sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                val total = apk.length().coerceAtLeast(1L)
                var copied = 0L
                apk.inputStream().use { input ->
                    session.openWrite(SESSION_NAME, 0, total).use { out ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            out.write(buffer, 0, read)
                            copied += read
                            _state.value = InstallState.Copying((copied.toFloat() / total).coerceIn(0f, 1f))
                        }
                        session.fsync(out)
                    }
                }
                watch(context, sessionId)
                _state.value = InstallState.AskingUser
                session.commit(resultIntent(context, sessionId, pkg).intentSender)
            }
        } catch (e: Exception) {
            _state.value = InstallState.Failed(InstallFailure.Unknown, e.message ?: e::class.java.simpleName)
        }
    }

    private fun resultIntent(context: Context, sessionId: Int, pkg: String): PendingIntent {
        val intent = Intent(context, InstallReceiver::class.java)
            .setAction(ACTION_RESULT)
            .putExtra(EXTRA_PACKAGE, pkg)
        val flags = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        return PendingIntent.getBroadcast(context, sessionId, intent, flags)
    }

    /**
     * The system sends the outcome to [InstallReceiver]; the screen is already listening through
     * [state]. A dynamic receiver keeps the app free of a manifest entry it would only use here.
     */
    private fun watch(context: Context, sessionId: Int) {
        if (receiver != null) return
        val r = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action != ACTION_RESULT) return
                onResult(intent, ctx ?: context)
            }
        }
        receiver = r
        val filter = IntentFilter(ACTION_RESULT)
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(r, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(r, filter)
        }
    }

    /**
     * The session's outcome. On [PackageInstaller.STATUS_PENDING_USER_ACTION] the system does *not*
     * show its dialog by itself: it hands the confirmation intent back and waits for the app to
     * start it. Not starting it is why the install dialog never appeared on some devices.
     */
    fun onResult(intent: Intent, context: Context) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
        val pkg = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            _state.value = InstallState.AskingUser
            val confirm = confirmIntent(intent)
            if (confirm == null) {
                _state.value = InstallState.Failed(InstallFailure.Unknown, "the system sent no confirmation")
                waiting = null
                return
            }
            try {
                context.startActivity(confirm)
            } catch (e: Exception) {
                _state.value = InstallState.Failed(InstallFailure.Unknown, e.message ?: e::class.java.simpleName)
                waiting = null
            }
            return
        }
        _state.value = when (status) {
            PackageInstaller.STATUS_SUCCESS -> {
                val label = runCatching {
                    val info = context.packageManager.getApplicationInfo(pkg, 0)
                    context.packageManager.getApplicationLabel(info).toString()
                }.getOrDefault(pkg)
                InstallState.Installed(pkg, label)
            }
            else -> InstallState.Failed(InstallFailure.of(status), message)
        }
        waiting = null
    }

    /** the intent the system wants started so its own confirmation is drawn */
    @Suppress("DEPRECATION")
    private fun confirmIntent(from: Intent): Intent? {
        val raw = if (Build.VERSION.SDK_INT >= 33) {
            from.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
            from.getParcelableExtra(Intent.EXTRA_INTENT)
        } ?: return null
        return Intent(raw).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}

/** the way back from the installer: the system broadcasts the outcome to this receiver */
class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ApkInstaller.ACTION_RESULT) return
        ApkInstaller.onResult(intent, context)
    }
}

/** a share sheet still needs a readable uri for the built file */
fun apkUri(context: Context, apk: File): Uri =
    FileProvider.getUriForFile(context, context.packageName + ".files", apk)
