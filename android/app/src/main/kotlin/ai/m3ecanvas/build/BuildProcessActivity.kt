package ai.m3ecanvas.build

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat

/**
 * The build runs in its own process (`:builder`), so a long build never blocks the designer. The
 * screens talk to it through two intents: a request in, and progress, log lines and the result out.
 */
object BuildProtocol {
    const val ACTION_PROGRESS = "ai.m3ecanvas.BUILD_PROGRESS"
    const val ACTION_LINE = "ai.m3ecanvas.BUILD_LINE"
    const val ACTION_DONE = "ai.m3ecanvas.BUILD_DONE"
    const val ACTION_CANCEL = "ai.m3ecanvas.BUILD_CANCEL"

    const val EXTRA_TITLE = "title"
    const val EXTRA_DOC = "doc"
    const val EXTRA_VARIANT = "variant"
    const val EXTRA_KIND = "kind"
    const val EXTRA_PACKAGE = "package"
    const val EXTRA_VERSION_NAME = "versionName"
    const val EXTRA_VERSION_CODE = "versionCode"
    const val EXTRA_APP_NAME = "appName"
    const val EXTRA_ORIENTATION = "orientation"
    const val EXTRA_KEY_ALIAS = "keyAlias"
    const val EXTRA_KEY_PASSWORD = "keyPassword"
    const val EXTRA_ICON_MARK = "iconMark"
    const val EXTRA_WORKSPACE = "workspace"
    const val EXTRA_PROTECT = "protect"
    const val EXTRA_KEY_SOURCE = "keySource"
    const val EXTRA_ON_TAMPER = "onTamper"
    const val EXTRA_FRACTION = "fraction"
    const val EXTRA_STEP = "step"
    const val EXTRA_LINE = "line"
    const val EXTRA_OK = "ok"
    const val EXTRA_APK = "apk"
    const val EXTRA_SOURCES = "sources"
    const val EXTRA_MESSAGE = "message"

    fun progressIntent(context: Context, fraction: Float, step: String) = Intent(ACTION_PROGRESS).apply {
        setPackage(context.packageName)
        putExtra(EXTRA_FRACTION, fraction)
        putExtra(EXTRA_STEP, step)
    }

    fun lineIntent(context: Context, line: String) = Intent(ACTION_LINE).apply {
        setPackage(context.packageName)
        putExtra(EXTRA_LINE, line)
    }

    fun doneIntent(context: Context, out: BuildOutput) = Intent(ACTION_DONE).apply {
        setPackage(context.packageName)
        putExtra(EXTRA_OK, out.ok)
        putExtra(EXTRA_APK, out.apk?.absolutePath)
        putExtra(EXTRA_SOURCES, out.sources?.absolutePath)
        putExtra(EXTRA_MESSAGE, out.message)
        putExtra(EXTRA_LINE, out.log.absolutePath)
    }

    fun register(context: Context, receiver: BroadcastReceiver) {
        val filter = IntentFilter().apply {
            addAction(ACTION_PROGRESS); addAction(ACTION_LINE); addAction(ACTION_DONE)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }
}

class BuildProcessActivity : ComponentActivity() {

    private var engine: BuildEngine? = null

    private val cancelReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            engine?.cancel()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val title = intent.getStringExtra(BuildProtocol.EXTRA_TITLE) ?: "design"
        val docJson = intent.getStringExtra(BuildProtocol.EXTRA_DOC) ?: ""
        val variant = intent.getStringExtra(BuildProtocol.EXTRA_VARIANT) ?: "debug"
        val kind = intent.getStringExtra(BuildProtocol.EXTRA_KIND) ?: BuildRequest.KIND_APK
        val pkg = intent.getStringExtra(BuildProtocol.EXTRA_PACKAGE) ?: "ai.m3ecanvas.design"
        val versionName = intent.getStringExtra(BuildProtocol.EXTRA_VERSION_NAME) ?: "1.0"
        val versionCode = intent.getIntExtra(BuildProtocol.EXTRA_VERSION_CODE, 1)
        val appName = intent.getStringExtra(BuildProtocol.EXTRA_APP_NAME) ?: ""
        val orientation = intent.getStringExtra(BuildProtocol.EXTRA_ORIENTATION)?.ifBlank { null }
        val keyAlias = intent.getStringExtra(BuildProtocol.EXTRA_KEY_ALIAS)?.ifBlank { null }
        val keyPassword = intent.getStringExtra(BuildProtocol.EXTRA_KEY_PASSWORD)
        val iconMark = intent.getStringExtra(BuildProtocol.EXTRA_ICON_MARK) ?: "GearLayers"
        val workspaceDir = intent.getStringExtra(BuildProtocol.EXTRA_WORKSPACE)?.ifBlank { null }
        val engine = BuildEngine(this)
        this.engine = engine
        ContextCompat.registerReceiver(
            this, cancelReceiver, IntentFilter(BuildProtocol.ACTION_CANCEL), ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        Thread {
            val out = engine.build(
                BuildRequest(
                    title = title,
                    docJson = docJson,
                    variant = variant,
                    kind = kind,
                    packageName = pkg,
                    versionCode = versionCode,
                    versionName = versionName,
                    appName = appName,
                    orientation = orientation,
                    keyAlias = keyAlias,
                    keyPassword = keyPassword,
                    iconMark = iconMark,
                    workspaceDir = workspaceDir,
                    protect = intent.getBooleanExtra(BuildProtocol.EXTRA_PROTECT, true),
                    keySource = intent.getStringExtra(BuildProtocol.EXTRA_KEY_SOURCE) ?: ai.m3ecanvas.core.Seal.KEY_SIGNATURE,
                    onTamper = intent.getStringExtra(BuildProtocol.EXTRA_ON_TAMPER) ?: ai.m3ecanvas.core.Seal.TAMPER_LOG,
                ),
                onProgress = { fraction, step -> sendBroadcast(BuildProtocol.progressIntent(this, fraction, step)) },
                onLine = { line -> sendBroadcast(BuildProtocol.lineIntent(this, line)) },
            )
            sendBroadcast(BuildProtocol.doneIntent(this, out))
            runOnUiThread { finish() }
        }.start()
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(cancelReceiver) }
        super.onDestroy()
    }
}
