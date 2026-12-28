package com.xnotes.platform

import com.xnotes.core.model.Stroke

/** F-Droid stand-in: ML Kit is non-free, so this build has no handwriting OCR and never calls these. */
@Suppress("UNUSED_PARAMETER")
object HandwritingOcr {
    val LANGUAGES: List<String> = emptyList()
    fun downloadedLanguages(): Set<String> = emptySet()
    fun deleteModel(tag: String): Unit = throw UnsupportedOperationException()
    fun ensureModelDownloaded(tag: String): Unit = throw UnsupportedOperationException()
    fun recognize(strokes: List<Stroke>, tag: String): String = throw UnsupportedOperationException()

    /** F-Droid has no ML Kit, so Math solver uses its built-in template reader only. */
    fun recognizeCandidates(strokes: List<Stroke>, tag: String, areaW: Float, areaH: Float): List<String> = emptyList()
}
