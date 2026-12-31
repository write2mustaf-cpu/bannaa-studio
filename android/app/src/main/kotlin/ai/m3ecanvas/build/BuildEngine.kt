package ai.m3ecanvas.build

import android.content.Context
import android.util.Log
import ai.m3ecanvas.build.apk.ApkAssembler
import ai.m3ecanvas.build.apk.Png
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.core.paletteOf
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class BuildRequest(
    val title: String,
    val docJson: String,
    val variant: String = "debug",
    val kind: String = KIND_APK,
    val packageName: String = "ai.m3ecanvas.design",
    val versionCode: Int = 1,
    val versionName: String = "1.0",
    val appName: String = "",
    val orientation: String? = null,
    val keyAlias: String? = null,
    val keyPassword: String? = null,
    val iconMark: String = "GearLayers",
    /** the project's own files, when the person has edited them: they win over a fresh generation */
    val workspaceDir: String? = null,
    /** seal the design and the pictures, and make the built app check itself before it draws */
    val protect: Boolean = true,
    /** [Seal.KEY_SIGNATURE] or [Seal.KEY_EMBEDDED] */
    val keySource: String = ai.m3ecanvas.core.Seal.KEY_SIGNATURE,
    /** [Seal.TAMPER_LOG], [Seal.TAMPER_SILENT] or [Seal.TAMPER_CRASH] */
    val onTamper: String = ai.m3ecanvas.core.Seal.TAMPER_LOG,
) {
    companion object {
        const val KIND_APK = "apk"
        const val KIND_PROJECT = "project"
        const val KIND_BUNDLE = "bundle"
    }
}

data class BuildOutput(
    val ok: Boolean,
    val apk: File?,
    val sources: File?,
    val log: File,
    val message: String,
)

/**
 * The in-app build.
 *
 * It always writes the design out as a complete Android Studio project first, so nothing is ever
 * lost. An APK is then assembled on the device: the manifest and the resource table are written byte
 * by byte, the runtime dex that ships inside this app is carried over, and apksig signs the result.
 * That path needs no compiler, no aapt2 and no network — which is the only way a phone can make an
 * installable app by itself.
 *
 * An AAB is not produced here: it is a protobuf bundle only bundletool (a JVM tool) can write. The
 * build says so instead of pretending, and hands over the project Gradle turns into one.
 */
class BuildEngine(private val context: Context) {

    /** how many finished builds stay on disk */
    private val keepBuilds = 5

    private val logLines = mutableListOf<String>()
    private var cancelled = false

    fun cancel() {
        cancelled = true
    }

    private fun log(line: String, onLine: (String) -> Unit) {
        Log.d("M3EBuild", line)
        logLines += line
        onLine(line)
    }

    private fun checkCancelled() {
        if (cancelled) throw IllegalStateException("build cancelled")
    }

    /**
     * Every build keeps its APK, its log and its exported project — about nine megabytes each — so
     * the folder grows without a limit and the phone fills up. The five newest are kept: enough to
     * go back to a build that worked, not enough to matter.
     */
    private fun pruneOldBuilds() {
        val dir = File(context.filesDir, "builds")
        val olds = dir.listFiles()?.filter { it.isDirectory }?.sortedByDescending { it.name }?.drop(keepBuilds)
            ?: return
        for (old in olds) runCatching { old.deleteRecursively() }
    }

    fun build(request: BuildRequest, onProgress: (Float, String) -> Unit, onLine: (String) -> Unit): BuildOutput {
        val stamp = System.currentTimeMillis()
        pruneOldBuilds()
        val root = File(context.filesDir, "builds/${request.kind}-$stamp").apply { mkdirs() }
        val logFile = File(root, "build.log")

        return try {
            log("Bannaa Studio — ${request.kind} / ${request.variant}", onLine)
            onProgress(0.05f, "reading the design")
            val doc: Doc = DocJson.decodeFromString(Doc.serializer(), request.docJson)
            for (spec in ai.m3ecanvas.core.Libraries.chosen(doc.libraries)) {
                log(ai.m3ecanvas.core.Libraries.inAppNote(spec), onLine)
            }
            checkCancelled()

            /* a library's code has to arrive before the APK is assembled, and the log says what came */
            val fetched = fetchLibraries(doc, root, onLine)
            checkCancelled()

            onProgress(0.15f, "writing the Android Studio project")
            val srcRoot = File(root, "project")
            val workspace = request.workspaceDir?.let { File(it) }?.takeIf { it.isDirectory }
            val workspaceFiles = workspace?.walkTopDown()?.count { it.isFile } ?: 0
            if (workspace != null && workspaceFiles > 0) {
                /* what the person edited in the code editor is what leaves the phone */
                workspace.copyRecursively(srcRoot, overwrite = true)
                File(srcRoot, "design.json").writeText(request.docJson)
                log("project: ${srcRoot.absolutePath} — your ${workspaceFiles} file(s), design refreshed", onLine)
            } else {
                DesignSourceGen.generate(srcRoot, doc, request.variant)
                log("project: ${srcRoot.absolutePath}", onLine)
            }
            checkCancelled()

            when (request.kind) {
                BuildRequest.KIND_PROJECT -> {
                    onProgress(0.85f, "zipping the project")
                    val zip = File(root, "${slug(request)}-studio.zip")
                    zipFolder(srcRoot, zip)
                    log("project zip: ${zip.absolutePath} (${zip.length() / 1024} KB)", onLine)
                    onProgress(1f, "done")
                    BuildOutput(true, zip, srcRoot, logFile, "Android Studio project exported")
                }

                BuildRequest.KIND_BUNDLE -> {
                    log("An AAB is a protobuf bundle; writing one needs bundletool on a JVM.", onLine)
                    log("The Studio project beside this log builds the AAB with ./gradlew bundleRelease.", onLine)
                    onProgress(1f, "AAB needs bundletool")
                    BuildOutput(
                        false, null, srcRoot, logFile,
                        "An AAB cannot be written on the phone: bundletool is a JVM tool. The complete Studio project is ready — open it and run ./gradlew bundleRelease.",
                    )
                }

                else -> buildApk(request, doc, root, fetched, onProgress, onLine, logFile)
            }
        } catch (e: Exception) {
            log("failed: ${e.message}", onLine)
            BuildOutput(false, null, File(root, "project"), logFile, e.message ?: "build failed")
        } finally {
            logFile.writeText(logLines.joinToString("\n"))
        }
    }

    /**
     * Every library the design carries, downloaded with its POM graph, unpacked, and dexed when this
     * device has a dexer. The returned rows are what the APK gets; each note is already in the log.
     */
    private fun fetchLibraries(doc: Doc, root: File, onLine: (String) -> Unit): List<ai.m3ecanvas.build.FetchedLibrary> {
        val specs = ai.m3ecanvas.core.Libraries.chosen(doc.libraries)
        if (specs.isEmpty()) return emptyList()
        val dir = File(root, "libraries").apply { mkdirs() }
        val dexer = D8Dexer.find(context) ?: NoDexer
        log("libraries: ${specs.size} asked for, dexer: ${dexer.name}", onLine)
        return specs.map { spec ->
            log("library ${spec.group}:${spec.artifact}:${spec.version}", onLine)
            val one = LibraryFetch(dir, dexer).fetch(spec) { line -> log("  $line", onLine) }
            log(
                "  ${one.coordinates.size} artifact(s), ${one.jars.size} jar(s), " +
                    "${one.dex.sumOf { it.size } / 1024} KB dex, ${one.permissions.size} permission(s)",
                onLine,
            )
            one
        }
    }

    private fun buildApk(
        request: BuildRequest,
        doc: Doc,
        root: File,
        fetched: List<FetchedLibrary>,
        onProgress: (Float, String) -> Unit,
        onLine: (String) -> Unit,
        logFile: File,
    ): BuildOutput {
        val pkg = request.packageName.trim()
        if (!pkg.matches(Regex("^[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+$"))) {
            throw IllegalStateException(
                "package name \"$pkg\" is not valid: use lower case words separated by dots, like com.example.app",
            )
        }
        val appName = request.appName.ifBlank { request.title.ifBlank { "Design" } }
        val release = request.variant == "release"

        onProgress(0.3f, "collecting the runtime")
        val runtime = RuntimeDex.fromAssets(context)
        val libraryDex = fetched.flatMap { it.dex }
        val dex = runtime + libraryDex
        if (dex.isEmpty()) throw IllegalStateException("the runtime dex is missing from this build of Bannaa Studio")
        log(
            "dex: ${runtime.sumOf { it.size } / 1024} KB runtime + ${libraryDex.sumOf { it.size } / 1024} KB " +
                "library in ${dex.size} file(s)",
            onLine,
        )
        checkCancelled()

        onProgress(0.5f, "drawing the launcher icon")
        val palette = paletteOf(doc.paletteKey, doc.customPalette, doc.themeOrDefault)
        val mark = runCatching { Png.Mark.valueOf(request.iconMark) }.getOrDefault(Png.Mark.GearLayers)
        val icon = Png.icon(192, parseColor(palette.primary), parseColor(palette.onPrimary), mark)
        log("icon: 192×192 ${mark.name}", onLine)
        checkCancelled()

        onProgress(0.65f, "assembling the APK")
        /* pictures travel with the app: each file becomes an asset and the design points at the asset */
        val assets = HashMap<String, ByteArray>()
        var pictureCount = 0
        val packed = doc.copy(
            groups = doc.groups.map { g ->
                g.copy(
                    items = g.items.map { item ->
                        val src = item.src
                        val file = src?.takeIf { !it.startsWith("asset:") }?.let { File(it) }
                        if (file == null || !file.isFile) {
                            item
                        } else {
                            val name = "m3e/images/img${pictureCount++}_${file.name.replace(Regex("[^A-Za-z0-9._-]"), "_")}"
                            assets[name] = file.readBytes()
                            item.copy(src = "asset:$name")
                        }
                    },
                )
            },
        )
        if (assets.isNotEmpty()) log("pictures: ${assets.size} packed with the design", onLine)
        fetched.flatMap { it.assets.entries }.forEach { (name, data) ->
            if (name !in assets) assets[name] = data
        }
        /* what the enabled libraries need in the manifest and beside the dex */
        val enabled = doc.libs.filterValues { it.enabled }
        val libMeta = enabled.flatMap { (id, config) ->
            ai.m3ecanvas.core.LibraryManager.metaData(id, config.fields)
        }
        enabled[ai.m3ecanvas.core.LibraryManager.FIREBASE]?.fields?.get("json")
            ?.takeIf { it.isNotBlank() }
            ?.let { json ->
                assets[ai.m3ecanvas.core.GoogleServices.assetName()] = json.toByteArray()
                log("google-services.json: ${json.length / 1024} KB packed with the app", onLine)
            }
        if (libMeta.isNotEmpty()) {
            log("manifest meta-data: " + libMeta.joinToString { it.first }, onLine)
        }
        val designJson = DocJson.encodeToString(Doc.serializer(), packed)

        /* the signing key is needed before assembly now: the seal is stretched from its certificate */
        val (key, certs) = signingKey(request, onLine)
        val sealedAssets: Map<String, ByteArray>
        if (request.protect) {
            onProgress(0.72f, "sealing the design")
            val sealed = PackageSeal.apply(
                designJson = designJson,
                images = assets,
                dex = dex,
                certificate = certs.first(),
                keySource = request.keySource,
                onTamper = request.onTamper,
            )
            sealedAssets = sealed.assets
            log(
                "sealed: AES-256-GCM + HKDF-SHA256, key from ${request.keySource}, " +
                    "${sealed.assets[ai.m3ecanvas.core.Seal.PAYLOAD]?.size?.div(1024)} KB payload, " +
                    "${sealed.manifest.entries.size} digest(s) sealed in",
                onLine,
            )
            log("on tamper: ${request.onTamper}", onLine)
        } else {
            sealedAssets = assets
        }
        val unsigned = ApkAssembler.assemble(
            ApkAssembler.Input(
                packageName = pkg,
                appName = appName,
                versionCode = request.versionCode,
                versionName = request.versionName,
                debug = !release,
                designJson = if (request.protect) null else designJson,
                dexFiles = dex,
                iconPng = icon,
                assets = sealedAssets,
                orientation = request.orientation,
                permissions = fetched.flatMap { it.permissions },
                metaData = libMeta,
            ),
        )
        log("manifest: $pkg v${request.versionName} (${request.versionCode}) ${if (release) "release" else "debug"}", onLine)
        log("unsigned apk: ${unsigned.size / 1024} KB", onLine)
        checkCancelled()

        onProgress(0.8f, "signing")
        val signed = ApkAssembler.sign(unsigned, key, certs)
        log("signed: ${signed.size / 1024} KB, APK Signature Scheme v3", onLine)
        checkCancelled()

        onProgress(0.9f, "saving")
        val out = File(root, "${slug(request)}-${request.variant}.apk").apply { writeBytes(signed) }
        log("apk: ${out.absolutePath}", onLine)
        checkCancelled()

        onProgress(0.95f, "reading the apk back")
        val checks = ApkCheck.verify(
            out,
            ApkCheck.Expect(
                packageName = pkg,
                versionCode = request.versionCode,
                versionName = request.versionName,
                appName = appName,
                frameCount = doc.frames.size,
                certificates = certs,
                sealed = request.protect,
            ),
        )
        checks.forEach { c -> log("check ${c.name}: ${if (c.ok) "ok" else "FAILED"} — ${c.detail}", onLine) }
        val failed = checks.filter { !it.ok }
        if (failed.isNotEmpty()) {
            throw IllegalStateException(
                "the apk was written but does not check out: " +
                    failed.joinToString("; ") { "${it.name} — ${it.detail}" },
            )
        }
        log("the apk reads back: manifest, table, design, dex and signature all check out", onLine)
        onProgress(1f, "done")
        return BuildOutput(true, out, null, logFile, if (release) "signed with ${request.keyAlias}" else "signed with the debug key")
    }

    private fun signingKey(
        request: BuildRequest,
        onLine: (String) -> Unit,
    ): Pair<java.security.PrivateKey, List<java.security.cert.X509Certificate>> {
        val alias = request.keyAlias
        if (alias.isNullOrBlank()) {
            log("no release key chosen: using the debug key", onLine)
            return SigningKeys.debug(context)
        }
        val password = request.keyPassword ?: ""
        val loaded = runCatching { SigningKeys.load(context, alias, password) }.getOrNull()
            ?: throw IllegalStateException("cannot open the signing key \"$alias\": check its password")
        log("key: $alias ${SigningKeys.fingerprintOf(loaded.second.first())}", onLine)
        return loaded
    }

    private fun parseColor(hex: String): Int =
        runCatching { android.graphics.Color.parseColor(hex) }.getOrDefault(0xFF6750A4.toInt())

    private fun slug(request: BuildRequest): String =
        (request.appName.ifBlank { request.title }).ifBlank { "design" }
            .replace(Regex("[^A-Za-z0-9._-]+"), "-").trim('-').ifBlank { "design" }.take(40)

    private fun zipFolder(source: File, zip: File) {
        ZipOutputStream(zip.outputStream()).use { out ->
            source.walkTopDown().filter { it.isFile }.forEach { f ->
                val name = f.relativeTo(source).invariantSeparatorsPath
                out.putNextEntry(ZipEntry(name))
                f.inputStream().use { it.copyTo(out) }
                out.closeEntry()
            }
        }
    }
}

/** what this device can build, said plainly — the screens show exactly this */
data class BuildCapability(val key: String, val ready: Boolean, val detail: String)

object BuildCapabilities {

    fun of(context: Context): List<BuildCapability> {
        val dex = runCatching { RuntimeDex.fromAssets(context).size }.getOrDefault(0)
        return listOf(
            BuildCapability("apk", dex > 0, if (dex > 0) "runtime dex, $dex file(s) bundled" else "runtime dex missing"),
            BuildCapability("check", true, "manifest, table, design, dex and signature read back"),
            BuildCapability("project", true, "complete Gradle project, zipped"),
            BuildCapability(
                "libraries",
                D8Dexer.find(context) != null,
                if (D8Dexer.find(context) != null) {
                    "Maven libraries are downloaded and dexed into the APK"
                } else {
                    "Maven libraries go into the exported project; this device has no d8, so their code is not in the APK"
                },
            ),
            BuildCapability("bundle", false, "needs bundletool on a JVM; the exported project builds it"),
        )
    }
}
