package com.xnotes.clone

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.FileProvider
import com.xnotes.R
import com.xnotes.platform.MathOcr
import com.xnotes.settings.ToolbarPosition
import com.xnotes.ui.ButtonKind
import com.xnotes.ui.DialogButton
import com.xnotes.ui.DialogButtons
import com.xnotes.ui.Editor
import com.xnotes.ui.InfiniteToolbar
import com.xnotes.ui.LocalToolbarLook
import com.xnotes.ui.MathAddonControls
import com.xnotes.ui.SheetDialog
import com.xnotes.ui.TextEditorOverlay
import com.xnotes.ui.Toolbar
import com.xnotes.ui.SearchTab
import com.xnotes.ui.insertImagePage
import com.xnotes.clone.setMathSolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class CloneEditorAction {
    SAVE, SAVE_AS, SHARE, PASTE, SEARCH, ADD_PAGE, DELETE_PAGE, TOGGLE_READ_ONLY,
    FIT_PAGE, FIT_WIDTH, INFO, TOGGLE_MATH_SOLVER,
}

/**
 * The default editor chrome: keep the existing note header and place the classic toolbars above
 * the document. The document itself remains the existing Android canvas view.
 */
@Composable
internal fun CloneEditorScreen(
    editor: Editor,
    tokens: CloneTokens,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var overflowOpen by remember { mutableStateOf(false) }
    var pagesOpen by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var mathPrompt by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val mathStates by MathOcr.states.collectAsState()
    LaunchedEffect(Unit) { MathOcr.refresh(context) }
    val prefsTick = editor.prefsVersion
    val mathModelId = remember(prefsTick) { editor.preferences.mathModel }
    val mathReady = remember(prefsTick, mathModelId, mathStates) { MathOcr.isInstalled(context, mathModelId) }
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

    val imagePagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val firstPage = editor.pageIndex + 1
        scope.launch {
            uris.forEachIndexed { index, uri ->
                val inserted = editor.insertImagePage(uri, cloneDisplayName(context, uri), firstPage + index)
                if (!inserted) message = context.getString(R.string.err_read_image)
            }
        }
    }

    val stickerPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            for (uri in uris) {
                val bytes = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
                }
                if (bytes == null) message = context.getString(R.string.err_read_image) else editor.addSticker(bytes)
            }
        }
    }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) editor.attachAudio(uri)
    }

    val templatePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) editor.importTemplate(uri)
    }

    var pendingPhoto by remember { mutableStateOf<File?>(null) }
    val takePhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val file = pendingPhoto ?: return@rememberLauncherForActivityResult
        pendingPhoto = null
        if (!taken || file.length() == 0L) {
            file.delete()
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching { file.readBytes() }.getOrNull().also { file.delete() }
            }
            if (bytes == null || bytes.isEmpty()) return@launch
            if (editor.canvasOpen) editor.infinite.insertImage(bytes) else editor.insertImageAt(bytes, null)
        }
    }

    fun takePhoto() {
        val file = runCatching {
            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
            File.createTempFile("photo", ".jpg", dir)
        }.getOrNull() ?: return
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingPhoto = file
        runCatching { takePhotoLauncher.launch(uri) }.onFailure {
            pendingPhoto = null
            file.delete()
            message = context.getString(R.string.err_no_camera)
        }
    }

    val recordPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants[android.Manifest.permission.RECORD_AUDIO] == true) editor.startRecording()
        else message = context.getString(R.string.err_mic_needed)
    }

    fun recordAudio() {
        val mic = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.RECORD_AUDIO,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val notifications = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.POST_NOTIFICATIONS,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val wanted = buildList {
            if (!mic) add(android.Manifest.permission.RECORD_AUDIO)
            if (android.os.Build.VERSION.SDK_INT >= 33 && !notifications) {
                add(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (wanted.isEmpty()) editor.startRecording() else recordPermissions.launch(wanted.toTypedArray())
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

    fun paste() {
        if (editor.canvasOpen) editor.infinite.pasteClipboard() else editor.pasteAtCaret()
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
            CloneEditorAction.INFO -> showInfo = true
            CloneEditorAction.TOGGLE_MATH_SOLVER -> {
                val next = !editor.mathSolverOn
                editor.setMathSolver(next)
                message = context.getString(if (next) R.string.clone_maths_on else R.string.clone_maths_off)
            }
        }
    }

    BackHandler {
        when {
            editor.styleApplyArmed || editor.infiniteOrNull?.styleApplyArmed == true -> editor.cancelStyleApply()
            overflowOpen -> overflowOpen = false
            pagesOpen -> pagesOpen = false
            searchOpen -> searchOpen = false
            showInfo -> showInfo = false
            mathPrompt -> mathPrompt = false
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

    val searchPanelWidth = minOf(320f, LocalConfiguration.current.screenWidthDp * 0.92f).dp
    CloneText {
    Box(
        Modifier
            .fillMaxSize()
            .background(tokens.home)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { key ->
                key.type == KeyEventType.KeyDown && !editor.panelFieldFocused && editor.handleKeyDown(key.nativeKeyEvent)
            },
    ) {
        // The canvas keeps its full height when the keyboard opens; only transient overlays
        // move with the IME instead of shrinking the document to a sliver in landscape.
        Column(Modifier.fillMaxSize()) {
            CloneEditorTopBar(
                editor = editor,
                tokens = tokens,
                canvas = canvas,
                overflowOpen = overflowOpen,
                mathReady = mathReady,
                onOverflow = { overflowOpen = true },
                onOverflowDismiss = { overflowOpen = false },
                onBack = { editor.goHome() },
                onPages = { pagesOpen = true },
                onAttach = { imagePicker.launch(arrayOf("image/*")) },
                onMathSolver = {
                    overflowOpen = false
                    if (!mathReady && !editor.mathSolverOn) mathPrompt = true
                    else action(CloneEditorAction.TOGGLE_MATH_SOLVER)
                },
                onAction = ::action,
            )
            CompositionLocalProvider(
                LocalToolbarLook provides LocalToolbarLook.current.copy(
                    position = ToolbarPosition.TOP,
                    floating = false,
                ),
            ) {
                if (canvas) {
                    InfiniteToolbar(
                        editor.infinite,
                        fullscreen = editor.fullscreen,
                        onToggleFullscreen = editor::toggleFullscreen,
                        onOpenBackstage = { editor.goHome() },
                        onInsertImage = { imagePicker.launch(arrayOf("image/*")) },
                        onInsertAudio = { audioPicker.launch(arrayOf("audio/*", "application/ogg")) },
                        onRecordAudio = ::recordAudio,
                        onTakePhoto = ::takePhoto,
                        owner = editor,
                    )
                } else {
                    Toolbar(
                        editor = editor,
                        fullscreen = editor.fullscreen,
                        onToggleFullscreen = editor::toggleFullscreen,
                        onOpenBackstage = { editor.goHome() },
                        onInsertImage = { imagePicker.launch(arrayOf("image/*")) },
                        onAddStickers = { stickerPicker.launch(arrayOf("image/*")) },
                        onImportTemplate = { templatePicker.launch(arrayOf("*/*")) },
                        onInsertAudio = { audioPicker.launch(arrayOf("audio/*", "application/ogg")) },
                        onRecordAudio = ::recordAudio,
                        onTakePhoto = ::takePhoto,
                        onImagePage = { imagePagePicker.launch(arrayOf("image/*")) },
                    )
                }
            }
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
                        modifier = Modifier.align(Alignment.TopEnd).width(searchPanelWidth).fillMaxHeight(),
                        color = tokens.home,
                        tonalElevation = 3.dp,
                        shadowElevation = 8.dp,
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
                if (!searchOpen) {
                    com.xnotes.ui.LaserPointerOverlay()
                }
                if (editor.mathSolverWorking) {
                    Surface(
                        modifier = Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 76.dp).zIndex(4f),
                        color = tokens.chrome,
                        shape = RoundedCornerShape(12.dp),
                        tonalElevation = 2.dp,
                        shadowElevation = 4.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = tokens.onChrome,
                            )
                            Text(
                                stringResource(R.string.clone_maths_reading),
                                color = tokens.onChrome,
                                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }

        message?.let { text ->
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).imePadding().padding(16.dp).zIndex(5f),
                color = tokens.chrome,
                shape = RoundedCornerShape(12.dp),
                tonalElevation = 2.dp,
                shadowElevation = 4.dp,
            ) {
                Text(text, color = tokens.onChrome, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
            }
        }
    }

    if (pagesOpen && !canvas) {
        CloneDialog(
            onDismissRequest = { pagesOpen = false },
            tokens = tokens,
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
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        CloneTextButton(
                            label = stringResource(R.string.clone_fit_page),
                            tokens = tokens,
                            contentColor = tokens.text,
                            onClick = { editor.fitPage() },
                        )
                        CloneTextButton(
                            label = stringResource(R.string.clone_fit_width),
                            tokens = tokens,
                            contentColor = tokens.text,
                            onClick = { editor.fitWidth() },
                        )
                    }
                }
            },
            confirmButton = {
                CloneTextButton(
                    label = stringResource(R.string.clone_close),
                    tokens = tokens,
                    onClick = { pagesOpen = false },
                )
            },
        )
    }

    if (showInfo) {
        CloneDialog(
            onDismissRequest = { showInfo = false },
            tokens = tokens,
            title = { Text(stringResource(R.string.clone_preview_app_name)) },
            text = {
                Column {
                    Text(stringResource(R.string.clone_preview_disclaimer))
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.clone_vendor_excluded))
                }
            },
            confirmButton = {
                CloneTextButton(
                    label = stringResource(R.string.clone_close),
                    tokens = tokens,
                    onClick = { showInfo = false },
                )
            },
        )
    }

    if (mathPrompt) {
        SheetDialog(
            title = stringResource(R.string.math_install_prompt_title),
            onDismiss = { mathPrompt = false },
            text = stringResource(R.string.math_install_prompt_text),
            foot = {
                DialogButtons {
                    DialogButton(stringResource(R.string.clone_close), ButtonKind.CHOICE) { mathPrompt = false }
                }
            },
        ) {
            MathAddonControls(
                prefs = editor.preferences,
                update = { editor.applyPreferences(it) },
                onTrain = null,
                training = false,
            )
        }
    }
    }
}

@Composable
private fun CloneEditorTopBar(
    editor: Editor,
    tokens: CloneTokens,
    canvas: Boolean,
    overflowOpen: Boolean,
    mathReady: Boolean,
    onOverflow: () -> Unit,
    onOverflowDismiss: () -> Unit,
    onBack: () -> Unit,
    onPages: () -> Unit,
    onAttach: () -> Unit,
    onMathSolver: () -> Unit,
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
            CloneMenu(expanded = overflowOpen, onDismissRequest = onOverflowDismiss, tokens = tokens) {
                CloneMenuItem(stringResource(R.string.clone_save), tokens, onClick = { onAction(CloneEditorAction.SAVE) })
                if (!canvas) {
                    CloneMenuItem(stringResource(R.string.clone_save_as), tokens, onClick = { onAction(CloneEditorAction.SAVE_AS) })
                }
                CloneMenuItem(stringResource(R.string.clone_share), tokens, onClick = { onAction(CloneEditorAction.SHARE) })
                CloneMenuItem(stringResource(R.string.clone_paste), tokens, onClick = { onAction(CloneEditorAction.PASTE) })
                if (!editor.readOnly) {
                    CloneMenuItem(
                        text = stringResource(if (editor.mathSolverOn) R.string.clone_maths_turn_off else R.string.clone_maths_turn_on),
                        tokens = tokens,
                        muted = !mathReady && !editor.mathSolverOn,
                        onClick = onMathSolver,
                    )
                }
                if (!canvas) {
                    CloneMenuItem(stringResource(R.string.clone_search), tokens, onClick = { onAction(CloneEditorAction.SEARCH) })
                    CloneMenuItem(stringResource(R.string.clone_add_page), tokens, onClick = { onAction(CloneEditorAction.ADD_PAGE) })
                    CloneMenuItem(stringResource(R.string.clone_delete_page), tokens, onClick = { onAction(CloneEditorAction.DELETE_PAGE) })
                    CloneMenuItem(stringResource(R.string.clone_read_only), tokens, onClick = { onAction(CloneEditorAction.TOGGLE_READ_ONLY) })
                }
                HorizontalDivider(Modifier.padding(vertical = 4.dp), color = tokens.border)
                CloneMenuItem(stringResource(R.string.clone_fit_page), tokens, onClick = { onAction(CloneEditorAction.FIT_PAGE) })
                if (!canvas) {
                    CloneMenuItem(stringResource(R.string.clone_fit_width), tokens, onClick = { onAction(CloneEditorAction.FIT_WIDTH) })
                }
                CloneMenuItem(stringResource(R.string.clone_preview_app_name), tokens, onClick = { onAction(CloneEditorAction.INFO) })
            }
        }
    }
}

/** Hands a reused canvas View back to AndroidView when its composition node changes. */
private fun <T : android.view.View> cloneDetached(view: T): T =
    view.also { (it.parent as? android.view.ViewGroup)?.removeView(it) }
