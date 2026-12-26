package com.xnotes.clone

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.xnotes.R
import com.xnotes.core.model.Rgba
import com.xnotes.core.tools.Tool
import com.xnotes.core.tools.ToolConfig
import com.xnotes.core.tools.ToolConversions
import com.xnotes.ui.Editor
import com.xnotes.ui.theme.toComposeColor
import com.xnotes.ui.SearchTab
import com.xnotes.ui.TextEditorOverlay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class CloneEditorAction {
    SAVE, SAVE_AS, SHARE, PASTE, SEARCH, ADD_PAGE, DELETE_PAGE, TOGGLE_READ_ONLY,
    FIT_PAGE, FIT_WIDTH, ORIGINAL, INFO,
}

/**
 * Editor chrome for the original OpenSung Notes interface. The document itself remains the existing
 * Android canvas view. All dp/sp geometry and colour roles are ASSUMPTION/UNVERIFIED, not parity evidence.
 */
@Composable
internal fun CloneEditorScreen(
    editor: Editor,
    tokens: CloneTokens,
    onOpenOriginal: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var overflowOpen by remember { mutableStateOf(false) }
    var pagesOpen by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    // ASSUMPTION: preview-only starting value; the existing editor does not expose its current size here.
    var previewTextSize by remember { mutableIntStateOf(16) }
    val canvas = editor.canvasOpen
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(editor.noteOpen) {
        if (editor.noteOpen) runCatching { focusRequester.requestFocus() }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            for (uri in uris) {
                val bytes = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
                }
                if (bytes != null) {
                    if (editor.canvasOpen) editor.infinite.insertImage(bytes) else editor.insertImageAt(bytes, null)
                }
            }
        }
    }

    fun saveAsResult(uri: Uri?) {
        if (uri == null) return
        if (editor.canvasOpen) {
            message = context.getString(R.string.clone_preview_only)
            return
        }
        if (editor.openIsPdf) {
            editor.savePdfAs(uri.toString(), cloneDisplayName(context, uri)) { ok ->
                message = context.getString(if (ok) R.string.clone_saved else R.string.clone_save_failed)
            }
        } else {
            editor.saveToThen(uri.toString()) { ok ->
                message = context.getString(if (ok) R.string.clone_saved else R.string.clone_save_failed)
            }
        }
    }

    val saveAsPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        saveAsResult(uri)
    }
    val pdfSaveAsPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        saveAsResult(uri)
    }

    fun launchSaveAs() {
        val base = editor.title.ifBlank { context.getString(R.string.clone_untitled_note) }
        if (editor.openIsPdf) pdfSaveAsPicker.launch("$base.pdf") else saveAsPicker.launch("$base.xnote")
    }

    fun selectTool(tool: Tool) {
        if (editor.canvasOpen) editor.infinite.armTool(tool) else editor.selectTool(tool)
    }

    fun undo() {
        if (editor.canvasOpen) editor.infinite.undo() else editor.undo()
    }

    fun redo() {
        if (editor.canvasOpen) editor.infinite.redo() else editor.redo()
    }

    fun paste() {
        if (editor.canvasOpen) editor.infinite.pasteClipboard() else editor.pasteAtCaret()
    }

    fun changeTextSize(size: Int) {
        if (editor.canvasOpen) {
            message = context.getString(R.string.clone_preview_only)
        } else {
            editor.setTextPointSize(size.toDouble())
            previewTextSize = size
        }
    }

    fun saveCurrent() {
        if (editor.canvasOpen) {
            if (editor.canvasAutosaveUri == null) {
                message = context.getString(R.string.clone_save_failed)
            } else {
                editor.flushCanvasAutosave()
                message = context.getString(R.string.clone_saved)
            }
            return
        }
        val uri = editor.currentUri
        if (uri == null) {
            launchSaveAs()
        } else {
            editor.saveToThen(uri) { ok -> message = context.getString(if (ok) R.string.clone_saved else R.string.clone_save_failed) }
        }
    }

    fun shareCurrent() {
        val source = if (editor.canvasOpen) editor.infinite.document.path else editor.currentUri
        if (source == null) {
            message = context.getString(R.string.clone_save_failed)
            return
        }
        scope.launch {
            val shared = withContext(Dispatchers.IO) {
                val dir = File(context.cacheDir, "share/clone-preview").apply { mkdirs() }
                dir.listFiles()?.forEach { it.delete() }
                val originalName = cloneDisplayName(context, Uri.parse(source))
                val name = originalName.replace(Regex("[\\\\/:*?\"<>|]"), "_")
                val file = File(dir, name)
                val copied = runCatching {
                    context.contentResolver.openInputStream(Uri.parse(source))?.use { input ->
                        file.outputStream().use { output -> input.copyTo(output) }
                    } != null
                }.getOrDefault(false)
                if (copied) file else null
            }
            if (shared == null) {
                message = context.getString(R.string.clone_save_failed)
            } else {
                val sharedUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shared)
                val intent = Intent(Intent.ACTION_SEND)
                    .setType("application/octet-stream")
                    .putExtra(Intent.EXTRA_STREAM, sharedUri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(Intent.createChooser(intent, context.getString(R.string.clone_share)))
            }
        }
    }

    fun action(kind: CloneEditorAction) {
        overflowOpen = false
        when (kind) {
            CloneEditorAction.SAVE -> saveCurrent()
            CloneEditorAction.SAVE_AS -> launchSaveAs()
            CloneEditorAction.SHARE -> shareCurrent()
            CloneEditorAction.PASTE -> paste()
            CloneEditorAction.SEARCH -> if (!editor.canvasOpen) searchOpen = true
            CloneEditorAction.ADD_PAGE -> if (!editor.canvasOpen) editor.addPage()
            CloneEditorAction.DELETE_PAGE -> if (!editor.canvasOpen) editor.deleteCurrentPage()
            CloneEditorAction.TOGGLE_READ_ONLY -> if (!editor.canvasOpen) editor.toggleReadOnly()
            CloneEditorAction.FIT_PAGE -> if (editor.canvasOpen) editor.infinite.zoomToFit() else editor.fitPage()
            CloneEditorAction.FIT_WIDTH -> if (!editor.canvasOpen) editor.fitWidth()
            CloneEditorAction.ORIGINAL -> onOpenOriginal()
            CloneEditorAction.INFO -> showInfo = true
        }
    }

    BackHandler {
        when {
            editor.styleApplyArmed || editor.infiniteOrNull?.styleApplyArmed == true -> editor.cancelStyleApply()
            overflowOpen -> overflowOpen = false
            pagesOpen -> pagesOpen = false
            searchOpen -> searchOpen = false
            showInfo -> showInfo = false
            editor.editingField != null -> editor.commitText()
            editor.flowEditingActive -> editor.flowText.endSession()
            editor.canvasOpen && editor.infiniteOrNull?.editingField != null -> editor.infinite.commitText(null)
            else -> editor.goHome()
        }
    }
    LaunchedEffect(message) {
        if (message != null) {
            delay(2600)
            message = null
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(tokens.home)
            .windowInsetsPadding(WindowInsets.systemBars)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { key ->
                key.type == KeyEventType.KeyDown && !editor.panelFieldFocused && editor.handleKeyDown(key.nativeKeyEvent)
            },
    ) {
        Column(Modifier.fillMaxSize().imePadding()) {
            CloneEditorTopBar(
                editor = editor,
                tokens = tokens,
                canvas = canvas,
                overflowOpen = overflowOpen,
                onOverflow = { overflowOpen = true },
                onOverflowDismiss = { overflowOpen = false },
                onBack = { editor.goHome() },
                onPages = { pagesOpen = true },
                onAttach = { imagePicker.launch(arrayOf("image/*")) },
                onAction = ::action,
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (canvas) {
                    AndroidView(
                        factory = { cloneDetached(editor.infinite.surfaces) },
                        modifier = Modifier.fillMaxSize(),
                        update = { editor.infinite.view.publish() },
                    )
                } else {
                    AndroidView(
                        factory = { cloneDetached(editor.surfaces) },
                        modifier = Modifier.fillMaxSize(),
                        update = { editor.view.requestRender() },
                    )
                }
                if (canvas) {
                    editor.infinite.editingField?.let { field ->
                        TextEditorOverlay(editor.infinite, field)
                    }
                } else {
                    editor.editingField?.let { field ->
                        TextEditorOverlay(editor, field)
                    }
                }
                if (searchOpen && !canvas) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd).width(320.dp).fillMaxHeight(),
                        color = tokens.home,
                    ) {
                        Column(Modifier.fillMaxSize()) {
                            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.clone_search_results), color = tokens.text, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                CloneSymbolButton(CloneSymbols.CLOSE, stringResource(R.string.clone_close), { searchOpen = false }, tint = tokens.text)
                            }
                            Box(Modifier.weight(1f).fillMaxWidth()) { SearchTab(editor) }
                        }
                    }
                }
            }
            CloneEditorFormatBar(
                editor = editor,
                tokens = tokens,
                canvas = canvas,
                textSize = previewTextSize,
                onTextSize = ::changeTextSize,
                onTool = ::selectTool,
                onUndo = ::undo,
                onRedo = ::redo,
            )
        }

        message?.let { text ->
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 116.dp, start = 16.dp, end = 16.dp).zIndex(5f),
                color = tokens.chrome,
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(text, color = tokens.onChrome, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
            }
        }
    }

    if (pagesOpen && !canvas) {
        AlertDialog(
            onDismissRequest = { pagesOpen = false },
            title = { Text(stringResource(R.string.clone_page_panel)) },
            text = {
                Column {
                    Text(stringResource(R.string.clone_page_count, editor.pageIndex + 1, editor.pageCount), color = tokens.text)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        CloneSymbolButton(CloneSymbols.ARROW_BACK, stringResource(R.string.clone_prev_page), { editor.prevPage() }, tint = tokens.text)
                        CloneSymbolButton(CloneSymbols.ARROW_FORWARD, stringResource(R.string.clone_next_page), { editor.nextPage() }, tint = tokens.text)
                        CloneSymbolButton(CloneSymbols.ADD, stringResource(R.string.clone_add_page), { editor.addPage() }, tint = tokens.text)
                        CloneSymbolButton(CloneSymbols.DELETE, stringResource(R.string.clone_delete_page), { editor.deleteCurrentPage() }, tint = tokens.text)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        CloneSymbolButton(CloneSymbols.FIT_SCREEN, stringResource(R.string.clone_fit_page), { editor.fitPage() }, tint = tokens.text)
                        CloneSymbolButton(CloneSymbols.FIT_SCREEN, stringResource(R.string.clone_fit_width), { editor.fitWidth() }, tint = tokens.text)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pagesOpen = false }) { Text(stringResource(R.string.clone_close)) }
            },
        )
    }

    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            title = { Text(stringResource(R.string.clone_preview_app_name)) },
            text = {
                Column {
                    Text(stringResource(R.string.clone_preview_disclaimer))
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.clone_vendor_excluded))
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfo = false }) { Text(stringResource(R.string.clone_close)) }
            },
        )
    }
}

@Composable
private fun CloneEditorTopBar(
    editor: Editor,
    tokens: CloneTokens,
    canvas: Boolean,
    overflowOpen: Boolean,
    onOverflow: () -> Unit,
    onOverflowDismiss: () -> Unit,
    onBack: () -> Unit,
    onPages: () -> Unit,
    onAttach: () -> Unit,
    onAction: (CloneEditorAction) -> Unit,
) {
    val title = if (canvas) editor.infinite.title else editor.title
    Row(
        Modifier.fillMaxWidth().height(56.dp).background(tokens.chrome).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CloneSymbolButton(CloneSymbols.ARROW_BACK, stringResource(R.string.clone_back), onBack, tint = tokens.onChrome)
        Text(
            title,
            color = tokens.onChrome,
            fontSize = 20.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
        )
        if (!canvas) {
            CloneSymbolButton(
                CloneSymbols.MENU_BOOK,
                stringResource(R.string.clone_pages),
                onPages,
                tint = tokens.onChrome,
            )
        }
        CloneSymbolButton(CloneSymbols.ATTACH_FILE, stringResource(R.string.clone_attach_image), onAttach, tint = tokens.onChrome)
        Box {
            CloneSymbolButton(CloneSymbols.MORE_VERT, stringResource(R.string.clone_more), onOverflow, tint = tokens.onChrome)
            DropdownMenu(expanded = overflowOpen, onDismissRequest = onOverflowDismiss) {
                DropdownMenuItem(text = { Text(stringResource(R.string.clone_save)) }, onClick = { onAction(CloneEditorAction.SAVE) })
                if (!canvas) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.clone_save_as)) }, onClick = { onAction(CloneEditorAction.SAVE_AS) })
                }
                DropdownMenuItem(text = { Text(stringResource(R.string.clone_share)) }, onClick = { onAction(CloneEditorAction.SHARE) })
                DropdownMenuItem(text = { Text(stringResource(R.string.clone_paste)) }, onClick = { onAction(CloneEditorAction.PASTE) })
                if (!canvas) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.clone_search)) }, onClick = { onAction(CloneEditorAction.SEARCH) })
                    DropdownMenuItem(text = { Text(stringResource(R.string.clone_add_page)) }, onClick = { onAction(CloneEditorAction.ADD_PAGE) })
                    DropdownMenuItem(text = { Text(stringResource(R.string.clone_delete_page)) }, onClick = { onAction(CloneEditorAction.DELETE_PAGE) })
                    DropdownMenuItem(text = { Text(stringResource(R.string.clone_read_only)) }, onClick = { onAction(CloneEditorAction.TOGGLE_READ_ONLY) })
                }
                HorizontalDivider(color = tokens.border)
                DropdownMenuItem(text = { Text(stringResource(R.string.clone_fit_page)) }, onClick = { onAction(CloneEditorAction.FIT_PAGE) })
                if (!canvas) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.clone_fit_width)) }, onClick = { onAction(CloneEditorAction.FIT_WIDTH) })
                }
                DropdownMenuItem(text = { Text(stringResource(R.string.clone_open_original)) }, onClick = { onAction(CloneEditorAction.ORIGINAL) })
                DropdownMenuItem(text = { Text(stringResource(R.string.clone_preview_app_name)) }, onClick = { onAction(CloneEditorAction.INFO) })
            }
        }
    }
}

@Composable
private fun CloneEditorFormatBar(
    editor: Editor,
    tokens: CloneTokens,
    canvas: Boolean,
    textSize: Int,
    onTextSize: (Int) -> Unit,
    onTool: (Tool) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
) {
    val activeTool = if (canvas) editor.infinite.tool else editor.tool
    val canUndo = if (canvas) editor.infinite.canUndo else editor.canUndo
    val canRedo = if (canvas) editor.infinite.canRedo else editor.canRedo
    val styleTool = if (canvas) editor.infinite.standaloneStyleTool else editor.standaloneStyleTool
    val styleConfig = if (canvas) editor.infinite.standaloneStyleConfig() else editor.standaloneStyleConfig()
    val swatches = if (canvas) editor.infinite.hostToolbarColors else editor.hostToolbarColors
    val applyArmed = if (canvas) editor.infinite.styleApplyArmed else editor.styleApplyArmed
    var toolMenu by remember { mutableStateOf(false) }
    var styleMenu by remember { mutableStateOf(false) }

    fun setStyle(color: Rgba = styleConfig.rgba, width: Double = styleConfig.baseWidth, rainbow: Boolean = styleConfig.rainbow) {
        if (canvas) editor.infinite.setStandaloneStyle(color, width, rainbow)
        else editor.setStandaloneStyle(color, width, rainbow)
    }

    fun toggleStyleApply() {
        if (applyArmed) {
            editor.cancelStyleApply()
            return
        }
        val current = if (canvas) editor.infinite.standaloneStyleConfig() else editor.standaloneStyleConfig()
        if (canvas) editor.infinite.armStyleApply(current.rgba, current.baseWidth, current.rainbow)
        else editor.armStyleApply(current.rgba, current.baseWidth, current.rainbow)
    }

    Column(Modifier.fillMaxWidth().background(tokens.chrome)) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            CloneSymbolButton(
                CloneSymbols.KEYBOARD_ARROW_DOWN,
                stringResource(R.string.clone_keyboard),
                { if (canvas) editor.infinite.showStandaloneKeyboard() else editor.showStandaloneKeyboard() },
                tint = tokens.onChrome,
            )
            Box {
                CloneSymbolButton(
                    when (activeTool) {
                        Tool.ERASER -> CloneSymbols.INK_ERASER
                        Tool.HIGHLIGHTER -> CloneSymbols.INK_HIGHLIGHTER
                        Tool.SELECT, Tool.LASSO -> CloneSymbols.INK_SELECTION
                        else -> CloneSymbols.INK_PEN
                    },
                    stringResource(R.string.clone_pen),
                    { toolMenu = true },
                    selected = activeTool in Tool.PENS || activeTool == Tool.ERASER || activeTool == Tool.HIGHLIGHTER,
                    selectedBackground = tokens.onChrome.copy(alpha = 0.12f),
                    tint = tokens.onChrome,
                )
                DropdownMenu(expanded = toolMenu, onDismissRequest = { toolMenu = false }) {
                    listOf(
                        Tool.PEN to stringResource(R.string.clone_pen),
                        Tool.ERASER to stringResource(R.string.clone_eraser),
                        Tool.HIGHLIGHTER to stringResource(R.string.clone_highlighter),
                        Tool.SELECT to stringResource(R.string.clone_select),
                        Tool.LASSO to stringResource(R.string.clone_lasso),
                        Tool.TEXT to stringResource(R.string.clone_text),
                        Tool.TEXT_BOX to stringResource(R.string.clone_text_box),
                    ).forEach { (tool, label) ->
                        DropdownMenuItem(text = { Text(label) }, onClick = { onTool(tool); toolMenu = false })
                    }
                }
            }
            CloneSymbolButton(
                CloneSymbols.INK_HIGHLIGHTER,
                stringResource(R.string.clone_highlighter),
                { onTool(Tool.HIGHLIGHTER) },
                selected = activeTool == Tool.HIGHLIGHTER,
                selectedBackground = tokens.onChrome.copy(alpha = 0.12f),
                tint = tokens.onChrome,
            )
            CloneSymbolButton(
                CloneSymbols.INK_ERASER,
                stringResource(R.string.clone_eraser),
                { onTool(Tool.ERASER) },
                selected = activeTool == Tool.ERASER,
                selectedBackground = tokens.onChrome.copy(alpha = 0.12f),
                tint = tokens.onChrome,
            )
            CloneSymbolButton(
                CloneSymbols.INK_SELECTION,
                stringResource(R.string.clone_select),
                { onTool(Tool.SELECT) },
                selected = activeTool in Tool.SELECTIONS,
                selectedBackground = tokens.onChrome.copy(alpha = 0.12f),
                tint = tokens.onChrome,
            )
            if (!canvas) {
                Row(
                    Modifier.height(40.dp).padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("$textSize", color = tokens.onChrome, fontSize = 15.sp, modifier = Modifier.clickable { onTextSize(cloneNextTextSize(textSize)) })
                    CloneSymbolButton(CloneSymbols.ARROW_DROP_DOWN, stringResource(R.string.clone_font_size), { onTextSize(cloneNextTextSize(textSize)) }, tint = tokens.onChrome, size = 28.dp, iconSize = 18.dp)
                }
            }
            Box {
                CloneSymbolButton(
                    CloneSymbols.PALETTE,
                    stringResource(R.string.clone_colours_thickness),
                    { styleMenu = true },
                    selected = styleMenu,
                    selectedBackground = tokens.onChrome.copy(alpha = 0.12f),
                    tint = tokens.onChrome,
                )
                if (styleMenu) CloneStylePopup(
                    tool = styleTool,
                    config = styleConfig,
                    textColor = tokens.text,
                    swatches = if (styleConfig.rgba in swatches) swatches else swatches + styleConfig.rgba,
                    onDismiss = { styleMenu = false },
                    onColor = { setStyle(color = it) },
                    onWidth = { setStyle(width = it) },
                    onRainbow = { setStyle(rainbow = it) },
                )
            }
            CloneSymbolButton(
                CloneSymbols.TOUCH_APP,
                stringResource(R.string.change_style),
                ::toggleStyleApply,
                selected = applyArmed,
                selectedBackground = tokens.onChrome.copy(alpha = 0.12f),
                tint = tokens.onChrome,
            )
            CloneSymbolButton(CloneSymbols.UNDO, stringResource(R.string.clone_undo), onUndo, enabled = canUndo, tint = tokens.onChrome)
            CloneSymbolButton(CloneSymbols.REDO, stringResource(R.string.clone_redo), onRedo, enabled = canRedo, tint = tokens.onChrome)
        }
    }
}

/** One popup for the standalone bar's colour and thickness control, including rainbow ink. */
@Composable
private fun CloneStylePopup(
    tool: Tool,
    config: ToolConfig,
    textColor: Color,
    swatches: List<Rgba>,
    onDismiss: () -> Unit,
    onColor: (Rgba) -> Unit,
    onWidth: (Double) -> Unit,
    onRainbow: (Boolean) -> Unit,
) {
    val range = ToolConversions.widthRange(tool)
    DropdownMenu(expanded = true, onDismissRequest = onDismiss) {
        Column(
            Modifier.width(280.dp).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.clone_colours_thickness),
                color = textColor,
                fontWeight = FontWeight.Medium,
            )
            swatches.chunked(8).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { color ->
                        Box(
                            Modifier
                                .size(30.dp)
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(color.toComposeColor())
                                .clickable { onColor(color) }
                                .semantics {
                                    contentDescription = color.toString()
                                    role = Role.Button
                                },
                        )
                    }
                }
            }
            Text(stringResource(R.string.caption_thickness), color = textColor)
            Slider(
                value = config.baseWidth.coerceIn(range.start, range.endInclusive).toFloat(),
                onValueChange = { onWidth(ToolConversions.snapWidth(tool, it.toDouble())) },
                valueRange = range.start.toFloat()..range.endInclusive.toFloat(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.caption_rainbow),
                    color = textColor,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = config.rainbow, onCheckedChange = onRainbow)
            }
        }
    }
}

/** Hands a reused canvas View back to AndroidView when its composition node changes. */
private fun <T : android.view.View> cloneDetached(view: T): T =
    view.also { (it.parent as? android.view.ViewGroup)?.removeView(it) }
