package ai.m3ecanvas.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import ai.m3ecanvas.ui.components.AppDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import ai.m3ecanvas.ui.components.AppField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import ai.m3ecanvas.ui.components.TextPill
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.m3ecanvas.build.BuildCapabilities
import ai.m3ecanvas.build.BuildProtocol
import ai.m3ecanvas.build.BuildRequest
import ai.m3ecanvas.build.SigningKeys
import ai.m3ecanvas.build.SigningKeyInfo
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.data.BuildSettings
import ai.m3ecanvas.install.ApkInstaller
import ai.m3ecanvas.install.InstallState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.components.Capsule
import ai.m3ecanvas.ui.components.IconBtn
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.components.PrimaryCapsule
import ai.m3ecanvas.ui.components.SectionTitle
import java.io.File

/**
 * The build screen. It shows what this device can actually build, takes the few values an app needs,
 * starts the build in the other process, follows its log and progress, cancels it, and installs or
 * shares the result.
 */
@Composable
fun BuildScreen(model: AppModel) {
    val s = model.strings
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val doc = model.doc

    var settings by remember(model.settings.build) { mutableStateOf(model.settings.build) }
    var fraction by remember { mutableStateOf(0f) }
    var step by remember { mutableStateOf("") }
    var building by remember { mutableStateOf(false) }
    var lines by remember { mutableStateOf(listOf<String>()) }
    var artifact by remember { mutableStateOf<File?>(null) }
    var sources by remember { mutableStateOf<File?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var openMessage by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    var keys by remember { mutableStateOf(SigningKeys.list(context)) }
    var keyPassword by remember { mutableStateOf("") }
    var creatingKey by remember { mutableStateOf(false) }
    var newAlias by remember { mutableStateOf("release") }
    var newPassword by remember { mutableStateOf("") }
    var keyError by remember { mutableStateOf<String?>(null) }
    var copied by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val capabilities = remember { BuildCapabilities.of(context) }
    val install by ApkInstaller.state.collectAsState()
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    /* coming back from the one permission screen resumes the install by itself */
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) ApkInstaller.resume(context)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    fun save(next: BuildSettings) {
        settings = next
        model.setBuild(next)
    }

    val receiver = remember {
        object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    BuildProtocol.ACTION_PROGRESS -> {
                        fraction = intent.getFloatExtra(BuildProtocol.EXTRA_FRACTION, fraction)
                        step = intent.getStringExtra(BuildProtocol.EXTRA_STEP) ?: step
                    }
                    BuildProtocol.ACTION_LINE -> {
                        val line = intent.getStringExtra(BuildProtocol.EXTRA_LINE) ?: return
                        lines = lines + line
                    }
                    BuildProtocol.ACTION_DONE -> {
                        building = false
                        val ok = intent.getBooleanExtra(BuildProtocol.EXTRA_OK, false)
                        artifact = intent.getStringExtra(BuildProtocol.EXTRA_APK)?.let { File(it) }
                        sources = intent.getStringExtra(BuildProtocol.EXTRA_SOURCES)?.let { File(it) }
                        error = if (ok) null else intent.getStringExtra(BuildProtocol.EXTRA_MESSAGE)
                        note = if (ok) {
                            if (settings.kind == BuildRequest.KIND_PROJECT) s.capProject
                            else if (settings.keyAlias.isBlank()) s.signedWithDebugKey else s.signedWithKey
                        } else null
                        fraction = if (ok) 1f else fraction
                    }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        BuildProtocol.register(context, receiver)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) listState.animateScrollToItem(lines.size - 1)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBtn(M3Icons.of("arrow_back"), s.back, { model.go(if (doc != null) Route.Designer else Route.Projects) })
                Text(s.buildApk, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 8.dp).weight(1f))
                IconBtn(M3Icons.of("content_copy"), s.copyLog, {
                    clipboard.setText(AnnotatedString(lines.joinToString("\n")))
                    copied = true
                })
            }
        },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(horizontal = 12.dp)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Text(s.buildSubtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                SectionTitle(s.buildTitle)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Capsule(s.kindApk, { save(settings.copy(kind = BuildRequest.KIND_APK)) }, selected = settings.kind == BuildRequest.KIND_APK)
                    Capsule(s.kindProject, { save(settings.copy(kind = BuildRequest.KIND_PROJECT)) }, selected = settings.kind == BuildRequest.KIND_PROJECT)
                    Capsule(s.kindBundle, { save(settings.copy(kind = BuildRequest.KIND_BUNDLE)) }, selected = settings.kind == BuildRequest.KIND_BUNDLE)
                }
                if (settings.kind == BuildRequest.KIND_APK) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Capsule(s.debug, { save(settings.copy(variant = "debug")) }, selected = settings.variant == "debug")
                        Capsule(s.release, { save(settings.copy(variant = "release")) }, selected = settings.variant == "release")
                    }
                }

                if (settings.kind == BuildRequest.KIND_APK) {
                    SectionTitle(s.buildSettings)
                    AppField(
                        value = settings.packageName.ifBlank { suggestedPackage(doc?.title) },
                        onValueChange = { save(settings.copy(packageName = it.trim())) },
                        label = { Text(s.packageName) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppField(
                            value = settings.versionName,
                            onValueChange = { save(settings.copy(versionName = it.trim())) },
                            label = { Text(s.versionName) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        AppField(
                            value = settings.versionCode.toString(),
                            onValueChange = { v -> v.toIntOrNull()?.let { save(settings.copy(versionCode = it)) } },
                            label = { Text(s.versionCode) },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(120.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(s.orientation, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Capsule(s.orientationAuto, { save(settings.copy(orientation = "")) }, selected = settings.orientation.isBlank())
                        Capsule(s.orientationPortrait, { save(settings.copy(orientation = "portrait")) }, selected = settings.orientation == "portrait")
                        Capsule(s.orientationLandscape, { save(settings.copy(orientation = "landscape")) }, selected = settings.orientation == "landscape")
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(s.iconMark, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Capsule(s.markGearLayers, { save(settings.copy(iconMark = "GearLayers")) }, selected = settings.iconMark == "GearLayers")
                        Capsule(s.markLayers, { save(settings.copy(iconMark = "Layers")) }, selected = settings.iconMark == "Layers")
                        Capsule(s.markCircle, { save(settings.copy(iconMark = "Circle")) }, selected = settings.iconMark == "Circle")
                    }

                    SectionTitle(s.signingKey)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Capsule(s.debug, { save(settings.copy(keyAlias = "")); keyPassword = "" }, selected = settings.keyAlias.isBlank())
                        keys.filterNot { it.isDebug }.forEach { key ->
                            Capsule(key.alias, { save(settings.copy(keyAlias = key.alias)) }, selected = settings.keyAlias == key.alias)
                        }
                        Capsule(s.createKey, { creatingKey = true }, tonal = true, icon = M3Icons.of("add"))
                    }
                    if (settings.keyAlias.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        AppField(
                            value = keyPassword,
                            onValueChange = { keyPassword = it },
                            label = { Text(s.keyPassword) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    SectionTitle(s.libraries)
                    Text(
                        s.librariesNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ai.m3ecanvas.core.Libraries.ALL.forEach { spec ->
                        val on = spec.id in (doc?.libraries ?: emptyList())
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .clickable { model.toggleLibrary(spec.id) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(spec.name, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    spec.adds,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(checked = on, onCheckedChange = null)
                        }
                    }

                    SectionTitle(s.protectTitle)
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .clickable { save(settings.copy(protect = !settings.protect)) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(s.protectToggle, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = settings.protect, onCheckedChange = null)
                    }
                    Text(
                        s.protectStrength,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (settings.protect) {
                        Spacer(Modifier.height(8.dp))
                        Text(s.keySource, style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Capsule(s.keySignature, { save(settings.copy(keySource = "signature")) }, selected = settings.keySource == "signature")
                            Capsule(s.keyEmbedded, { save(settings.copy(keySource = "embedded")) }, selected = settings.keySource == "embedded")
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(s.onTamper, style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Capsule(s.tamperLog, { save(settings.copy(onTamper = "log")) }, selected = settings.onTamper == "log")
                            Capsule(s.tamperSilent, { save(settings.copy(onTamper = "silent")) }, selected = settings.onTamper == "silent")
                            Capsule(s.tamperCrash, { save(settings.copy(onTamper = "crash")) }, selected = settings.onTamper == "crash")
                        }
                        Text(
                            s.protectLimit,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    } else {
                        Text(
                            s.noKeyDebugHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }

                SectionTitle(s.capabilities)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(12.dp)) {
                        capabilities.forEach { cap ->
                            val label = when (cap.key) {
                                "apk" -> s.capApk
                                "check" -> s.capCheck
                                "project" -> s.capProject
                                else -> s.capBundle
                            }
                            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    M3Icons.of(if (cap.ready) "check_circle" else "info"),
                                    null,
                                    Modifier.size(16.dp),
                                    tint = if (cap.ready) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                if (building) {
                    LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${(fraction * 100).toInt()}% · $step", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                        Capsule(s.cancelBuild, { context.sendBroadcast(Intent(BuildProtocol.ACTION_CANCEL).setPackage(context.packageName)) })
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryCapsule(s.startBuild, {
                            val d = doc
                            if (d == null) {
                                model.announce(s.designEmpty)
                            } else if (settings.kind == BuildRequest.KIND_APK && settings.keyAlias.isNotBlank() && keyPassword.isBlank()) {
                                model.announce(s.keyPassword)
                            } else {
                                lines = emptyList()
                                error = null
                                note = null
                                artifact = null
                                fraction = 0f
                                step = ""
                                building = true
                                val pkg = settings.packageName.ifBlank { suggestedPackage(d.title) }
                                if (settings.kind == BuildRequest.KIND_APK) save(settings.copy(packageName = pkg))
                                val intent = Intent(context, ai.m3ecanvas.build.BuildProcessActivity::class.java).apply {
                                    putExtra(BuildProtocol.EXTRA_TITLE, d.title.ifBlank { "design" })
                                    putExtra(BuildProtocol.EXTRA_DOC, DocJson.encodeToString(ai.m3ecanvas.core.Doc.serializer(), d))
                                    putExtra(BuildProtocol.EXTRA_VARIANT, settings.variant)
                                    putExtra(BuildProtocol.EXTRA_KIND, settings.kind)
                                    putExtra(BuildProtocol.EXTRA_PACKAGE, pkg)
                                    putExtra(BuildProtocol.EXTRA_VERSION_NAME, settings.versionName)
                                    putExtra(BuildProtocol.EXTRA_VERSION_CODE, settings.versionCode)
                                    putExtra(BuildProtocol.EXTRA_APP_NAME, d.title)
                                    putExtra(BuildProtocol.EXTRA_ORIENTATION, settings.orientation)
                                    putExtra(BuildProtocol.EXTRA_KEY_ALIAS, settings.keyAlias)
                                    putExtra(BuildProtocol.EXTRA_KEY_PASSWORD, keyPassword)
                                    putExtra(BuildProtocol.EXTRA_ICON_MARK, settings.iconMark)
                                    putExtra(BuildProtocol.EXTRA_PROTECT, settings.protect)
                                    putExtra(BuildProtocol.EXTRA_KEY_SOURCE, settings.keySource)
                                    putExtra(BuildProtocol.EXTRA_ON_TAMPER, settings.onTamper)
                                    putExtra(
                                        BuildProtocol.EXTRA_WORKSPACE,
                                        model.workspace()?.root?.absolutePath?.takeIf { model.workspace()?.ready() == true },
                                    )
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                        }, icon = M3Icons.of("install_mobile"))
                        artifact?.let { file ->
                            if (settings.kind == BuildRequest.KIND_APK) {
                                Capsule(s.install, {
                                    ApkInstaller.reset()
                                    ApkInstaller.install(context, file)
                                }, tonal = true)
                                Capsule(s.share, { shareFile(context, file, "application/vnd.android.package-archive", s.share) }, tonal = true)
                            } else {
                                Capsule(s.share, { shareFile(context, file, "application/zip", s.share) }, tonal = true)
                            }
                        }
                        if (sources != null && artifact == null) {
                            Capsule(s.shareSources, {
                                val src = sources ?: return@Capsule
                                val zip = zipFolder(src, File(context.cacheDir, "${src.name}.zip"))
                                shareFile(context, zip, "application/zip", s.share)
                            }, tonal = true)
                        }
                    }
                }

                InstallCard(
                    state = install,
                    strings = s,
                    onOpen = {
                        openMessage = when (ApkInstaller.openInstalled(context)) {
                            ApkInstaller.OpenResult.Started -> null
                            ApkInstaller.OpenResult.NotInstalled -> s.openNotInstalled
                            ApkInstaller.OpenResult.NoLauncher -> s.openNoLauncher
                            ApkInstaller.OpenResult.Refused -> s.openRefused
                        }
                    },
                    onRetry = { artifact?.let { ApkInstaller.install(context, it) } },
                    onDismiss = { ApkInstaller.reset() },
                )

                openMessage?.let {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    ) {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(10.dp))
                    }
                }

                error?.let {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    ) {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(10.dp))
                    }
                }
                artifact?.let {
                    Text("${s.artifact}: ${it.name} · ${it.length() / 1024} KB", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                    note?.let { n -> Text(n, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }

                SectionTitle(s.buildLog, trailing = {
                    TextPill(onClick = {
                        clipboard.setText(AnnotatedString(lines.joinToString("\n")))
                        copied = true
                    }) { Text(if (copied) s.copied else s.copyLog) }
                })
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                ) {
                    LazyColumn(state = listState, contentPadding = PaddingValues(8.dp)) {
                        items(lines) { line ->
                            Text(
                                line,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (creatingKey) {
        AppDialog(
            onDismissRequest = { creatingKey = false },
            title = { Text(s.createKey) },
            text = {
                Column {
                    AppField(
                        value = newAlias,
                        onValueChange = { newAlias = it.trim() },
                        label = { Text(s.keyAlias) },
                        singleLine = true,
                    )
                    Spacer(Modifier.height(6.dp))
                    AppField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text(s.keyPassword) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    keyError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            },
            confirmButton = {
                TextPill(onClick = {
                    runCatching { SigningKeys.create(context, newAlias, newPassword, "Bannaa Studio $newAlias") }
                        .onSuccess {
                            keys = SigningKeys.list(context)
                            save(settings.copy(keyAlias = newAlias))
                            keyPassword = newPassword
                            keyError = null
                            creatingKey = false
                            model.announce(s.keyCreated)
                        }
                        .onFailure { keyError = it.message ?: s.keyFailed }
                }) { Text(s.create) }
            },
            dismissButton = { TextPill(onClick = { creatingKey = false }) { Text(s.cancel) } },
        )
    }
}

/** a package name the user can keep or change, made from the project's title */
fun suggestedPackage(title: String?): String {
    val slug = (title ?: "").lowercase().replace(Regex("[^a-z0-9]+"), "").ifBlank { "design" }
    return "ai.m3ecanvas.$slug"
}

private fun shareFile(context: Context, file: File, type: String, title: String) {
    val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".files", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        this.type = type
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private fun zipFolder(source: File, zip: File): File {
    java.util.zip.ZipOutputStream(zip.outputStream()).use { out ->
        source.walkTopDown().filter { it.isFile }.forEach { f ->
            val name = f.relativeTo(source).invariantSeparatorsPath
            out.putNextEntry(java.util.zip.ZipEntry(name))
            f.inputStream().use { it.copyTo(out) }
            out.closeEntry()
        }
    }
    return zip
}

/**
 * The install row. It lives on the build screen, under the artifact, because that is where the person
 * already is: the system dialog opens on top of it, the progress is here, and the way out is a button
 * on the same card.
 */
@Composable
private fun InstallCard(
    state: InstallState,
    strings: ai.m3ecanvas.core.Strings,
    onOpen: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (state is InstallState.Idle) return
    val s = strings
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = when (state) {
            is InstallState.Failed -> MaterialTheme.colorScheme.errorContainer
            is InstallState.Installed -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    M3Icons.of(
                        when (state) {
                            is InstallState.Installed -> "check_circle"
                            is InstallState.Failed -> "error"
                            else -> "install_mobile"
                        },
                    ),
                    null,
                    Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    when (state) {
                        is InstallState.NeedsPermission -> s.installPermissionTitle
                        is InstallState.Copying -> s.installCopying
                        is InstallState.AskingUser -> s.installAskingUser
                        is InstallState.Installed -> "${s.installDone} · ${state.label}"
                        is InstallState.Failed -> s.installFailed
                        InstallState.Idle -> ""
                    },
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
            }
            when (state) {
                is InstallState.NeedsPermission -> Text(
                    s.installPermissionBody,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 6.dp),
                )
                is InstallState.Copying -> LinearProgressIndicator(
                    progress = { state.progress },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                is InstallState.Failed -> {
                    Text(
                        failureText(state.reason, s) + if (state.detail.isNotBlank()) " — ${state.detail}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Capsule(s.installRetry, onRetry, tonal = true)
                        Capsule(s.close, onDismiss)
                    }
                }
                is InstallState.Installed -> Row(
                    Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PrimaryCapsule(s.open, onOpen)
                    Capsule(s.close, onDismiss, tonal = true)
                }
                else -> Unit
            }
        }
    }
}

/** why the system refused, in the interface language; kept here because core is shared with :runtime */
private fun failureText(f: ai.m3ecanvas.install.InstallFailure, s: ai.m3ecanvas.core.Strings): String = when (f) {
    ai.m3ecanvas.install.InstallFailure.Blocked ->
        s.t("Android blocked an install from this source", "أندرويد منع التثبيت من هذا المصدر", "Android заблокировал установку из этого источника")
    ai.m3ecanvas.install.InstallFailure.Aborted ->
        s.t("The install was cancelled", "أُلغي التثبيت", "Установка отменена")
    ai.m3ecanvas.install.InstallFailure.Invalid ->
        s.t("The file is not a valid Android package", "الملف غير صالح كحزمة أندرويد", "Файл не является допустимым пакетом Android")
    ai.m3ecanvas.install.InstallFailure.Conflict ->
        s.t("Another copy is installed with a different signature", "نسخة أخرى من التطبيق مثبّتة بتوقيع مختلف", "Другая копия установлена с иной подписью")
    ai.m3ecanvas.install.InstallFailure.Storage ->
        s.t("There is not enough space", "لا مساحة كافية", "Недостаточно места")
    ai.m3ecanvas.install.InstallFailure.Incompatible ->
        s.t("The package does not match this device", "الحزمة لا تناسب هذا الجهاز", "Пакет не подходит этому устройству")
    ai.m3ecanvas.install.InstallFailure.Unknown ->
        s.t("The system gave no clear reason", "سبب غير معروف من النظام", "Система не назвала причину")
}
