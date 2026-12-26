package com.xnotes.clone

import androidx.compose.runtime.Composable
import com.xnotes.ui.Editor

/** The opt-in preview dispatcher. The original activity never calls this composable. */
@Composable
fun ClonePreviewScreen(
    editor: Editor,
    onExit: () -> Unit,
    onOpenOriginal: () -> Unit,
) {
    val tokens = rememberCloneTokens()
    if (editor.noteOpen) {
        CloneEditorScreen(
            editor = editor,
            tokens = tokens,
            onOpenOriginal = onOpenOriginal,
        )
    } else {
        CloneHomeScreen(
            editor = editor,
            tokens = tokens,
            onExit = onExit,
            onOpenOriginal = onOpenOriginal,
        )
    }
}
