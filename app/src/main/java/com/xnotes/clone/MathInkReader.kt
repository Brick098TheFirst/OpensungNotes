package com.xnotes.clone

import com.xnotes.core.geometry.Rect
import com.xnotes.core.model.Stroke
import com.xnotes.core.stroke.Sample
import com.xnotes.core.tools.Tool
import com.xnotes.core.tools.ToolConfig
import com.xnotes.platform.MathDigits
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Reads handwritten maths from pen strokes, for the automatic Math solver.
 *
 * Research on Samsung Notes' Math solver shows the result follows the writer's ink after
 * an equals sign, and Samsung's own documentation says the accuracy depends on
 * handwriting recognition and a handwriting language pack. ML Kit Digital Ink has no
 * maths model (its general text model reads whole maths lines poorly), so like the
 * open-source inkgwright reader this segments strokes into symbols first, then asks the
 * on-device recogniser about one symbol at a time and fuses that with geometry:
 *
 *  - geometry alone recognises flat bars, stacked bars (=), crosses (+, ×), divide,
 *    decimal dots and brackets;
 *  - ML Kit Digital Ink (when a handwriting model is downloaded) supplies digit/letter
 *    candidates through [recognizer];
 *  - a built-in $P point-cloud classifier over Opensung Notes' own vector alphabet is
 *    always available, so Math solver still works on builds/ROMs without the model;
 *  - a small beam decoder picks the best sequence that the solver can actually parse.
 *
 * Everything here is pure Kotlin over the stroke model and can be tested on the JVM.
 */
internal object MathInkReader {
    private const val TEMPLATE_POINTS = 8
    private const val MAX_BEAM = 64

    data class Candidate(val text: String, val score: Double)

    data class Glyph(
        val strokes: List<Stroke>,
        val bounds: Rect,
        val candidates: List<Candidate>,
        val equals: Boolean = false,
    )

    data class Line(
        val lineHeight: Double,
        val glyphs: List<Glyph>,
        val equalsIndex: Int,
        val strokes: List<Stroke>,
    )

    data class GlyphChar(val glyph: Glyph, val text: String)

    data class Decoded(
        val line: Line,
        val left: List<GlyphChar>,
        val right: List<GlyphChar>,
        val leftText: String,
        val rightText: String,
    )

    // ---- line collection -------------------------------------------------------

    /**
     * The strokes forming the equation line that [trigger] just completed or extended.
     * Only strokes on the same writing band and in the same contiguous run of symbols
     * are taken, so unrelated notes nearby are never fed to the recogniser.
     */
    fun collectLine(all: List<Stroke>, trigger: Stroke, excluded: Set<Stroke>): List<Stroke> {
        if (trigger.sampleCount == 0) return listOf(trigger)
        val triggerBox = sampleBox(listOf(trigger))
        val others = all.filter {
            it !== trigger && it !in excluded && it.sampleCount > 0 && it.tool.isStroke
        }
        val typical = median(
            others.map { sampleBox(listOf(it)).h }.filter { it > 2.0 && it < 500.0 },
        ).takeIf { it > 0.0 } ?: max(triggerBox.h, 20.0)
        val centerY = triggerBox.centerY
        fun band(radius: Double) = others.filter { abs(sampleBox(listOf(it)).centerY - centerY) <= radius }

        var line = band(max(typical * 0.95, triggerBox.h * 1.2))
        val lineHeight = median(
            line.map { sampleBox(listOf(it)).h }.filter { it > typical * 0.3 },
        ).takeIf { it > 0.0 } ?: typical
        val radius = max(lineHeight * 0.85, triggerBox.h * 1.1)
        line = band(radius)

        // Contiguous horizontal cluster containing the trigger: start with its box and
        // repeatedly absorb symbols whose gap is smaller than a word space.
        val gapLimit = max(lineHeight * 1.35, 28.0)
        val cluster = ArrayList<Stroke>()
        cluster.add(trigger)
        var left = triggerBox.left
        var right = triggerBox.right
        var changed = true
        while (changed) {
            changed = false
            for (s in line) {
                if (s in cluster) continue
                val b = sampleBox(listOf(s))
                val gap = max(left - b.right, b.left - right)
                if (gap <= gapLimit) {
                    cluster.add(s)
                    left = min(left, b.left)
                    right = max(right, b.right)
                    changed = true
                }
            }
        }
        return cluster.sortedBy { sampleBox(listOf(it)).centerX }
    }

    // ---- line analysis + symbol segmentation -----------------------------------

    /**
     * Analyse the line: segment strokes into symbols, find the `=` glyph and return the
     * glyphs with their geometric candidates. Returns null when no equals sign is found.
     */
    fun analyse(strokes: List<Stroke>): Line? {
        if (strokes.isEmpty()) return null
        // Segmentation thresholds start from the tallest stroke (the writing height),
        // then the line height is refined from the grouped glyphs.
        val roughHeight = strokes.maxOf { sampleBox(listOf(it)).h }.coerceAtLeast(6.0)
        val groups = segmentSymbols(strokes, roughHeight)
            .sortedBy { groupBox(it).centerX }
        if (groups.isEmpty()) return null
        val lineHeight = estimateLineHeight(groups)
        val glyphs = groups.map { group ->
            val geo = geometryCandidates(group, lineHeight)
            Glyph(
                strokes = group,
                bounds = groupBox(group),
                candidates = geo,
                equals = geo.any { it.text == "=" && it.score >= 0.9 },
            )
        }.sortedBy { it.bounds.centerX }
        val equalsIndex = glyphs.indexOfLast { it.equals }
        if (equalsIndex < 0) return null
        // If several pairs look like '=', keep the one that makes the most sense: the
        // last one is the usual equation terminator.
        return Line(lineHeight, glyphs, equalsIndex, strokes)
    }

    /**
     * Lenient fallback for a trailing '=' that the strict geometry missed: if [trigger]
     * and another stroke look like two horizontal bars stacked as '=', build the same
     * [Line] around the rest of the expression. The expensive OCR then reads the raw
     * ink directly, so wavy bars or unusual spacing no longer prevent solving.
     */
    fun analyseTrailingEquals(strokes: List<Stroke>, trigger: Stroke): Line? {
        if (strokes.size < 3 || trigger.sampleCount == 0) return null
        val roughHeight = strokes.maxOf { sampleBox(listOf(it)).h }.coerceAtLeast(6.0)
        val tb = sampleBox(listOf(trigger))
        if (!barLike(tb, roughHeight)) return null
        var partner: Stroke? = null
        var bestScore = Double.MAX_VALUE
        for (s in strokes) {
            if (s === trigger || s.sampleCount == 0) continue
            val b = sampleBox(listOf(s))
            if (!barLike(b, roughHeight)) continue
            val overlap = min(tb.right, b.right) - max(tb.left, b.left)
            val minW = min(tb.w, b.w)
            val maxW = max(tb.w, b.w)
            if (minW <= 0.0 || overlap < 0.25 * minW) continue
            val centre = abs(tb.centerX - b.centerX)
            if (centre > 0.55 * maxW) continue
            val vGap = max(tb.top, b.top) - min(tb.bottom, b.bottom)
            if (vGap < -roughHeight * 0.15 || vGap > roughHeight * 0.8) continue
            val score = centre + abs(vGap)
            if (score < bestScore) {
                bestScore = score
                partner = s
            }
        }
        if (partner == null) return null
        val p = partner
        val equalsStrokes = listOf(p, trigger)
        val expression = strokes.filter { it !== p && it !== trigger }
        if (expression.isEmpty()) return null
        val groups = segmentSymbols(expression, roughHeight)
            .sortedBy { groupBox(it).centerX }
        if (groups.isEmpty()) return null
        val lineHeight = estimateLineHeight(groups + listOf(equalsStrokes))
        val glyphs = groups.map { group ->
            Glyph(
                strokes = group,
                bounds = groupBox(group),
                candidates = geometryCandidates(group, lineHeight),
                equals = false,
            )
        }.toMutableList()
        val equalsBounds = groupBox(equalsStrokes)
        glyphs.add(
            Glyph(
                strokes = equalsStrokes,
                bounds = equalsBounds,
                candidates = listOf(Candidate("=", 1.0)),
                equals = true,
            ),
        )
        return Line(lineHeight, glyphs, glyphs.lastIndex, strokes)
    }

    private fun barLike(b: Rect, lineHeight: Double): Boolean {
        // A roughly horizontal stroke, generous enough for wobbly handwritten bars.
        return b.w >= max(0.14 * lineHeight, 8.0) &&
            b.h <= max(0.45 * lineHeight, 6.0) &&
            b.w >= 1.1 * b.h
    }

    /** Add template, tiny digit-model and ML Kit candidates to the geometric ones. */
    fun enrich(
        line: Line,
        recognizer: ((List<Stroke>, Double) -> List<String>)?,
        digits: MathDigits? = null,
    ): Line {
        val merged = if (digits != null) mergeFragments(line, digits) else line
        val enriched = merged.glyphs.map { glyph ->
            if (glyph.equals) {
                glyph.copy(candidates = glyph.candidates.sortedByDescending { it.score }.take(6))
            } else {
                val all = ArrayList<Candidate>()
                all.addAll(glyph.candidates)
                all.addAll(templateCandidates(glyph.strokes, line.lineHeight))
                // Always ask the tiny digit model: a two-stroke "7" can look like "+"
                // and a detached top bar like "-", so the solver-validated beam needs
                // the digit candidates alongside the geometric ones.
                if (digits != null) {
                    val probs = runCatching { digits.probabilities(glyph.strokes) }.getOrNull()
                    if (probs != null) all.addAll(digitModelCandidates(probs))
                }
                if (recognizer != null) {
                    val raw = runCatching { recognizer(glyph.strokes, line.lineHeight) }.getOrDefault(emptyList())
                    all.addAll(mlKitCandidates(raw))
                }
                glyph.copy(candidates = mergeCandidates(all).take(8))
            }
        }
        return merged.copy(glyphs = enriched)
    }

    /**
     * Writers often lift the pen inside one symbol: an open "4" can be two side-by-side
     * strokes with a small gap, a plus can be two detached bars, a "5" or "7" can have
     * a detached top bar. Segmenting purely geometrically leaves those as separate
     * glyphs. When the tiny digit model is available, merge adjacent fragment-sized
     * groups if the merged ink is confidently a digit (or a confident geometry operator).
     * Full-size digits, two narrow "1"s, dots and superscripts are left alone.
     */
    private fun mergeFragments(line: Line, digits: MathDigits): Line {
        if (line.glyphs.size < 2) return line
        val h = line.lineHeight
        val mainTops = line.glyphs.filter { !it.equals && it.bounds.h >= h * 0.7 }.map { it.bounds.top }.sorted()
        val mainTop = mainTops.firstOrNull()
            ?: line.glyphs.filter { !it.equals }.minOfOrNull { it.bounds.top } ?: 0.0
        val mainBottoms = line.glyphs.filter { !it.equals && it.bounds.h >= h * 0.7 }.map { it.bounds.bottom }.sorted()
        val mainBottom = mainBottoms.getOrNull(mainBottoms.size / 2)
            ?: line.glyphs.filter { !it.equals }.maxOfOrNull { it.bounds.bottom } ?: (mainTop + h)
        val glyphs = line.glyphs.toMutableList()
        var mergedAny = false
        var changed = true
        while (changed) {
            changed = false
            var i = 0
            while (i < glyphs.size - 1) {
                val a = glyphs[i]
                val b = glyphs[i + 1]
                if (!canMergeFragment(a, b, h, mainTop)) {
                    i++
                    continue
                }
                val strokes = a.strokes + b.strokes
                val box = groupBox(strokes)
                val geo = geometryCandidates(strokes, h)
                val operatorOk = geo.any { it.score >= 0.85 && it.text in "+-×÷." }
                val bothAbove = a.bounds.bottom < mainBottom - h * 0.25 && b.bounds.bottom < mainBottom - h * 0.25
                val bothBelow = a.bounds.top > mainBottom + h * 0.30 && b.bounds.top > mainBottom + h * 0.30
                val digitOk = !bothAbove && !bothBelow && runCatching { digits.probabilities(strokes) }.getOrNull()?.let { probs ->
                    var best = 0
                    for (d in 1..9) if (probs[d] > probs[best]) best = d
                    probs[best] >= 0.55f && probs[best] > probs[10] * 0.8f
                } == true
                if (!digitOk && !operatorOk) {
                    i++
                    continue
                }
                glyphs[i] = Glyph(strokes, box, geo, equals = false)
                glyphs.removeAt(i + 1)
                mergedAny = true
                changed = true
                // Try the same left group again: some symbols have three strokes.
            }
        }
        if (!mergedAny) return line
        val eq = glyphs.indexOfFirst { it.equals }
        return line.copy(glyphs = glyphs, equalsIndex = if (eq >= 0) eq else line.equalsIndex)
    }

    private fun canMergeFragment(a: Glyph, b: Glyph, h: Double, mainTop: Double): Boolean {
        if (a.equals || b.equals) return false
        val ab = a.bounds
        val bb = b.bounds
        // Never absorb a decimal dot/comma.
        if (ab.w <= h * 0.18 && ab.h <= h * 0.18) return false
        if (bb.w <= h * 0.18 && bb.h <= h * 0.18) return false
        // A raised exponent belongs to the symbol before it, not to a merged glyph.
        if (ab.top < mainTop - h * 0.22 || bb.top < mainTop - h * 0.22) return false
        val gapX = max(ab.left, bb.left) - min(ab.right, bb.right)
        if (gapX > h * 0.24) return false
        val gapY = max(ab.top, bb.top) - min(ab.bottom, bb.bottom)
        if (gapY > h * 0.25) return false
        val union = ab.union(bb)
        if (union.w > h * 1.05 || union.h > h * 1.35) return false
        val aOp = a.candidates.any { it.score >= 0.9 }
        val bOp = b.candidates.any { it.score >= 0.9 }
        if ((aOp || bOp) && gapX > h * 0.12) {
            // A complete operator only merges with a very close piece (the detached
            // vertical of "+" or the open right stroke of "4"), never the next symbol
            // written a normal word-space away ("-" then "1").
            return false
        }
        val aThin = ab.w < h * 0.25 && ab.h >= h * 0.78
        val bThin = bb.w < h * 0.25 && bb.h >= h * 0.78
        if (aThin && bThin) return false // "11" or "1" beside "1"
        val aFragment = ab.h < h * 0.85 || ab.w < h * 0.25
        val bFragment = bb.h < h * 0.85 || bb.w < h * 0.25
        return aFragment && bFragment
    }

    /**
     * Turn the digit model's 11 probabilities (0–9 plus "other") into ranked symbol
     * candidates. A confident digit wins even when the broad "other" class is a little
     * higher (thin or serifed 0/1 shapes often resemble letters); only a glyph with low
     * digit confidence and at least as much "other" is treated as a letter/operator.
     */
    internal fun digitModelCandidates(probs: FloatArray): List<Candidate> {
        if (probs.size < 11) return emptyList()
        var best = 0
        for (i in 1..9) if (probs[i] > probs[best]) best = i
        if (probs[best] < 0.20f && probs[10] >= probs[best]) return emptyList()
        val out = ArrayList<Candidate>(3)
        val ordered = (0..9).sortedByDescending { probs[it] }
        for (i in ordered.take(3)) {
            val p = probs[i]
            if (p < 0.04f) continue
            // Keep the model competitive with ML Kit's first pick but below geometry's
            // confident operators (0.91–0.99); the solver-validated beam picks the parse.
            out.add(Candidate(i.toString(), 0.55 + 0.35 * p))
        }
        return mergeCandidates(out)
    }

    /**
     * Decode the left and right sides of '=' into text. Returns null when the ink does
     * not read as a valid expression.
     */
    fun decode(
        line: Line,
        constants: Map<String, Double>,
        allowDefinitionLeft: Boolean,
    ): Decoded? {
        if (line.equalsIndex <= 0) return null
        val leftGlyphs = line.glyphs.subList(0, line.equalsIndex)
        val rightGlyphs = line.glyphs.subList(line.equalsIndex + 1, line.glyphs.size)
        if (rightGlyphs.isEmpty()) {
            val left = decodeGlyphs(leftGlyphs, constants) { MathSolver.evaluate(it, constants) != null } ?: return null
            return Decoded(line, left, emptyList(), left.joinToString("") { it.text }, "")
        }
        val left = decodeGlyphs(leftGlyphs, constants) {
            MathSolver.evaluate(it, constants) != null || (allowDefinitionLeft && IDENTIFIER.matches(it))
        } ?: return null
        val right = decodeGlyphs(rightGlyphs, constants) { MathSolver.evaluate(it, constants) != null } ?: return null
        return Decoded(line, left, right, left.joinToString("") { it.text }, right.joinToString("") { it.text })
    }

    /**
     * Build a [Decoded] when the text came from a whole-expression OCR model (MathOcr)
     * rather than the per-symbol decoder. Glyph labels are aligned to the text so the
     * answer writer can still copy the writer's own digits (e.g. the 5 in 25); when the
     * counts do not line up, labels fall back to the glyphs' own candidates.
     */
    fun decodedFromPlain(line: Line, plain: String): Decoded? {
        val eq = plain.indexOf('=')
        if (eq < 0) return null
        val leftText = plain.substring(0, eq).trim()
        val rightText = plain.substring(eq + 1).trim()
        val leftGlyphs = line.glyphs.subList(0, line.equalsIndex)
        val rightGlyphs = line.glyphs.subList(line.equalsIndex + 1, line.glyphs.size)
        return Decoded(line, labelGlyphs(leftText, leftGlyphs), labelGlyphs(rightText, rightGlyphs), leftText, rightText)
    }

    private fun labelGlyphs(text: String, glyphs: List<Glyph>): List<GlyphChar> {
        val compact = text.filterNot { it.isWhitespace() }
        if (compact.length == glyphs.size) {
            return glyphs.mapIndexed { i, g -> GlyphChar(g, compact[i].toString()) }
        }
        val out = ArrayList<GlyphChar>(glyphs.size)
        var pos = 0
        for (g in glyphs) {
            if (pos >= compact.length) {
                out.add(GlyphChar(g, ""))
                continue
            }
            val remaining = compact.substring(pos)
            val known = g.candidates.firstOrNull { c ->
                c.text.isNotEmpty() && remaining.startsWith(c.text)
            }?.text
            val label = known ?: remaining.first().toString()
            out.add(GlyphChar(g, label))
            pos += label.length.coerceAtLeast(1)
        }
        return out
    }

    private val IDENTIFIER = Regex("^[A-Za-z]+$")

    private fun decodeGlyphs(
        glyphs: List<Glyph>,
        constants: Map<String, Double>,
        accept: (String) -> Boolean,
    ): List<GlyphChar>? {
        if (glyphs.isEmpty()) return null
        data class Beam(val text: String, val score: Double, val chosen: List<GlyphChar>)
        var beams = listOf(Beam("", 0.0, emptyList()))
        for (glyph in glyphs) {
            val cands = glyph.candidates.take(8)
            if (cands.isEmpty()) return null
            val next = LinkedHashMap<String, Beam>()
            for (beam in beams) {
                for (c in cands) {
                    val text = beam.text + c.text
                    if (text.length > 32 || !plausiblePrefix(text)) continue
                    val score = beam.score + c.score
                    val old = next[text]
                    if (old == null || score > old.score) {
                        next[text] = Beam(text, score, beam.chosen + GlyphChar(glyph, c.text))
                    }
                }
            }
            if (next.isEmpty()) return null
            beams = next.values.sortedByDescending { it.score }.take(MAX_BEAM)
        }
        for (beam in beams.sortedByDescending { it.score }) {
            if (accept(beam.text)) return beam.chosen
        }
        return null
    }

    private fun plausiblePrefix(text: String): Boolean {
        for (c in text) {
            val ok = c.isDigit() || c.isLetter() || c in "+-*/^%().,√π°×÷·−–—"
            if (!ok) return false
        }
        var depth = 0
        for (c in text) {
            when (c) {
                '(' -> depth++
                ')' -> { depth--; if (depth < 0) return false }
            }
            if (depth > 3) return false
        }
        for (i in 1 until text.length) {
            val a = text[i - 1]
            val b = text[i]
            if (a in "*/^×÷" && b in "+-*/^×÷") {
                if (b != '-' && b != '+') return false
            }
            if (a in "+×÷" && b in "+*/^×÷") return false
            if (a == '.' && b == '.') return false
        }
        return true
    }

    // ---- candidate sources -----------------------------------------------------

    private fun geometryCandidates(group: List<Stroke>, lineHeight: Double): List<Candidate> {
        val out = ArrayList<Candidate>()
        val boxes = group.map { sampleBox(listOf(it)) }
        val box = boxes.reduce { a, b -> a.union(b) }
        val n = group.size
        val flat = group.indices.filter { isFlatBar(group[it], boxes[it], lineHeight) }
        val small = group.indices.filter { isDotLike(group[it], boxes[it], lineHeight) }

        // "=": two flat bars stacked, similar width and x-overlap.
        if (n == 2 && flat.size == 2) {
            val b1 = boxes[flat[0]]
            val b2 = boxes[flat[1]]
            val overlap = min(b1.right, b2.right) - max(b1.left, b2.left)
            val minW = min(b1.w, b2.w)
            val vGap = max(b1.top, b2.top) - min(b1.bottom, b2.bottom)
            if (minW > 0.0 && overlap >= 0.35 * minW && vGap > -2.0 && vGap <= 0.62 * lineHeight) {
                out.add(Candidate("=", 0.99))
            }
        }
        // "÷": one flat bar with dots centred above and below.
        if (n >= 3 && flat.size == 1 && small.size >= 2) {
            val bar = boxes[flat[0]]
            val above = small.any { boxes[it].centerY < bar.centerY }
            val below = small.any { boxes[it].centerY > bar.centerY }
            if (above && below) out.add(Candidate("÷", 0.96))
        }
        if (n == 1) {
            val s = group[0]
            val b = boxes[0]
            if (isFlatBar(s, b, lineHeight)) out.add(Candidate("-", 0.94))
            if (isDotLike(s, b, lineHeight)) {
                out.add(Candidate(".", 0.92))
                out.add(Candidate(",", 0.2))
            }
            val chord = chordInfo(s)
            if (chord.straightness > 0.78 && chord.verticality > 0.82 && b.h > 0.5 * lineHeight && b.w < 0.35 * lineHeight) {
                out.add(Candidate("1", 0.55))
                out.add(Candidate("l", 0.42))
            }
        }
        if (n == 2) {
            val c1 = chordInfo(group[0])
            val c2 = chordInfo(group[1])
            if (c1.straightness > 0.65 && c2.straightness > 0.65) {
                val oneH = c1.horizontality > 0.82 || c2.horizontality > 0.82
                val oneV = c1.verticality > 0.82 || c2.verticality > 0.82
                if (oneH && oneV) {
                    out.add(Candidate("+", 0.97))
                    out.add(Candidate("t", 0.35))
                } else {
                    val dot = abs(c1.ux * c2.ux + c1.uy * c2.uy)
                    val bothDiagonal = c1.horizontality < 0.96 && c2.horizontality < 0.96 &&
                        c1.verticality < 0.96 && c2.verticality < 0.96
                    if (bothDiagonal && dot < 0.8) {
                        out.add(Candidate("×", 0.91))
                        out.add(Candidate("x", 0.84))
                        out.add(Candidate("+", 0.4))
                    }
                }
            }
            if (small.size == 2) {
                val b1 = boxes[small[0]]
                val b2 = boxes[small[1]]
                if (abs(b1.centerX - b2.centerX) < 0.25 * lineHeight) {
                    out.add(Candidate(":", 0.85))
                }
            }
        }
        return mergeCandidates(out)
    }

    private fun templateCandidates(group: List<Stroke>, lineHeight: Double): List<Candidate> {
        val ink = normalizeCloud(group) ?: return emptyList()
        val out = ArrayList<Candidate>()
        for (ch in TEMPLATE_CHARS) {
            val shape = MathHandwriting.template(ch)
            if (shape.isEmpty()) continue
            val cloud = templateCloud(shape)
            val d = cloudDistance(ink.points, cloud.points) + 0.055 * abs(ink.strokes - cloud.strokes)
            val score = (1.0 - d / 0.42).coerceIn(0.0, 1.0)
            if (score >= 0.34) out.add(Candidate(ch.toString(), score * 0.60))
        }
        return mergeCandidates(out)
    }

    private fun mlKitCandidates(raw: List<String>): List<Candidate> {
        val out = ArrayList<Candidate>()
        for ((rank, text) in raw.withIndex()) {
            val base = max(0.45, 0.86 - rank * 0.06)
            val expanded = expandSymbol(text)
            for ((j, label) in expanded.withIndex()) {
                out.add(Candidate(label, base - j * 0.045))
            }
        }
        return mergeCandidates(out)
    }

    /** Map what a text recogniser returns for one symbol into the maths labels it can mean. */
    internal fun expandSymbol(raw: String): List<String> {
        val t = raw.trim()
        if (t.isEmpty()) return emptyList()
        if (t.length > 1) {
            val lower = t.lowercase()
            if (lower in WORDS) return listOf(t)
            // A merged multi-symbol reading from a text recogniser, e.g. "Sxs" or "12".
            val sb = StringBuilder()
            var allMappable = true
            for (c in t) {
                val mapped = when (c) {
                    in '0'..'9' -> c.toString()
                    in "+-×÷*/=().^%°" -> c.toString()
                    'x', 'X' -> "x"
                    's', 'S' -> "5"
                    'l', 'I', '|' -> "1"
                    'o', 'O' -> "0"
                    't', 'T' -> "+"
                    'z', 'Z' -> "2"
                    'g', 'q' -> "9"
                    'b' -> "6"
                    'B' -> "8"
                    'V' -> "√"
                    else -> { allMappable = false; break }
                }
                sb.append(mapped)
            }
            return if (allMappable) listOf(sb.toString()) else listOf(t)
        }
        return when (val c = t[0]) {
            'x', 'X' -> listOf("×", "x")
            't', 'T' -> listOf("+", "t")
            'l', 'I', '|' -> listOf("1", "l", "|")
            'o', 'O' -> listOf("0", "o")
            's', 'S' -> listOf("5", "s")
            'z', 'Z' -> listOf("2", "z")
            'g', 'q' -> listOf("9", "g", "q")
            'b' -> listOf("6", "b")
            'B' -> listOf("8", "B")
            'V' -> listOf("√", "V")
            'n' -> listOf("n", "pi")
            '−', '–', '—' -> listOf("-")
            '×' -> listOf("×", "x")
            '*' -> listOf("×", "*")
            '÷' -> listOf("÷")
            '/' -> listOf("/", "÷")
            ',' -> listOf(".")
            else -> listOf(c.toString())
        }
    }

    private fun mergeCandidates(list: List<Candidate>): List<Candidate> {
        val best = HashMap<String, Double>()
        for (c in list) {
            if (c.text.isEmpty() || !c.score.isFinite()) continue
            val old = best[c.text]
            if (old == null || c.score > old) best[c.text] = c.score
        }
        return best.map { Candidate(it.key, it.value) }.sortedByDescending { it.score }
    }

    /** Normalise a symbol to a 100-unit-tall box for ML Kit, returning the ink and area. */
    fun normalizeForRecognition(strokes: List<Stroke>): Triple<List<Stroke>, Float, Float> {
        val box = sampleBox(strokes)
        val scale = if (box.h > 0.5) 100.0 / box.h else 1.0
        val cfg = ToolConfig(baseWidth = 1.0)
        val out = ArrayList<Stroke>(strokes.size)
        for (stroke in strokes) {
            val pts = ArrayList<Sample>(stroke.sampleCount)
            for (i in 0 until stroke.sampleCount) {
                pts.add(
                    Sample(
                        (stroke.xAt(i) - box.left) * scale,
                        (stroke.yAt(i) - box.top) * scale,
                        stroke.pAt(i).coerceIn(0.15, 1.0),
                    ),
                )
            }
            out.add(Stroke(Tool.PEN, cfg, pts))
        }
        val width = (box.w * scale).coerceAtLeast(5.0).toFloat().coerceAtMost(800f)
        return Triple(out, width, 100f)
    }

    // ---- segmentation ----------------------------------------------------------

    private fun segmentSymbols(strokes: List<Stroke>, lineHeight: Double): List<List<Stroke>> {
        val n = strokes.size
        val boxes = strokes.map { sampleBox(listOf(it)) }
        val parent = IntArray(n) { it }
        fun find(x: Int): Int {
            var a = x
            while (parent[a] != a) {
                parent[a] = parent[parent[a]]
                a = parent[a]
            }
            return a
        }
        fun union(a: Int, b: Int) {
            val ra = find(a)
            val rb = find(b)
            if (ra != rb) parent[rb] = ra
        }
        val touchTol = max(2.0, lineHeight * 0.055)
        val stackedTol = lineHeight * 0.22
        val nearTol = max(touchTol, stackedTol)
        for (i in 0 until n) {
            for (j in i + 1 until n) {
                if (find(i) == find(j)) continue
                val b1 = boxes[i]
                val b2 = boxes[j]
                if (!b1.outset(nearTol).intersects(b2.outset(nearTol))) continue
                // 1. Strokes that actually touch or cross (+, ×, multi-stroke digits).
                if (minStrokeDistance(strokes[i], strokes[j], touchTol) <= touchTol) {
                    union(i, j)
                    continue
                }
                // 2. Detached parts stacked in one column: the dot of an i, a detached
                //    flag/foot of a digit. Adjacent symbols side by side have no small
                //    vertical separation (their boxes overlap deeply), so they stay apart.
                //    A flat bar over/under a dot is the division sign; leave its parts
                //    for the ÷ pass below instead of merging only one dot first.
                val barDot = (isFlatBar(strokes[i], b1, lineHeight) && isDotLike(strokes[j], b2, lineHeight)) ||
                    (isFlatBar(strokes[j], b2, lineHeight) && isDotLike(strokes[i], b1, lineHeight))
                if (barDot) continue
                val overlapX = min(b1.right, b2.right) - max(b1.left, b2.left)
                val minW = min(b1.w, b2.w)
                val vGap = max(b1.top, b2.top) - min(b1.bottom, b2.bottom)
                if (minW > 0.0 && overlapX >= 0.35 * minW &&
                    vGap >= -touchTol && vGap <= stackedTol
                ) {
                    union(i, j)
                }
            }
        }
        var groups: MutableList<MutableList<Stroke>> = buildGroups(strokes) { x -> find(x) }

        // 3. '=' is two flat bars stacked with matching width. Join them after the
        //    touching pass, where the gap between bars is larger than a letter's parts.
        var merged = true
        while (merged) {
            merged = false
            outer@ for (a in groups.indices) {
                val ga = groups[a]
                if (ga.size != 1) continue
                val ba = sampleBox(ga)
                if (!isFlatBar(ga[0], ba, lineHeight)) continue
                for (b in a + 1 until groups.size) {
                    val gb = groups[b]
                    if (gb.size != 1) continue
                    val bb = sampleBox(gb)
                    if (!isFlatBar(gb[0], bb, lineHeight)) continue
                    val overlap = min(ba.right, bb.right) - max(ba.left, bb.left)
                    val minW = min(ba.w, bb.w)
                    val maxW = max(ba.w, bb.w)
                    val vGap = max(ba.top, bb.top) - min(ba.bottom, bb.bottom)
                    val widthOk = minW > 0.0 && maxW / minW <= 2.8
                    val centreOk = abs(ba.centerX - bb.centerX) <= 0.45 * maxW
                    if (widthOk && centreOk && overlap >= 0.35 * minW &&
                        vGap > -1.0 && vGap <= 0.62 * lineHeight
                    ) {
                        groups[a] = (ga + gb).toMutableList()
                        groups.removeAt(b)
                        merged = true
                        break@outer
                    }
                }
            }
        }
        // 4. '÷': one flat bar with a dot above and a dot below, centred on the bar.
        val bars = groups.indices.filter { idx ->
            val g = groups[idx]
            g.size == 1 && isFlatBar(g[0], sampleBox(g), lineHeight)
        }
        val dots = groups.indices.filter { idx ->
            val g = groups[idx]
            g.size == 1 && isDotLike(g[0], sampleBox(g), lineHeight)
        }
        val consumed = HashSet<Int>()
        for (barIdx in bars) {
            if (barIdx in consumed) continue
            val barBox = sampleBox(groups[barIdx])
            val above = dots.filter { d ->
                d != barIdx && d !in consumed && groups[d].size == 1 &&
                    abs(sampleBox(groups[d]).centerX - barBox.centerX) <= 0.45 * barBox.w &&
                    sampleBox(groups[d]).centerY < barBox.centerY &&
                    barBox.top - sampleBox(groups[d]).bottom <= 0.5 * lineHeight
            }.minByOrNull { abs(sampleBox(groups[it]).centerX - barBox.centerX) }
            val below = dots.filter { d ->
                d != barIdx && d !in consumed && groups[d].size == 1 &&
                    abs(sampleBox(groups[d]).centerX - barBox.centerX) <= 0.45 * barBox.w &&
                    sampleBox(groups[d]).centerY > barBox.centerY &&
                    sampleBox(groups[d]).top - barBox.bottom <= 0.5 * lineHeight
            }.minByOrNull { abs(sampleBox(groups[it]).centerX - barBox.centerX) }
            if (above != null && below != null) {
                groups[barIdx] = (groups[barIdx] + groups[above] + groups[below]).toMutableList()
                consumed.add(above)
                consumed.add(below)
            }
        }
        if (consumed.isNotEmpty()) {
            groups = groups.filterIndexed { idx, _ -> idx !in consumed }.toMutableList()
        }
        return groups
    }

    private fun buildGroups(strokes: List<Stroke>, find: (Int) -> Int): MutableList<MutableList<Stroke>> {
        val map = LinkedHashMap<Int, MutableList<Stroke>>()
        for (i in strokes.indices) {
            map.getOrPut(find(i)) { ArrayList() }.add(strokes[i])
        }
        return map.values.toMutableList()
    }

    private fun minStrokeDistance(a: Stroke, b: Stroke, limit: Double): Double {
        if (a.sampleCount == 0 || b.sampleCount == 0) return Double.MAX_VALUE
        val ba = sampleBox(listOf(a)).outset(limit)
        val bb = sampleBox(listOf(b)).outset(limit)
        if (!ba.intersects(bb)) return Double.MAX_VALUE
        var best = Double.MAX_VALUE
        val aSegments = max(1, a.sampleCount - 1)
        val bSegments = max(1, b.sampleCount - 1)
        fun ax(i: Int) = a.xAt(if (a.sampleCount == 1) 0 else i)
        fun ay(i: Int) = a.yAt(if (a.sampleCount == 1) 0 else i)
        fun bx(i: Int) = b.xAt(if (b.sampleCount == 1) 0 else i)
        fun by(i: Int) = b.yAt(if (b.sampleCount == 1) 0 else i)
        for (i in 0 until aSegments) {
            val ax0 = ax(i); val ay0 = ay(i)
            val ax1 = ax(i + 1); val ay1 = ay(i + 1)
            for (j in 0 until bSegments) {
                val bx0 = bx(j); val by0 = by(j)
                val bx1 = bx(j + 1); val by1 = by(j + 1)
                if (segmentsIntersect(ax0, ay0, ax1, ay1, bx0, by0, bx1, by1)) return 0.0
                val d = minOf(
                    pointSegmentDistance(ax0, ay0, bx0, by0, bx1, by1),
                    pointSegmentDistance(ax1, ay1, bx0, by0, bx1, by1),
                    pointSegmentDistance(bx0, by0, ax0, ay0, ax1, ay1),
                    pointSegmentDistance(bx1, by1, ax0, ay0, ax1, ay1),
                )
                if (d < best) {
                    best = d
                    if (best <= limit) return best
                }
            }
        }
        return best
    }

    private fun segmentsIntersect(
        ax: Double, ay: Double, bx: Double, by: Double,
        cx: Double, cy: Double, dx: Double, dy: Double,
    ): Boolean {
        fun orient(px: Double, py: Double, qx: Double, qy: Double, rx: Double, ry: Double) =
            (qx - px) * (ry - py) - (qy - py) * (rx - px)
        fun sign(v: Double) = if (v > 1e-9) 1 else if (v < -1e-9) -1 else 0
        fun onSegment(px: Double, py: Double, qx: Double, qy: Double, rx: Double, ry: Double) =
            min(px, rx) - 1e-9 <= qx && qx <= max(px, rx) + 1e-9 &&
                min(py, ry) - 1e-9 <= qy && qy <= max(py, ry) + 1e-9
        val o1 = sign(orient(ax, ay, bx, by, cx, cy))
        val o2 = sign(orient(ax, ay, bx, by, dx, dy))
        val o3 = sign(orient(cx, cy, dx, dy, ax, ay))
        val o4 = sign(orient(cx, cy, dx, dy, bx, by))
        if (o1 * o2 < 0 && o3 * o4 < 0) return true
        if (o1 == 0 && onSegment(ax, ay, cx, cy, bx, by)) return true
        if (o2 == 0 && onSegment(ax, ay, dx, dy, bx, by)) return true
        if (o3 == 0 && onSegment(cx, cy, ax, ay, dx, dy)) return true
        if (o4 == 0 && onSegment(cx, cy, bx, by, dx, dy)) return true
        return false
    }

    private fun pointSegmentDistance(px: Double, py: Double, ax: Double, ay: Double, bx: Double, by: Double): Double {
        val dx = bx - ax
        val dy = by - ay
        val len2 = dx * dx + dy * dy
        if (len2 < 1e-9) return hypot(px - ax, py - ay)
        val t = (((px - ax) * dx + (py - ay) * dy) / len2).coerceIn(0.0, 1.0)
        return hypot(px - (ax + dx * t), py - (ay + dy * t))
    }

    // ---- shape tests -----------------------------------------------------------

    private data class Chord(
        val ux: Double,
        val uy: Double,
        val straightness: Double,
        val horizontality: Double,
        val verticality: Double,
    )

    private fun chordInfo(stroke: Stroke): Chord {
        val n = stroke.sampleCount
        if (n < 2) return Chord(0.0, 0.0, 0.0, 0.0, 0.0)
        val dx = stroke.xAt(n - 1) - stroke.xAt(0)
        val dy = stroke.yAt(n - 1) - stroke.yAt(0)
        val chord = hypot(dx, dy)
        val path = pathLength(stroke)
        if (chord < 1e-6 || path < 1e-6) return Chord(0.0, 0.0, 0.0, 0.0, 0.0)
        return Chord(
            ux = dx / chord,
            uy = dy / chord,
            straightness = (chord / path).coerceIn(0.0, 1.0),
            horizontality = abs(dx) / chord,
            verticality = abs(dy) / chord,
        )
    }

    private fun pathLength(stroke: Stroke): Double {
        var length = 0.0
        for (i in 1 until stroke.sampleCount) {
            length += hypot(stroke.xAt(i) - stroke.xAt(i - 1), stroke.yAt(i) - stroke.yAt(i - 1))
        }
        return length
    }

    private fun isFlatBar(stroke: Stroke, box: Rect, lineHeight: Double): Boolean {
        // Deliberately generous: real handwritten equals bars often waver a few pixels.
        val flatness = max(0.22 * lineHeight, 3.2)
        return box.h <= flatness && box.w >= max(2.2 * box.h, 0.12 * lineHeight)
    }

    private fun isDotLike(stroke: Stroke, box: Rect, lineHeight: Double): Boolean {
        return box.w <= 0.2 * lineHeight && box.h <= 0.2 * lineHeight && pathLength(stroke) <= 0.22 * lineHeight
    }

    private fun estimateLineHeight(groups: List<List<Stroke>>): Double {
        // A line has a few full glyphs and some smaller symbols (x, dots, '='); the tall end
        // of the grouped glyph heights is the writing height.
        val heights = groups.map { groupBox(it).h }.filter { it > 0.5 }.sorted()
        if (heights.isEmpty()) return 12.0
        val idx = ((heights.size - 1) * 0.85).toInt().coerceIn(0, heights.size - 1)
        return max(heights[idx], 6.0)
    }

    // ---- point-cloud template classifier ---------------------------------------

    private data class Cloud(val points: List<Pair<Double, Double>>, val strokes: Int)

    private fun normalizeCloud(strokes: List<Stroke>): Cloud? {
        val resampled = ArrayList<Pair<Double, Double>>()
        var used = 0
        for (s in strokes) {
            val pts = resample(s, TEMPLATE_POINTS)
            if (pts.isEmpty()) continue
            resampled.addAll(pts)
            used++
        }
        if (resampled.isEmpty()) return null
        var minX = Double.MAX_VALUE
        var minY = Double.MAX_VALUE
        var maxX = -Double.MAX_VALUE
        var maxY = -Double.MAX_VALUE
        for ((x, y) in resampled) {
            if (x < minX) minX = x
            if (y < minY) minY = y
            if (x > maxX) maxX = x
            if (y > maxY) maxY = y
        }
        val cx = (minX + maxX) / 2.0
        val cy = (minY + maxY) / 2.0
        val scale = max(max(maxX - minX, maxY - minY), 1e-6)
        return Cloud(resampled.map { (x, y) -> (x - cx) / scale to (y - cy) / scale }, used)
    }

    private fun templateCloud(shape: List<List<Pair<Double, Double>>>): Cloud {
        val all = ArrayList<Pair<Double, Double>>()
        for (poly in shape) {
            val pts = resamplePolyline(poly, TEMPLATE_POINTS)
            if (pts.isNotEmpty()) all.addAll(pts)
        }
        var minX = Double.MAX_VALUE
        var minY = Double.MAX_VALUE
        var maxX = -Double.MAX_VALUE
        var maxY = -Double.MAX_VALUE
        for ((x, y) in all) {
            if (x < minX) minX = x
            if (y < minY) minY = y
            if (x > maxX) maxX = x
            if (y > maxY) maxY = y
        }
        val cx = (minX + maxX) / 2.0
        val cy = (minY + maxY) / 2.0
        val scale = max(max(maxX - minX, maxY - minY), 1e-6)
        return Cloud(all.map { (x, y) -> (x - cx) / scale to (y - cy) / scale }, shape.size)
    }

    private fun resample(stroke: Stroke, count: Int): List<Pair<Double, Double>> {
        val pts = ArrayList<Pair<Double, Double>>(stroke.sampleCount)
        for (i in 0 until stroke.sampleCount) pts.add(stroke.xAt(i) to stroke.yAt(i))
        return resamplePolyline(pts, count)
    }

    private fun resamplePolyline(pts: List<Pair<Double, Double>>, count: Int): List<Pair<Double, Double>> {
        if (pts.isEmpty()) return emptyList()
        if (pts.size == 1) return List(count) { pts[0] }
        var total = 0.0
        for (i in 1 until pts.size) {
            total += hypot(pts[i].first - pts[i - 1].first, pts[i].second - pts[i - 1].second)
        }
        if (total < 1e-9) return List(count) { pts[0] }
        val step = total / (count - 1).coerceAtLeast(1)
        val out = ArrayList<Pair<Double, Double>>(count)
        out.add(pts[0])
        var seg = 1
        var walked = 0.0
        for (k in 1 until count - 1) {
            val target = step * k
            while (seg < pts.size && walked + dist(pts[seg - 1], pts[seg]) < target) {
                walked += dist(pts[seg - 1], pts[seg])
                seg++
            }
            if (seg >= pts.size) {
                out.add(pts.last())
            } else {
                val segLen = dist(pts[seg - 1], pts[seg]).coerceAtLeast(1e-9)
                val t = ((target - walked) / segLen).coerceIn(0.0, 1.0)
                out.add(
                    (pts[seg - 1].first + (pts[seg].first - pts[seg - 1].first) * t) to
                        (pts[seg - 1].second + (pts[seg].second - pts[seg - 1].second) * t),
                )
            }
        }
        out.add(pts.last())
        return out
    }

    private fun dist(a: Pair<Double, Double>, b: Pair<Double, Double>): Double =
        hypot(a.first - b.first, a.second - b.second)

    private fun cloudDistance(a: List<Pair<Double, Double>>, b: List<Pair<Double, Double>>): Double {
        if (a.isEmpty() || b.isEmpty()) return 1.0
        return (avgNearest(a, b) + avgNearest(b, a)) / 2.0
    }

    private fun avgNearest(a: List<Pair<Double, Double>>, b: List<Pair<Double, Double>>): Double {
        var sum = 0.0
        for (p in a) {
            var best = Double.MAX_VALUE
            for (q in b) {
                val d = (p.first - q.first) * (p.first - q.first) + (p.second - q.second) * (p.second - q.second)
                if (d < best) best = d
            }
            sum += sqrt(best)
        }
        return sum / a.size
    }

    // ---- helpers ---------------------------------------------------------------

    fun sampleBox(strokes: List<Stroke>): Rect = MathHandwriting.sampleBox(strokes)

    private fun groupBox(group: List<Stroke>): Rect = sampleBox(group)

    private fun median(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val s = values.sorted()
        val m = s.size / 2
        return if (s.size % 2 == 0) (s[m - 1] + s[m]) / 2.0 else s[m]
    }

    private val TEMPLATE_CHARS: List<Char> = buildList {
        for (c in '0'..'9') add(c)
        addAll(listOf('+', '-', '×', '÷', '=', '.', '√', '(', ')', '°', 'x', 'e', 'm', 'p', 'i', 'c', 'o', 's', 'l', 'g', 'n', 't', 'a'))
    }

    private val WORDS = setOf(
        "sin", "cos", "tan", "asin", "acos", "atan", "ln", "log", "log10",
        "sqrt", "abs", "exp", "pi", "floor", "ceil", "round",
    )
}
