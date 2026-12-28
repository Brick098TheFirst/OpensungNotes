package com.xnotes.clone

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
 * Samsung Notes' Math solver reads an equation that ends with an equals sign and answers
 * it with blue ink that stays editable. On Samsung devices that is a Galaxy AI feature;
 * Opensung Notes stays vendor-free, so this is a local evaluator with the same input
 * contract:
 *
 *  - arithmetic: `12 + 7 =`, `2^10 =`, `(3/4) * 8 =`, `17% =`, `√49 =`, `sin(90°) =`
 *  - linear equations: `2x + 5 = 15` (answers `x = 5`)
 *  - explicit right-hand sides are checked, so a wrong `2 + 3 = 6` is rejected
 *
 * Invalid input is rejected with a reason rather than guessed. The answer is then drawn
 * by [MathHandwriting] as ordinary pen strokes in blue.
 */
object MathSolver {
    data class Result(
        val answer: String,
        val answerText: String,
        val fullText: String,
    )

    sealed class Outcome {
        data class Solved(val result: Result) : Outcome()
        data class Failed(val reason: String) : Outcome()
    }

    private const val ANSWER_BLUE = "blue"
    private const val EPS = 1e-12

    /** The blue used for the generated result, matching the familiar Samsung answer ink. */
    const val ANSWER_COLOUR_R = 38
    const val ANSWER_COLOUR_G = 132
    const val ANSWER_COLOUR_B = 255

    fun solve(input: String): Outcome {
        val raw = input.trim()
        if (raw.isEmpty()) return Outcome.Failed("Write an equation that ends with =")
        val cleaned = clean(raw)
        val equals = cleaned.lastIndexOf('=')
        if (equals < 0) return Outcome.Failed("End the equation with =")
        if (cleaned.indexOf('=') != equals) return Outcome.Failed("Only one = is supported")
        val lhs = cleaned.substring(0, equals).trim()
        val rhs = if (equals == cleaned.lastIndex) "" else cleaned.substring(equals + 1).trim()
        if (lhs.isEmpty()) return Outcome.Failed("Write something before =")

        val variable = firstVariable(lhs + rhs)
        if (variable != null) return solveLinear(lhs, rhs, variable)

        val leftValue = try {
            Calculator(lhs).parse()
        } catch (t: Throwable) {
            null
        } ?: return Outcome.Failed("Could not read the equation")
        if (rhs.isNotEmpty()) {
            val rightValue = try {
                Calculator(rhs).parse()
            } catch (t: Throwable) {
                null
            } ?: return Outcome.Failed("Could not read the equation")
            if (!nearlyEqual(leftValue, rightValue)) {
                return Outcome.Failed("Check the right side: $lhs = ${format(leftValue)}")
            }
        }
        val answer = format(leftValue)
        return Outcome.Solved(
            Result(
                answer = answer,
                answerText = "= $answer",
                fullText = "$lhs = $answer",
            ),
        )
    }

    /** Convert recogniser/IME symbols to ASCII operators the parser understands. */
    fun clean(text: String): String {
        var s = text
            .replace('×', '*')
            .replace('·', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .replace('–', '-')
            .replace('—', '-')
            .replace('（', '(')
            .replace('）', ')')
            .replace('＋', '+')
            .replace('－', '-')
            .replace('＝', '=')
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
            .replace("π", "p")
            .replace("sqrt", "√")
            .replace(Regex("""\s+"""), "")
        s = s.replace(Regex("""(?<=\d)[xX]10\^"""), "*10^")
        s = s.replace(Regex("""(\d+(?:\.\d+)?)!"""), "fact($1)")
        return s
    }

    private fun firstVariable(s: String): Char? {
        // `sin(180°)`, `sqrt(...)`, `fact(...)` are function names, not variables.
        var masked = s
        for (name in FUNCTIONS) masked = masked.replace(name, "")
        for (ch in masked) {
            if (ch in 'a'..'z' && ch != 'e') return ch
        }
        return null
    }

    private fun solveLinear(lhs: String, rhs: String, variable: Char): Outcome {
        val left = try {
            linearForm(lhs, variable)
        } catch (t: Throwable) {
            null
        } ?: return Outcome.Failed("Only linear equations like 2x + 5 = 15 are supported")
        val right = try {
            linearForm(rhs, variable)
        } catch (t: Throwable) {
            null
        } ?: return Outcome.Failed("Only linear equations like 2x + 5 = 15 are supported")
        val a = left.first - right.first
        val b = right.second - left.second
        if (abs(a) < EPS) {
            return Outcome.Failed(if (abs(b) < EPS) "Every value works (identity)" else "No solution")
        }
        val answer = format(b / a)
        val text = "$variable = $answer"
        return Outcome.Solved(Result(answer = answer, answerText = text, fullText = text))
    }

    private fun linearForm(expr: String, variable: Char): Pair<Double, Double>? {
        if (expr.isBlank()) return null
        val result = LinearParser(expr.trim(), variable).parseAll() ?: return null
        if (!result.first.isFinite() || !result.second.isFinite()) return null
        return result
    }

    private class LinearParser(val s: String, val v: Char) {
        var i = 0

        fun parseAll(): Pair<Double, Double>? {
            val result = parseExpression() ?: return null
            return if (i == s.length) result else null
        }

        private fun parseExpression(): Pair<Double, Double>? {
            var result = parseTerm() ?: return null
            while (i < s.length) {
                val ch = s[i]
                if (ch != '+' && ch != '-') break
                i++
                val term = parseTerm() ?: return null
                result = if (ch == '+') {
                    result.first + term.first to result.second + term.second
                } else {
                    result.first - term.first to result.second - term.second
                }
            }
            return result
        }

        private fun parseTerm(): Pair<Double, Double>? {
            var result = parseFactor() ?: return null
            while (i < s.length) {
                val ch = s[i]
                when {
                    ch == '*' || ch == '/' -> {
                        i++
                        val right = parseFactor() ?: return null
                        result = if (ch == '*') multiply(result, right) ?: return null
                        else divide(result, right) ?: return null
                    }
                    ch == v || ch == '(' || ch == '.' || ch.isDigit() -> {
                        val right = parseFactor() ?: return null
                        result = multiply(result, right) ?: return null
                    }
                    else -> break
                }
            }
            return result
        }

        private fun multiply(a: Pair<Double, Double>, b: Pair<Double, Double>): Pair<Double, Double>? {
            val aHasVar = abs(a.first) > EPS
            val bHasVar = abs(b.first) > EPS
            if (aHasVar && bHasVar) return null
            return (a.first * b.second + a.second * b.first) to (a.second * b.second)
        }

        private fun divide(a: Pair<Double, Double>, b: Pair<Double, Double>): Pair<Double, Double>? {
            if (abs(b.first) > EPS || abs(b.second) < EPS) return null
            return (a.first / b.second) to (a.second / b.second)
        }

        private fun parseFactor(): Pair<Double, Double>? {
            var sign = 1.0
            while (i < s.length && (s[i] == '+' || s[i] == '-')) {
                if (s[i] == '-') sign = -sign
                i++
            }
            if (i >= s.length) return null
            val ch = s[i]
            val base: Pair<Double, Double> = when {
                ch == '(' -> {
                    i++
                    val inner = parseExpression() ?: return null
                    if (i >= s.length || s[i] != ')') return null
                    i++
                    inner
                }
                ch == v -> {
                    i++
                    if (!linearSuffix()) return null
                    1.0 to 0.0
                }
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
                    val num = s.substring(start, i).toDoubleOrNull() ?: return null
                    if (i < s.length && s[i] == v) {
                        i++
                        if (!linearSuffix()) return null
                        num to 0.0
                    } else {
                        0.0 to num
                    }
                }
                else -> return null
            }
            return sign * base.first to sign * base.second
        }

        private fun linearSuffix(): Boolean = !(i < s.length && s[i] == '^')
    }

    private class Calculator(val source: String) {
        private val s = source
        private var i = 0

        fun parse(): Double? {
            val value = expression() ?: return null
            if (i != s.length || value.isNaN() || value.isInfinite()) return null
            return value
        }

        private fun expression(): Double? {
            var result = term()
            if (result == null) return null
            while (i < s.length) {
                when (s[i]) {
                    '+' -> { i++; result = result!! + (term() ?: return null) }
                    '-' -> { i++; result = result!! - (term() ?: return null) }
                    else -> return result
                }
            }
            return result
        }

        private fun term(): Double? {
            var result = unary()
            if (result == null) return null
            while (i < s.length) {
                when (s[i]) {
                    '*' -> { i++; result = result!! * (unary() ?: return null) }
                    '/' -> {
                        i++
                        val d = unary() ?: return null
                        if (abs(d) < EPS) return null
                        result = result!! / d
                    }
                    '%' -> {
                        i++
                        result = result!! / 100.0
                    }
                    '(', '√' -> {
                        val next = unary() ?: return null
                        result = result!! * next
                    }
                    else -> return result
                }
            }
            return result
        }

        private fun unary(): Double? {
            if (i >= s.length) return null
            if (s[i] == '+') { i++; return unary() }
            if (s[i] == '-') { i++; return unary()?.let { -it } }
            return power()
        }

        private fun power(): Double? {
            var base = atom() ?: return null
            if (i < s.length && s[i] == '^') {
                i++
                val exponent = unary() ?: return null
                base = base.pow(exponent)
            }
            return base
        }

        private fun atom(): Double? {
            if (i >= s.length) return null
            val ch = s[i]
            if (ch == '(') {
                i++
                val value = expression() ?: return null
                if (i >= s.length || s[i] != ')') return null
                i++
                return value
            }
            if (ch == '√') {
                i++
                val arg = unary() ?: return null
                return if (arg < -EPS) null else sqrt(arg.coerceAtLeast(0.0))
            }
            if (ch == 'p') {
                if (i + 1 < s.length && s[i + 1] == 'i') { i += 2; return Math.PI }
                return null
            }
            if (ch in 'a'..'z') {
                for (name in FUNCTIONS) {
                    if (s.startsWith(name, i)) {
                        i += name.length
                        if (i >= s.length || s[i] != '(') return null
                        i++
                        var arg = expression() ?: return null
                        var degrees = false
                        if (i < s.length && s[i] == '°') {
                            i++
                            degrees = true
                        }
                        if (i >= s.length || s[i] != ')') return null
                        i++
                        if (degrees) arg = Math.toRadians(arg)
                        return applyFunction(name, arg)
                    }
                }
                return null
            }
            if (ch.isDigit() || ch == '.') {
                val start = i
                var dots = 0
                while (i < s.length && (s[i].isDigit() || s[i] == '.')) {
                    if (s[i] == '.') dots++
                    if (dots > 1) return null
                    i++
                }
                if (i < s.length && s[i] == 'e') {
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
            return null
        }

        private fun applyFunction(name: String, arg: Double): Double? = when (name) {
            "sin" -> sin(arg)
            "cos" -> cos(arg)
            "tan" -> tan(arg)
            "ln" -> if (arg <= 0) null else ln(arg)
            "log" -> if (arg <= 0) null else log10(arg)
            "abs" -> abs(arg)
            "exp" -> exp(arg)
            "asin" -> if (arg < -1 || arg > 1) null else asin(arg)
            "acos" -> if (arg < -1 || arg > 1) null else acos(arg)
            "atan" -> atan(arg)
            "floor" -> floor(arg)
            "ceil" -> ceil(arg)
            "round" -> round(arg)
            "fact" -> factorial(arg)
            else -> null
        }
    }

    private val FUNCTIONS = listOf(
        "sin", "cos", "tan", "ln", "log", "abs", "exp", "asin", "acos", "atan",
        "floor", "ceil", "round", "fact",
    )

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

    private fun nearlyEqual(a: Double, b: Double): Boolean =
        abs(a - b) <= 1e-9 * maxOf(1.0, abs(a), abs(b))

    fun format(value: Double): String {
        if (!value.isFinite()) return "undefined"
        if (abs(value - round(value)) < 1e-10 && abs(value) < 1e15) {
            return round(value).toLong().toString()
        }
        val rounded = value.toBigDecimal().round(MathContext(8, RoundingMode.HALF_UP))
        return rounded.stripTrailingZeros().toPlainString()
    }
}
