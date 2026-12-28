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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.FileProvider
import com.xnotes.R
import com.xnotes.settings.ToolbarPosition
import com.xnotes.ui.Editor
import com.xnotes.ui.InfiniteToolbar
import com.xnotes.ui.LocalToolbarLook
import com.xnotes.ui.TextEditorOverlay
import com.xnotes.ui.Toolbar
import com.xnotes.ui.SearchTab
import com.xnotes.ui.insertImagePage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class CloneEditorAction {
    SAVE, SAVE_AS, SHARE, PASTE, SEARCH, ADD_PAGE, DELETE_PAGE, TOGGLE_READ_ONLY,
    FIT_PAGE, FIT_WIDTH, INFO, MATH_SOLVER,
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
    var mathOpen by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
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
            CloneEditorAction.MATH_SOLVER -> mathOpen = true
        }
    }

    BackHandler {
        when {
            editor.styleApplyArmed || editor.infiniteOrNull?.styleApplyArmed == true -> editor.cancelStyleApply()
            overflowOpen -> overflowOpen = false
            pagesOpen -> pagesOpen = false
            searchOpen -> searchOpen = false
            showInfo -> showInfo = false
            mathOpen -> mathOpen = false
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
                if (!searchOpen) {
                    com.xnotes.ui.LaserPointerOverlay()
                }
            }
        }

        message?.let { text ->
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp).zIndex(5f),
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

    if (mathOpen) {
        MathSolverSheet(
            onDismiss = { mathOpen = false },
            onSubmit = { equation ->
                val outcome = com.xnotes.clone.MathSolver.solve(equation)
                when (outcome) {
                    is MathSolver.Outcome.Solved -> {
                        val placed = editor.insertMathSolverAnswer(outcome.result)
                        if (placed) {
                            mathOpen = false
                            message = context.getString(R.string.clone_maths_solved, outcome.result.answer)
                        } else {
                            message = context.getString(R.string.clone_maths_no_page)
                        }
                    }
                    is MathSolver.Outcome.Failed -> message = outcome.reason
                }
            },
        )
    }
}

/**
 * Type an equation, press Solve, and [CloneEditorScreen] writes the answer as blue ink on the page.
 * The sheet is deliberately the only entry point: the solver is pure local arithmetic/algebra and
 * never claims to be Samsung's Galaxy AI Math solver.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MathSolverSheet(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var equation by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.clone_maths_solver),
                fontWeight = FontWeight.SemiBold,
                style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
            )
            Text(
                stringResource(R.string.clone_maths_hint),
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
            )
            OutlinedTextField(
                value = equation,
                onValueChange = { equation = it },
                singleLine = true,
                label = { Text(stringResource(R.string.clone_maths_equation)) },
                placeholder = { Text("e.g. 12 + 7 = or 2x + 5 = 15") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.clone_cancel)) }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onSubmit(equation) },
                    enabled = equation.isNotBlank(),
                ) { Text(stringResource(R.string.clone_maths_solve)) }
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
                DropdownMenuItem(text = { Text(stringResource(R.string.clone_maths_solver)) }, onClick = { onAction(CloneEditorAction.MATH_SOLVER) })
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
                DropdownMenuItem(text = { Text(stringResource(R.string.clone_preview_app_name)) }, onClick = { onAction(CloneEditorAction.INFO) })
            }
        }
    }
}

/** Hands a reused canvas View back to AndroidView when its composition node changes. */
private fun <T : android.view.View> cloneDetached(view: T): T =
    view.also { (it.parent as? android.view.ViewGroup)?.removeView(it) }
