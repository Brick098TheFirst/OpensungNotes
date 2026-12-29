package com.xnotes.clone

/**
 * Converts the LaTeX that the optional handwritten-maths OCR models produce
 * (pix2text-mfr / TexTeller / PP-FormulaNet) into the plain infix maths [MathSolver]
 * evaluates.
 *
 * The formula models return things like `\frac{10}{4}=`, `\sqrt{49}=`,
 * `\cos(45^{\circ})=` or `\log_{10}5=`. This handles the arithmetic subset the solver
 * understands and leaves unsupported constructs loudly unparseable rather than guessing.
 */
object LatexToMath {
    fun toPlain(latex: String): String {
        if (latex.isBlank()) return ""
        var s = latex.trim()
        // Strip math delimiters and invisible spacing commands.
        s = s.replace("$$", "").replace("$", "")
        s = s.replace("\\[", "").replace("\\]", "")
        s = s.replace(Regex("""\\(left|right|middle)\s*"""), "")
        s = s.replace(Regex("""\\(big|Big|bigg|Bigg)\s*"""), "")
        s = s.replace(Regex("""\\(quad|qquad|!|,|;|:|enspace|thinspace)\s*"""), "")
        s = s.replace("\\ ", " ")
        s = s.replace("\\\\", " ")
        // `\log_{10}` / `\log_10` before generic scripts are flattened.
        s = s.replace(Regex("""\\log\s*_\s*\{\s*10\s*\}"""), "log10 ")
        s = s.replace(Regex("""\\log\s*_\s*10\b"""), "log10 ")
        // Degree superscripts: 45^{\circ} -> 45°
        s = s.replace(Regex("""\^\s*\{\s*\\(circ|degree)\s*\}"""), "°")
        s = s.replace(Regex("""\^\s*\\(circ|degree)\b"""), "°")
        // Formatting wrappers that just carry their argument.
        for (name in listOf("mathrm", "mathbf", "mathit", "mathsf", "mathtt", "text", "textrm", "textbf", "operatorname", "boldsymbol")) {
            s = replaceOneArg(s, name) { it }
        }
        // Fractions, including nested ones: \frac{A}{B} -> (A)/(B).
        var changed = true
        var guard = 0
        while (changed && guard++ < 40) {
            changed = false
            val start = findCommand(s, listOf("frac", "dfrac", "tfrac"))
            if (start < 0) break
            val cmdEnd = commandEnd(s, start)
            val (a, afterA) = readBraced(s, cmdEnd) ?: break
            val (b, afterB) = readBraced(s, afterA) ?: break
            val repl = "(${toPlain(a)})/(${toPlain(b)})"
            s = s.substring(0, start) + repl + s.substring(afterB)
            changed = true
        }
        // Square roots: \sqrt{A} -> √(A), and \sqrt[n]{A} -> (A)^(1/(n)).
        changed = true
        guard = 0
        while (changed && guard++ < 40) {
            changed = false
            val start = findCommand(s, listOf("sqrt"))
            if (start < 0) break
            val cmdEnd = commandEnd(s, start)
            var i = skipSpaces(s, cmdEnd)
            var index: String? = null
            if (i < s.length && s[i] == '[') {
                val close = s.indexOf(']', i + 1)
                if (close < 0) break
                index = s.substring(i + 1, close)
                i = close + 1
            }
            val (body, after) = readBraced(s, i) ?: break
            val inner = toPlain(body)
            val repl = if (index != null) "($inner)^(1/(${toPlain(index)}))" else "√($inner)"
            s = s.substring(0, start) + repl + s.substring(after)
            changed = true
        }
        // Remaining superscripts and subscripts become parenthesised scripts.
        s = convertScripts(s, '^')
        s = convertScripts(s, '_')
        // Operators, constants and function commands.
        val commands = mapOf(
            "times" to "*", "cdot" to "*", "ast" to "*", "star" to "*",
            // The formula models often read a handwritten multiplication x as chi/Xi,
            // and '=' as equiv. MathSolver.clean turns x between numbers into '*'.
            "chi" to "x", "Xi" to "x", "equiv" to "=",
            "div" to "/", "pi" to "pi", "circ" to "°", "degree" to "°",
            "ln" to "ln ", "log" to "log ", "sin" to "sin ", "cos" to "cos ", "tan" to "tan ",
            "asin" to "asin ", "acos" to "acos ", "atan" to "atan ",
            "exp" to "exp ", "min" to "min ", "max" to "max ",
            "le" to "≤", "leq" to "≤", "ge" to "≥", "geq" to "≥", "neq" to "!=",
        )
        s = replaceCommands(s) { name ->
            commands[name] ?: when {
                // Unknown command: drop the backslash but keep its letters so it fails loudly
                // in the solver rather than silently changing the expression.
                name.length > 0 -> name
                else -> ""
            }
        }
        s = s.replace("\\%", "%")
        s = s.replace("\\{", "(").replace("\\}", ")")
        s = s.replace("{", "").replace("}", "")
        s = s.replace("\\", "")
        return s.trim()
    }

    private fun findCommand(s: String, names: List<String>): Int {
        var i = 0
        while (i < s.length) {
            if (s[i] == '\\') {
                val end = i + 1
                var j = end
                while (j < s.length && s[j].isLetter()) j++
                if (j > end) {
                    val name = s.substring(end, j)
                    if (name in names) return i
                    i = j
                    continue
                }
            }
            i++
        }
        return -1
    }

    private fun commandEnd(s: String, start: Int): Int {
        var j = start + 1
        while (j < s.length && s[j].isLetter()) j++
        return j
    }

    private fun skipSpaces(s: String, from: Int): Int {
        var i = from
        while (i < s.length && s[i].isWhitespace()) i++
        return i
    }

    /** Read a `{...}` group starting at the next non-space char after [from]. Returns content and index after `}`. */
    private fun readBraced(s: String, from: Int): Pair<String, Int>? {
        var i = skipSpaces(s, from)
        if (i >= s.length || s[i] != '{') return null
        var depth = 0
        val start = i + 1
        var j = i
        while (j < s.length) {
            val c = s[j]
            if (c == '\\') {
                j += 2
                continue
            }
            if (c == '{') depth++
            if (c == '}') {
                depth--
                if (depth == 0) return s.substring(start, j) to (j + 1)
            }
            j++
        }
        return null
    }

    private fun replaceOneArg(s: String, name: String, transform: (String) -> String): String {
        var out = s
        var guard = 0
        while (guard++ < 40) {
            val at = findCommand(out, listOf(name))
            if (at < 0) break
            val end = commandEnd(out, at)
            val (arg, after) = readBraced(out, end) ?: break
            out = out.substring(0, at) + transform(arg) + out.substring(after)
        }
        return out
    }

    private fun convertScripts(s: String, marker: Char): String {
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == marker) {
                val next = skipSpaces(s, i + 1)
                if (next < s.length && s[next] == '{') {
                    val parsed = readBraced(s, next)
                    if (parsed != null) {
                        sb.append(marker).append('(').append(toPlain(parsed.first)).append(')')
                        i = parsed.second
                        continue
                    }
                } else if (next < s.length) {
                    // Already parenthesised, e.g. the ^(...) this converter emitted for \sqrt.
                    if (s[next] == '(') {
                        sb.append(marker)
                        i = next
                        continue
                    }
                    // Single-token script: a number, a letter or a short command.
                    if (s[next] == '\\') {
                        var j = next + 1
                        while (j < s.length && s[j].isLetter()) j++
                        val token = s.substring(next, j)
                        sb.append(marker).append('(').append(toPlain(token)).append(')')
                        i = j
                        continue
                    }
                    // e.g. x^2 -> x^(2); keep the rest parsed normally.
                    sb.append(marker).append('(').append(s[next]).append(')')
                    i = next + 1
                    continue
                }
            }
            sb.append(c)
            i++
        }
        return sb.toString()
    }

    private fun replaceCommands(s: String, map: (String) -> String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            if (s[i] == '\\' && i + 1 < s.length) {
                var j = i + 1
                if (s[j].isLetter()) {
                    while (j < s.length && s[j].isLetter()) j++
                    val name = s.substring(i + 1, j)
                    sb.append(map(name))
                    i = j
                } else {
                    val ch = s[j]
                    // Escaped single symbols: keep common ones, drop the backslash otherwise.
                    sb.append(ch)
                    i = j + 1
                }
            } else {
                sb.append(s[i])
                i++
            }
        }
        return sb.toString()
    }
}
