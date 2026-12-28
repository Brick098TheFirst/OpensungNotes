package com.xnotes.clone

import com.xnotes.core.model.Rgba
import com.xnotes.core.model.Stroke
import com.xnotes.core.tools.Tool
import com.xnotes.core.tools.ToolConfig
import com.xnotes.core.text.RecognizedLatex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Host-side tests for the Samsung-style Math solver: the offline evaluator, the
 * stroke-to-symbol reader (geometry + template recogniser, no ML Kit needed), and the
 * blue answer ink placed after the user's equals sign.
 */
class MathSolverTest {
    private fun solved(input: String, constants: Map<String, Double> = emptyMap()): String {
        val outcome = MathSolver.solveLine(input, constants)
        assertTrue("expected solved: $input -> $outcome", outcome is MathSolver.Outcome.Solved)
        return (outcome as MathSolver.Outcome.Solved).answer
    }

    private fun fails(input: String, constants: Map<String, Double> = emptyMap()) {
        assertTrue(
            "expected failure: $input",
            MathSolver.solveLine(input, constants) is MathSolver.Outcome.Failed,
        )
    }

    @Test
    fun arithmeticMatchesSamsungExamples() {
        assertEquals("25", solved("5×5="))
        assertEquals("25", solved("5x5="))
        assertEquals("8", solved("4 + 4 ="))
        assertEquals("31.2", solved("4 · m =", mapOf("m" to 7.8)))
        assertEquals("1.875", solved("log(75) ="))
        assertEquals("0.699", solved("log10 5 ="))
        assertEquals("9.603", solved("(√830 x 4) ÷ 12 =")) // matches the Samsung example 9.603
        assertEquals("0.707", solved("cos(45°) ="))
        assertEquals("1024", solved("2^10 ="))
        assertEquals("0.17", solved("17% ="))
        assertEquals("33.333", solved("100/3 ="))
        assertEquals("1400", solved("1.4x10^3 ="))
        assertEquals("24", solved("4! ="))
        assertEquals("2.5", solved("10/4 ="))
    }

    @Test
    fun definitionsBecomeConstants() {
        val defined = MathSolver.solveLine("m = 7.8")
        assertTrue(defined is MathSolver.Outcome.Defined)
        assertEquals("m", (defined as MathSolver.Outcome.Defined).name)
        assertEquals(7.8, defined.value, 1e-9)
        assertEquals("31.2", solved("4 · m =", mapOf("m" to 7.8)))
        assertEquals("3.142", MathSolver.format(Math.PI))
        assertEquals("2.718", MathSolver.format(Math.E))
    }

    @Test
    fun rejectsUnparseableInput() {
        fails("")
        fails("12 + 7")
        fails("2x^2 = 8")
        fails("2 + 3 = 6")
        fails("hello")
        fails("5 + =")
    }

    // ---- handwriting reader ----------------------------------------------------

    private fun expressionStrokes(
        text: String,
        x0: Double = 40.0,
        baseline: Double = 180.0,
        height: Double = 48.0,
    ): List<Stroke> {
        val config = ToolConfig(baseWidth = 3.0, rgba = Rgba(26, 58, 70))
        var x = x0
        val out = ArrayList<Stroke>()
        for (ch in text) {
            if (ch == ' ') {
                x += 20.0
                continue
            }
            val strokes = MathHandwriting.templateStrokes(ch, x, baseline, height, config)
            out.addAll(strokes)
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

    @Test
    fun readerReadsFiveTimesFiveEqualsFromStrokes() {
        val strokes = expressionStrokes("5×5=")
        val base = MathInkReader.analyse(strokes)
        assertNotNull("the handwritten '=' should be found", base)
        assertTrue("equals should be the last glyph", base!!.equalsIndex == base.glyphs.lastIndex)
        assertTrue(base.glyphs[base.equalsIndex].equals)
        val line = MathInkReader.enrich(base, recognizer = null)
        val decoded = MathInkReader.decode(line, emptyMap(), allowDefinitionLeft = true)
        assertNotNull("the template reader should read 5×5=", decoded)
        val dec = decoded!!
        assertEquals("25", MathSolver.solveLine(dec.leftText + "=", emptyMap()).let {
            (it as? MathSolver.Outcome.Solved)?.answer
        })
    }

    @Test
    fun answerCopiesTheWritersOwnFiveAndIsBlueAfterEquals() {
        val strokes = expressionStrokes("5×5=")
        val base = MathInkReader.analyse(strokes)!!
        val line = MathInkReader.enrich(base, recognizer = null)
        val decoded = MathInkReader.decode(line, emptyMap(), allowDefinitionLeft = true)!!
        val equals = decoded.line.glyphs[decoded.line.equalsIndex]
        val glyphsForHand = (decoded.left + decoded.right).map { it.text to it.glyph.strokes }

        val answer = MathHandwriting.renderAnswer(
            answer = "25",
            equals = equals.bounds,
            glyphs = glyphsForHand,
            lineHeight = decoded.line.lineHeight,
            baseConfig = ToolConfig(),
            pageRight = 1000.0,
            fallbackX = 40.0,
            fallbackBaseline = 240.0,
        )
        assertTrue(answer.isNotEmpty())
        assertTrue(answer.all { it.config.rgba == MathHandwriting.ANSWER_BLUE })
        assertTrue(answer.all { it.tool == Tool.PEN })
        val box = MathHandwriting.sampleBox(answer)
        assertTrue("answer must sit after the equals sign", box.left > equals.bounds.right)
        assertTrue(box.bottom <= equals.bounds.bottom + decoded.line.lineHeight * 0.6)

        // The '5' in 25 is copied from the writer's own 5: it keeps their stroke shape
        // (same point count as one of the user's 5 strokes) rather than the template.
        val userFives = decoded.left.filter { it.text == "5" }.flatMap { it.glyph.strokes }
        val copied = answer.any { a -> userFives.any { u -> a.sampleCount == u.sampleCount } }
        assertTrue("expected the 5 in 25 to copy the writer's own 5 stroke", copied)
    }

    @Test
    fun answerAlignsWithDigitsNotOperators() {
        val strokes = expressionStrokes("1+2+3+4=")
        val base = MathInkReader.analyse(strokes)!!
        val line = MathInkReader.enrich(base, recognizer = null)
        val decoded = MathInkReader.decode(line, emptyMap(), allowDefinitionLeft = true)!!
        val equals = decoded.line.glyphs[decoded.line.equalsIndex]
        val glyphsForHand = (decoded.left + decoded.right).map { it.text to it.glyph.strokes }
        val answer = MathHandwriting.renderAnswer(
            answer = "10",
            equals = equals.bounds,
            glyphs = glyphsForHand,
            lineHeight = decoded.line.lineHeight,
            baseConfig = ToolConfig(),
            pageRight = 1000.0,
            fallbackX = 40.0,
            fallbackBaseline = 999.0,
        )
        val box = MathHandwriting.sampleBox(answer)
        val digitBottoms = (decoded.left + decoded.right)
            .filter { it.text.length == 1 && it.text[0].isDigit() }
            .map { it.glyph.bounds.bottom }
        val digitBaseline = digitBottoms.average()
        assertTrue(
            "answer baseline ${box.bottom} should match digit baseline $digitBaseline",
            kotlin.math.abs(box.bottom - digitBaseline) <= decoded.line.lineHeight * 0.12,
        )
    }

    @Test
    fun tightPageEdgeShrinksAnswerAfterEqualsInsteadOfMovingItBelow() {
        val strokes = expressionStrokes("12+7=")
        val base = MathInkReader.analyse(strokes)!!
        val line = MathInkReader.enrich(base, recognizer = null)
        val decoded = MathInkReader.decode(line, emptyMap(), allowDefinitionLeft = true)!!
        val equals = decoded.line.glyphs[decoded.line.equalsIndex]
        val glyphsForHand = (decoded.left + decoded.right).map { it.text to it.glyph.strokes }
        fun render(limit: Double) = MathHandwriting.renderAnswer(
            answer = "19",
            equals = equals.bounds,
            glyphs = glyphsForHand,
            lineHeight = decoded.line.lineHeight,
            baseConfig = ToolConfig(),
            pageRight = limit,
            fallbackX = 40.0,
            fallbackBaseline = 999.0,
        )
        val natural = render(1000.0)
        val naturalBox = MathHandwriting.sampleBox(natural)
        val limit = naturalBox.right - naturalBox.w * 0.40
        val tight = render(limit)
        assertTrue(tight.isNotEmpty())
        val tightBox = MathHandwriting.sampleBox(tight)
        assertTrue("answer stays after '='", tightBox.left > equals.bounds.right)
        assertTrue("answer fits in the page limit", tightBox.right <= limit + 0.5)
        assertTrue("answer shrinks to fit", tightBox.w < naturalBox.w * 0.9)
        assertTrue("answer keeps the writing baseline", tightBox.bottom < 260.0)
        assertTrue(
            "answer baseline stays close to the natural one",
            kotlin.math.abs(tightBox.bottom - naturalBox.bottom) <= decoded.line.lineHeight * 0.15,
        )
    }

    @Test
    fun readerHandlesDefinitions() {
        val strokes = expressionStrokes("m=7.8")
        val base = MathInkReader.analyse(strokes)
        assertNotNull("an internal '=' should be recognised too", base)
        val line = MathInkReader.enrich(base!!, recognizer = null)
        val decoded = MathInkReader.decode(line, emptyMap(), allowDefinitionLeft = true)
        assertNotNull(decoded)
        val dec = decoded!!
        val outcome = MathSolver.solveLine(dec.leftText + "=" + dec.rightText, emptyMap())
        assertTrue("expected definition, got $outcome", outcome is MathSolver.Outcome.Defined)
        assertEquals("m", (outcome as MathSolver.Outcome.Defined).name)
    }

    @Test
    fun expandSymbolMapsCommonMlKitReadings() {
        assertTrue(MathInkReader.expandSymbol("s").contains("5"))
        assertTrue(MathInkReader.expandSymbol("l").contains("1"))
        assertTrue(MathInkReader.expandSymbol("t").contains("+"))
        assertTrue(MathInkReader.expandSymbol("x").contains("×"))
        assertTrue(MathInkReader.expandSymbol("q").contains("9"))
    }

    @Test
    fun mlKitStyleReadingsStillDecodeFiveTimesFive() {
        val strokes = expressionStrokes("5×5=")
        val base = MathInkReader.analyse(strokes)!!
        val fives = base.glyphs.filter { it.bounds.centerX < base.glyphs[base.equalsIndex].bounds.centerX }
        // Pretend ML Kit read the two 5s as "S"/"s" and the × as "x"; the reader maps
        // those text readings back to maths symbols and solves 5×5=25.
        val firstFive = fives.first().strokes
        val secondFive = fives.last().strokes
        val times = fives.filter { it !== fives.first() && it !== fives.last() }.firstOrNull()
        val fake: (List<Stroke>, Double) -> List<String> = { ink, _ ->
            when {
                ink === firstFive -> listOf("S")
                ink === secondFive -> listOf("s")
                times != null && ink === times.strokes -> listOf("x")
                else -> emptyList()
            }
        }
        val line = MathInkReader.enrich(base, fake)
        val decoded = MathInkReader.decode(line, emptyMap(), allowDefinitionLeft = true)
        assertNotNull(decoded)
        val outcome = MathSolver.solveLine(decoded!!.leftText + "=", emptyMap())
        assertEquals("25", (outcome as? MathSolver.Outcome.Solved)?.answer)
    }

    @Test
    fun mathOcrLatexReadingsConvertToSolverInput() {
        assertEquals("25", solved(LatexToMath.toPlain("5 \\times 5 =")))
        assertEquals("25", solved(LatexToMath.toPlain("5\\times5=")))
        assertEquals("2.5", solved(LatexToMath.toPlain("\\frac{10}{4}=")))
        assertEquals("1", solved(LatexToMath.toPlain("\\frac{1}{2}+\\frac{1}{2}=")))
        assertEquals("7", solved(LatexToMath.toPlain("\\sqrt{49}=")))
        assertEquals("3", solved(LatexToMath.toPlain("\\sqrt[2]{9}=")))
        assertEquals("0.699", solved(LatexToMath.toPlain("\\log_{10} 5=")))
        assertEquals("1.875", solved(LatexToMath.toPlain("\\log(75)=")))
        assertEquals("0.707", solved(LatexToMath.toPlain("\\cos(45^{\\circ})=")))
        assertEquals("6", solved(LatexToMath.toPlain("\\left(2+4\\right)=")))
        assertEquals("31.2", solved(LatexToMath.toPlain("4\\cdot m="), mapOf("m" to 7.8)))
        assertEquals("25", solved(LatexToMath.toPlain("5 \\chi 5 =")))
        assertEquals("25", solved(LatexToMath.toPlain("5 \\times 5 \\equiv")))
        assertEquals("25", solved(LatexToMath.toPlain("\\mathtt { 5 \\! \\times 5 } =")))
        assertEquals("25", solved(LatexToMath.toPlain("\\boldsymbol { 5 \\times 5 } =")))
        val defined = MathSolver.solveLine(LatexToMath.toPlain("m=7.8"))
        assertTrue(defined is MathSolver.Outcome.Defined)
    }

    @Test
    fun textellerStyleLatexReadingsConvertToSolverInput() {
        fun fromModel(raw: String): String = LatexToMath.toPlain(RecognizedLatex.clean(raw))
        assertEquals("25", solved(fromModel("\\[5 \\times 5\\]") + "="))
        assertEquals("56", solved(fromModel("\\[8 \\times 7\\]") + "="))
        assertEquals("52", solved(fromModel("\\[+23+29\\]") + "="))
        assertEquals("38", solved(fromModel("\\[8+6+6+6+6+6\\]") + "="))
        assertEquals("-0.01", solved(fromModel("\\[44,48-44,49\\]") + "="))
        assertEquals("10", solved(fromModel("\\[9+1\\]") + "="))
        assertEquals("13", solved(fromModel("\\[1+5+7\\]") + "="))
    }
}
