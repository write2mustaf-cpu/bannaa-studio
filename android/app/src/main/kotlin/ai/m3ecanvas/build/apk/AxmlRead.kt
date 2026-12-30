package ai.m3ecanvas.build.apk

/**
 * Reads a binary `AndroidManifest.xml` back.
 *
 * The builder writes that form itself, so nothing on the phone ever read it again: a manifest with a
 * broken string pool or a wrong attribute offset would sign, install and then fail on the device.
 * This is the other half of the writer — the `aapt2 dump xmltree` the build needs to check itself.
 */
class ByteReader(private val bytes: ByteArray, private var at: Int = 0) {

    fun seek(offset: Int) { at = offset }
    fun position(): Int = at

    fun u8(): Int = bytes[at++].toInt() and 0xFF
    fun u16(): Int = u8() or (u8() shl 8)
    fun u32(): Int = u16() or (u16() shl 16)

    fun bytes(count: Int): ByteArray = bytes.copyOfRange(at, at + count).also { at += count }
    fun utf8(count: Int): String = String(bytes, at, count, Charsets.UTF_8).also { at += count }

    fun u32At(offset: Int): Int = ByteReader(bytes, offset).u32()
}

object AxmlRead {

    /** one element, with its attributes already resolved to plain values */
    data class Element(val name: String, val attrs: Map<String, XmlValue>, val children: List<Element>) {
        fun attr(name: String): XmlValue? = attrs[name]
        fun string(name: String): String? = (attrs[name] as? XmlValue.Str)?.v
        fun int(name: String): Int? = (attrs[name] as? XmlValue.IntValue)?.v
        fun findAll(name: String): List<Element> =
            children.filter { it.name == name } + children.flatMap { it.findAll(name) }
    }

    fun parse(bytes: ByteArray): Element {
        val r = ByteReader(bytes)
        val type = r.u16()
        val headerSize = r.u16()
        val total = r.u32()
        require(type == TYPE_XML) { "not a binary XML document: type 0x${type.toString(16)}" }
        require(total == bytes.size) { "the XML chunk says $total bytes but there are ${bytes.size}" }
        require(headerSize >= 8) { "header size $headerSize" }

        var pool: List<String> = emptyList()
        var cursor = headerSize
        val stack = ArrayDeque<MutableElement>()
        var root: Element? = null

        while (cursor + 8 <= bytes.size) {
            r.seek(cursor)
            val chunkType = r.u16()
            val chunkHeader = r.u16()
            val chunkSize = r.u32()
            require(chunkSize >= 8 && cursor + chunkSize <= bytes.size) {
                "chunk 0x${chunkType.toString(16)} at $cursor has size $chunkSize"
            }
            when (chunkType) {
                TYPE_STRING_POOL -> pool = readPool(r, cursor, cursor + chunkSize)
                TYPE_XML_START_ELEMENT -> {
                    val node = readElement(r, cursor, chunkHeader, pool)
                    stack.addLast(node)
                }
                TYPE_XML_END_ELEMENT -> {
                    val done = stack.removeLastOrNull() ?: throw IllegalStateException("unbalanced XML")
                    val element = done.build()
                    if (stack.isEmpty()) {
                        if (root == null) root = element else throw IllegalStateException("two roots")
                    } else {
                        stack.last().children += element
                    }
                }
            }
            cursor += chunkSize
        }
        return root ?: throw IllegalStateException("the document has no element")
    }

    private class MutableElement(val name: String, val attrs: Map<String, XmlValue>) {
        val children = mutableListOf<Element>()
        fun build() = Element(name, attrs, children.toList())
    }

    /**
     * The node header is line number and comment; the element's own fields follow it, and
     * `attributeStart` counts from there — not from the line number.
     */
    private fun readElement(r: ByteReader, chunk: Int, headerSize: Int, pool: List<String>): MutableElement {
        val bodyAt = chunk + 8
        r.seek(bodyAt)
        r.u32() /* line */
        r.u32() /* comment */
        r.u32() /* namespace */
        val nameIndex = r.u32()
        val attrStart = r.u16()
        val attrSize = r.u16()
        val attrCount = r.u16()
        require(nameIndex in pool.indices) { "element name $nameIndex is outside the pool (${pool.size})" }
        val attrs = LinkedHashMap<String, XmlValue>()
        for (i in 0 until attrCount) {
            r.seek(chunk + headerSize + attrStart + i * attrSize)
            val ns = r.u32()
            val attrName = r.u32()
            val raw = r.u32()
            r.u16() /* size */
            r.u8() /* res0 */
            val dataType = r.u8()
            val data = r.u32()
            require(attrName in pool.indices) { "attribute name $attrName is outside the pool" }
            val value = when (dataType) {
                TYPE_STRING -> {
                    val index = if (raw != NO_ENTRY) raw else data
                    require(index in pool.indices) { "string $index is outside the pool" }
                    XmlValue.Str(pool[index])
                }
                TYPE_INT_BOOLEAN -> XmlValue.Bool(data != 0)
                TYPE_REFERENCE -> XmlValue.Ref(data)
                else -> XmlValue.IntValue(data)
            }
            attrs[pool[attrName]] = value
        }
        return MutableElement(pool[nameIndex], attrs)
    }

    /** [chunk] is where the pool chunk starts; its counts follow the eight-byte chunk header */
    /** the first string pool in a chunked file: the manifest's, or a resource table's */
    fun firstPool(bytes: ByteArray): List<String> {
        val r = ByteReader(bytes)
        var at = 0
        while (at + 8 <= bytes.size) {
            r.seek(at)
            val type = r.u16()
            val header = r.u16()
            val size = r.u32()
            if (type == TYPE_STRING_POOL && header >= 28 && size >= header && at + size <= bytes.size) {
                return readPool(r, at, at + size)
            }
            at += 4
        }
        throw IllegalStateException("no string pool")
    }

    private fun readPool(r: ByteReader, chunk: Int, end: Int): List<String> {
        r.seek(chunk + 8)
        val count = r.u32()
        r.u32() /* style count */
        val flags = r.u32()
        val stringsStart = r.u32()
        r.u32() /* styles start */
        val utf8 = flags and 0x100 != 0
        val offsets = IntArray(count) { r.u32() }
        val base = chunk + stringsStart
        val strings = ArrayList<String>(count)
        for (i in 0 until count) {
            val p = base + offsets[i]
            require(p < end) { "string $i starts past the pool" }
            if (utf8) {
                val (_, lenBytes) = utf8Len(r, p)
                val (byteCount, lenBytes2) = utf8Len(r, p + lenBytes)
                strings += utf8At(r, p + lenBytes + lenBytes2, byteCount)
            } else {
                strings += utf16At(r, p + 2, u16At(r, p))
            }
        }
        return strings
    }

    private fun u8At(r: ByteReader, at: Int): Int = r.seek(at).let { r.u8() }
    private fun u16At(r: ByteReader, at: Int): Int = r.seek(at).let { r.u16() }

    private fun utf8At(r: ByteReader, at: Int, count: Int): String = r.seek(at).let { r.utf8(count) }
    private fun utf16At(r: ByteReader, at: Int, chars: Int): String {
        r.seek(at)
        val sb = StringBuilder(chars)
        repeat(chars) { sb.append(r.u16().toChar()) }
        return sb.toString()
    }

    /** UTF-8 pool lengths are one byte, or two when the high bit of the first is set */
    private fun utf8Len(r: ByteReader, at: Int): Pair<Int, Int> {
        val first = u8At(r, at)
        return if (first and 0x80 != 0) (((first and 0x7F) shl 8) or u8At(r, at + 1)) to 2 else first to 1
    }
}
