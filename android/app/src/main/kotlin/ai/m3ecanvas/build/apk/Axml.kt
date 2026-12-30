package ai.m3ecanvas.build.apk

/**
 * A binary `AndroidManifest.xml`. The platform only reads the compiled form, and no compiler is
 * available on a phone, so the builder writes that form itself: a string pool, the resource map that
 * gives the `android:` attributes their ids, and the element chunks.
 */
data class XmlAttr(val name: String, val resId: Int, val value: XmlValue, val androidNs: Boolean = true)

sealed interface XmlValue {
    data class Str(val v: String) : XmlValue
    data class IntValue(val v: Int) : XmlValue
    data class Bool(val v: Boolean) : XmlValue
    data class Ref(val id: Int) : XmlValue
}

data class XmlNode(
    val name: String,
    val attrs: List<XmlAttr> = emptyList(),
    val children: List<XmlNode> = emptyList(),
)

object Axml {

    const val ANDROID_NS = "http://schemas.android.com/apk/res/android"

    fun write(root: XmlNode): ByteArray {
        /* attribute names come first: the resource map is indexed by string pool position */
        val attrNames = LinkedHashMap<String, Int>()
        fun collect(n: XmlNode) {
            n.attrs.forEach { if (it.androidNs) attrNames.putIfAbsent(it.name, it.resId) }
            n.children.forEach(::collect)
        }
        collect(root)

        val pool = mutableListOf<String>()
        val index = HashMap<String, Int>()
        fun intern(s: String): Int = index.getOrPut(s) { pool.add(s); pool.size - 1 }

        attrNames.keys.forEach { intern(it) }
        val attrCount = attrNames.size
        val prefix = intern("android")
        val uri = intern(ANDROID_NS)

        fun collectStrings(n: XmlNode) {
            intern(n.name)
            n.attrs.forEach { a -> if (a.value is XmlValue.Str) intern(a.value.v) }
            n.children.forEach(::collectStrings)
        }
        collectStrings(root)

        val nodes = Writer(8192)
        fun startNamespace() {
            val body = Writer(8)
            body.u32(prefix).u32(uri)
            nodes.bytes(node(TYPE_XML_START_NAMESPACE, body.toByteArray()))
        }

        fun endNamespace() {
            val body = Writer(8)
            body.u32(prefix).u32(uri)
            nodes.bytes(node(TYPE_XML_END_NAMESPACE, body.toByteArray()))
        }

        fun end(n: XmlNode) {
            val body = Writer(8)
            body.u32(0xFFFFFFFF.toInt()).u32(intern(n.name))
            nodes.bytes(node(TYPE_XML_END_ELEMENT, body.toByteArray()))
        }

        fun start(n: XmlNode) {
            val body = Writer(64)
            body.u32(0xFFFFFFFF.toInt()).u32(intern(n.name))
            body.u16(20).u16(20).u16(n.attrs.size).u16(0).u16(0).u16(0)
            n.attrs.forEach { a ->
                body.u32(if (a.androidNs) uri else 0xFFFFFFFF.toInt())
                body.u32(intern(a.name))
                when (val v = a.value) {
                    is XmlValue.Str -> body.u32(intern(v.v)).u16(8).u8(0).u8(TYPE_STRING).u32(intern(v.v))
                    is XmlValue.IntValue -> body.u32(NO_ENTRY).u16(8).u8(0).u8(TYPE_INT_DEC).u32(v.v)
                    is XmlValue.Bool -> body.u32(NO_ENTRY).u16(8).u8(0).u8(TYPE_INT_BOOLEAN).u32(if (v.v) 1 else 0)
                    is XmlValue.Ref -> body.u32(NO_ENTRY).u16(8).u8(0).u8(TYPE_REFERENCE).u32(v.id)
                }
            }
            nodes.bytes(node(TYPE_XML_START_ELEMENT, body.toByteArray()))
            n.children.forEach { start(it); end(it) }
        }

        startNamespace()
        start(root)
        end(root)
        endNamespace()

        val map = Writer(8 + attrCount * 4)
        attrNames.values.forEach { map.u32(it) }

        val body = Writer(8192)
        body.bytes(stringPool(pool))
        body.bytes(chunk(TYPE_XML_RESOURCE_MAP, 8, map.toByteArray()))
        body.bytes(nodes.toByteArray())
        return chunk(TYPE_XML, 8, body.toByteArray())
    }

    /** a node chunk: the 16-byte tree node header, then the payload */
    private fun node(type: Int, payload: ByteArray): ByteArray {
        val body = Writer(payload.size + 8)
        body.u32(1).u32(NO_ENTRY)
        body.bytes(payload)
        return chunk(type, 16, body.toByteArray())
    }
}
