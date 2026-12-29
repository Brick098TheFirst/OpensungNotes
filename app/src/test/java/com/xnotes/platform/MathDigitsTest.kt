package com.xnotes.platform

import com.xnotes.clone.MathHandwriting
import com.xnotes.clone.MathInkReader
import com.xnotes.clone.MathSolver
import com.xnotes.core.model.Rgba
import com.xnotes.core.model.Stroke
import com.xnotes.core.stroke.Sample
import com.xnotes.core.tools.ToolConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

/** Host-side checks for the bundled tiny digit classifier and the math reader's candidate gate. */
class MathDigitsTest {
    private fun load(): MathDigits {
        val file = listOf(
            File("src/main/assets/math/digits.bin"),
            File("app/src/main/assets/math/digits.bin"),
        ).first { it.isFile }
        return MathDigits.read(file.inputStream())
    }

    private fun config() = ToolConfig(baseWidth = 3.0, rgba = Rgba(20, 40, 60))

    private fun lineStrokes(
        text: String,
        x0: Double = 40.0,
        baseline: Double = 180.0,
        height: Double = 48.0,
        config: ToolConfig = config(),
    ): List<Stroke> {
        var x = x0
        val out = ArrayList<Stroke>()
        for (ch in text) {
            if (ch == ' ') {
                x += 20.0
                continue
            }
            out.addAll(MathHandwriting.templateStrokes(ch, x, baseline, height, config))
            val advance = when (ch) {
                '=' -> 46.0
                '×' -> 50.0
                '+' -> 46.0
                '-' -> 46.0
                '.' -> 24.0
                else -> 56.0
            } * (height / 82.0)
            x += advance + 9.0
        }
        return out
    }

    private fun solve(strokes: List<Stroke>, digits: MathDigits, expected: String) {
        val base = MathInkReader.analyse(strokes)
        assertNotNull("line should be segmented", base)
        val line = MathInkReader.enrich(base!!, recognizer = null, digits = digits)
        val decoded = MathInkReader.decode(line, emptyMap(), allowDefinitionLeft = true)
        assertNotNull("line should decode", decoded)
        val outcome = MathSolver.solveLine(decoded!!.leftText + "=" + decoded.rightText, emptyMap())
        assertTrue("expected solved, got $outcome", outcome is MathSolver.Outcome.Solved)
        assertEquals(expected, (outcome as MathSolver.Outcome.Solved).answer)
    }

    @Test
    fun mergesDetachedFourAndReadsDivisionSign() {
        val digits = load()
        val height = 48.0
        val baseline = 180.0
        // Open handwritten 4 with the vertical stroke lifted clear of the left part.
        val four = MathHandwriting.templateStrokes('4', 40.0, baseline, height, config()).toMutableList()
        val vertical = four.removeAt(four.lastIndex)
        val shifted = Stroke(
            vertical.tool,
            vertical.config,
            (0 until vertical.sampleCount).map { i ->
                Sample(vertical.xAt(i) + 24.0 * (height / 82.0), vertical.yAt(i), vertical.pAt(i))
            },
        )
        four.add(shifted)
        val rest = lineStrokes("+1=", x0 = 92.0, baseline = baseline, height = height)
        solve(four + rest, digits, "5")
        solve(lineStrokes("8÷2="), digits, "4")
    }

    @Test
    fun recognizesEveryDigitFromTheVectorHandAndRejectsLetters() {
        val digits = load()
        val cfg = config()
        for (ch in '0'..'9') {
            val strokes = MathHandwriting.templateStrokes(ch, 40.0, 180.0, 48.0, cfg)
            val probs = digits.probabilities(strokes)
            assertNotNull("digit $ch", probs)
            val best = (0..9).maxByOrNull { probs!![it] }!!
            assertEquals("template digit $ch", ch - '0', best)
            val candidates = MathInkReader.digitModelCandidates(probs!!)
            assertTrue("digit $ch should offer a candidate", candidates.isNotEmpty())
            assertEquals(ch.toString(), candidates.first().text)
        }
        for (ch in listOf('m', 'a', 'e', 'x', '+', '×')) {
            val strokes = MathHandwriting.templateStrokes(ch, 40.0, 180.0, 48.0, cfg)
            val probs = digits.probabilities(strokes)!!
            assertEquals("template $ch should sum to one", 1f, probs.sum(), 0.001f)
            assertTrue("template $ch should be classified as other", probs[10] > probs.maxOf { if (it == probs[10]) 0f else it })
            assertTrue("template $ch should not offer digits", MathInkReader.digitModelCandidates(probs).isEmpty())
        }
    }

    @Test
    fun probabilitiesAreNormalisedAndStable() {
        val digits = load()
        val strokes = MathHandwriting.templateStrokes('5', 10.0, 120.0, 54.0, config())
        val p = digits.probabilities(strokes)!!
        assertEquals(11, p.size)
        assertEquals(1f, p.sum(), 0.0005f)
        assertTrue(p.all { it >= 0f && it <= 1f })
        assertEquals(5, (0..9).maxByOrNull { p[it] })
        assertTrue(p[5] > 0.8f)
    }

    @Test
    fun rasteriserNormalisesInkIntoTheModelWindow() {
        val strokes = MathHandwriting.templateStrokes('7', 500.0, 900.0, 120.0, config())
        val image = MathDigits.rasterize(strokes)
        assertNotNull(image)
        assertEquals(28 * 28, image!!.size)
        assertTrue(image.max() > 0.6f)
        var mass = 0f
        var cx = 0f
        for (y in 0 until 28) for (x in 0 until 28) {
            val v = image[y * 28 + x]
            mass += v
            cx += v * (x + 0.5f)
        }
        assertTrue(abs(cx / mass - 14f) <= 1.2f)
    }
}
