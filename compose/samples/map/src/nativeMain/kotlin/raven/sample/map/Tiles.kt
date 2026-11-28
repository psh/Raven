package raven.sample.map

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.posix.SEEK_END
import platform.posix.SEEK_SET
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fread
import platform.posix.fseek
import platform.posix.ftell
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sinh

// The C example's tiles, drawn the same way: the sea and the land of a coarse outline of the world
// (Raven's examples/map/world.h) roughened by noise, a graticule, and each tile's z/x/y in its
// corner. The C example hands Raven the pixels; a TileSource gives an image file's bytes, so each
// tile is written as a PNG.

internal const val TileSize = 256
private const val MaskW = 1440
private const val MaskH = 720
private const val WorldEnd = 1000f
private const val WorldShapeEnd = 2000f

/** The land, rasterized once from world.h: a quarter of a degree per cell, and a blurred copy for the shallows. */
internal class World(points: FloatArray) {
    private val mask = ByteArray(MaskW * MaskH)
    private val near = FloatArray(MaskW * MaskH)

    init {
        // The pairs up to a shape's end are one shape: its rings filled even-odd, the shapes added together.
        val pairs = points.size / 2
        var start = 0
        for (i in 0 until pairs) {
            if (points[i * 2] == WorldShapeEnd) {
                fillShape(points, start, i - start)
                start = i + 1
            }
        }
        for (i in near.indices) near[i] = mask[i].toFloat()
        // how near the land is: three box passes of 9 cells, across the antimeridian
        val scratch = FloatArray(maxOf(MaskW, MaskH))
        repeat(3) {
            for (y in 0 until MaskH) {
                for (x in 0 until MaskW) {
                    var sum = 0f
                    for (k in -4..4) sum += near[y * MaskW + (x + k + MaskW) % MaskW]
                    scratch[x] = sum / 9f
                }
                for (x in 0 until MaskW) near[y * MaskW + x] = scratch[x]
            }
            for (x in 0 until MaskW) {
                for (y in 0 until MaskH) {
                    var sum = 0f
                    for (k in -4..4) sum += near[(y + k).coerceIn(0, MaskH - 1) * MaskW + x]
                    scratch[y] = sum / 9f
                }
                for (y in 0 until MaskH) near[y * MaskW + x] = scratch[y]
            }
        }
    }

    private fun fillShape(points: FloatArray, first: Int, count: Int) {
        val crossings = FloatArray(512)
        for (row in 0 until MaskH) {
            val lat = 90f - (row + 0.5f) * 180f / MaskH
            var n = 0
            var start = 0
            for (i in 0 until count) {
                val at = (first + i) * 2
                if (points[at] == WorldEnd) {
                    start = i + 1
                    continue
                }
                val next = if (i + 1 < count && points[(first + i + 1) * 2] != WorldEnd) i + 1 else start
                val ax = points[at]
                val ay = points[at + 1]
                val bx = points[(first + next) * 2]
                val by = points[(first + next) * 2 + 1]
                if ((ay <= lat) != (by <= lat) && n < 512) crossings[n++] = ax + (lat - ay) / (by - ay) * (bx - ax)
            }
            crossings.sort(0, n)
            var i = 0
            while (i + 1 < n) {
                val x0 = ceil((crossings[i] + 180f) * MaskW / 360f - 0.5f).toInt().coerceAtLeast(0)
                val x1 = floor((crossings[i + 1] + 180f) * MaskW / 360f - 0.5f).toInt().coerceAtMost(MaskW - 1)
                for (x in x0..x1) mask[row * MaskW + x] = 1
                i += 2
            }
        }
    }

    /** Bilinear sample of a grid in degrees (longitude wraps). */
    private fun sample(grid: (Int) -> Float, lon: Double, lat: Double): Float {
        val fx = (lon + 180.0) * MaskW / 360.0 - 0.5
        val fy = (90.0 - lat) * MaskH / 180.0 - 0.5
        var x0 = floor(fx).toInt()
        val y0 = floor(fy).toInt()
        val tx = (fx - x0).toFloat()
        val ty = (fy - y0).toFloat()
        val x1 = ((x0 + 1) % MaskW + MaskW) % MaskW
        x0 = (x0 % MaskW + MaskW) % MaskW
        val r0 = y0.coerceIn(0, MaskH - 1) * MaskW
        val r1 = (y0 + 1).coerceIn(0, MaskH - 1) * MaskW
        return (grid(r0 + x0) * (1 - tx) + grid(r0 + x1) * tx) * (1 - ty) + (grid(r1 + x0) * (1 - tx) + grid(r1 + x1) * tx) * ty
    }

    fun land(lon: Double, lat: Double): Float = sample({ mask[it].toFloat() }, lon, lat)

    fun nearby(lon: Double, lat: Double): Float = sample({ near[it] }, lon, lat)

    companion object {
        /** The numbers of world.h's `g_world`, its ring and shape ends as the C header defines them. */
        fun parse(header: String): FloatArray {
            val body = header.substringAfter("g_world[] = {").substringBefore("};").replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
            val values = ArrayList<Float>()
            for (token in body.split(',').map { it.trim() }.filter { it.isNotEmpty() }) {
                when (token) {
                    "WORLD_RING" -> values += listOf(WorldEnd, 0f)
                    "WORLD_SHAPE" -> values += listOf(WorldShapeEnd, 0f)
                    else -> values += token.removeSuffix("f").toFloat()
                }
            }
            return values.toFloatArray()
        }

        /** The world of Raven's examples/map, read from its world.h. */
        fun read(path: String): World = World(parse(checkNotNull(readText(path)) { "can't read $path" }))
    }
}

@OptIn(ExperimentalForeignApi::class)
internal fun readText(path: String): String? {
    val file = fopen(path, "rb") ?: return null
    try {
        fseek(file, 0, SEEK_END)
        val size = ftell(file)
        fseek(file, 0, SEEK_SET)
        val bytes = ByteArray(size.toInt())
        if (size > 0) bytes.usePinned { fread(it.addressOf(0), 1.convert(), size.convert(), file) }
        return bytes.decodeToString()
    } finally {
        fclose(file)
    }
}

/** Value noise: smooth, in -1..1, from a hash of the lattice. */
private fun hash2(x: Int, y: Int): Float {
    var h = x.toUInt() * 374761393u + y.toUInt() * 668265263u
    h = (h xor (h shr 13)) * 1274126177u
    return ((h xor (h shr 16)) and 0xFFFFu).toFloat() / 32767.5f - 1f
}

private fun noise(x: Double, y: Double): Float {
    val ix = floor(x).toInt()
    val iy = floor(y).toInt()
    val fx = (x - ix).toFloat()
    val fy = (y - iy).toFloat()
    val sx = fx * fx * (3 - 2 * fx)
    val sy = fy * fy * (3 - 2 * fy)
    val a = hash2(ix, iy)
    val b = hash2(ix + 1, iy)
    val c = hash2(ix, iy + 1)
    val d = hash2(ix + 1, iy + 1)
    return (a + (b - a) * sx) * (1 - sy) + (c + (d - c) * sx) * sy
}

/** Octaves of noise, from [start] cycles per degree up to what a pixel of [pixel] degrees can show. */
private fun fbm(lon: Double, lat: Double, start: Double, pixel: Double): Float {
    var sum = 0f
    var amplitude = 0.5f
    var frequency = start
    var octave = 0
    while (octave < 12 && frequency * pixel < 0.2) {
        sum += amplitude * noise(lon * frequency + octave * 17.3, lat * frequency - octave * 9.1)
        frequency *= 2.0
        amplitude *= 0.5f
        octave++
    }
    return sum
}

private fun smooth(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3 - 2 * t)
}

private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

/** Digits and '/' of 3 x 5 cells, a row per 3 bits (the C example's octal table). */
private val Glyphs = intArrayOf(31599, 11415, 29671, 29647, 23497, 31183, 31215, 29257, 31727, 31695, 4772)

private fun putText(pixels: ByteArray, x: Int, y: Int, text: String, scale: Int) {
    // a dark halo, then the white letters
    for (pass in 0..1) {
        var cx = x
        for (c in text) {
            val glyph = if (c == '/') 10 else c - '0'
            if (glyph !in 0..10) continue
            for (row in 0 until 5) for (col in 0 until 3) {
                if ((Glyphs[glyph] shr ((4 - row) * 3 + (2 - col))) and 1 == 0) continue
                for (o in 0 until if (pass == 0) 9 else 1) {
                    val ox = if (pass == 0) o % 3 - 1 else 0
                    val oy = if (pass == 0) o / 3 - 1 else 0
                    for (dy in 0 until scale) for (dx in 0 until scale) {
                        val px = cx + col * scale + dx + ox
                        val py = y + row * scale + dy + oy
                        if (px < 0 || py < 0 || px >= TileSize || py >= TileSize) continue
                        val p = (py * TileSize + px) * 4
                        for (k in 0..2) pixels[p + k] = if (pass == 0) ((pixels[p + k].toInt() and 0xFF) * 0.45f).toInt().toByte() else 255.toByte()
                    }
                }
            }
            cx += 4 * scale
        }
    }
}

/** Degrees between two lines of the graticule at a zoom. */
private fun graticuleStep(z: Int): Double = when {
    z <= 2 -> 30.0
    z <= 4 -> 10.0
    z <= 6 -> 5.0
    z <= 8 -> 1.0
    z <= 11 -> 0.25
    else -> 0.05
}

/** The RGBA pixels of tile [z]/[tx]/[ty], as the C example draws them. */
internal fun World.drawTile(z: Int, tx: Int, ty: Int): ByteArray {
    val pixels = ByteArray(TileSize * TileSize * 4)
    val n = (1 shl z).toDouble()
    val pixel = 360.0 / (n * TileSize)
    val step = graticuleStep(z)
    // the noise that roughens the coast: features smaller than the mask, down to the pixel
    val rough = 0.35f
    for (py in 0 until TileSize) {
        val my = (ty + (py + 0.5) / TileSize) / n
        val lat = atan(sinh(PI * (1.0 - 2.0 * my))) * 180.0 / PI
        val pixelLat = pixel * cos(lat * PI / 180.0)
        val gridLat = abs(lat / step - floor(lat / step + 0.5)) * step / pixelLat
        val alat = abs(lat).toFloat()
        for (px in 0 until TileSize) {
            val lon = (tx + (px + 0.5) / TileSize) / n * 360.0 - 180.0
            val dx = fbm(lon, lat, 0.6, pixel) * rough
            val dy = fbm(lon + 40.0, lat - 25.0, 0.6, pixel) * rough
            val land = land(lon + dx, lat + dy) + fbm(lon, lat, 2.0, pixel) * 0.25f
            val edge = (pixel / 0.25).toFloat() * 0.6f
            val a = smooth(0.5f - edge - 0.01f, 0.5f + edge + 0.01f, land)
            // the sea: deep, lighter over the shelves near the coast
            val shallow = smooth(0.02f, 0.45f, nearby(lon, lat))
            var r = mix(22f, 70f, shallow)
            var g = mix(64f, 140f, shallow)
            var b = mix(118f, 186f, shallow)
            // the land: forests at the equator, deserts in the horse latitudes, tundra, then ice
            val dry = smooth(0.15f, 0.55f, fbm(lon * 0.5, lat * 0.5, 0.08, pixel) + 0.5f) * (1f - smooth(8f, 16f, abs(alat - 24f)))
            var lr = mix(74f, 104f, smooth(10f, 35f, alat))
            var lg = mix(132f, 150f, smooth(10f, 35f, alat))
            var lb = mix(66f, 82f, smooth(10f, 35f, alat))
            lr = mix(lr, 222f, dry)
            lg = mix(lg, 196f, dry)
            lb = mix(lb, 140f, dry)
            lr = mix(lr, 150f, smooth(52f, 64f, alat))
            lg = mix(lg, 156f, smooth(52f, 64f, alat))
            lb = mix(lb, 132f, smooth(52f, 64f, alat))
            val ice = if (lat < 0) smooth(-60f, -64f, lat.toFloat()) else smooth(70f, 76f, alat)
            lr = mix(lr, 238f, ice)
            lg = mix(lg, 242f, ice)
            lb = mix(lb, 247f, ice)
            val shade = 0.9f + 0.22f * fbm(lon * 3.0, lat * 3.0, 0.5, pixel)
            r = mix(r, lr * shade, a)
            g = mix(g, lg * shade, a)
            b = mix(b, lb * shade, a)
            // the graticule: the equator and the prime meridian stronger
            val gridLon = (abs(lon / step - floor(lon / step + 0.5)) * step / pixel).toFloat()
            if (gridLon < 0.8f || gridLat < 0.8) {
                val main = (gridLon < 0.8f && abs(lon) < step * 0.5) || (gridLat < 0.8 && abs(lat) < step * 0.5)
                val t = if (main) 0.55f else 0.28f
                r = mix(r, 255f, t)
                g = mix(g, 255f, t)
                b = mix(b, 255f, t)
            }
            // the edge of the tile
            if (px == 0 || py == 0) {
                r *= 0.8f
                g *= 0.8f
                b *= 0.8f
            }
            val p = (py * TileSize + px) * 4
            pixels[p] = r.coerceAtMost(255f).toInt().toByte()
            pixels[p + 1] = g.coerceAtMost(255f).toInt().toByte()
            pixels[p + 2] = b.coerceAtMost(255f).toInt().toByte()
            pixels[p + 3] = 255.toByte()
        }
    }
    putText(pixels, 6, 6, "$z/$tx/$ty", 2)
    return pixels
}

// A PNG of RGBA pixels, uncompressed (stored deflate blocks): Raven decodes it, nothing else reads it.

private val CrcTable = IntArray(256) { n ->
    var c = n
    repeat(8) { c = if (c and 1 != 0) (c ushr 1) xor 0xEDB88320.toInt() else c ushr 1 }
    c
}

private fun crc(data: ByteArray, from: Int, to: Int): Int {
    var c = -1
    for (i in from until to) c = CrcTable[(c xor data[i].toInt()) and 0xFF] xor (c ushr 8)
    return c.inv()
}

/** [rgba], [width] x [height], as a PNG file's bytes. */
internal fun png(rgba: ByteArray, width: Int, height: Int): ByteArray {
    val stride = width * 4 + 1
    val raw = ByteArray(stride * height)
    for (y in 0 until height) rgba.copyInto(raw, y * stride + 1, y * width * 4, (y + 1) * width * 4)
    // zlib: no compression, blocks of at most 65535 bytes, then the Adler-32 of the data
    val blocks = maxOf(1, (raw.size + 65534) / 65535)
    val zlib = ByteArray(2 + blocks * 5 + raw.size + 4)
    zlib[0] = 0x78
    zlib[1] = 0x01
    var at = 0
    var to = 2
    for (block in 0 until blocks) {
        val length = minOf(65535, raw.size - at)
        zlib[to++] = (if (block == blocks - 1) 1 else 0).toByte()
        zlib[to++] = length.toByte()
        zlib[to++] = (length ushr 8).toByte()
        zlib[to++] = length.inv().toByte()
        zlib[to++] = (length.inv() ushr 8).toByte()
        raw.copyInto(zlib, to, at, at + length)
        to += length
        at += length
    }
    var s1 = 1
    var s2 = 0
    for (byte in raw) {
        s1 = (s1 + (byte.toInt() and 0xFF)) % 65521
        s2 = (s2 + s1) % 65521
    }
    putInt(zlib, to, (s2 shl 16) or s1)
    val header = ByteArray(13)
    putInt(header, 0, width)
    putInt(header, 4, height)
    header[8] = 8 // bits a channel
    header[9] = 6 // RGBA
    val signature = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
    return signature + chunk("IHDR", header) + chunk("IDAT", zlib) + chunk("IEND", ByteArray(0))
}

private fun putInt(into: ByteArray, at: Int, v: Int) {
    for (k in 0..3) into[at + k] = (v ushr (24 - 8 * k)).toByte()
}

/** A PNG chunk: its length, its type and data, and their CRC. */
private fun chunk(type: String, data: ByteArray): ByteArray {
    val out = ByteArray(12 + data.size)
    putInt(out, 0, data.size)
    type.encodeToByteArray().copyInto(out, 4)
    data.copyInto(out, 8)
    putInt(out, 8 + data.size, crc(out, 4, 8 + data.size))
    return out
}
