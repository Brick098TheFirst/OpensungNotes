package com.xnotes

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import com.xnotes.ui.Editor
import com.xnotes.ui.Pane
import com.xnotes.clone.ClonePreviewScreen
import com.xnotes.ui.theme.XnotesTheme

/**
 * A separate, opt-in Samsung-inspired UI study. The normal [EditorActivity] and its launcher are
 * deliberately untouched. Secondary-pane mode keeps this editor from purging temp files owned by
 * a live primary editor, and no cloud/sync worker is started by this activity.
 */
class ClonePreviewActivity : ComponentActivity() {
    private var editor: Editor? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        com.xnotes.platform.FontCatalog.init(this)
        com.xnotes.platform.TemplateLibrary.init(this)
        com.xnotes.ui.AudioPlayback.init(this)
        com.xnotes.ui.AudioRecording.init(this)
        setTheme(R.style.Theme_Xnotes)
        setContent {
            val context = LocalContext.current
            val ed = remember {
                Editor(context, Pane.SECONDARY).also { editor = it }
            }
            var ready by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                runCatching { ed.restoreSession() }
                // The preview always starts at its home surface, without changing the saved
                // startsOn preference belonging to the original app.
                ed.goHomeAll()
                ed.prewarmBackstage()
                ready = true
            }
            XnotesTheme(ed.palette, ed.cornerStyle) {
                CompositionLocalProvider(
                    com.xnotes.ui.LocalToolbarLook provides ed.toolbarLook,
                    com.xnotes.ui.LocalSliderButtons provides ed.sliderButtons,
                    com.xnotes.ui.glass.LocalGlassLook provides ed.glassLook,
                ) {
                    Box(Modifier.fillMaxSize()) {
                        if (ready) {
                            ClonePreviewScreen(
                                editor = ed,
                                onExit = { finish() },
                                onOpenOriginal = {
                                    ed.goHomeAll()
                                    startActivity(Intent(this@ClonePreviewActivity, EditorActivity::class.java))
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) editor?.goHomeAll()
        super.onDestroy()
    }
}
