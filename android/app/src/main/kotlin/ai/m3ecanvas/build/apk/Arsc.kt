package ai.m3ecanvas.build.apk

/**
 * The compiled resource table. A built app needs three things from it: its name, its launcher icon,
 * and the ids the manifest refers to. That is a small, fixed table, so it is written directly instead
 * of linked by aapt2 — which cannot run on a phone.
 */
object Arsc {

    const val PKG_ID = 0x7f
    const val TYPE_STRING_ID = 1
    const val TYPE_MIPMAP_ID = 2

    val APP_NAME = PKG_ID shl 24 or (TYPE_STRING_ID shl 16)
    val APP_ICON = PKG_ID shl 24 or (TYPE_MIPMAP_ID shl 16)

    const val ICON_PATH = "res/mipmap/ic_launcher.png"

    fun write(packageName: String, appName: String): ByteArray {
        val values = stringPool(listOf(appName, ICON_PATH))
        val typeStrings = stringPool(listOf("string", "mipmap"))
        val keyStrings = stringPool(listOf("app_name", "ic_launcher"))

        val stringSpec = typeSpec(TYPE_STRING_ID, 1)
        val stringType = typeChunk(TYPE_STRING_ID, keyIndex = 0, valueIndex = 0)
        val mipmapSpec = typeSpec(TYPE_MIPMAP_ID, 1)
        val mipmapType = typeChunk(TYPE_MIPMAP_ID, keyIndex = 1, valueIndex = 1)

        val pkgBody = Writer(1024)
        pkgBody.u32(PKG_ID)
        pkgBody.bytes(utf16Fixed(packageName, 128))
        pkgBody.u32(288).u32(0)
        pkgBody.u32(288 + typeStrings.size).u32(0).u32(0)
        pkgBody.bytes(typeStrings)
        pkgBody.bytes(keyStrings)
        pkgBody.bytes(stringSpec)
        pkgBody.bytes(stringType)
        pkgBody.bytes(mipmapSpec)
        pkgBody.bytes(mipmapType)

        val body = Writer(2048)
        body.bytes(values)
        body.bytes(chunk(TYPE_TABLE_PACKAGE, 288, pkgBody.toByteArray()))
        return chunk(TYPE_TABLE, 12, header(tablePackages = 1) + body.toByteArray())
    }

    private fun header(tablePackages: Int): ByteArray = Writer(4).u32(tablePackages).toByteArray()

    private fun utf16Fixed(s: String, chars: Int): ByteArray {
        val w = Writer(chars * 2)
        for (i in 0 until chars) w.u16(if (i < s.length) s[i].code else 0)
        return w.toByteArray()
    }

    private fun typeSpec(typeId: Int, entryCount: Int): ByteArray {
        val body = Writer(16)
        body.u8(typeId).u8(0).u16(0).u32(entryCount)
        repeat(entryCount) { body.u32(0) }
        return chunk(TYPE_TABLE_TYPE_SPEC, 16, body.toByteArray())
    }

    private fun typeChunk(typeId: Int, keyIndex: Int, valueIndex: Int): ByteArray {
        val config = Writer(64)
        config.u32(64)
        while (config.size < 64) config.u32(0)

        val headerSize = 20 + 64
        val entryCount = 1
        val entriesStart = headerSize + entryCount * 4

        val entry = Writer(16)
        entry.u16(8).u16(0).u32(keyIndex)
        entry.u16(8).u8(0).u8(TYPE_STRING).u32(valueIndex)

        val body = Writer(headerSize + 4 + 16)
        body.u8(typeId).u8(0).u16(0).u32(entryCount).u32(entriesStart)
        body.bytes(config.toByteArray())
        body.u32(0) /* the one entry sits at offset zero */
        body.bytes(entry.toByteArray())
        return chunk(TYPE_TABLE_TYPE, headerSize, body.toByteArray())
    }
}
