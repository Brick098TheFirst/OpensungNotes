package com.xnotes.clone

import com.xnotes.settings.ExplorerSortKey

/** Provisional grid density; dp values are layout assumptions, not measured Samsung geometry. */
internal fun cloneGridColumns(widthDp: Int): Int = (widthDp / 150).coerceIn(2, 4)

/** The preview's simple text-size cycle; it does not claim to read Samsung's font-size state. */
internal fun cloneNextTextSize(current: Int): Int = if (current >= 24) 12 else current + 4

/** Sort order cycles through the preview's three fields; an existing size sort returns to title. */
internal fun cloneNextSortKey(current: ExplorerSortKey): ExplorerSortKey = when (current) {
    ExplorerSortKey.NAME -> ExplorerSortKey.MODIFIED
    ExplorerSortKey.MODIFIED -> ExplorerSortKey.CREATED
    else -> ExplorerSortKey.NAME
}
