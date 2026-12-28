package com.xnotes.clone

import com.xnotes.core.geometry.Rect
import com.xnotes.core.model.Page
import com.xnotes.core.model.Rgba
import com.xnotes.core.model.Stroke
import com.xnotes.core.stroke.Sample
import com.xnotes.core.tools.Tool
import com.xnotes.core.tools.ToolConfig
import kotlin.math.hypot

/**
 * Turns a MathSolver answer into ordinary Opensung Notes pen strokes.
 *
 * The answer is written in blue ink as a set of normal [Stroke]s, so it can be selected,
 * moved, resized, erased and undone like any other handwriting in the note. It uses the
 * same pen engine as user ink (pressure, smoothing and the blue), not a text box or an
 * image, so it visually reads as part of the handwriting.
 *
 * Digits and operators are vector strokes on a 100-unit-tall line (cap height ~26,
 * x-height ~52, baseline 100) with a small wobble and slope so the generated marks look
 * hand-drawn rather than typeset.
 */
object MathHandwriting {
    /** Blue ink for the answer; matches the familiar Samsung Math solver result colour. */
    val ANSWER_BLUE = Rgba(
        MathSolver.ANSWER_COLOUR_R,
        MathSolver.ANSWER_COLOUR_G,
        MathSolver.ANSWER_COLOUR_B,
    )

    private const val LINE_GAP = 1.35

    /** A result converted to a list of strokes, in page coordinates. */
    fun strokesFor(
        text: String,
        x: Double,
        y: Double,
        lineHeight: Double,
        ink: Rgba = ANSWER_BLUE,
        baseWidth: Double = 2.6,
    ): List<Stroke> {
        val out = ArrayList<Stroke>()
        // One ToolConfig shared by every generated stroke: the renderer treats equal
        // configs as one pen, so the answer meshes and saves as a single run of ink.
        val config = ToolConfig(baseWidth = baseWidth, rgba = ink, pressureEnabled = true)
        val lines = text.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        var baseline = y
        for (line in lines) {
            if (line.isBlank()) {
                baseline += lineHeight * LINE_GAP
                continue
            }
            val unit = lineHeight / 100.0
            var pen = 0.0
            var glyph = 0
            for (ch in line) {
                val polys = glyph(ch)
                for (poly in polys) {
                    val pts = samples(poly, x, baseline, pen, unit, glyph)
                    if (pts.isNotEmpty()) out.add(Stroke(Tool.PEN, config, pts))
                }
                pen += advance(ch) * unit
                glyph++
            }
            baseline += lineHeight * LINE_GAP
        }
        return out
    }

    /** Width and height of [text] in pixels, matching [strokesFor]'s layout. */
    fun measure(text: String, lineHeight: Double): Pair<Double, Double> {
        val lines = text.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val unit = lineHeight / 100.0
        val widest = lines.maxOfOrNull { line -> line.sumOf { advance(it) } * unit } ?: 0.0
        val height = (lines.size * lineHeight * LINE_GAP).coerceAtLeast(lineHeight)
        return widest to height
    }

    /**
     * Stroke the answer [text] onto [page] below the existing ink. [page] is a plain
     * model object; the editor records the returned strokes as an undoable edit.
     */
    fun placeOn(
        page: Page,
        text: String,
        lineHeight: Double = 28.0,
        ink: Rgba = ANSWER_BLUE,
    ): List<Stroke> {
        val inkBounds = page.items
            .filterIsInstance<Stroke>()
            .mapNotNull { runCatching { it.bounds() }.getOrNull() }
            .fold<Rect, Rect?>(null) { acc, b -> if (acc == null) b else acc.union(b) }
        val contentBottom = inkBounds?.let { it.y + it.h } ?: (page.height * 0.18)
        val width = measure(text, lineHeight).first
        val startX = ((page.width - width) / 2.0).coerceAtLeast(16.0)
        val startY = (contentBottom + lineHeight * 0.9).coerceAtMost(page.height - lineHeight * 1.8)
        return strokesFor(text, startX, startY, lineHeight, ink)
    }

    private fun advance(ch: Char): Double = when (ch) {
        ' ' -> 30.0
        '/', '|', '!' -> 34.0
        'i', 'l', '.', ',', ':', ';' -> 24.0
        '1' -> 48.0
        '=', '-', '+', '<', '>' -> 48.0
        'm', 'w', 'M', 'W', '∞' -> 78.0
        '√', 'π', '≤', '≥', '≠', '±' -> 70.0
        in '0'..'9' -> 56.0
        else -> 52.0
    }

    /** A stroke is a list of (x, y) points in the 100-unit glyph box. */
    private fun glyph(ch: Char): List<List<Pair<Double, Double>>> = when (ch) {
        '0' -> listOf(oval(50.0, 18.0, 23.0, 64.0))
        '1' -> listOf(line(26.0, 32.0, 50.0, 18.0), line(50.0, 18.0, 50.0, 100.0))
        '2' -> listOf(arc(18.0, 20.0, 54.0, 58.0, 0.0, 200.0), line(50.0, 56.0, 18.0, 100.0), line(18.0, 100.0, 62.0, 100.0))
        '3' -> listOf(arc(20.0, 18.0, 54.0, 58.0, 0.0, 190.0), arc(20.0, 50.0, 56.0, 100.0, 0.0, 170.0))
        '4' -> listOf(line(46.0, 18.0, 16.0, 70.0), line(16.0, 70.0, 66.0, 70.0), line(46.0, 18.0, 46.0, 100.0))
        '5' -> listOf(line(60.0, 18.0, 24.0, 18.0), line(24.0, 18.0, 20.0, 52.0), arc(18.0, 40.0, 58.0, 96.0, 20.0, 190.0))
        '6' -> listOf(arc(20.0, 18.0, 56.0, 100.0, 70.0, 330.0), oval(38.0, 66.0, 17.0, 20.0))
        '7' -> listOf(line(18.0, 18.0, 62.0, 18.0), line(62.0, 18.0, 30.0, 100.0))
        '8' -> listOf(oval(38.0, 36.0, 17.0, 18.0), oval(38.0, 76.0, 21.0, 24.0))
        '9' -> listOf(oval(38.0, 36.0, 18.0, 20.0), arc(20.0, 20.0, 58.0, 100.0, 330.0, 80.0))
        'a' -> listOf(oval(36.0, 69.0, 17.0, 22.0), line(53.0, 48.0, 53.0, 88.0))
        'b' -> listOf(line(18.0, 18.0, 18.0, 100.0), arc(18.0, 48.0, 58.0, 94.0, 20.0, 330.0))
        'c' -> listOf(arc(18.0, 48.0, 56.0, 94.0, 35.0, 320.0))
        'd' -> listOf(oval(36.0, 69.0, 17.0, 22.0), line(53.0, 18.0, 53.0, 100.0))
        'e' -> listOf(arc(18.0, 48.0, 56.0, 94.0, 20.0, 330.0))
        'f' -> listOf(arc(24.0, 18.0, 54.0, 56.0, 180.0, 330.0), line(34.0, 46.0, 34.0, 100.0), line(18.0, 56.0, 58.0, 56.0))
        'g' -> listOf(oval(36.0, 69.0, 17.0, 22.0), arc(20.0, 66.0, 58.0, 126.0, 0.0, 150.0))
        'h' -> listOf(line(18.0, 18.0, 18.0, 100.0), arc(18.0, 48.0, 56.0, 94.0, 180.0, 350.0))
        'i' -> listOf(line(28.0, 50.0, 28.0, 88.0), dot(28.0, 28.0))
        'j' -> listOf(line(32.0, 50.0, 32.0, 126.0), dot(32.0, 28.0))
        'k' -> listOf(line(18.0, 18.0, 18.0, 100.0), line(52.0, 48.0, 20.0, 74.0), line(20.0, 74.0, 56.0, 100.0))
        'l' -> listOf(line(26.0, 18.0, 26.0, 100.0))
        'm' -> listOf(line(12.0, 48.0, 12.0, 100.0), arc(12.0, 48.0, 37.0, 74.0, 180.0, 350.0), line(37.0, 52.0, 37.0, 100.0), arc(37.0, 48.0, 62.0, 74.0, 180.0, 350.0), line(62.0, 52.0, 62.0, 100.0))
        'n' -> listOf(line(18.0, 48.0, 18.0, 100.0), arc(18.0, 48.0, 56.0, 94.0, 180.0, 350.0))
        'o' -> listOf(oval(36.0, 69.0, 18.0, 23.0))
        'p' -> listOf(line(18.0, 48.0, 18.0, 126.0), arc(18.0, 48.0, 58.0, 94.0, 20.0, 330.0))
        'q' -> listOf(oval(36.0, 69.0, 17.0, 22.0), line(53.0, 48.0, 53.0, 126.0))
        'r' -> listOf(line(22.0, 48.0, 22.0, 100.0), arc(22.0, 48.0, 52.0, 74.0, 185.0, 310.0))
        's' -> listOf(arc(18.0, 48.0, 54.0, 72.0, 20.0, 320.0), arc(18.0, 68.0, 56.0, 96.0, 0.0, 180.0))
        't' -> listOf(line(28.0, 26.0, 28.0, 96.0), line(14.0, 50.0, 48.0, 50.0))
        'u' -> listOf(arc(18.0, 48.0, 52.0, 100.0, 0.0, 170.0), line(52.0, 48.0, 52.0, 100.0))
        'v' -> listOf(line(16.0, 48.0, 36.0, 100.0), line(36.0, 100.0, 56.0, 48.0))
        'w' -> listOf(line(12.0, 48.0, 28.0, 100.0), line(28.0, 100.0, 38.0, 58.0), line(38.0, 58.0, 48.0, 100.0), line(48.0, 100.0, 64.0, 48.0))
        'x' -> listOf(line(16.0, 48.0, 56.0, 100.0), line(56.0, 48.0, 16.0, 100.0))
        'y' -> listOf(line(16.0, 48.0, 36.0, 100.0), line(36.0, 100.0, 56.0, 48.0), line(56.0, 48.0, 40.0, 126.0))
        'z' -> listOf(line(18.0, 48.0, 58.0, 48.0), line(58.0, 48.0, 18.0, 100.0), line(18.0, 100.0, 58.0, 100.0))
        'A' -> listOf(line(14.0, 100.0, 38.0, 18.0), line(38.0, 100.0, 62.0, 100.0), line(24.0, 68.0, 52.0, 68.0))
        'B' -> listOf(line(18.0, 18.0, 18.0, 100.0), arc(18.0, 18.0, 58.0, 58.0, 0.0, 180.0), arc(18.0, 58.0, 60.0, 100.0, 0.0, 180.0))
        'C' -> listOf(arc(16.0, 18.0, 62.0, 100.0, 40.0, 320.0))
        'D' -> listOf(line(18.0, 18.0, 18.0, 100.0), arc(18.0, 18.0, 64.0, 100.0, 0.0, 180.0))
        'E' -> listOf(line(60.0, 18.0, 20.0, 18.0), line(20.0, 18.0, 20.0, 100.0), line(20.0, 100.0, 60.0, 100.0), line(20.0, 58.0, 54.0, 58.0))
        'F' -> listOf(line(60.0, 18.0, 20.0, 18.0), line(20.0, 18.0, 20.0, 100.0), line(20.0, 58.0, 54.0, 58.0))
        'G' -> listOf(arc(16.0, 18.0, 62.0, 100.0, 40.0, 330.0), line(62.0, 68.0, 40.0, 68.0))
        'H' -> listOf(line(18.0, 18.0, 18.0, 100.0), line(62.0, 18.0, 62.0, 100.0), line(18.0, 58.0, 62.0, 58.0))
        'I' -> listOf(line(26.0, 18.0, 26.0, 100.0))
        'J' -> listOf(line(50.0, 18.0, 50.0, 88.0), arc(18.0, 70.0, 52.0, 104.0, 30.0, 180.0))
        'K' -> listOf(line(18.0, 18.0, 18.0, 100.0), line(60.0, 18.0, 18.0, 60.0), line(18.0, 60.0, 64.0, 100.0))
        'L' -> listOf(line(20.0, 18.0, 20.0, 100.0), line(20.0, 100.0, 62.0, 100.0))
        'M' -> listOf(line(12.0, 100.0, 12.0, 18.0), line(12.0, 18.0, 38.0, 62.0), line(38.0, 62.0, 64.0, 18.0), line(64.0, 18.0, 64.0, 100.0))
        'N' -> listOf(line(16.0, 100.0, 16.0, 18.0), line(16.0, 18.0, 62.0, 100.0), line(62.0, 100.0, 62.0, 18.0))
        'O' -> listOf(oval(38.0, 59.0, 38.0, 41.0))
        'P' -> listOf(line(18.0, 18.0, 18.0, 100.0), arc(18.0, 18.0, 60.0, 60.0, 0.0, 180.0))
        'Q' -> listOf(oval(38.0, 59.0, 38.0, 41.0), line(42.0, 70.0, 68.0, 104.0))
        'R' -> listOf(line(18.0, 18.0, 18.0, 100.0), arc(18.0, 18.0, 60.0, 60.0, 0.0, 180.0), line(36.0, 60.0, 64.0, 100.0))
        'S' -> listOf(arc(16.0, 18.0, 60.0, 58.0, 20.0, 310.0), arc(16.0, 52.0, 62.0, 100.0, 0.0, 180.0))
        'T' -> listOf(line(14.0, 18.0, 66.0, 18.0), line(40.0, 18.0, 40.0, 100.0))
        'U' -> listOf(arc(16.0, 18.0, 62.0, 100.0, 0.0, 180.0), line(62.0, 18.0, 62.0, 100.0))
        'V' -> listOf(line(14.0, 18.0, 38.0, 100.0), line(38.0, 100.0, 62.0, 18.0))
        'W' -> listOf(line(12.0, 18.0, 28.0, 100.0), line(28.0, 100.0, 38.0, 58.0), line(38.0, 58.0, 48.0, 100.0), line(48.0, 100.0, 64.0, 18.0))
        'X' -> listOf(line(16.0, 18.0, 60.0, 100.0), line(60.0, 18.0, 16.0, 100.0))
        'Y' -> listOf(line(14.0, 18.0, 38.0, 62.0), line(62.0, 18.0, 38.0, 62.0), line(38.0, 62.0, 38.0, 100.0))
        'Z' -> listOf(line(18.0, 18.0, 62.0, 18.0), line(62.0, 18.0, 18.0, 100.0), line(18.0, 100.0, 62.0, 100.0))
        '+', '＋' -> listOf(line(14.0, 58.0, 58.0, 58.0), line(36.0, 36.0, 36.0, 80.0))
        '-' -> listOf(line(14.0, 58.0, 58.0, 58.0))
        '×', '*' -> listOf(line(20.0, 40.0, 54.0, 76.0), line(54.0, 40.0, 20.0, 76.0))
        '÷' -> listOf(line(14.0, 58.0, 58.0, 58.0), dot(36.0, 36.0), dot(36.0, 80.0))
        '=' -> listOf(line(14.0, 50.0, 58.0, 50.0), line(14.0, 72.0, 58.0, 72.0))
        '/' -> listOf(line(56.0, 14.0, 16.0, 108.0))
        '|' -> listOf(line(36.0, 14.0, 36.0, 108.0))
        '.' -> listOf(dot(34.0, 94.0))
        ',' -> listOf(line(38.0, 92.0, 30.0, 112.0))
        ':' -> listOf(dot(34.0, 52.0), dot(34.0, 94.0))
        ';' -> listOf(dot(34.0, 52.0), line(38.0, 92.0, 30.0, 112.0))
        '!' -> listOf(line(36.0, 14.0, 36.0, 76.0), dot(36.0, 94.0))
        '√' -> listOf(line(10.0, 64.0, 24.0, 64.0), line(24.0, 64.0, 36.0, 100.0), line(36.0, 100.0, 62.0, 16.0), line(62.0, 16.0, 90.0, 16.0))
        'π' -> listOf(line(10.0, 50.0, 70.0, 50.0), line(26.0, 50.0, 22.0, 100.0), line(54.0, 50.0, 50.0, 100.0))
        '∞' -> listOf(oval(24.0, 60.0, 16.0, 12.0), oval(58.0, 60.0, 16.0, 12.0))
        '≠' -> listOf(line(14.0, 50.0, 58.0, 50.0), line(14.0, 72.0, 58.0, 72.0), line(48.0, 20.0, 24.0, 100.0))
        '≤' -> listOf(line(56.0, 20.0, 16.0, 42.0), line(16.0, 42.0, 56.0, 64.0), line(16.0, 84.0, 56.0, 84.0))
        '≥' -> listOf(line(16.0, 20.0, 56.0, 42.0), line(56.0, 42.0, 16.0, 64.0), line(16.0, 84.0, 56.0, 84.0))
        '±' -> listOf(line(14.0, 56.0, 58.0, 56.0), line(36.0, 34.0, 36.0, 78.0), line(14.0, 98.0, 58.0, 98.0))
        '°' -> listOf(oval(46.0, 26.0, 10.0, 10.0))
        '?' -> listOf(arc(20.0, 18.0, 58.0, 62.0, 150.0, 420.0), line(42.0, 66.0, 36.0, 78.0), dot(36.0, 94.0))
        else -> listOf(arc(16.0, 44.0, 56.0, 100.0, 0.0, 300.0))
    }

    private fun line(x0: Double, y0: Double, x1: Double, y1: Double): List<Pair<Double, Double>> {
        val length = hypot(x1 - x0, y1 - y0).coerceAtLeast(1.0)
        val steps = (length / 3.5).coerceIn(3.0, 28.0).toInt()
        return (0..steps).map { i ->
            val t = i.toDouble() / steps
            (x0 + (x1 - x0) * t) to (y0 + (y1 - y0) * t)
        }
    }

    private fun arc(x0: Double, y0: Double, x1: Double, y1: Double, startDeg: Double, sweepDeg: Double): List<Pair<Double, Double>> {
        val cx = (x0 + x1) / 2.0
        val cy = (y0 + y1) / 2.0
        val rx = (x1 - x0) / 2.0
        val ry = (y1 - y0) / 2.0
        val steps = (kotlin.math.abs(sweepDeg) / 18.0).coerceIn(8.0, 40.0).toInt()
        return (0..steps).map { i ->
            val t = i.toDouble() / steps
            val a = Math.toRadians(startDeg + sweepDeg * t)
            (cx + rx * kotlin.math.cos(a)) to (cy + ry * kotlin.math.sin(a))
        }
    }

    private fun oval(cx: Double, cy: Double, rx: Double, ry: Double): List<Pair<Double, Double>> {
        val steps = 32
        return (0..steps).map { i ->
            val a = -Math.PI / 2.0 + i * (2.0 * Math.PI / steps)
            (cx + rx * kotlin.math.cos(a)) to (cy + ry * kotlin.math.sin(a))
        }
    }

    private fun dot(cx: Double, cy: Double): List<Pair<Double, Double>> {
        val points = ArrayList<Pair<Double, Double>>()
        for (i in 0..7) {
            val a = i * (2.0 * Math.PI / 8)
            points.add((cx + 3.0 * kotlin.math.cos(a)) to (cy + 3.0 * kotlin.math.sin(a)))
        }
        return points
    }

    private fun samples(
        poly: List<Pair<Double, Double>>,
        originX: Double,
        baseline: Double,
        penX: Double,
        unit: Double,
        glyph: Int,
    ): List<Sample> {
        if (poly.isEmpty()) return emptyList()
        val slope = -0.09
        val wobble = 0.035
        val points = ArrayList<Sample>(poly.size)
        for ((index, p) in poly.withIndex()) {
            val pageX = originX + (penX + p.first) * unit
            val pageY = baseline + (p.second - 100.0) * unit
            val w = wobble * kotlin.math.sin(pageX * 0.07 + pageY * 0.03 + glyph * 0.37) * unit * 2.0
            val tilt = slope * (penX + p.first) * unit
            val t = index.toDouble() / (poly.size - 1).coerceAtLeast(1)
            val pressure = (0.55 + 0.35 * kotlin.math.sin(t * Math.PI)).coerceIn(0.15, 1.0)
            points.add(Sample(pageX + w, pageY + tilt, pressure))
        }
        return points
    }
}
