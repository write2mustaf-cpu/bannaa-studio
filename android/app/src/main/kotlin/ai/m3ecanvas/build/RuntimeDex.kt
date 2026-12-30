package ai.m3ecanvas.build

import android.content.Context

/**
 * The dex a built APK runs. It is compiled with the app and shipped inside it as an asset, so the
 * builder never needs a compiler: it copies these files into the APK it writes.
 */
object RuntimeDex {

    const val DIR = "runtime"

    fun fromAssets(context: Context): List<ByteArray> {
        val names = context.assets.list(DIR)
            ?.filter { it.matches(Regex("classes\\d*\\.dex")) }
            ?.sortedBy { if (it == "classes.dex") 0 else it.filter(Char::isDigit).toIntOrNull() ?: 99 }
            ?: emptyList()
        return names.map { name -> context.assets.open("$DIR/$name").use { it.readBytes() } }
    }
}
