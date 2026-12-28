package com.xnotes.platform

import android.content.Context
import com.xnotes.core.model.Stroke
import java.io.BufferedInputStream
import java.io.DataInputStream
import java.io.InputStream
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/**
 * The small on-device digit classifier used by Math solver for handwritten numbers.
 *
 * It reads one segmented glyph as a 28×28 ink bitmap (the same normalisation as the
 * NIST/EMNIST digits used to train it) through a compact folded, int8-quantised CNN
 * stored in `assets/math/digits.bin` (~43 KB). Outputs are probabilities for digits
 * 0–9 plus an "other" class, so operators and letters are not forced into digits.
 */
internal class MathDigits private constructor(private val layers: List<Layer>) {

    private class Layer(val inDim: Int, val outDim: Int, val kernel: Int, val weights: FloatArray, val bias: FloatArray)

    /** Runs the network on the glyph's [strokes]; null if there is no ink. Index 10 is "other". */
    fun probabilities(strokes: List<Stroke>): FloatArray? {
        val input = rasterize(strokes) ?: return null
        val l0 = layers[0]
        val c1 = conv3x3(input, SIZE, 1, l0, SIZE)
        val (p1, s1) = pool2(c1, l0.outDim, SIZE)
        val l1 = layers[1]
        val c2 = conv3x3(p1, s1, l1.inDim, l1, s1)
        val (p2, s2) = pool2(c2, l1.outDim, s1)
        val l2 = layers[2]
        val c3 = conv3x3(p2, s2, l2.inDim, l2, s2)
        val (p3, s3) = pool2(c3, l2.outDim, s2)
        val flat = FloatArray(l2.outDim * s3 * s3)
        for (c in 0 until l2.outDim) {
            System.arraycopy(p3, c * s3 * s3, flat, c * s3 * s3, s3 * s3)
        }
        val h = linear(flat, layers[3], relu = true)
        val logits = linear(h, layers[4], relu = false)
        var maxLogit = Float.NEGATIVE_INFINITY
        for (v in logits) if (v > maxLogit) maxLogit = v
        var sum = 0.0
        for (v in logits) sum += exp((v - maxLogit).toDouble())
        return FloatArray(logits.size) { i -> (exp((logits[i] - maxLogit).toDouble()) / sum).toFloat() }
    }

    private fun conv3x3(input: FloatArray, size: Int, inChannels: Int, layer: Layer, outSize: Int = size): FloatArray {
        val out = FloatArray(layer.outDim * outSize * outSize)
        val inPlane = size * size
        val outPlane = outSize * outSize
        val perOut = inChannels * 9
        for (oc in 0 until layer.outDim) {
            val wBase = oc * perOut
            val oBase = oc * outPlane
            val bias = layer.bias[oc]
            for (y in 0 until outSize) {
                for (x in 0 until outSize) {
                    var sum = bias
                    for (ic in 0 until inChannels) {
                        val iBase = ic * inPlane
                        val w = wBase + ic * 9
                        // 3×3, zero padding by one pixel.
                        for (ky in 0..2) {
                            val yy = y + ky - 1
                            if (yy !in 0 until size) continue
                            val row = iBase + yy * size
                            val krow = w + ky * 3
                            for (kx in 0..2) {
                                val xx = x + kx - 1
                                if (xx !in 0 until size) continue
                                sum += input[row + xx] * layer.weights[krow + kx]
                            }
                        }
                    }
                    out[oBase + y * outSize + x] = max(0f, sum)
                }
            }
        }
        return out
    }

    private fun pool2(input: FloatArray, channels: Int, size: Int): Pair<FloatArray, Int> {
        val outSize = size / 2
        val out = FloatArray(channels * outSize * outSize)
        val inPlane = size * size
        val outPlane = outSize * outSize
        for (c in 0 until channels) {
            val iBase = c * inPlane
            val oBase = c * outPlane
            for (y in 0 until outSize) {
                for (x in 0 until outSize) {
                    val i = iBase + (y * 2) * size + x * 2
                    out[oBase + y * outSize + x] = max(max(input[i], input[i + 1]), max(input[i + size], input[i + size + 1]))
                }
            }
        }
        return out to outSize
    }

    private fun linear(input: FloatArray, layer: Layer, relu: Boolean): FloatArray {
        val out = FloatArray(layer.outDim)
        for (o in 0 until layer.outDim) {
            var sum = layer.bias[o]
            val wBase = o * layer.inDim
            for (i in input.indices) sum += layer.weights[wBase + i] * input[i]
            out[o] = if (relu) max(0f, sum) else sum
        }
        return out
    }

    companion object {
        private const val ASSET = "math/digits.bin"
        private const val SIZE = 28
        private const val CONTENT = 20f
        private const val LINE_PX = 2.4f
        private const val CLASSES = 11

        @Volatile private var cached: MathDigits? = null

        /** The shared predictor from the APK assets, or null when the asset is missing. */
        fun get(context: Context): MathDigits? {
            cached?.let { return it }
            return synchronized(this) {
                cached ?: runCatching {
                    context.applicationContext.assets.open(ASSET).use { read(it) }
                }.getOrNull()?.also { cached = it }
            }
        }

        /** Read the compact binary produced by the training export script. */
        internal fun read(input: InputStream): MathDigits {
            val data = DataInputStream(BufferedInputStream(input))
            val magic = ByteArray(4)
            data.readFully(magic)
            require(String(magic, Charsets.US_ASCII) == "MDG1") { "bad digit model" }
            val specs = listOf(1 to 12, 12 to 24, 24 to 48, 432 to 64, 64 to CLASSES)
            val layers = ArrayList<Layer>(specs.size)
            for ((index, spec) in specs.withIndex()) {
                val (inDim, outDim) = spec
                val hasKernel = index < 3
                val kernel = if (hasKernel) 3 else 1
                val expectedIn = data.readInt()
                val expectedOut = data.readInt()
                val expectedKernel = data.readInt()
                require(expectedIn == inDim && expectedOut == outDim && expectedKernel == kernel) { "digit model shape mismatch" }
                val scales = FloatArray(outDim) { data.readFloat() }
                val bias = FloatArray(outDim) { data.readFloat() }
                val count = outDim * inDim * kernel * kernel
                val quant = ByteArray(count)
                data.readFully(quant)
                val weights = FloatArray(count)
                val perOut = inDim * kernel * kernel
                for (o in 0 until outDim) {
                    val scale = scales[o]
                    val base = o * perOut
                    for (i in 0 until perOut) weights[base + i] = quant[base + i] * scale
                }
                layers += Layer(inDim, outDim, kernel, weights, bias)
            }
            return MathDigits(layers)
        }

        /**
         * Render [strokes] as 28×28 ink (0..1) for the classifier: fit the glyph's
         * bounding box to 20 px, draw anti-aliased 2.4 px strokes, and centre by ink
         * mass like EMNIST's digits. Matches the Python training rasteriser.
         */
        internal fun rasterize(strokes: List<Stroke>): FloatArray? {
            var minX = Double.MAX_VALUE
            var minY = Double.MAX_VALUE
            var maxX = -Double.MAX_VALUE
            var maxY = -Double.MAX_VALUE
            var any = false
            for (s in strokes) {
                for (i in 0 until s.sampleCount) {
                    val x = s.xAt(i)
                    val y = s.yAt(i)
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                    any = true
                }
            }
            if (!any) return null
            val w = maxX - minX
            val h = maxY - minY
            val span = max(w, h).let { if (it < 1e-6) 1.0 else it }
            val scale = CONTENT / span
            val ox = (SIZE - w * scale) / 2.0 - minX * scale
            val oy = (SIZE - h * scale) / 2.0 - minY * scale
            val best = FloatArray(SIZE * SIZE) { Float.MAX_VALUE }
            val half = LINE_PX / 2f
            fun updatePoint(px: Float, py: Float, x0: Int, y0: Int, x1: Int, y1: Int) {
                for (y in y0..y1) {
                    val dy = y + 0.5f - py
                    for (x in x0..x1) {
                        val dx = x + 0.5f - px
                        val d = kotlin.math.sqrt(dx * dx + dy * dy)
                        val idx = y * SIZE + x
                        if (d < best[idx]) best[idx] = d
                    }
                }
            }
            for (s in strokes) {
                val n = s.sampleCount
                if (n == 0) continue
                if (n == 1) {
                    val ax = (ox + s.xAt(0) * scale).toFloat()
                    val ay = (oy + s.yAt(0) * scale).toFloat()
                    val x0 = max(0, kotlin.math.floor(ax - half - 1).toInt())
                    val x1 = min(SIZE - 1, kotlin.math.ceil(ax + half + 1).toInt())
                    val y0 = max(0, kotlin.math.floor(ay - half - 1).toInt())
                    val y1 = min(SIZE - 1, kotlin.math.ceil(ay + half + 1).toInt())
                    updatePoint(ax, ay, x0, y0, x1, y1)
                    continue
                }
                var ax = ox + s.xAt(0) * scale
                var ay = oy + s.yAt(0) * scale
                for (i in 1 until n) {
                    val bx = ox + s.xAt(i) * scale
                    val by = oy + s.yAt(i) * scale
                    val x0 = max(0, kotlin.math.floor(min(ax, bx) - half - 1).toInt())
                    val x1 = min(SIZE - 1, kotlin.math.ceil(max(ax, bx) + half + 1).toInt())
                    val y0 = max(0, kotlin.math.floor(min(ay, by) - half - 1).toInt())
                    val y1 = min(SIZE - 1, kotlin.math.ceil(max(ay, by) + half + 1).toInt())
                    if (x0 <= x1 && y0 <= y1) {
                        val dx = (bx - ax).toFloat()
                        val dy = (by - ay).toFloat()
                        val len2 = dx * dx + dy * dy
                        val axf = ax.toFloat()
                        val ayf = ay.toFloat()
                        for (y in y0..y1) {
                            val py = y + 0.5f
                            for (x in x0..x1) {
                                val px = x + 0.5f
                                val d = if (len2 < 1e-12f) {
                                    kotlin.math.sqrt((px - axf) * (px - axf) + (py - ayf) * (py - ayf))
                                } else {
                                    var t = ((px - axf) * dx + (py - ayf) * dy) / len2
                                    if (t < 0f) t = 0f else if (t > 1f) t = 1f
                                    val qx = px - (axf + dx * t)
                                    val qy = py - (ayf + dy * t)
                                    kotlin.math.sqrt(qx * qx + qy * qy)
                                }
                                val idx = y * SIZE + x
                                if (d < best[idx]) best[idx] = d
                            }
                        }
                    }
                    ax = bx
                    ay = by
                }
            }
            val img = FloatArray(SIZE * SIZE) { i ->
                val v = half + 0.5f - best[i]
                if (v <= 0f) 0f else if (v >= 1f) 1f else v
            }
            var mass = 0.0
            var cx = 0.0
            var cy = 0.0
            for (y in 0 until SIZE) {
                for (x in 0 until SIZE) {
                    val v = img[y * SIZE + x]
                    if (v > 0f) {
                        mass += v
                        cx += v * (x + 0.5)
                        cy += v * (y + 0.5)
                    }
                }
            }
            if (mass > 1e-6) {
                val sx = Math.rint(SIZE / 2.0 - cx / mass).toInt()
                val sy = Math.rint(SIZE / 2.0 - cy / mass).toInt()
                if (sx != 0 || sy != 0) {
                    val out = FloatArray(SIZE * SIZE)
                    val ys0 = max(0, sy)
                    val ys1 = min(SIZE, SIZE + sy)
                    val xs0 = max(0, sx)
                    val xs1 = min(SIZE, SIZE + sx)
                    for (y in ys0 until ys1) {
                        for (x in xs0 until xs1) {
                            out[y * SIZE + x] = img[(y - sy) * SIZE + (x - sx)]
                        }
                    }
                    return out
                }
            }
            return img
        }
    }
}
