package com.xnotes.clone

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Host-side tests for the local Math solver and its blue handwritten output. */
class MathSolverTest {
    private fun answer(input: String): String {
        val outcome = MathSolver.solve(input)
        assertTrue("expected solved: $input -> $outcome", outcome is MathSolver.Outcome.Solved)
        return (outcome as MathSolver.Outcome.Solved).result.answer
    }

    private fun fails(input: String) {
        assertTrue("expected failure: $input", MathSolver.solve(input) is MathSolver.Outcome.Failed)
    }

    @Test
    fun arithmetic() {
        assertEquals("19", answer("12 + 7 ="))
        assertEquals("9", answer("3^2 ="))
        assertEquals("10", answer("2(3 + 2) ="))
        assertEquals("0.17", answer("17% ="))
        assertEquals("7", answer("√49 ="))
        assertEquals("0", answer("sin(180°) ="))
        assertEquals("24", answer("4! ="))
        assertEquals("1400", answer("1.4x10^3 ="))
    }

    @Test
    fun unicodeOperators() {
        assertEquals("19", answer("12 × 7 − 65 ="))
        assertEquals("2", answer("8 ÷ 4 ="))
        assertEquals("9", answer("3² ="))
        assertEquals("12", answer("4 + 8 = 12"))
    }

    @Test
    fun linearEquations() {
        assertEquals("5", answer("2x + 5 = 15"))
        assertEquals("4", answer("3x = 12"))
        assertEquals("-2", answer("x + 5 = 3"))
        assertEquals("3", answer("2(x + 1) = 8"))
        assertEquals("5", answer("(x + 1) / 2 = 3"))
    }

    @Test
    fun rejectsUnsupported() {
        fails("")
        fails("12 + 7")
        fails("2x^2 = 8")
        fails("2 + 3 = 6")
        fails("hello")
        fails("2x + 3 = 2x + 4")
    }

    @Test
    fun answerIsWrittenAsBluePenStrokes() {
        val page = com.xnotes.core.model.Page(1080.0, 1440.0)
        val strokes = MathHandwriting.placeOn(page, "= 19")
        assertTrue(strokes.isNotEmpty())
        assertTrue(strokes.all { it.config.rgba == MathHandwriting.ANSWER_BLUE })
        assertTrue(strokes.all { it.tool == com.xnotes.core.tools.Tool.PEN })
        assertTrue(strokes.all { it.samples.size >= 2 })
        val (w, h) = MathHandwriting.measure("= 19", 28.0)
        assertTrue("expected positive size", w > 0.0 && h > 0.0)
    }
}
