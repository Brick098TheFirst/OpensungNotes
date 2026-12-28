package com.xnotes.clone

import com.xnotes.core.history.AddItems
import com.xnotes.core.infinite.InfiniteDocument
import com.xnotes.core.model.Page
import com.xnotes.core.model.Stroke
import com.xnotes.core.tools.Tool
import com.xnotes.core.tools.ToolConfig
import com.xnotes.platform.HandwritingOcr
import com.xnotes.ui.Editor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Samsung-style Math solver for Opensung Notes.
 *
 * The note's More menu has "Turn on Math solver" (per note, as in Samsung Notes). While it
 * is on, after each pen stroke the line is inspected: if it contains a drawn `=`, the ink
 * to its left (or both sides for a definition) is read on-device and, when it solves, the
 * answer is written right after the `=` as blue pen strokes in the writer's own hand.
 * Writing `m = 7.8` remembers the constant for later lines, like the Samsung example.
 */
private const val MATH_DEBOUNCE_MS = 450L

/** Enable or disable Math solver for the current note (and remember it in the note file). */
fun Editor.setMathSolver(on: Boolean) {
    if (readOnly) return
    mathSolverOn = on
    mathSolverJob?.cancel()
    if (canvasOpen) {
        val canvas = infiniteOrNull ?: return
        canvas.document.mathSolver = on
        canvas.document.dirty = true
        canvas.onContentChanged?.invoke()
        canvas.view.publish()
    } else {
        state.document.mathSolver = on
        state.document.dirty = true
        controller.onContentChanged()
        controller.requestRender()
    }
}

/** Called by the paged editor when a freehand pen stroke has been committed to [pageIndex]. */
fun Editor.onMathSolverStroke(pageIndex: Int, stroke: Stroke) {
    if (!noteOpen || canvasOpen || !mathSolverOn || readOnly) return
    if (!stroke.tool.isStroke || generatedMathStrokes.contains(stroke)) return
    val page = controller.state.document.pages.getOrNull(pageIndex) ?: return
    scheduleMathSolver(page = page, pageIndex = pageIndex, doc = null, trigger = stroke)
}

/** Called by the infinite canvas when a freehand pen stroke has been committed. */
fun Editor.onMathSolverStrokeInfinite(stroke: Stroke) {
    if (!noteOpen || !canvasOpen || !mathSolverOn || readOnly) return
    if (!stroke.tool.isStroke || generatedMathStrokes.contains(stroke)) return
    val doc = infiniteOrNull?.document ?: return
    scheduleMathSolver(page = null, pageIndex = -1, doc = doc, trigger = stroke)
}

private fun Editor.scheduleMathSolver(
    page: Page?,
    pageIndex: Int,
    doc: InfiniteDocument?,
    trigger: Stroke,
) {
    mathSolverJob?.cancel()
    mathSolverJob = autosaveScope.launch {
        delay(MATH_DEBOUNCE_MS)
        if (!noteOpen || readOnly) return@launch
        val strokes: List<Stroke> = if (page != null) {
            val current = controller.state.document.pages.getOrNull(pageIndex)
            if (current !== page) return@launch
            page.items.filterIsInstance<Stroke>()
        } else {
            val canvas = infiniteOrNull ?: return@launch
            if (canvas.document !== doc) return@launch
            doc!!.items.filterIsInstance<Stroke>()
        }
        if (strokes.none { it === trigger }) return@launch
        val excluded = generatedMathStrokes.toHashSet()
        val ocrLanguage = settings.prefs.ocrLanguage
        val constants = HashMap(mathConstants)
        val processed = processedMathEquals.map { it.toList() }
        val result = withContext(Dispatchers.IO) {
            readAndSolve(strokes, trigger, excluded, ocrLanguage, constants, processed)
        } ?: return@launch
        if (!noteOpen) return@launch
        if (page != null) {
            if (controller.state.document.pages.getOrNull(pageIndex) !== page) return@launch
        } else {
            if (infiniteOrNull?.document !== doc) return@launch
        }
        when (val outcome = result.outcome) {
            is MathSolver.Outcome.Solved -> {
                if (insertSolvedAnswer(result.decoded, result.equalsGlyph, outcome.answer, pageIndex, page)) {
                    processedMathEquals.add(result.equalsGlyph.strokes)
                }
            }
            is MathSolver.Outcome.Defined -> {
                // Definitions are not marked processed: if the writer pauses after `m = 7`
                // and then adds `.8`, the next stroke re-reads the line and updates m to 7.8.
                mathConstants[outcome.name] = outcome.value
            }
            is MathSolver.Outcome.Failed -> Unit
        }
    }
}

private data class SolveRead(
    val decoded: MathInkReader.Decoded,
    val equalsGlyph: MathInkReader.Glyph,
    val outcome: MathSolver.Outcome,
)

private fun readAndSolve(
    strokes: List<Stroke>,
    trigger: Stroke,
    excluded: Set<Stroke>,
    ocrLanguage: String,
    constants: Map<String, Double>,
    processed: List<List<Stroke>>,
): SolveRead? {
    val lineStrokes = MathInkReader.collectLine(strokes, trigger, excluded)
    val base = MathInkReader.analyse(lineStrokes) ?: return null
    val equalsStrokes = base.glyphs[base.equalsIndex].strokes
    if (isProcessed(processed, equalsStrokes)) return null
    val recognizer = buildRecognizer(ocrLanguage)
    val line = MathInkReader.enrich(base, recognizer)
    val decoded = MathInkReader.decode(line, constants, allowDefinitionLeft = true)
    if (decoded != null) {
        val equalsGlyph = decoded.line.glyphs[decoded.line.equalsIndex]
        val outcome = MathSolver.solveLine(decoded.leftText + "=" + decoded.rightText, constants)
        if (outcome !is MathSolver.Outcome.Failed) return SolveRead(decoded, equalsGlyph, outcome)
    }
    // Fallback: ask the handwriting recogniser to read the whole left side as a line,
    // for handwritings whose symbols touch and segment badly. This is noisier than the
    // per-symbol reader, so it is only tried when that found no valid reading.
    if (recognizer != null && base.equalsIndex > 0) {
        val equalsGlyph = base.glyphs[base.equalsIndex]
        val leftStrokes = base.glyphs.take(base.equalsIndex).flatMap { it.strokes }
        val raw = runCatching { recognizer(leftStrokes, base.lineHeight) }.getOrDefault(emptyList())
        for (text in raw) {
            val cleaned = MathSolver.clean(text).trimEnd('=').trim()
            if (cleaned.isEmpty()) continue
            val outcome = MathSolver.solveLine(cleaned + "=", constants)
            if (outcome is MathSolver.Outcome.Solved) {
                val left = base.glyphs.take(base.equalsIndex).map { g ->
                    MathInkReader.GlyphChar(g, g.candidates.firstOrNull()?.text ?: "")
                }
                val decodedLine = MathInkReader.Decoded(base, left, emptyList(), cleaned, "")
                return SolveRead(decodedLine, equalsGlyph, outcome)
            }
        }
    }
    return null
}

private fun isProcessed(processed: List<List<Stroke>>, strokes: List<Stroke>): Boolean =
    processed.any { old -> old.size == strokes.size && old.indices.all { old[it] === strokes[it] } }

private fun buildRecognizer(ocrLanguage: String): ((List<Stroke>, Double) -> List<String>)? {
    val downloaded = runCatching { HandwritingOcr.downloadedLanguages() }.getOrDefault(emptySet())
    if (downloaded.isEmpty()) return null
    val tag = when {
        ocrLanguage in downloaded -> ocrLanguage
        ocrLanguage.substringBefore('-') in downloaded -> ocrLanguage.substringBefore('-')
        "en" in downloaded -> "en"
        "en-US" in downloaded -> "en-US"
        else -> downloaded.firstOrNull { it.startsWith("en") } ?: downloaded.first()
    }
    return { strokes, _ ->
        val (normalized, w, h) = MathInkReader.normalizeForRecognition(strokes)
        runCatching { HandwritingOcr.recognizeCandidates(normalized, tag, w, h) }.getOrDefault(emptyList())
    }
}

private fun Editor.insertSolvedAnswer(
    decoded: MathInkReader.Decoded,
    equalsGlyph: MathInkReader.Glyph,
    answer: String,
    pageIndex: Int,
    page: Page?,
): Boolean {
    val line = decoded.line
    // Every recognised glyph on the line gives the hand and its strokes for copying.
    val glyphsForHand = (decoded.left + decoded.right).map { it.text to it.glyph.strokes }
    val baseConfig = (glyphsForHand.firstOrNull()?.second?.firstOrNull()?.config) ?: ToolConfig()
    val eq = equalsGlyph.bounds
    if (canvasOpen) {
        val canvas = infiniteOrNull ?: return false
        val left = line.glyphs.firstOrNull()?.bounds?.left ?: eq.left
        val bottom = line.glyphs.maxOfOrNull { it.bounds.bottom } ?: eq.bottom
        val strokes = MathHandwriting.renderAnswer(
            answer = answer,
            equals = eq,
            glyphs = glyphsForHand,
            lineHeight = line.lineHeight,
            baseConfig = baseConfig,
            pageRight = Double.MAX_VALUE,
            fallbackX = left,
            fallbackBaseline = bottom + line.lineHeight * 1.25,
        )
        if (strokes.isEmpty()) return false
        val ok = canvas.addGeneratedStrokes(strokes)
        if (ok) generatedMathStrokes.addAll(strokes)
        return ok
    }
    val target = page ?: controller.state.document.pages.getOrNull(pageIndex) ?: return false
    val left = line.glyphs.firstOrNull()?.bounds?.left ?: eq.left
    val bottom = line.glyphs.maxOfOrNull { it.bounds.bottom } ?: eq.bottom
    val strokes = MathHandwriting.renderAnswer(
        answer = answer,
        equals = eq,
        glyphs = glyphsForHand,
        lineHeight = line.lineHeight,
        baseConfig = baseConfig,
        pageRight = target.width - 8.0,
        fallbackX = left.coerceIn(12.0, (target.width * 0.5).coerceAtLeast(12.0)),
        fallbackBaseline = (bottom + line.lineHeight * 1.25).coerceAtMost((target.height - line.lineHeight).coerceAtLeast(12.0)),
    )
    if (strokes.isEmpty()) return false
    val command = AddItems(target, strokes)
    command.redo()
    history.push(command)
    controller.state.document.dirty = true
    controller.state.invalidatePage(target)
    controller.onContentChanged()
    controller.requestRender()
    generatedMathStrokes.addAll(strokes)
    return true
}
