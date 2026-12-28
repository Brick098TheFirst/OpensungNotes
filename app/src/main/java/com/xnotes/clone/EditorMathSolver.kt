package com.xnotes.clone

import com.xnotes.core.geometry.Rect
import com.xnotes.core.history.AddItems
import com.xnotes.core.model.Page
import com.xnotes.core.model.Stroke
import com.xnotes.ui.Editor

/**
 * Writes a Math solver answer into the note as blue ink strokes.
 *
 * The answer is placed below the existing ink (or near the top of an empty page) and
 * added through the editor's history so one undo removes it. Both the paged editor and
 * the infinite canvas record edits through their own history stack, so this picks the
 * editor that is open.
 */
fun Editor.insertMathSolverAnswer(result: MathSolver.Result): Boolean {
    if (!noteOpen) return false
    if (canvasOpen) {
        val strokes = strokesAtViewCenter(result.answerText)
        return infinite.addGeneratedStrokes(strokes)
    }
    val page = controller.state.document.pages.getOrNull(pageIndex) ?: return false
    val strokes = strokesForPage(page, result.answerText)
    if (strokes.isEmpty()) return false
    controller.history.push(AddItems(page, strokes))
    controller.state.document.dirty = true
    controller.state.invalidatePage(page)
    controller.onContentChanged()
    controller.requestRender()
    return true
}

/** Place the answer below the current page's ink, wrapping to the page margins. */
private fun strokesForPage(page: Page, answerText: String): List<Stroke> {
    val bounds = page.items
        .filterIsInstance<Stroke>()
        .mapNotNull { runCatching { it.bounds() }.getOrNull() }
        .fold<Rect, Rect?>(null) { acc, b -> if (acc == null) b else acc.union(b) }
    val contentBottom = bounds?.let { it.y + it.h } ?: (page.height * 0.16)
    val lineHeight = 28.0
    val width = MathHandwriting.measure(answerText, lineHeight).first
    val startX = ((page.width - width) / 2.0).coerceAtLeast(16.0)
    val startY = (contentBottom + lineHeight * 0.9).coerceAtMost(page.height - lineHeight * 1.8)
    return MathHandwriting.strokesFor(
        text = answerText,
        x = startX,
        y = startY,
        lineHeight = lineHeight,
    )
}

/** Infinite canvas: put the answer under the ink visible in the viewport, or at its centre. */
private fun Editor.strokesAtViewCenter(answerText: String): List<Stroke> {
    val seen = infinite.viewport.visibleContentRect()
    val visibleStrokes = infinite.document.items
        .filterIsInstance<Stroke>()
        .mapNotNull { runCatching { it.bounds() }.getOrNull() }
        .filter { it.right > seen.x && it.x < seen.x + seen.w && it.bottom > seen.y && it.y < seen.y + seen.h }
        .fold<Rect, Rect?>(null) { acc, b -> if (acc == null) b else acc.union(b) }
    val lineHeight = 28.0
    val width = MathHandwriting.measure(answerText, lineHeight).first
    val startX = seen.centerX - width / 2.0
    val startY = if (visibleStrokes != null) visibleStrokes.bottom + lineHeight * 0.9 else seen.centerY
    return MathHandwriting.strokesFor(
        text = answerText,
        x = startX,
        y = startY,
        lineHeight = lineHeight,
    )
}
