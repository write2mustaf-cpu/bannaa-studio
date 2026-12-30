package ai.m3ecanvas.runtime

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.core.paletteOf

/**
 * The activity a built APK starts. It reads the design that was packaged beside it and hands it to
 * [DesignView]; there is no editor, no network and nothing to download.
 */
open class RuntimeActivity : Activity() {

    private var view: DesignView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)

        val doc = readDesign()
        if (doc == null || doc.frames.isEmpty()) {
            setContentView(missingDesignView())
            return
        }
        val palette = paletteOf(doc.paletteKey, doc.customPalette, doc.themeOrDefault)
        window.statusBarColor = Color.parseColor(palette.surface)
        window.navigationBarColor = Color.parseColor(palette.surface)
        window.decorView.systemUiVisibility = if (doc.themeOrDefault.dark) 0 else View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        view = DesignView(this, doc).also { setContentView(it) }
    }

    /**
     * A sealed build carries no readable design: it is opened after the app has checked itself.
     * A build from before the seal still has the plain file, so both are read here.
     */
    protected open fun readDesign(): Doc? {
        SealedDesign.open(this)?.let { return SealedDesign.designWithPictures(it) }
        return runCatching {
            assets.open("m3e/design.json").use { DocJson.decodeFromString<Doc>(it.readBytes().decodeToString()) }
        }.getOrNull()
    }

    private fun missingDesignView() = android.widget.TextView(this).apply {
        text = "This app was built without a design."
        setPadding(48, 48, 48, 48)
    }

    @Deprecated("the runtime targets API 29+, where the platform still calls this")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        if (requestCode == DesignView.PICK_IMAGE) {
            view?.onImagePicked(if (resultCode == RESULT_OK) data?.data else null)
            return
        }
        super.onActivityResult(requestCode, resultCode, data)
    }

    override fun onBackPressed() {
        val v = view
        if (v != null && v.back()) return
        super.onBackPressed()
    }
}
