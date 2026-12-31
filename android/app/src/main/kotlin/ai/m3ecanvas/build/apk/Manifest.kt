package ai.m3ecanvas.build.apk

/** the manifest a built app gets: one launcher activity, the runtime class, the version the user set */
object Manifest {

    private object Id {
        const val VERSION_CODE = 0x0101021b
        const val VERSION_NAME = 0x0101021c
        const val LABEL = 0x01010001
        const val ICON = 0x01010002
        const val NAME = 0x01010003
        const val EXPORTED = 0x01010010
        const val ALLOW_BACKUP = 0x01010280
        const val SUPPORTS_RTL = 0x010103af
        const val HARDWARE_ACCELERATED = 0x010102d3
        const val DEBUGGABLE = 0x0101000f
        const val MIN_SDK = 0x0101020c
        const val TARGET_SDK = 0x01010270
        const val CONFIG_CHANGES = 0x0101001f
        const val SCREEN_ORIENTATION = 0x0101001e
        const val THEME = 0x01010000
        const val LARGE_HEAP = 0x01010281
    }

    const val LAUNCHER = "ai.m3ecanvas.runtime.RuntimeActivity"

    fun build(
        packageName: String,
        appName: String,
        versionCode: Int,
        versionName: String,
        debug: Boolean,
        minSdk: Int = 29,
        targetSdk: Int = 36,
        orientation: String? = null,
        permissions: List<String> = emptyList(),
        metaData: List<Pair<String, String>> = emptyList(),
    ): ByteArray {
        val activity = XmlNode(
            "activity",
            buildList {
                add(XmlAttr("name", Id.NAME, XmlValue.Str(LAUNCHER)))
                add(XmlAttr("exported", Id.EXPORTED, XmlValue.Bool(true)))
                add(XmlAttr("label", Id.LABEL, XmlValue.Ref(Arsc.APP_NAME)))
                add(XmlAttr("configChanges", Id.CONFIG_CHANGES, XmlValue.IntValue(0x1F80)))
                if (orientation != null) add(XmlAttr("screenOrientation", Id.SCREEN_ORIENTATION, XmlValue.Str(orientation)))
            },
            listOf(
                XmlNode(
                    "intent-filter",
                    children = listOf(
                        XmlNode("action", listOf(XmlAttr("name", Id.NAME, XmlValue.Str("android.intent.action.MAIN")))),
                        XmlNode("category", listOf(XmlAttr("name", Id.NAME, XmlValue.Str("android.intent.category.LAUNCHER")))),
                    ),
                ),
            ),
        )

        val application = XmlNode(
            "application",
            listOf(
                XmlAttr("label", Id.LABEL, XmlValue.Ref(Arsc.APP_NAME)),
                XmlAttr("icon", Id.ICON, XmlValue.Ref(Arsc.APP_ICON)),
                XmlAttr("allowBackup", Id.ALLOW_BACKUP, XmlValue.Bool(false)),
                XmlAttr("supportsRtl", Id.SUPPORTS_RTL, XmlValue.Bool(true)),
                XmlAttr("hardwareAccelerated", Id.HARDWARE_ACCELERATED, XmlValue.Bool(true)),
                XmlAttr("largeHeap", Id.LARGE_HEAP, XmlValue.Bool(true)),
                XmlAttr("debuggable", Id.DEBUGGABLE, XmlValue.Bool(debug)),
            ),
            listOf(activity) + metaData.map { (name, value) ->
                XmlNode(
                    "meta-data",
                    listOf(
                        XmlAttr("name", Id.NAME, XmlValue.Str(name)),
                        XmlAttr("value", 0, XmlValue.Str(value), androidNs = false),
                    ),
                )
            },
        )

        val root = XmlNode(
            "manifest",
            listOf(
                XmlAttr("package", 0, XmlValue.Str(packageName), androidNs = false),
                XmlAttr("versionCode", Id.VERSION_CODE, XmlValue.IntValue(versionCode)),
                XmlAttr("versionName", Id.VERSION_NAME, XmlValue.Str(versionName)),
            ),
            listOf(
                *permissions.distinct().map { name ->
                    XmlNode("uses-permission", listOf(XmlAttr("name", Id.NAME, XmlValue.Str(name))))
                }.toTypedArray(),
                XmlNode(
                    "uses-sdk",
                    listOf(
                        XmlAttr("minSdkVersion", Id.MIN_SDK, XmlValue.IntValue(minSdk)),
                        XmlAttr("targetSdkVersion", Id.TARGET_SDK, XmlValue.IntValue(targetSdk)),
                    ),
                ),
                application,
            ),
        )
        return Axml.write(root)
    }
}
