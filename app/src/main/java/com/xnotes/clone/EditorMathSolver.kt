package com.xnotes.clone

import android.content.Context
import com.xnotes.core.history.AddItems
import com.xnotes.core.infinite.InfiniteDocument
import com.xnotes.core.model.Page
import com.xnotes.core.model.Stroke
import com.xnotes.core.tools.Tool
import com.xnotes.core.tools.ToolConfig
import com.xnotes.platform.HandwritingOcr
import com.xnotes.platform.MathDigits
import com.xnotes.platform.MathOcr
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
        val mathModel = settings.prefs.mathModel
        val constants = HashMap(mathConstants)
        val processed = processedMathEquals.map { it.toList() }
        val context = appContext
        mathSolverWorking = true
        val result = try {
            withContext(Dispatchers.IO) {
                readAndSolve(context, strokes, trigger, excluded, ocrLanguage, mathModel, constants, processed)
            }
        } finally {
            mathSolverWorking = false
        }
        if (result == null) return@launch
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
    context: Context,
    strokes: List<Stroke>,
    trigger: Stroke,
    excluded: Set<Stroke>,
    ocrLanguage: String,
    mathModel: String,
    constants: Map<String, Double>,
    processed: List<List<Stroke>>,
): SolveRead? {
    val lineStrokes = MathInkReader.collectLine(strokes, trigger, excluded)
    val base = MathInkReader.analyse(lineStrokes)
        ?: MathInkReader.analyseTrailingEquals(lineStrokes, trigger)
        ?: return null
    val equalsStrokes = base.glyphs[base.equalsIndex].strokes
    if (isProcessed(processed, equalsStrokes)) return null
    val equalsGlyph = base.glyphs[base.equalsIndex]

    // 1. Any full handwritten-formula model the user chose to download separately.
    solveWithMathOcr(context, base, mathModel, constants, equalsGlyph)?.let { return it }

    // 2. Fast per-symbol reader with the tiny bundled digit model, geometry and
    //    templates (plus ML Kit only when its language pack is already on the device).
    val digits = MathDigits.get(context)
    var recognizer = buildRecognizer(ocrLanguage, allowDownload = false)
    fun perSymbol(rec: ((List<Stroke>, Double) -> List<String>)?): SolveRead? {
        val line = MathInkReader.enrich(base, rec, digits)
        val decoded = MathInkReader.decode(line, constants, allowDefinitionLeft = true) ?: return null
        val outcome = MathSolver.solveLine(decoded.leftText + "=" + decoded.rightText, constants)
        return if (outcome !is MathSolver.Outcome.Failed) SolveRead(decoded, equalsGlyph, outcome) else null
    }
    perSymbol(recognizer)?.let { return it }
    if (recognizer == null) {
        recognizer = buildRecognizer(ocrLanguage, allowDownload = true)
        if (recognizer != null) perSymbol(recognizer)?.let { return it }
    }
    // Fallback: ask the handwriting recogniser to read the whole left side as a line,
    // for handwritings whose symbols touch and segment badly. This is noisier than the
    // per-symbol reader, so it is only tried when that found no valid reading.
    if (recognizer != null && base.equalsIndex > 0) {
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

/**
 * Tries any optional handwritten-maths OCR model the user installed (the model chosen
 * in Preferences first, then the other known ids). A model that fails to load or
 * returns no valid solve simply falls through to the next.
 */
private fun solveWithMathOcr(
    context: Context,
    base: MathInkReader.Line,
    preferred: String,
    constants: Map<String, Double>,
    equalsGlyph: MathInkReader.Glyph,
): SolveRead? {
    val order = listOf(MathOcr.RECOMMENDED_MODEL, preferred, MathOcr.DEFAULT_MODEL, "pp-formulanet-l")
        .filter { it.isNotBlank() && it != MathOcr.CUSTOM_LLM }
        .distinct()
    for (model in order) {
        if (!runCatching { MathOcr.isInstalled(context, model) }.getOrDefault(false)) continue
        for (plain in mathOcrReadingsForModel(context, model, base)) {
            val outcome = MathSolver.solveLine(plain, constants)
            if (outcome is MathSolver.Outcome.Failed) continue
            val decoded = MathInkReader.decodedFromPlain(base, MathSolver.clean(plain)) ?: continue
            return SolveRead(decoded, equalsGlyph, outcome)
        }
    }
    return null
}

/**
 * Readings from one dedicated handwritten-maths OCR model. Returns plain infix
 * candidates including '='.
 */
private fun mathOcrReadingsForModel(context: Context, model: String, base: MathInkReader.Line): List<String> {
    val eq = base.equalsIndex
    val leftStrokes = base.glyphs.take(eq).flatMap { it.strokes }
    val rightStrokes = base.glyphs.drop(eq + 1).flatMap { it.strokes }
    val wholeStrokes = base.glyphs.flatMap { it.strokes }
    fun read(strokes: List<Stroke>): List<String> {
        if (strokes.isEmpty()) return emptyList()
        val bounds = MathInkReader.sampleBox(strokes)
        return runCatching { MathOcr.recognize(context, model, strokes, bounds) }.getOrDefault(emptyList())
    }
    val out = LinkedHashSet<String>()
    if (rightStrokes.isEmpty()) {
        // Trailing '=': read the expression alone and append '=', then try the whole line.
        for (latex in read(leftStrokes)) {
            val plain = LatexToMath.toPlain(latex)
            if (plain.isNotBlank()) out.add(if (plain.contains('=')) plain else "$plain=")
        }
        for (latex in read(wholeStrokes)) {
            val plain = LatexToMath.toPlain(latex)
            if (plain.isNotBlank()) out.add(if (plain.contains('=')) plain else "$plain=")
        }
    } else {
        // Internal '=': try the whole line (e.g. m=7.8), then join separate left/right reads.
        for (latex in read(wholeStrokes)) {
            val plain = LatexToMath.toPlain(latex)
            if (plain.contains('=')) out.add(plain)
        }
        val left = read(leftStrokes).map { LatexToMath.toPlain(it) }.filter { it.isNotBlank() }
        val right = read(rightStrokes).map { LatexToMath.toPlain(it) }.filter { it.isNotBlank() }
        for (l in left) for (r in right) out.add("$l=$r")
    }
    return out.toList()
}

private fun isProcessed(processed: List<List<Stroke>>, strokes: List<Stroke>): Boolean =
    processed.any { old -> old.size == strokes.size && old.indices.all { old[it] === strokes[it] } }

private fun buildRecognizer(
    ocrLanguage: String,
    allowDownload: Boolean = true,
): ((List<Stroke>, Double) -> List<String>)? {
    var downloaded = runCatching { HandwritingOcr.downloadedLanguages() }.getOrDefault(emptySet())
    if (downloaded.isEmpty() && allowDownload) {
        // The existing handwriting-to-text feature downloads a pack on first use; do the
        // same for the fallback reader rather than silently dropping to templates.
        runCatching { HandwritingOcr.ensureModelDownloaded("en") }
        downloaded = runCatching { HandwritingOcr.downloadedLanguages() }.getOrDefault(emptySet())
    }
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
        pageRight = target.width - 4.0,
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
