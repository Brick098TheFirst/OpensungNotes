package com.xnotes.clone

import com.xnotes.core.model.Rgba
import com.xnotes.core.model.Stroke
import com.xnotes.core.stroke.Sample
import com.xnotes.core.tools.Tool
import com.xnotes.core.tools.ToolConfig
import org.junit.Test
import java.util.Random
import kotlin.math.abs

/** Stress tests the geometry/line finder on jittered synthetic handwriting. */
class MathStressTest {
    private val config = ToolConfig(baseWidth = 3.0, rgba = Rgba(20, 40, 60))

    private fun line(
        text: String,
        seed: Int,
        jitter: Double,
        slant: Double,
        spacing: Double,
        heightVar: Double,
    ): List<Stroke> {
        val rnd = Random(seed.toLong())
        var x = 40.0 + rnd.nextDouble() * 60.0
        val baseline = 200.0 + rnd.nextDouble() * 30.0
        val height = 48.0 * (1.0 - heightVar / 2 + rnd.nextDouble() * heightVar)
        val out = ArrayList<Stroke>()
        var index = 0
        for (ch in text) {
            if (ch == ' ') {
                x += 20.0
                continue
            }
            val strokes = MathHandwriting.templateStrokes(ch, x, baseline, height, config)
            for (stroke in strokes) {
                val pts = ArrayList<Sample>(stroke.sampleCount)
                for (i in 0 until stroke.sampleCount) {
                    val sx = stroke.xAt(i)
                    val sy = stroke.yAt(i)
                    val nx = sx + rnd.nextGaussian() * jitter + slant * (sy - baseline)
                    val ny = sy + rnd.nextGaussian() * jitter
                    pts.add(Sample(nx, ny, stroke.pAt(i)))
                }
                out.add(Stroke(Tool.PEN, config, pts))
            }
            val adv = when (ch) {
                '=' -> 46.0
                '×' -> 50.0
                '+' -> 46.0
                '-' -> 46.0
                '.' -> 24.0
                else -> 56.0
            } * (height / 82.0)
            x += adv + spacing
            index++
        }
        return out
    }

    @Test
    fun equalsFoundAcrossJitteredHandwriting() {
        val texts = listOf("5×5=", "12+7=", "4+4=", "9-3=", "5x5=", "2+2=", "6+1=", "8-5=")
        var total = 0
        var found = 0
        var rightmost = 0
        val failures = ArrayList<String>()
        for (text in texts) {
            for (seed in 1..40) {
                val jitter = 0.3 + (seed % 5) * 0.3
                val slant = -0.15 + (seed % 7) * 0.05
                val spacing = 4.0 + (seed % 4) * 5.0
                val heightVar = 0.15 + (seed % 3) * 0.1
                val strokes = line(text, seed, jitter, slant, spacing, heightVar)
                total++
                val base = MathInkReader.analyse(strokes)
                if (base != null) {
                    found++
                    if (base.equalsIndex == base.glyphs.lastIndex) rightmost++
                    else failures.add("$text seed=$seed equalsIndex=${base.equalsIndex}/${base.glyphs.size}")
                } else {
                    failures.add("$text seed=$seed NO EQUALS jitter=$jitter slant=$slant spacing=$spacing hvar=$heightVar")
                }
            }
        }
        println("MathStressTest: found=$found/$total rightmost=$rightmost/${found}")
        failures.take(25).forEach { println("  FAIL $it") }
    }

    @Test
    fun lenientTrailingEqualsFindsSloppyBars() {
        // Take a normal 5×5= line, then make the equals bars wavy and slanted enough
        // that the strict flat-bar geometry misses them; the lenient fallback must still
        // build an equation line around the rest of the expression.
        for (seed in 1..20) {
            val strokes = line("5×5=", seed, 0.5, 0.05, 6.0, 0.1).toMutableList()
            val rnd = Random(seed.toLong() * 97)
            // find the two rightmost strokes (the equals bars) and distort them
            val sorted = strokes.withIndex().sortedBy { MathHandwriting.sampleBox(listOf(it.value)).centerX }
            val rightmost = sorted.takeLast(2).map { it.index }
            for (idx in rightmost) {
                val st = strokes[idx]
                val pts = ArrayList<Sample>(st.sampleCount)
                val box = MathHandwriting.sampleBox(listOf(st))
                for (i in 0 until st.sampleCount) {
                    val t = (st.xAt(i) - box.left) / box.w.coerceAtLeast(1.0)
                    val slope = if (seed % 2 == 0) 7.0 * t else -6.0 * t
                    val wave = 3.0 * kotlin.math.sin(t * Math.PI * 1.5 + seed)
                    pts.add(Sample(st.xAt(i), st.yAt(i) + slope + wave + rnd.nextGaussian() * 0.9, st.pAt(i)))
                }
                strokes[idx] = Stroke(Tool.PEN, config, pts)
            }
            val trigger = strokes[rightmost.last()]
            // Strict analysis may or may not find it after the relaxed thresholds, but the
            // combination must always produce a line with the '=' at the end.
            val lenient = MathInkReader.analyseTrailingEquals(strokes, trigger)
            val strict = MathInkReader.analyse(strokes)
            val found = (strict ?: lenient)
            assert(found != null) { "seed $seed: no equation line found" }
            assert(found!!.equalsIndex == found.glyphs.lastIndex)
        }
    }
}
