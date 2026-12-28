package com.xnotes.clone

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Offline Math solver for Opensung Notes.
 *
 * Samsung Notes' Math solver (enabled per note from the three-dot menu) reads an equation
 * written with the S Pen and ending with `=`, and writes the result into the page as blue
 * handwriting. The official feature notes it depends on handwriting recognition, supports
 * arithmetic (`+ - × ÷ %`), powers and roots, parentheses, logarithms and trigonometry
 * (`log`, `ln`, `sin`, `cos`, ...), and user-defined constants as well as π and e.
 * A captured Samsung example uses `4 + 4 =` → 8, `m = 7.8`, `4 · m =` → 31.2,
 * `log(75) =` → 1.875 and `log₁₀ 5 =` → 0.699.
 *
 * Opensung Notes is vendor-free, so this is a local evaluator with the same contract:
 *  - trailing `=`: evaluate the expression and return the formatted answer
 *  - `name = expression`: remember the constant for later expressions in the note
 *  - results are rounded to at most 3 decimal places and trailing zeros are trimmed
 *    (1.875061 -> 1.875, 31.200 -> 31.2, 8.000 -> 8)
 *
 * Unparseable input is rejected rather than guessed.
 */
object MathSolver {
    sealed class Outcome {
        /** [answer] is the text written after the user's `=`, e.g. "25" or "31.2". */
        data class Solved(val answer: String) : Outcome()
        /** A constant definition such as `m = 7.8`; nothing is written next to the line. */
        data class Defined(val name: String, val value: Double) : Outcome()
        data class Failed(val reason: String) : Outcome()
    }

    private const val EPS = 1e-12
    private val IDENTIFIER = Regex("^[A-Za-z]+$")
    private val RESERVED = setOf("pi", "e", "sin", "cos", "tan", "asin", "acos", "atan", "ln", "log", "log10", "sqrt", "abs", "exp", "floor", "ceil", "round", "fact")
    private val FUNCTIONS = setOf("sin", "cos", "tan", "asin", "acos", "atan", "ln", "log", "log10", "sqrt", "abs", "exp", "floor", "ceil", "round", "fact")

    /**
     * Solve one recognised line. [constants] holds definitions remembered in the note
     * (`m = 7.8`).
     */
    fun solveLine(raw: String, constants: Map<String, Double> = emptyMap()): Outcome {
        val cleaned = clean(raw)
        if (cleaned.isEmpty()) return Outcome.Failed("Empty equation")
        val eq = cleaned.indexOf('=')
        if (eq < 0) return Outcome.Failed("No equals sign")
        if (cleaned.indexOf('=', eq + 1) >= 0) return Outcome.Failed("Only one = is supported")
        val lhs = cleaned.substring(0, eq)
        val rhs = cleaned.substring(eq + 1)
        if (lhs.isEmpty()) return Outcome.Failed("Nothing before =")
        if (rhs.isEmpty()) {
            // Unfinished expression ending with '=': evaluate the left-hand side.
            val value = evaluate(lhs, constants) ?: return Outcome.Failed("Could not solve $lhs")
            return Outcome.Solved(format(value))
        }
        // A complete line with both sides: a definition (`m = 7.8`) if the left is a name.
        val rhsValue = evaluate(rhs, constants) ?: return Outcome.Failed("Could not solve $rhs")
        if (IDENTIFIER.matches(lhs) && lhs !in RESERVED) {
            return Outcome.Defined(lhs, rhsValue)
        }
        return Outcome.Failed("Only expressions ending with = or name = value are supported")
    }

    /** Evaluate an expression with the built-in constants, functions and [constants]. */
    fun evaluate(raw: String, constants: Map<String, Double> = emptyMap()): Double? {
        val cleaned = clean(raw)
        if (cleaned.isEmpty() || cleaned.contains('=')) return null
        return try {
            Parser(cleaned, constants).parseAll()
        } catch (t: Throwable) {
            null
        }
    }

    /**
     * Normalise common recogniser/Unicode shorthands into the ASCII form the parser reads.
     * Also resolves the common ambiguity where an `x` between numbers means multiplication
     * (`5x5` -> `5*5`, `(√830 x 4)` -> `(√830*4)`) while `2x+6` keeps `x` as a variable.
     */
    fun clean(text: String): String {
        var s = text
            .replace('×', '*')
            .replace('✕', '*')
            .replace('·', '*')
            .replace('⋅', '*')
            .replace('∙', '*')
            .replace('÷', '/')
            .replace('∕', '/')
            .replace('⁄', '/')
            .replace('−', '-')
            .replace('–', '-')
            .replace('—', '-')
            .replace('‐', '-')
            .replace('‑', '-')
            .replace('＋', '+')
            .replace('－', '-')
            .replace('＝', '=')
            .replace('（', '(')
            .replace('）', ')')
            .replace('［', '(')
            .replace('］', ')')
            .replace('＊', '*')
            .replace('／', '/')
            .replace('。', '.')
            .replace('，', ',')
            .replace("⁰", "^0")
            .replace("¹", "^1")
            .replace("²", "^2")
            .replace("³", "^3")
            .replace("⁴", "^4")
            .replace("⁵", "^5")
            .replace("⁶", "^6")
            .replace("⁷", "^7")
            .replace("⁸", "^8")
            .replace("⁹", "^9")
            .replace("π", "pi")
            .replace(Regex("""\s+"""), "")
        // Comma as a decimal mark between digits (common in handwritten notes).
        s = s.replace(Regex("""(?<=\d),(?=\d)"""), ".")
        // `log_10` -> `log10`, `log_{10}` -> `log10`.
        s = s.replace(Regex("""log_?\{?10\}?"""), "log10")
        // Scientific shorthand: 1.4x10^3 -> 1.4*10^3.
        s = s.replace(Regex("""(?<=\d)[xX]10\^"""), "*10^")
        // `x` between numeric/parenthesised operands is a multiplication sign:
        // 5x5 -> 5*5, (2)x3 -> (2)*3, 2x(3+4) -> 2*(3+4). An `x` next to an operator
        // or at the end stays the algebra variable (`2x + 6`).
        s = s.replace(Regex("""(?<=[\d)])[xX](?=[\d(√]|pi)"""), "*")
        s = s.replace(Regex("""(?<=[\d)])[xX](?=[a-zA-Z](?![a-zA-Z]))"""), "*")
        // Factorial suffix: 5! -> fact(5).
        s = s.replace(Regex("""(\d+(?:\.\d+)?)!"""), "fact($1)")
        return s
    }

    /** Format to at most three decimal places, trimming trailing zeros. */
    fun format(value: Double): String {
        if (!value.isFinite()) return "undefined"
        val av = abs(value)
        if (av >= 1e12 || (av > 0.0 && av < 5e-4)) {
            return BigDecimal(value).round(MathContext(6, RoundingMode.HALF_UP))
                .stripTrailingZeros().toString().replace('E', 'e')
        }
        val rounded = BigDecimal(value).setScale(3, RoundingMode.HALF_UP)
        if (rounded.compareTo(BigDecimal.ZERO) == 0) return "0"
        return rounded.stripTrailingZeros().toPlainString()
    }

    // ---- expression parser -----------------------------------------------------

    private class Parser(val s: String, val constants: Map<String, Double>) {
        var i = 0

        fun parseAll(): Double? {
            val v = expression() ?: return null
            if (i != s.length || v.isNaN() || v.isInfinite()) return null
            return v
        }

        private fun expression(): Double? {
            var v = term() ?: return null
            while (i < s.length) {
                val c = s[i]
                if (c == '+' || c == '-') {
                    i++
                    val rhs = term() ?: return null
                    v = if (c == '+') v + rhs else v - rhs
                } else break
            }
            return v
        }

        private fun term(): Double? {
            var v = unary() ?: return null
            while (i < s.length) {
                val c = s[i]
                when {
                    c == '*' -> {
                        i++
                        v *= unary() ?: return null
                    }
                    c == '/' -> {
                        i++
                        val d = unary() ?: return null
                        if (abs(d) < EPS) return null
                        v /= d
                    }
                    startsPrimary(i) -> {
                        // Implicit multiplication: 2(3+4), 2pi, 2√9, (1+2)(3+4).
                        v *= unary() ?: return null
                    }
                    else -> return v
                }
            }
            return v
        }

        private fun unary(): Double? {
            if (i >= s.length) return null
            if (s[i] == '+') { i++; return unary() }
            if (s[i] == '-') { i++; return unary()?.let { -it } }
            return power()
        }

        private fun power(): Double? {
            var base = postfix() ?: return null
            if (i < s.length && s[i] == '^') {
                i++
                val exponent = unary() ?: return null
                base = base.pow(exponent)
            }
            return base
        }

        private fun postfix(): Double? {
            var v = primary() ?: return null
            while (i < s.length) {
                when (s[i]) {
                    '%' -> { i++; v /= 100.0 }
                    '!' -> { i++; v = factorial(v) ?: return null }
                    else -> break
                }
            }
            return v
        }

        private fun primary(): Double? {
            if (i >= s.length) return null
            val c = s[i]
            if (c == '(') {
                i++
                val v = expression() ?: return null
                if (i >= s.length || s[i] != ')') return null
                i++
                return v
            }
            if (c == '√') {
                i++
                val arg = unary() ?: return null
                if (arg < -EPS) return null
                return sqrt(arg.coerceAtLeast(0.0))
            }
            if (c.isDigit() || c == '.') return number()
            if (c.isLetter()) return identifier()
            return null
        }

        private fun number(): Double? {
            val start = i
            var dots = 0
            while (i < s.length && (s[i].isDigit() || s[i] == '.')) {
                if (s[i] == '.') dots++
                if (dots > 1) return null
                i++
            }
            // Scientific notation: 1.4e3, 2e-3 (only when e is followed by a digit/sign).
            if (i < s.length && (s[i] == 'e' || s[i] == 'E')) {
                val save = i
                i++
                if (i < s.length && (s[i] == '+' || s[i] == '-')) i++
                val expStart = i
                while (i < s.length && s[i].isDigit()) i++
                if (expStart == i) i = save
            }
            val value = s.substring(start, i).toDoubleOrNull() ?: return null
            if (i < s.length && s[i] == '°') {
                i++
                return Math.toRadians(value)
            }
            return value
        }

        private fun identifier(): Double? {
            val start = i
            while (i < s.length && s[i].isLetter()) i++
            var name = s.substring(start, i)
            // `log10` is a function name, not `log` followed by `10`. Spaces are gone,
            // so `log10 5` arrives as `log105`: keep the base 10 and give the remaining
            // digits back to the argument parser.
            if (name == "log") {
                val digitsStart = i
                while (i < s.length && s[i].isDigit()) i++
                if (i > digitsStart) {
                    val digits = s.substring(digitsStart, i)
                    if (digits == "10") {
                        name = "log10"
                    } else if (digits.startsWith("10") && digits.length > 2) {
                        name = "log10"
                        i -= digits.length - 2
                    } else {
                        i = digitsStart // `log5` / `log75` -> log(5) / log(75)
                    }
                }
            }
            if (name in FUNCTIONS) {
                val arg: Double
                if (i < s.length && s[i] == '(') {
                    i++
                    arg = expression() ?: return null
                    if (i >= s.length || s[i] != ')') return null
                    i++
                } else {
                    // `sin 45°`, `ln 2`, `log10 5`: take the next unary operand.
                    arg = unary() ?: return null
                }
                return applyFunction(name, arg)
            }
            return when (name) {
                "pi" -> Math.PI
                "e" -> Math.E
                else -> constants[name]
            }
        }

        private fun applyFunction(name: String, arg: Double): Double? = when (name) {
            "sin" -> sin(arg)
            "cos" -> cos(arg)
            "tan" -> tan(arg)
            "asin" -> if (arg < -1 || arg > 1) null else asin(arg)
            "acos" -> if (arg < -1 || arg > 1) null else acos(arg)
            "atan" -> atan(arg)
            "ln" -> if (arg <= 0) null else ln(arg)
            "log" -> if (arg <= 0) null else log10(arg)
            "log10" -> if (arg <= 0) null else log10(arg)
            "sqrt" -> if (arg < -EPS) null else sqrt(arg.coerceAtLeast(0.0))
            "abs" -> abs(arg)
            "exp" -> exp(arg)
            "floor" -> floor(arg)
            "ceil" -> ceil(arg)
            "round" -> round(arg)
            "fact" -> factorial(arg)
            else -> null
        }

        private fun startsPrimary(at: Int): Boolean {
            if (at >= s.length) return false
            val c = s[at]
            return c.isDigit() || c == '.' || c == '(' || c == '√' || c.isLetter()
        }

        private fun factorial(x: Double): Double? {
            if (x < 0 || x > 170 || x % 1.0 != 0.0) return null
            var result = 1.0
            var n = 2
            while (n <= x.toInt()) {
                result *= n
                n++
            }
            return result
        }
    }
}
