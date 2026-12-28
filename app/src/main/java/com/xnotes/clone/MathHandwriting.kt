package com.xnotes.clone

import com.xnotes.core.geometry.Rect
import com.xnotes.core.model.Page
import com.xnotes.core.model.Rgba
import com.xnotes.core.model.Stroke
import com.xnotes.core.stroke.Sample
import com.xnotes.core.tools.Tool
import com.xnotes.core.tools.ToolConfig
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Turns a solved answer into blue pen strokes that look like the writer's own hand.
 *
 * Samsung's Math solver writes the result in blue ink that stays editable, and its
 * result visually mimics the handwriting on the page. This does the same as far as is
 * possible with the strokes already on the device:
 *
 *  - characters the writer already wrote in the equation (for `5×5 =` the answer `25`
 *    reuses the writer's own `5`) are copied stroke-for-stroke from their ink, only
 *    recoloured blue and placed after the `=` at the same baseline;
 *  - characters that do not occur in the equation are drawn from a vector alphabet
 *    styled from the writer's ink: same writing height, slant, baseline slope, pen
 *    width and pressure settings.
 *
 * It is not a neural handwriting clone; it copies the actual pen strokes it has and
 * measures the rest from them.
 */
object MathHandwriting {
    /** Blue sampled from the Samsung Notes Math solver result example (#4284FF). */
    val ANSWER_BLUE = Rgba(66, 132, 255)

    private const val GLYPH_HEIGHT_UNITS = 82.0 // template box: y 18 (cap) to 100 (baseline)
    private const val TRACKING_FACTOR = 0.06 // extra gap between generated glyphs, × digit height
    private const val EQUALS_GAP_FACTOR = 0.30 // gap after '=', × digit height

    /**
     * Answers are ordinary pen strokes in the page's coordinates. [equals] is the box of
     * the writer's drawn '='. [glyphs] maps each recognised symbol to the user strokes
     * that drew it (used both for copying and to measure the hand). [smallMaxX] is the
     * right limit of the writing area (page edge); if the answer does not fit to the
     * right of '=', it is placed on the next line at ([fallbackX], [fallbackBaseline]).
     */
    fun renderAnswer(
        answer: String,
        equals: Rect,
        glyphs: List<Pair<String, List<Stroke>>>,
        lineHeight: Double,
        baseConfig: ToolConfig,
        pageRight: Double,
        fallbackX: Double,
        fallbackBaseline: Double,
    ): List<Stroke> {
        val text = answer.trim()
        if (text.isEmpty()) return emptyList()
        val style = measureStyle(glyphs, equals, lineHeight, baseConfig)
        val byChar = HashMap<Char, List<Stroke>>()
        val glyphByChar = HashMap<Char, Stroke>()
        for ((label, strokes) in glyphs) {
            if (label.length == 1 && strokes.isNotEmpty() && label[0] !in byChar) {
                byChar[label[0]] = strokes
                glyphByChar[label[0]] = strokes.first()
            }
        }
        val unit = style.digitHeight / GLYPH_HEIGHT_UNITS
        val gap = style.digitHeight * EQUALS_GAP_FACTOR

        // Width estimate for fit check and fallback.
        var estimate = 0.0
        for (ch in text) {
            estimate += if (ch == ' ') style.digitHeight * 0.32
            else glyphWidth(ch, byChar[ch], style, unit) + style.digitHeight * TRACKING_FACTOR
        }

        var startX = equals.right + gap
        var useFallback = false
        if (startX + estimate > pageRight - 8.0) {
            if (fallbackBaseline.isFinite()) {
                startX = fallbackX
                useFallback = true
            }
        }
        val baselineAt: (Double) -> Double = { x ->
            if (useFallback) fallbackBaseline
            else style.baselineAt(equals.centerX) + style.slope * (x - equals.centerX)
        }

        val out = ArrayList<Stroke>()
        var penX = startX
        var index = 0
        for (ch in text) {
            if (ch == ' ') {
                penX += style.digitHeight * 0.32
                continue
            }
            val copied = byChar[ch]
            if (copied != null) {
                val strokes = copyGlyph(
                    ch = ch,
                    source = copied,
                    penX = penX,
                    baselineAt = baselineAt,
                    style = style,
                    glyphIndex = index,
                )
                out.addAll(strokes)
                penX += glyphWidth(ch, copied, style, unit) + style.digitHeight * TRACKING_FACTOR
            } else {
                val strokes = renderGeneratedGlyph(
                    ch = ch,
                    penX = penX,
                    baselineAt = baselineAt,
                    style = style,
                    glyphIndex = index,
                )
                out.addAll(strokes)
                penX += advance(ch) * unit + style.digitHeight * TRACKING_FACTOR
            }
            index++
        }
        return out
    }

    /** Pure width of [text] in the answer style; useful for fit checks and tests. */
    fun measureAnswer(
        answer: String,
        glyphs: List<Pair<String, List<Stroke>>>,
        lineHeight: Double,
        baseConfig: ToolConfig,
    ): Double {
        val style = measureStyle(glyphs, Rect(0.0, 0.0, 0.0, 0.0), lineHeight, baseConfig)
        val byChar = HashMap<Char, List<Stroke>>()
        for ((label, strokes) in glyphs) if (label.length == 1 && strokes.isNotEmpty()) byChar.putIfAbsent(label[0], strokes)
        val unit = style.digitHeight / GLYPH_HEIGHT_UNITS
        var width = 0.0
        for (ch in answer.trim()) {
            width += if (ch == ' ') style.digitHeight * 0.32
            else glyphWidth(ch, byChar[ch], style, unit) + style.digitHeight * TRACKING_FACTOR
        }
        return width
    }

    // ---- measuring the writer's hand ------------------------------------------

    private data class Style(
        val digitHeight: Double,
        val sourceGlyphHeight: Double,
        val scale: Double,
        val baseline: Double,
        val baselineAtOrigin: Double,
        val slope: Double,
        val slant: Double,
        val baseWidth: Double,
        val config: ToolConfig,
    ) {
        fun baselineAt(x: Double): Double = baselineAtOrigin + slope * x
    }

    private fun measureStyle(
        glyphs: List<Pair<String, List<Stroke>>>,
        equals: Rect,
        lineHeight: Double,
        baseConfig: ToolConfig,
    ): Style {
        val boxes = glyphs.mapNotNull { (label, strokes) ->
            if (strokes.isEmpty()) null else label to sampleBox(strokes)
        }
        val tall = boxes.filter { it.second.h > max(4.0, lineHeight * 0.35) }
        val glyphHeight = median(tall.map { it.second.h }).takeIf { it > 1.0 }
            ?: lineHeight.coerceAtLeast(12.0)
        // Answer at the same size as the digits just written.
        val digitBoxes = boxes.filter { it.first.isNotEmpty() && it.first.all(Char::isDigit) }
        val digitHeight = median(digitBoxes.map { it.second.h }.ifEmpty { tall.map { it.second.h } })
            .takeIf { it > 1.0 } ?: glyphHeight.coerceAtLeast(12.0)

        // Brackets, radicals and slashes run below the baseline; do not let them drag the
        // fitted baseline down.
        val baselineBoxes = tall.filter { (label, _) ->
            label.isNotEmpty() && label.none { it in "()√|/[]{}" }
        }.ifEmpty { tall }
        var meanY = median(baselineBoxes.map { it.second.bottom }).takeIf { it.isFinite() } ?: equals.bottom
        // Slope of the baseline across the expression.
        var slope = 0.0
        if (baselineBoxes.size >= 2) {
            var sumX = 0.0
            var sumY = 0.0
            var sumXX = 0.0
            var sumXY = 0.0
            for ((_, box) in baselineBoxes) {
                val x = box.centerX
                val y = box.bottom
                sumX += x
                sumY += y
                sumXX += x * x
                sumXY += x * y
            }
            val n = baselineBoxes.size.toDouble()
            val denom = n * sumXX - sumX * sumX
            if (abs(denom) > 1e-6) {
                slope = ((n * sumXY - sumX * sumY) / denom).coerceIn(-0.18, 0.18)
            }
        }
        // Write the baseline as y = baselineAtOrigin + slope*x.
        val baselineAtOrigin = if (baselineBoxes.isNotEmpty()) {
            baselineBoxes.map { it.second.bottom - slope * it.second.centerX }.average()
        } else meanY
        // Slant (lean): average dx/dy over long near-vertical stroke stretches.
        var slantWeighted = 0.0
        var slantLength = 0.0
        for ((_, strokes) in glyphs) {
            for (stroke in strokes) {
                val n = stroke.sampleCount
                for (i in 1 until n) {
                    val dx = stroke.xAt(i) - stroke.xAt(i - 1)
                    val dy = stroke.yAt(i) - stroke.yAt(i - 1)
                    val len = hypot(dx, dy)
                    if (len < 1.0) continue
                    if (abs(dy) > abs(dx) * 1.4 && len > 1.5) {
                        // Right-leaning writing has the top to the right: going down x decreases.
                        val lean = -dx / dy
                        slantWeighted += lean.clamp(-0.45, 0.45) * len
                        slantLength += len
                    }
                }
            }
        }
        val slant = if (slantLength > 4.0) (slantWeighted / slantLength).coerceIn(-0.32, 0.42) else 0.06
        val widths = glyphs.flatMap { it.second }.map { it.config.baseWidth }.filter { it > 0.0 }
        val sourceWidth = median(widths).takeIf { it > 0.0 } ?: baseConfig.baseWidth
        val scale = digitHeight / glyphHeight
        return Style(
            digitHeight = digitHeight,
            sourceGlyphHeight = glyphHeight,
            scale = scale,
            baseline = meanY,
            baselineAtOrigin = baselineAtOrigin,
            slope = slope,
            slant = slant,
            baseWidth = sourceWidth.coerceAtLeast(0.6),
            config = baseConfig,
        )
    }

    private fun Double.clamp(lo: Double, hi: Double): Double = min(hi, max(lo, this))

    // ---- copying the writer's own glyph ---------------------------------------

    private fun copyGlyph(
        ch: Char,
        source: List<Stroke>,
        penX: Double,
        baselineAt: (Double) -> Double,
        style: Style,
        glyphIndex: Int,
    ): List<Stroke> {
        val box = sampleBox(source)
        if (box.w <= 0.0 && box.h <= 0.0) return emptyList()
        val s = style.scale
        val out = ArrayList<Stroke>(source.size)
        for (stroke in source) {
            val n = stroke.sampleCount
            if (n == 0) continue
            val pts = ArrayList<Sample>(n)
            for (i in 0 until n) {
                val x = penX + (stroke.xAt(i) - box.left) * s
                // Map by the writer's baseline so ascenders/descenders keep their place.
                val sourceBaseline = sourceBaselineFor(source, box)
                val y = baselineAt(x) + (stroke.yAt(i) - sourceBaseline) * s
                pts.add(Sample(x, y, stroke.pAt(i).coerceIn(0.15, 1.0), stroke.tAt(i), 0.0))
            }
            val cfg = stroke.config.copy(
                rgba = ANSWER_BLUE,
                baseWidth = (stroke.config.baseWidth * s).coerceAtLeast(0.5),
                neon = false,
                rainbow = false,
            )
            // Tool.PEN keeps the plain blue pen stroke look of the generated answer.
            out.add(Stroke(Tool.PEN, cfg, pts))
        }
        return out
    }

    private fun sourceBaselineFor(source: List<Stroke>, box: Rect): Double {
        // The lowest point of the glyphs normally sits on the baseline; for a decimal dot
        // that is correct too (the dot itself sits on the baseline).
        return box.bottom
    }

    // ---- generating a glyph in the measured style ------------------------------

    private fun renderGeneratedGlyph(
        ch: Char,
        penX: Double,
        baselineAt: (Double) -> Double,
        style: Style,
        glyphIndex: Int,
    ): List<Stroke> {
        val polylines = template(ch)
        if (polylines.isEmpty()) return emptyList()
        val unit = style.digitHeight / GLYPH_HEIGHT_UNITS
        val config = style.config.copy(
            rgba = ANSWER_BLUE,
            baseWidth = style.baseWidth.coerceAtLeast(0.5),
            neon = false,
            rainbow = false,
        )
        val out = ArrayList<Stroke>(polylines.size)
        for ((polyIndex, poly) in polylines.withIndex()) {
            if (poly.isEmpty()) continue
            val pts = ArrayList<Sample>(poly.size)
            var t = 0.0
            var lastX = Double.NaN
            var lastY = Double.NaN
            for ((pi, p) in poly.withIndex()) {
                val uy = p.second
                val ux = p.first
                // Shear for the writer's slant; template baseline is y = 100.
                val x = penX + (ux + style.slant * (100.0 - uy)) * unit
                val smallWobble = style.digitHeight * 0.012 *
                    kotlin.math.sin(ux * 0.09 + glyphIndex * 1.7 + polyIndex * 0.9 + pi * 0.11)
                val y = baselineAt(x) + (uy - 100.0) * unit + smallWobble
                if (!lastX.isNaN()) t += hypot(x - lastX, y - lastY)
                lastX = x
                lastY = y
                val f = if (poly.size > 1) pi.toDouble() / (poly.size - 1) else 0.5
                val pressure = (0.55 + 0.35 * kotlin.math.sin(f * Math.PI)).coerceIn(0.15, 1.0)
                pts.add(Sample(x, y, pressure, t, 0.0))
            }
            out.add(Stroke(Tool.PEN, config, pts))
        }
        return out
    }

    private fun glyphWidth(ch: Char, copied: List<Stroke>?, style: Style, unit: Double): Double {
        if (copied != null && copied.isNotEmpty()) {
            val box = sampleBox(copied)
            return box.w * style.scale
        }
        return advance(ch) * unit
    }

    private fun advance(ch: Char): Double = when (ch) {
        ' ' -> 28.0
        '.', ',', '°' -> 24.0
        '-', '+', '=', '<', '>' -> 46.0
        '/', '|' -> 34.0
        '1' -> 44.0
        'i', 'l', 'j', '!' -> 26.0
        'm', 'w', 'M', 'W' -> 76.0
        else -> 56.0
    }

    // ---- vector alphabet (100-unit box, baseline y = 100) ----------------------

    /**
     * Polylines for one character in the 100-unit glyph box: baseline y = 100, digit cap
     * height y = 18. Shared with the template recogniser so synthetic test ink and the
     * generated answer use the same alphabet.
     */
    internal fun template(ch: Char): List<List<Pair<Double, Double>>> = when (ch) {
        '0' -> listOf(oval(38.0, 59.0, 21.0, 41.0))
        '1' -> listOf(line(24.0, 34.0, 46.0, 18.0), line(46.0, 18.0, 46.0, 100.0))
        '2' -> listOf(
            cubic(20.0, 32.0, 22.0, 10.0, 56.0, 12.0, 52.0, 40.0) +
                cubic(52.0, 40.0, 50.0, 54.0, 30.0, 76.0, 16.0, 100.0).drop(4) +
                line(16.0, 100.0, 60.0, 100.0),
        )
        '3' -> listOf(
            cubic(18.0, 30.0, 26.0, 12.0, 58.0, 14.0, 52.0, 38.0) +
                cubic(52.0, 38.0, 48.0, 52.0, 34.0, 56.0, 28.0, 56.0).drop(5) +
                cubic(28.0, 56.0, 54.0, 56.0, 62.0, 80.0, 46.0, 93.0).drop(1) +
                cubic(46.0, 93.0, 34.0, 102.0, 20.0, 98.0, 14.0, 84.0).drop(5),
        )
        '4' -> listOf(line(44.0, 18.0, 14.0, 70.0), line(14.0, 70.0, 62.0, 70.0), line(44.0, 18.0, 44.0, 100.0))
        '5' -> listOf(
            line(58.0, 18.0, 22.0, 18.0) +
                line(22.0, 18.0, 18.0, 54.0).drop(1) +
                cubic(18.0, 54.0, 34.0, 42.0, 60.0, 52.0, 58.0, 76.0).drop(1) +
                cubic(58.0, 76.0, 56.0, 94.0, 34.0, 102.0, 12.0, 88.0).drop(5),
        )
        '6' -> listOf(
            cubic(54.0, 22.0, 28.0, 10.0, 12.0, 52.0, 14.0, 76.0) +
                cubic(14.0, 76.0, 16.0, 98.0, 40.0, 104.0, 54.0, 90.0).drop(5) +
                cubic(54.0, 90.0, 66.0, 76.0, 54.0, 56.0, 36.0, 58.0).drop(1) +
                cubic(36.0, 58.0, 24.0, 60.0, 18.0, 70.0, 20.0, 80.0).drop(5),
        )
        '7' -> listOf(line(16.0, 18.0, 58.0, 18.0), line(58.0, 18.0, 28.0, 100.0))
        '8' -> listOf(oval(36.0, 34.0, 16.0, 16.0), oval(36.0, 74.0, 20.0, 26.0))
        '9' -> listOf(
            oval(36.0, 38.0, 17.0, 20.0),
            cubic(53.0, 38.0, 55.0, 70.0, 54.0, 90.0, 36.0, 100.0) +
                cubic(36.0, 100.0, 28.0, 103.0, 22.0, 100.0, 18.0, 94.0).drop(5),
        )
        '.' -> listOf(dot(36.0, 95.0))
        ',' -> listOf(line(38.0, 92.0, 30.0, 112.0))
        '-' -> listOf(line(14.0, 58.0, 56.0, 58.0))
        '+' -> listOf(line(14.0, 58.0, 56.0, 58.0), line(35.0, 36.0, 35.0, 80.0))
        '×', '*' -> listOf(line(18.0, 42.0, 54.0, 78.0), line(54.0, 42.0, 18.0, 78.0))
        '÷', '/' -> if (ch == '÷') listOf(line(14.0, 58.0, 56.0, 58.0), dot(35.0, 36.0), dot(35.0, 80.0)) else listOf(line(52.0, 18.0, 18.0, 100.0))
        '=' -> listOf(line(14.0, 50.0, 56.0, 50.0), line(14.0, 74.0, 56.0, 74.0))
        '(' -> listOf(arc(38.0, 12.0, 78.0, 108.0, 100.0, 160.0))
        ')' -> listOf(arc(-8.0, 12.0, 32.0, 108.0, 280.0, 160.0))
        '√' -> listOf(
            line(8.0, 64.0, 22.0, 64.0),
            line(22.0, 64.0, 34.0, 100.0),
            line(34.0, 100.0, 58.0, 16.0),
            line(58.0, 16.0, 86.0, 16.0),
        )
        '%' -> listOf(oval(24.0, 30.0, 9.0, 11.0), oval(48.0, 84.0, 9.0, 11.0), line(54.0, 16.0, 18.0, 102.0))
        '^' -> listOf(line(16.0, 44.0, 36.0, 18.0), line(36.0, 18.0, 56.0, 44.0))
        '°' -> listOf(oval(40.0, 24.0, 8.0, 8.0))
        'x' -> listOf(line(16.0, 48.0, 52.0, 88.0), line(52.0, 48.0, 16.0, 88.0))
        'e' -> listOf(arc(16.0, 46.0, 54.0, 92.0, 20.0, 300.0))
        'm' -> listOf(
            line(10.0, 100.0, 12.0, 48.0) +
                cubic(12.0, 48.0, 16.0, 40.0, 34.0, 40.0, 36.0, 52.0).drop(1) +
                line(36.0, 52.0, 36.0, 100.0).drop(1) +
                cubic(36.0, 52.0, 40.0, 40.0, 58.0, 40.0, 60.0, 52.0).drop(1) +
                line(60.0, 52.0, 60.0, 100.0).drop(1),
        )
        'a' -> listOf(oval(34.0, 70.0, 16.0, 22.0), line(50.0, 48.0, 50.0, 88.0))
        'b' -> listOf(line(16.0, 18.0, 16.0, 100.0), arc(16.0, 48.0, 54.0, 94.0, 20.0, 300.0))
        'c' -> listOf(arc(16.0, 48.0, 54.0, 94.0, 35.0, 290.0))
        'd' -> listOf(oval(34.0, 70.0, 16.0, 22.0), line(50.0, 18.0, 50.0, 100.0))
        'f' -> listOf(arc(22.0, 18.0, 52.0, 56.0, 180.0, 150.0), line(32.0, 46.0, 32.0, 100.0), line(16.0, 56.0, 54.0, 56.0))
        'g' -> listOf(oval(34.0, 70.0, 16.0, 22.0), arc(16.0, 66.0, 54.0, 122.0, 0.0, 150.0))
        'h' -> listOf(line(16.0, 18.0, 16.0, 100.0), arc(16.0, 48.0, 52.0, 94.0, 180.0, 170.0))
        'i' -> listOf(line(26.0, 50.0, 26.0, 88.0), dot(26.0, 26.0))
        'j' -> listOf(line(30.0, 50.0, 30.0, 122.0), dot(30.0, 26.0))
        'k' -> listOf(line(16.0, 18.0, 16.0, 100.0), line(50.0, 48.0, 18.0, 74.0), line(18.0, 74.0, 54.0, 100.0))
        'l' -> listOf(line(24.0, 18.0, 24.0, 100.0))
        'n' -> listOf(line(16.0, 48.0, 16.0, 100.0), arc(16.0, 48.0, 52.0, 94.0, 180.0, 170.0))
        'o' -> listOf(oval(34.0, 70.0, 17.0, 23.0))
        'p' -> listOf(line(16.0, 48.0, 16.0, 122.0), arc(16.0, 48.0, 54.0, 94.0, 20.0, 300.0))
        'q' -> listOf(oval(34.0, 70.0, 16.0, 22.0), line(50.0, 48.0, 50.0, 122.0))
        'r' -> listOf(line(20.0, 48.0, 20.0, 100.0), arc(20.0, 48.0, 50.0, 72.0, 185.0, 125.0))
        's' -> listOf(arc(16.0, 48.0, 52.0, 70.0, 20.0, 300.0), arc(16.0, 68.0, 54.0, 96.0, 0.0, 180.0))
        't' -> listOf(line(26.0, 26.0, 26.0, 96.0), line(12.0, 50.0, 46.0, 50.0))
        'u' -> listOf(arc(16.0, 48.0, 50.0, 100.0, 0.0, 170.0), line(50.0, 48.0, 50.0, 100.0))
        'v' -> listOf(line(14.0, 48.0, 34.0, 100.0), line(34.0, 100.0, 54.0, 48.0))
        'w' -> listOf(line(10.0, 48.0, 26.0, 100.0), line(26.0, 100.0, 36.0, 58.0), line(36.0, 58.0, 46.0, 100.0), line(46.0, 100.0, 62.0, 48.0))
        'y' -> listOf(line(14.0, 48.0, 34.0, 100.0), line(34.0, 100.0, 54.0, 48.0), line(54.0, 48.0, 38.0, 122.0))
        'z' -> listOf(line(16.0, 48.0, 54.0, 48.0), line(54.0, 48.0, 16.0, 100.0), line(16.0, 100.0, 54.0, 100.0))
        else -> emptyList()
    }

    // ---- primitive shape helpers ----------------------------------------------

    private fun line(x0: Double, y0: Double, x1: Double, y1: Double): List<Pair<Double, Double>> {
        val length = hypot(x1 - x0, y1 - y0).coerceAtLeast(1.0)
        val steps = (length / 3.5).coerceIn(3.0, 28.0).toInt()
        return (0..steps).map { i ->
            val t = i.toDouble() / steps
            (x0 + (x1 - x0) * t) to (y0 + (y1 - y0) * t)
        }
    }

    /** Cubic Bezier polyline for the rounded parts of handwritten digits. */
    private fun cubic(
        x0: Double, y0: Double,
        x1: Double, y1: Double,
        x2: Double, y2: Double,
        x3: Double, y3: Double,
        steps: Int = 18,
    ): List<Pair<Double, Double>> = (0..steps).map { i ->
        val t = i.toDouble() / steps
        val u = 1.0 - t
        val x = u * u * u * x0 + 3 * u * u * t * x1 + 3 * u * t * t * x2 + t * t * t * x3
        val y = u * u * u * y0 + 3 * u * u * t * y1 + 3 * u * t * t * y2 + t * t * t * y3
        x to y
    }

    private fun arc(x0: Double, y0: Double, x1: Double, y1: Double, startDeg: Double, sweepDeg: Double): List<Pair<Double, Double>> {
        val cx = (x0 + x1) / 2.0
        val cy = (y0 + y1) / 2.0
        val rx = (x1 - x0) / 2.0
        val ry = (y1 - y0) / 2.0
        val steps = (abs(sweepDeg) / 18.0).coerceIn(8.0, 40.0).toInt()
        return (0..steps).map { i ->
            val t = i.toDouble() / steps
            val a = Math.toRadians(startDeg + sweepDeg * t)
            (cx + rx * kotlin.math.cos(a)) to (cy + ry * kotlin.math.sin(a))
        }
    }

    private fun oval(cx: Double, cy: Double, rx: Double, ry: Double): List<Pair<Double, Double>> {
        val steps = 28
        return (0..steps).map { i ->
            val a = -Math.PI / 2.0 + i * (2.0 * Math.PI / steps)
            (cx + rx * kotlin.math.cos(a)) to (cy + ry * kotlin.math.sin(a))
        }
    }

    private fun dot(cx: Double, cy: Double): List<Pair<Double, Double>> {
        val points = ArrayList<Pair<Double, Double>>(7)
        for (i in 0..6) {
            val a = i * (2.0 * Math.PI / 6)
            points.add((cx + 2.5 * kotlin.math.cos(a)) to (cy + 2.5 * kotlin.math.sin(a)))
        }
        return points
    }

    // ---- geometry helpers ------------------------------------------------------

    internal fun sampleBox(strokes: List<Stroke>): Rect {
        var left = Double.MAX_VALUE
        var top = Double.MAX_VALUE
        var right = -Double.MAX_VALUE
        var bottom = -Double.MAX_VALUE
        for (s in strokes) {
            for (i in 0 until s.sampleCount) {
                val x = s.xAt(i)
                val y = s.yAt(i)
                if (x < left) left = x
                if (y < top) top = y
                if (x > right) right = x
                if (y > bottom) bottom = y
            }
        }
        if (left > right) return Rect(0.0, 0.0, 0.0, 0.0)
        return Rect(left, top, right - left, bottom - top)
    }

    private fun median(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val s = values.sorted()
        val m = s.size / 2
        return if (s.size % 2 == 0) (s[m - 1] + s[m]) / 2.0 else s[m]
    }

    /**
     * Build synthetic pen strokes from [template] for tests and for the no-model fallback.
     * [x] is the glyph's left edge and [baseline] its baseline, [digitHeight] the height of
     * a digit in the 100-unit alphabet.
     */
    internal fun templateStrokes(
        ch: Char,
        x: Double,
        baseline: Double,
        digitHeight: Double,
        config: ToolConfig = ToolConfig(baseWidth = 3.0),
    ): List<Stroke> {
        val unit = digitHeight / GLYPH_HEIGHT_UNITS
        return template(ch).map { poly ->
            val pts = poly.map { (px, py) ->
                Sample(x + px * unit, baseline + (py - 100.0) * unit, 0.6)
            }
            Stroke(Tool.PEN, config, pts)
        }
    }
}
