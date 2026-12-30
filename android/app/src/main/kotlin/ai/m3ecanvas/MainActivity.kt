package ai.m3ecanvas

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.App as M3EApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    /** a .bnaa handed to the app from a file manager or a chat, waiting to be opened */
    private val incoming = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        incoming.value = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.data
        setContent {
            val model: AppModel = viewModel()
            /* the window is painted before the first frame, in the colour the settings ask for, so
               opening the app never flashes a white (or purple) rectangle first */
            ai.m3ecanvas.ui.theme.WindowChrome(model)
            M3EApp(model)
            IncomingPackage(model, incoming.value) { incoming.value = null }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_VIEW) incoming.value = intent.data
    }
}

/**
 * Opens a package the system handed over: the bytes are read off the uri and put back as a project,
 * so tapping a `.bnaa` in a file manager lands in the studio with that project open.
 */
@Composable
private fun IncomingPackage(model: AppModel, uri: Uri?, onDone: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(uri) {
        if (uri == null) return@LaunchedEffect
        val read = withContext(Dispatchers.IO) {
            val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            val name = runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (i >= 0 && c.moveToFirst()) c.getString(i) else null
                }
            }.getOrNull() ?: uri.lastPathSegment
            bytes to name
        }
        val bytes = read.first
        if (bytes == null) model.notice = model.strings.importFailed else model.importFile(bytes, read.second)
        onDone()
    }
}
