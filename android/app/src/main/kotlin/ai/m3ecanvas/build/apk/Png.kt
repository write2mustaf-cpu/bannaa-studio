package ai.m3ecanvas.build.apk

import java.io.ByteArrayOutputStream
import java.util.zip.CRC32
import java.util.zip.Deflater

/**
 * A launcher icon written as PNG without the graphics stack, so it can be made on any thread and
 * checked on a plain JVM. Shapes are drawn at three times the size and averaged down, which is what
 * gives the edges their smoothness.
 */
object Png {

    enum class Mark { GearLayers, Layers, Circle }

    fun icon(size: Int = 192, background: Int, foreground: Int, mark: Mark = Mark.GearLayers): ByteArray {
        val ss = 3
        val w = size * ss
        val pixels = IntArray(w * w)
        val radius = w * 0.22f

        fun insideRound(x: Float, y: Float): Boolean {
            val cx = x.coerceIn(radius, w - radius)
            val cy = y.coerceIn(radius, w - radius)
            val dx = x - cx
            val dy = y - cy
            return dx * dx + dy * dy <= radius * radius
        }

        for (y in 0 until w) {
            for (x in 0 until w) {
                val fx = x + 0.5f
                val fy = y + 0.5f
                if (!insideRound(fx, fy)) continue
                var color = background
                val c = w / 2f
                if (mark == Mark.Circle) {
                    val d = hypot(fx - c, fy - c)
                    if (d in w * 0.20f..w * 0.30f) color = foreground
                } else {
                    /* a gear ring with three stacked plates inside it */
                    val d = hypot(fx - c, fy - c)
                    if (d in w * 0.33f..w * 0.385f) color = foreground
                    var a = 0.0
                    while (a < Math.PI * 2) {
                        val tx = c + (w * 0.395f) * kotlin.math.cos(a).toFloat()
                        val ty = c + (w * 0.395f) * kotlin.math.sin(a).toFloat()
                        if (hypot(fx - tx, fy - ty) <= w * 0.035f) color = foreground
                        a += Math.PI / 8
                    }
                    val plateW = w * 0.34f
                    val plateH = w * 0.085f
                    val gap = w * 0.055f
                    for (i in -1..1) {
                        val top = c + i * (plateH + gap) - plateH / 2
                        if (fx >= c - plateW / 2 && fx <= c + plateW / 2 && fy >= top && fy <= top + plateH) {
                            color = foreground
                        }
                    }
                }
                pixels[y * w + x] = color
            }
        }

        val out = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                var r = 0; var g = 0; var b = 0; var a = 0
                for (dy in 0 until ss) for (dx in 0 until ss) {
                    val p = pixels[(y * ss + dy) * w + (x * ss + dx)]
                    val pa = (p ushr 24) and 0xFF
                    r += ((p shr 16) and 0xFF) * pa
                    g += ((p shr 8) and 0xFF) * pa
                    b += (p and 0xFF) * pa
                    a += pa
                }
                val n = ss * ss
                out[y * size + x] = if (a == 0) 0 else {
                    ((a / n) shl 24) or ((r / a) shl 16) or ((g / a) shl 8) or (b / a)
                }
            }
        }
        return encode(size, size, out)
    }

    private fun hypot(x: Float, y: Float): Float = kotlin.math.sqrt(x * x + y * y)

    fun encode(width: Int, height: Int, argb: IntArray): ByteArray {
        val raw = ByteArrayOutputStream()
        for (y in 0 until height) {
            raw.write(0)
            for (x in 0 until width) {
                val p = argb[y * width + x]
                raw.write((p shr 16) and 0xFF)
                raw.write((p shr 8) and 0xFF)
                raw.write(p and 0xFF)
                raw.write((p ushr 24) and 0xFF)
            }
        }
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        deflater.setInput(raw.toByteArray())
        deflater.finish()
        val compressed = ByteArrayOutputStream()
        val buf = ByteArray(64 * 1024)
        while (!deflater.finished()) {
            val n = deflater.deflate(buf)
            compressed.write(buf, 0, n)
        }
        deflater.end()

        val out = ByteArrayOutputStream()
        out.write(byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 0x0D, 0x0A, 0x1A, 0x0A))
        val ihdr = ByteArrayOutputStream().apply {
            writeInt(this, width); writeInt(this, height)
            write(8); write(6); write(0); write(0); write(0)
        }.toByteArray()
        chunk(out, "IHDR", ihdr)
        chunk(out, "IDAT", compressed.toByteArray())
        chunk(out, "IEND", ByteArray(0))
        return out.toByteArray()
    }

    private fun writeInt(out: ByteArrayOutputStream, v: Int) {
        out.write((v ushr 24) and 0xFF); out.write((v ushr 16) and 0xFF)
        out.write((v ushr 8) and 0xFF); out.write(v and 0xFF)
    }

    private fun chunk(out: ByteArrayOutputStream, type: String, data: ByteArray) {
        writeInt(out, data.size)
        val typeBytes = type.toByteArray(Charsets.US_ASCII)
        out.write(typeBytes)
        out.write(data)
        val crc = CRC32()
        crc.update(typeBytes)
        crc.update(data)
        writeInt(out, crc.value.toInt())
    }
}
