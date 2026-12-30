package ai.m3ecanvas.build.apk

import java.io.ByteArrayOutputStream

/** little-endian byte writer, the only shape the binary resource formats accept */
class Writer(initial: Int = 4096) {
    private val out = ByteArrayOutputStream(initial)

    val size: Int get() = out.size()

    fun u8(v: Int): Writer { out.write(v and 0xFF); return this }
    fun u16(v: Int): Writer { u8(v); u8(v ushr 8); return this }
    fun u32(v: Int): Writer { u16(v and 0xFFFF); u16((v ushr 16) and 0xFFFF); return this }
    fun bytes(b: ByteArray): Writer { out.write(b); return this }
    fun pad4(): Writer { while (out.size() % 4 != 0) out.write(0); return this }
    fun toByteArray(): ByteArray = out.toByteArray()
}

/** a `ResChunk_header` around a body, padded to four bytes */
fun chunk(type: Int, headerSize: Int, body: ByteArray): ByteArray {
    val pad = (4 - body.size % 4) % 4
    val total = 8 + body.size + pad
    val w = Writer(total + 8)
    w.u16(type).u16(headerSize).u32(total).bytes(body)
    repeat(pad) { w.u8(0) }
    return w.toByteArray()
}

/**
 * A `ResStringPool` of UTF-8 strings. Neither the manifest nor the resource table needs the strings
 * sorted, so the flag stays off and the order can stay the one the caller built.
 */
fun stringPool(strings: List<String>, sorted: Boolean = false): ByteArray {
    val encoded = strings.map { s ->
        val bytes = s.toByteArray(Charsets.UTF_8)
        val w = Writer(bytes.size + 4)
        writeLen(w, s.length)
        writeLen(w, bytes.size)
        w.bytes(bytes).u8(0)
        w.toByteArray()
    }
    val offsets = mutableListOf<Int>()
    var cursor = 0
    encoded.forEach { offsets += cursor; cursor += it.size }

    val headerSize = 28
    val stringsStart = headerSize + strings.size * 4
    val body = Writer(stringsStart + cursor)
    body.u32(strings.size).u32(0).u32(if (sorted) 0x100 or 0x1 else 0x100)
        .u32(stringsStart).u32(0)
    offsets.forEach { body.u32(it) }
    encoded.forEach { body.bytes(it) }
    return chunk(0x0001, headerSize, body.pad4().toByteArray())
}

private fun writeLen(out: Writer, value: Int) {
    if (value < 0x80) out.u8(value)
    else {
        out.u8((value shr 8) or 0x80)
        out.u8(value and 0xFF)
    }
}

/* the chunk types the two formats use */
const val TYPE_STRING_POOL = 0x0001
const val TYPE_TABLE = 0x0002
const val TYPE_XML = 0x0003
const val TYPE_XML_START_NAMESPACE = 0x0100
const val TYPE_XML_END_NAMESPACE = 0x0101
const val TYPE_XML_START_ELEMENT = 0x0102
const val TYPE_XML_END_ELEMENT = 0x0103
const val TYPE_XML_RESOURCE_MAP = 0x0180
const val TYPE_TABLE_PACKAGE = 0x0200
const val TYPE_TABLE_TYPE = 0x0201
const val TYPE_TABLE_TYPE_SPEC = 0x0202

/* the value types a typed attribute or resource entry can hold */
const val TYPE_REFERENCE = 0x01
const val TYPE_STRING = 0x03
const val TYPE_INT_DEC = 0x10
const val TYPE_INT_BOOLEAN = 0x12

const val NO_ENTRY = 0xFFFFFFFF.toInt()
