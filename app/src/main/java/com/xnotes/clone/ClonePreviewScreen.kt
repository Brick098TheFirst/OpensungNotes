package com.xnotes.clone

import androidx.compose.runtime.Composable
import com.xnotes.ui.Editor

/** OpenSung Notes home/editor dispatcher used by the main activity. */
@Composable
fun ClonePreviewScreen(
    editor: Editor,
    onExit: () -> Unit,
) {
    val tokens = rememberCloneTokens()
    if (editor.noteOpen) {
        CloneEditorScreen(
            editor = editor,
            tokens = tokens,
        )
    } else {
        CloneHomeScreen(
            editor = editor,
            tokens = tokens,
            onExit = onExit,
        )
    }
}
