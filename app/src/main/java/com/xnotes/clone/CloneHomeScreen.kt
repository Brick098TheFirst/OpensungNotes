package com.xnotes.clone

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.xnotes.R
import com.xnotes.core.util.DocumentKind
import com.xnotes.settings.ExplorerSortKey
import com.xnotes.ui.BrowseEntry
import com.xnotes.ui.Editor
import com.xnotes.ui.codeTint
import com.xnotes.ui.rememberContentThumb
import com.xnotes.ui.theme.LocalPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private data class CloneFolderLocation(val id: String, val name: String)
private data class CloneHomeData(
    val entries: List<BrowseEntry>,
    val folders: Int,
    val notes: Int,
    val folderCounts: Map<String, Int>,
    val pinnedUris: Set<String>,
)
private enum class CloneNameKind { NOTE, FOLDER, RENAME }
private data class CloneNameRequest(
    val kind: CloneNameKind,
    val entry: BrowseEntry? = null,
    val initial: String = "",
)
private enum class CloneHomeMode { FOLDERS, ALL_NOTES, FAVORITES }
private enum class CloneDestination { HOME, FOLDERS, TRASH, SETTINGS, ABOUT }

/**
 * OpenSung Notes home surface. All file operations use the existing Editor APIs.
 * Every dp/sp/radius value here is ASSUMPTION/UNVERIFIED pending device review.
 */
@Composable
internal fun CloneHomeScreen(
    editor: Editor,
    tokens: CloneTokens,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val root = editor.browseRoot
    var homeMode by remember(root) { mutableStateOf(CloneHomeMode.FOLDERS) }
    var destination by remember(root) { mutableStateOf(CloneDestination.HOME) }
    var locations by remember(root) { mutableStateOf<List<CloneFolderLocation>>(emptyList()) }
    var refreshKey by remember(root) { mutableIntStateOf(0) }
    var query by remember(root) { mutableStateOf("") }
    var searchOpen by remember(root) { mutableStateOf(false) }
    var drawerOpen by remember { mutableStateOf(false) }
    var createOpen by remember { mutableStateOf(false) }
    var overflowOpen by remember { mutableStateOf(false) }
    var nameRequest by remember { mutableStateOf<CloneNameRequest?>(null) }
    var deleteRequest by remember { mutableStateOf<BrowseEntry?>(null) }
    var menuEntry by remember { mutableStateOf<BrowseEntry?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var showInfo by remember { mutableStateOf(false) }

    val currentId = locations.lastOrNull()?.id ?: root?.let {
        runCatching { editor.browseRootDocId(it) }.getOrNull()
    }
    val data = produceState<CloneHomeData?>(
        null,
        root,
        currentId,
        refreshKey,
        destination,
        editor.treeVersion,
        query to homeMode,
    ) {
        value = withContext(Dispatchers.IO) {
            if (root == null || currentId == null) return@withContext null
            val rootId = editor.browseRootDocId(root)
            editor.loadNotePins()
            val pinnedEntries = editor.pinnedEntries(root)
            val pinnedUris = pinnedEntries.mapTo(HashSet()) { it.documentUri }
            val pinned = if (homeMode == CloneHomeMode.FAVORITES) pinnedEntries else emptyList()
            val entries = if (destination == CloneDestination.FOLDERS) {
                editor.browseChildren(root, rootId)
            } else when {
                query.isNotBlank() -> editor.searchNotes(root, rootId, query).let { found ->
                    if (homeMode == CloneHomeMode.FAVORITES) found.filter { it.documentUri in pinnedUris } else found
                }
                homeMode == CloneHomeMode.ALL_NOTES -> editor.filesUnder(root, rootId, recursive = true).files
                homeMode == CloneHomeMode.FAVORITES -> pinned
                else -> editor.browseChildren(root, currentId)
            }
            val folderCounts = entries.filter { it.isDir }.associate { folder ->
                folder.documentUri to editor.folderItemCount(root, folder)
            }
            CloneHomeData(
                entries = entries,
                folders = entries.count { it.isDir },
                notes = entries.count { !it.isDir },
                folderCounts = folderCounts,
                pinnedUris = pinnedUris,
            )
        }
    }

    fun reload() {
        editor.relistTree()
        refreshKey++
    }

    fun showHomeMode(mode: CloneHomeMode) {
        destination = CloneDestination.HOME
        homeMode = mode
        locations = emptyList()
        query = ""
        searchOpen = false
        drawerOpen = false
        reload()
    }

    fun showManageFolders() {
        destination = CloneDestination.FOLDERS
        locations = emptyList()
        query = ""
        searchOpen = false
        drawerOpen = false
        reload()
    }

    suspend fun openStored(uri: String, name: String? = null) {
        try {
            if (DocumentKind.ofName(name.orEmpty()) == DocumentKind.CANVAS ||
                (name == null && uri.endsWith(".xcanvas", ignoreCase = true))
            ) {
                editor.openCanvasAsync(uri, name)
            } else {
                editor.openAsync(uri, name)
            }
        } catch (_: Exception) {
            message = context.getString(R.string.clone_open_failed)
        }
    }

    fun openEntry(entry: BrowseEntry) {
        menuEntry = null
        if (entry.isDir) {
            val id = runCatching { editor.browseDocId(entry.documentUri) }.getOrNull() ?: return
            destination = CloneDestination.HOME
            homeMode = CloneHomeMode.FOLDERS
            locations = locations + CloneFolderLocation(id, entry.name)
            query = ""
            reload()
            return
        }
        if (!DocumentKind.isDocument(entry.name)) {
            message = context.getString(R.string.clone_open_failed)
            return
        }
        scope.launch { openStored(entry.documentUri, entry.name) }
    }

    fun requestName(kind: CloneNameKind, entry: BrowseEntry? = null) {
        createOpen = false
        overflowOpen = false
        val initial = entry?.let {
            if (it.isDir) it.name else DocumentKind.stripSuffix(it.name)
        }.orEmpty()
        nameRequest = CloneNameRequest(kind = kind, entry = entry, initial = initial)
    }

    fun submitName(raw: String) {
        val request = nameRequest ?: return
        val name = raw.trim()
        if (request.kind == CloneNameKind.FOLDER && name.isEmpty()) return
        nameRequest = null
        val rootNow = root ?: return
        val parent = currentId ?: return
        scope.launch {
            when (request.kind) {
                CloneNameKind.NOTE -> {
                    val uri = withContext(Dispatchers.IO) {
                        runCatching { editor.createBlankNoteFile(rootNow, parent, name) }.getOrNull()
                    }
                    if (uri == null) {
                        message = context.getString(R.string.clone_save_failed)
                    } else {
                        reload()
                        openStored(uri)
                    }
                }
                CloneNameKind.FOLDER -> {
                    val ok = withContext(Dispatchers.IO) {
                        runCatching { editor.createFolder(rootNow, parent, name) }.getOrDefault(false)
                    }
                    message = context.getString(if (ok) R.string.clone_folder_created else R.string.clone_save_failed)
                    reload()
                }
                CloneNameKind.RENAME -> {
                    val entry = request.entry ?: return@launch
                    val kind = DocumentKind.ofName(entry.name)
                    val renamed = if (entry.isDir || kind == null) name else {
                        DocumentKind.withSuffix(DocumentKind.stripSuffix(name), kind)
                    }
                    val ok = withContext(Dispatchers.IO) {
                        runCatching { editor.renameDocument(entry.documentUri, renamed) }.getOrDefault(false)
                    }
                    message = context.getString(if (ok) R.string.clone_saved else R.string.clone_save_failed)
                    reload()
                }
            }
        }
    }

    val pickRoot = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            editor.updateBrowseRoot(uri.toString())
            locations = emptyList()
            query = ""
            reload()
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val rootNow = root ?: return@rememberLauncherForActivityResult
        val parent = currentId ?: return@rememberLauncherForActivityResult
        scope.launch {
            var imported = 0
            withContext(Dispatchers.IO) {
                for (uri in uris) {
                    val temp = File.createTempFile("clone-pdf-", ".pdf", context.cacheDir)
                    try {
                        val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                            temp.outputStream().use { output -> input.copyTo(output) }
                        } != null
                        if (copied) {
                            val name = cloneDisplayName(context, uri)
                            val made = runCatching {
                                editor.createPdfNoteFile(
                                    rootNow,
                                    parent,
                                    DocumentKind.stripSuffix(name),
                                    temp,
                                )
                            }.getOrNull()
                            if (made != null) imported++
                        }
                    } catch (_: Exception) {
                        // Try the next picked file; the message below reports the batch result.
                    } finally {
                        temp.delete()
                    }
                }
            }
            reload()
            message = context.getString(if (imported > 0) R.string.clone_created else R.string.clone_import_failed)
        }
    }

    BackHandler {
        when {
            nameRequest != null -> nameRequest = null
            deleteRequest != null -> deleteRequest = null
            destination != CloneDestination.HOME -> destination = CloneDestination.HOME
            drawerOpen -> drawerOpen = false
            createOpen -> createOpen = false
            overflowOpen -> overflowOpen = false
            searchOpen -> { searchOpen = false; query = "" }
            homeMode != CloneHomeMode.FOLDERS -> { homeMode = CloneHomeMode.FOLDERS; reload() }
            locations.isNotEmpty() -> locations = locations.dropLast(1)
            else -> onExit()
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
            .background(tokens.home),
    ) {
        // Content keeps clear of bars and cutouts; the scrim and drawer cover the full window.
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            if (root == null) {
                CloneText {
                    CloneStorageEmpty(
                        tokens = tokens,
                        onPick = { pickRoot.launch(null) },
                        appStorage = {
                            editor.useInternalStorage()
                            locations = emptyList()
                            reload()
                        },
                    )
                }
            } else {
                when (destination) {
                    CloneDestination.HOME -> CloneHomeBody(
                        editor = editor,
                        tokens = tokens,
                        homeMode = homeMode,
                        data = data.value,
                        pinnedUris = data.value?.pinnedUris.orEmpty(),
                        locations = locations,
                        query = query,
                        searchOpen = searchOpen,
                        onQuery = { query = it },
                        onSearch = {
                            if (searchOpen) query = ""
                            searchOpen = !searchOpen
                        },
                        onMenu = { drawerOpen = true },
                        onPdf = { pdfPicker.launch(arrayOf("application/pdf")) },
                        onOverflow = { overflowOpen = true },
                        overflowOpen = overflowOpen,
                        onOverflowDismiss = { overflowOpen = false },
                        onOpenEntry = ::openEntry,
                        onRename = { requestName(CloneNameKind.RENAME, it) },
                        onDelete = { deleteRequest = it },
                        onPin = { entry ->
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    val pin = !editor.isNotePinned(entry.documentUri)
                                    editor.setNotePinned(entry.documentUri, pin) to pin
                                }
                                message = context.getString(
                                    if (!result.first) R.string.clone_save_failed
                                    else if (result.second) R.string.clone_favorite_added
                                    else R.string.clone_favorite_removed
                                )
                                reload()
                            }
                        },
                        onSort = { key, descending ->
                            editor.setView(null, editor.explorerView.copy(sortKey = key, descending = descending))
                            reload()
                        },
                        onNewNote = { requestName(CloneNameKind.NOTE) },
                        onNewFolder = { requestName(CloneNameKind.FOLDER) },
                        onImportPdf = { pdfPicker.launch(arrayOf("application/pdf")) },
                        onCreateOpen = { createOpen = it },
                        createOpen = createOpen,
                        onInfo = { showInfo = true },
                        onHome = { showHomeMode(CloneHomeMode.FOLDERS) },
                        menuEntry = menuEntry,
                        onMenuEntry = { menuEntry = it },
                    )
                    CloneDestination.FOLDERS -> CloneManageFolders(
                        tokens = tokens,
                        folders = data.value?.entries.orEmpty().filter { it.isDir },
                        counts = data.value?.folderCounts.orEmpty(),
                        onBack = { destination = CloneDestination.HOME },
                        onOpenFolder = ::openEntry,
                        onNewFolder = { requestName(CloneNameKind.FOLDER) },
                        onRename = { requestName(CloneNameKind.RENAME, it) },
                        onDelete = { deleteRequest = it },
                        onColor = { entry, color ->
                            scope.launch {
                                val tree = root ?: return@launch
                                val ok = withContext(Dispatchers.IO) {
                                    val parent = editor.browseRootDocId(tree)
                                    editor.setItemColor(tree, parent, entry.name, color)
                                }
                                message = context.getString(if (ok) R.string.clone_saved else R.string.clone_save_failed)
                                reload()
                            }
                        },
                    )
                    CloneDestination.TRASH -> Box(
                        Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
                    ) {
                        com.xnotes.ui.TrashPane(
                            editor = editor,
                            sidebarOpen = false,
                            onShowSidebar = { destination = CloneDestination.HOME },
                            onOpenPreferences = { destination = CloneDestination.SETTINGS },
                        )
                    }
                    CloneDestination.SETTINGS -> Box(
                        Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
                    ) {
                        com.xnotes.ui.PreferencesPane(
                            editor = editor,
                            compact = true,
                            sidebarOpen = false,
                            onShowSidebar = { destination = CloneDestination.HOME },
                            onBackToHome = { destination = CloneDestination.HOME },
                            onOpenAbout = { destination = CloneDestination.ABOUT },
                        )
                    }
                    CloneDestination.ABOUT -> CloneText {
                        CloneAboutPanel(tokens = tokens, onBack = { destination = CloneDestination.HOME })
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = drawerOpen,
            enter = fadeIn(animationSpec = tween(150)),
            exit = fadeOut(animationSpec = tween(150)),
            modifier = Modifier.fillMaxSize().zIndex(4f),
        ) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f))
                    .clickable(onClick = { drawerOpen = false }),
            )
        }
        AnimatedVisibility(
            visible = drawerOpen,
            // Outrank the scrim so drawer rows receive touches as well as drawing above it.
            modifier = Modifier.zIndex(5f),
            enter = slideInHorizontally(animationSpec = tween(150), initialOffsetX = { -it }),
            exit = slideOutHorizontally(animationSpec = tween(150), targetOffsetX = { -it }),
        ) {
            CloneHomeDrawer(
                tokens = tokens,
                destination = destination,
                homeMode = homeMode,
                onHome = { showHomeMode(CloneHomeMode.FOLDERS) },
                onAllNotes = { showHomeMode(CloneHomeMode.ALL_NOTES) },
                onFavorites = { showHomeMode(CloneHomeMode.FAVORITES) },
                onManageFolders = { showManageFolders() },
                onTrash = { drawerOpen = false; destination = CloneDestination.TRASH },
                onSettings = { drawerOpen = false; destination = CloneDestination.SETTINGS },
                onAbout = { drawerOpen = false; destination = CloneDestination.ABOUT },
            )
        }

        message?.let { text ->
            Surface(
                // Leave room for the FAB on narrow screens so the toast never runs under it.
                modifier = Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 80.dp, top = 16.dp, bottom = 16.dp).zIndex(5f),
                color = tokens.chrome,
                shape = RoundedCornerShape(12.dp),
                tonalElevation = 2.dp,
                shadowElevation = 4.dp,
            ) {
                Text(text, color = tokens.onChrome, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
            }
        }
    }

    nameRequest?.let { request ->
        var value by remember(request) { mutableStateOf(request.initial) }
        CloneDialog(
            onDismissRequest = { nameRequest = null },
            tokens = tokens,
            title = {
                Text(
                    when (request.kind) {
                        CloneNameKind.NOTE -> stringResource(R.string.clone_new_note)
                        CloneNameKind.FOLDER -> stringResource(R.string.clone_new_folder)
                        CloneNameKind.RENAME -> stringResource(R.string.clone_rename)
                    },
                )
            },
            text = {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.clone_name)) },
                    colors = cloneFieldColors(tokens),
                )
            },
            confirmButton = {
                CloneTextButton(
                    label = stringResource(R.string.clone_save),
                    tokens = tokens,
                    enabled = value.isNotBlank() || request.kind == CloneNameKind.NOTE,
                    onClick = { submitName(value) },
                )
            },
            dismissButton = {
                CloneTextButton(
                    label = stringResource(R.string.clone_cancel),
                    tokens = tokens,
                    contentColor = tokens.muted,
                    onClick = { nameRequest = null },
                )
            },
        )
    }

    deleteRequest?.let { entry ->
        CloneDialog(
            onDismissRequest = { deleteRequest = null },
            tokens = tokens,
            title = { Text(stringResource(R.string.clone_delete_confirm)) },
            text = { Text(entry.name) },
            confirmButton = {
                CloneTextButton(
                    label = stringResource(R.string.clone_delete),
                    tokens = tokens,
                    contentColor = tokens.accent,
                    onClick = {
                        val target = entry
                        deleteRequest = null
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                runCatching { editor.deleteDocument(target.documentUri) }.getOrDefault(false)
                            }
                            if (ok) {
                                val id = runCatching { editor.browseDocId(target.documentUri) }.getOrNull()
                                if (locations.lastOrNull()?.id == id) locations = locations.dropLast(1)
                                message = context.getString(R.string.clone_deleted)
                                reload()
                            } else {
                                message = context.getString(R.string.clone_save_failed)
                            }
                        }
                    },
                )
            },
            dismissButton = {
                CloneTextButton(
                    label = stringResource(R.string.clone_cancel),
                    tokens = tokens,
                    contentColor = tokens.muted,
                    onClick = { deleteRequest = null },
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
}

/** The folder/grid body, kept separate from dialog and drawer state. */
@Composable
private fun CloneHomeBody(
    editor: Editor,
    tokens: CloneTokens,
    homeMode: CloneHomeMode,
    data: CloneHomeData?,
    pinnedUris: Set<String>,
    locations: List<CloneFolderLocation>,
    query: String,
    searchOpen: Boolean,
    onQuery: (String) -> Unit,
    onSearch: () -> Unit,
    onMenu: () -> Unit,
    onPdf: () -> Unit,
    onOverflow: () -> Unit,
    overflowOpen: Boolean,
    onOverflowDismiss: () -> Unit,
    onOpenEntry: (BrowseEntry) -> Unit,
    onRename: (BrowseEntry) -> Unit,
    onDelete: (BrowseEntry) -> Unit,
    onPin: (BrowseEntry) -> Unit,
    onSort: (ExplorerSortKey, Boolean) -> Unit,
    onNewNote: () -> Unit,
    onNewFolder: () -> Unit,
    onImportPdf: () -> Unit,
    onCreateOpen: (Boolean) -> Unit,
    createOpen: Boolean,
    onInfo: () -> Unit,
    onHome: () -> Unit,
    menuEntry: BrowseEntry?,
    onMenuEntry: (BrowseEntry?) -> Unit,
) {
    val searching = searchOpen || query.isNotBlank()
    val heading = when {
        searching -> stringResource(R.string.clone_search_results)
        homeMode == CloneHomeMode.ALL_NOTES -> stringResource(R.string.clone_all_notes)
        homeMode == CloneHomeMode.FAVORITES -> stringResource(R.string.clone_favorites)
        locations.isEmpty() -> stringResource(R.string.clone_folders)
        else -> locations.last().name
    }
    val folders = data?.entries.orEmpty().filter { it.isDir }
    val notes = data?.entries.orEmpty().filter { !it.isDir }
    val palette = LocalPalette.current
    Box(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val columns = cloneGridColumns(maxWidth.value.toInt())
            // The header scrolls with the grid: on a landscape phone the fixed header used to
            // consume the whole pane and leave the notes grid with zero height.
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    CloneText {
                        Column(Modifier.fillMaxWidth()) {
                            Spacer(Modifier.height(if (LocalConfiguration.current.screenHeightDp < 700) 12.dp else 28.dp))
                            Text(
                                heading,
                                modifier = Modifier.fillMaxWidth(),
                                color = tokens.text,
                                fontSize = if (LocalConfiguration.current.screenHeightDp < 700) 28.sp else 32.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Start,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(6.dp))
                            if (data != null) {
                                Text(
                                    stringResource(R.string.clone_folder_count, data.folders, data.notes),
                                    modifier = Modifier.fillMaxWidth(),
                                    color = tokens.muted,
                                    fontSize = 15.sp,
                                    textAlign = TextAlign.Start,
                                )
                            } else {
                                Spacer(Modifier.height(18.dp))
                            }
                            Spacer(Modifier.height(14.dp))
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                CloneSymbolButton(CloneSymbols.MENU, stringResource(R.string.clone_folders), onMenu, tint = tokens.text)
                                Spacer(Modifier.weight(1f))
                                CloneSymbolButton(CloneSymbols.PICTURE_AS_PDF, stringResource(R.string.clone_import_pdf), onPdf, tint = tokens.text)
                                CloneSymbolButton(CloneSymbols.SEARCH, stringResource(R.string.clone_search), onSearch, tint = tokens.text, selected = searchOpen, selectedBackground = tokens.paper)
                                Box {
                                    CloneSymbolButton(CloneSymbols.MORE_VERT, stringResource(R.string.clone_more), onOverflow, tint = tokens.text)
                                    CloneMenu(expanded = overflowOpen, onDismissRequest = onOverflowDismiss, tokens = tokens) {
                                        CloneMenuItem(stringResource(R.string.clone_new_note), tokens, onClick = onNewNote)
                                        CloneMenuItem(stringResource(R.string.clone_new_folder), tokens, onClick = onNewFolder)
                                        CloneMenuItem(stringResource(R.string.clone_import_pdf), tokens, onClick = onImportPdf)
                                        HorizontalDivider(Modifier.padding(vertical = 4.dp), color = tokens.border)
                                        CloneMenuItem(stringResource(R.string.clone_preview_app_name), tokens, onClick = onInfo)
                                    }
                                }
                            }
                            if (searchOpen) {
                                OutlinedTextField(
                                    value = query,
                                    onValueChange = onQuery,
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                    singleLine = true,
                                    placeholder = { Text(stringResource(R.string.clone_search_hint)) },
                                    leadingIcon = { CloneSymbol(CloneSymbols.SEARCH, color = tokens.muted, size = 20.dp) },
                                    trailingIcon = {
                                        CloneSymbolButton(CloneSymbols.CLOSE, stringResource(R.string.clone_close), onSearch, tint = tokens.muted, size = 36.dp, iconSize = 18.dp)
                                    },
                                    colors = cloneFieldColors(tokens),
                                )
                            }
                            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                CloneSymbol(CloneSymbols.FOLDER_OPEN, color = tokens.muted, size = 25.dp)
                                CloneSymbol(CloneSymbols.CHEVRON_RIGHT, color = tokens.muted, size = 18.dp)
                                Text(
                                    when {
                                        homeMode == CloneHomeMode.ALL_NOTES -> stringResource(R.string.clone_all_notes)
                                        homeMode == CloneHomeMode.FAVORITES -> stringResource(R.string.clone_favorites)
                                        locations.isEmpty() -> stringResource(R.string.clone_folders)
                                        else -> locations.last().name
                                    },
                                    color = tokens.text,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onHome)
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                )
                            }
                            if (folders.isNotEmpty() && !searching) {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    contentPadding = PaddingValues(horizontal = 2.dp),
                                ) {
                                    items(folders, key = { it.documentUri }) { folder ->
                                        Box {
                                            CloneFolderCard(
                                                folder = folder,
                                                count = data?.folderCounts?.get(folder.documentUri) ?: 0,
                                                color = folder.color?.let { codeTint(it, palette) }
                                                    ?: tokens.folderTabs[folders.indexOf(folder) % tokens.folderTabs.size],
                                                tokens = tokens,
                                                onClick = { onOpenEntry(folder) },
                                                onLongClick = { onMenuEntry(folder) },
                                            )
                                            CloneEntryMenu(
                                                entry = folder,
                                                expanded = menuEntry == folder,
                                                tokens = tokens,
                                                onDismiss = { onMenuEntry(null) },
                                                onRename = { onRename(folder) },
                                                onDelete = { onDelete(folder) },
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val sortKey = editor.explorerView.sortKey
                                CloneSymbol(CloneSymbols.SORT, color = tokens.muted, size = 20.dp)
                                Text(
                                    when (sortKey) {
                                        ExplorerSortKey.NAME -> stringResource(R.string.clone_sort_title)
                                        ExplorerSortKey.MODIFIED -> stringResource(R.string.clone_sort_modified)
                                        ExplorerSortKey.CREATED -> stringResource(R.string.clone_sort_created)
                                        ExplorerSortKey.SIZE -> stringResource(R.string.clone_sort_size)
                                    },
                                    color = tokens.muted,
                                    fontSize = 15.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val next = cloneNextSortKey(sortKey)
                                            onSort(next, editor.explorerView.descending)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                                HorizontalDivider(Modifier.width(1.dp).height(20.dp), color = tokens.border)
                                CloneSymbolButton(
                                    if (editor.explorerView.descending) CloneSymbols.ARROW_DOWNWARD else CloneSymbols.ARROW_UPWARD,
                                    stringResource(if (editor.explorerView.descending) R.string.clone_descending else R.string.clone_ascending),
                                    { onSort(sortKey, !editor.explorerView.descending) },
                                    tint = tokens.muted,
                                    size = 36.dp,
                                    iconSize = 20.dp,
                                )
                            }
                        }
                    }
                }
                when {
                    data == null -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = tokens.accent)
                        }
                    }
                    notes.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) {
                        CloneText { CloneEmptyNotes(tokens, searching, homeMode) }
                    }
                    else -> items(notes, key = { it.documentUri }) { note ->
                        CloneText {
                            Box {
                                CloneNoteCard(
                                    editor = editor,
                                    entry = note,
                                    tokens = tokens,
                                    onClick = { onOpenEntry(note) },
                                    onLongClick = { onMenuEntry(note) },
                                )
                                CloneEntryMenu(
                                    entry = note,
                                    expanded = menuEntry == note,
                                    tokens = tokens,
                                    onDismiss = { onMenuEntry(null) },
                                    onRename = { onRename(note) },
                                    onDelete = { onDelete(note) },
                                    pinned = note.documentUri in pinnedUris,
                                    onPin = { onPin(note) },
                                )
                            }
                        }
                    }
                }
            }
        }
        Box(Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
            FloatingActionButton(
                onClick = { onCreateOpen(!createOpen) },
                containerColor = tokens.accent,
                contentColor = tokens.onAccent,
            ) {
                CloneSymbol(CloneSymbols.EDIT, color = tokens.onAccent, size = 26.dp)
            }
            CloneMenu(expanded = createOpen, onDismissRequest = { onCreateOpen(false) }, tokens = tokens) {
                CloneMenuItem(stringResource(R.string.clone_new_note), tokens, onClick = onNewNote)
                CloneMenuItem(stringResource(R.string.clone_new_folder), tokens, onClick = onNewFolder)
                CloneMenuItem(stringResource(R.string.clone_import_pdf), tokens, onClick = onImportPdf)
            }
        }
    }
}

@Composable
private fun CloneStorageEmpty(tokens: CloneTokens, onPick: () -> Unit, appStorage: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CloneSymbol(CloneSymbols.FOLDER_OPEN, color = tokens.muted, size = 56.dp)
        Spacer(Modifier.height(20.dp))
        Text(stringResource(R.string.clone_choose_folder), color = tokens.text, fontSize = 24.sp)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.clone_no_notes_hint), color = tokens.muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        TextButton(onClick = onPick) { Text(stringResource(R.string.clone_choose_folder)) }
        TextButton(onClick = appStorage) { Text(stringResource(R.string.clone_use_app_storage)) }
    }
}

@Composable
private fun CloneEmptyNotes(tokens: CloneTokens, searching: Boolean, homeMode: CloneHomeMode) {
    Column(
        Modifier.fillMaxWidth().heightIn(min = 220.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CloneSymbol(if (searching) CloneSymbols.SEARCH else CloneSymbols.NOTE_ADD, color = tokens.muted, size = 42.dp)
        Spacer(Modifier.height(12.dp))
        Text(
            when {
                searching -> stringResource(R.string.clone_no_search_results)
                homeMode == CloneHomeMode.FAVORITES -> stringResource(R.string.clone_no_favorites)
                else -> stringResource(R.string.clone_no_notes)
            },
            color = tokens.text,
            fontSize = 18.sp,
        )
    }
}

@Composable
private fun CloneFolderCard(
    folder: BrowseEntry,
    count: Int,
    color: Color,
    tokens: CloneTokens,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .width(132.dp)
            .height(94.dp)
            .shadow(2.dp, shape)
            .clip(shape)
            .background(tokens.paper)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        // The colour tab sits flush against the card's top/end corner, like a folder tab.
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .width(48.dp)
                .height(8.dp)
                .clip(RoundedCornerShape(bottomStart = 8.dp))
                .background(color),
        )
        Box(Modifier.fillMaxSize().padding(12.dp)) {
            Text("$count", color = tokens.muted, fontSize = 13.sp, modifier = Modifier.align(Alignment.TopStart))
            Text(
                DocumentKind.stripSuffix(folder.name),
                color = tokens.text,
                fontSize = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomStart),
            )
        }
    }
}

@Composable
private fun CloneNoteCard(
    editor: Editor,
    entry: BrowseEntry,
    tokens: CloneTokens,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val thumbnail = rememberContentThumb(editor, entry)
    Column(Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                // Page-like 3:4 portrait thumbnail, so cards keep the same proportions in every
                // grid density instead of turning square on phones and landscape on tablets.
                .aspectRatio(0.75f)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.paper)
                .border(1.dp, tokens.border.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (thumbnail != null) {
                androidx.compose.foundation.Image(
                    bitmap = thumbnail,
                    contentDescription = entry.name,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CloneSymbol(CloneSymbols.DESCRIPTION, color = tokens.muted, size = 34.dp)
            }
        }
        Text(
            DocumentKind.stripSuffix(entry.name),
            color = tokens.text,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun CloneEntryMenu(
    entry: BrowseEntry,
    expanded: Boolean,
    tokens: CloneTokens,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    pinned: Boolean = false,
    onPin: (() -> Unit)? = null,
) {
    CloneMenu(expanded = expanded, onDismissRequest = onDismiss, tokens = tokens) {
        CloneMenuItem(stringResource(R.string.clone_rename), tokens, onClick = onRename)
        CloneMenuItem(stringResource(R.string.clone_delete), tokens, onClick = onDelete)
        onPin?.let { pin ->
            CloneMenuItem(
                text = stringResource(if (pinned) R.string.clone_unpin_favorite else R.string.clone_pin_favorite),
                tokens = tokens,
                onClick = {
                    onDismiss()
                    pin()
                },
            )
        }
    }
}

@Composable
private fun CloneHomeDrawer(
    tokens: CloneTokens,
    destination: CloneDestination,
    homeMode: CloneHomeMode,
    onHome: () -> Unit,
    onAllNotes: () -> Unit,
    onFavorites: () -> Unit,
    onManageFolders: () -> Unit,
    onTrash: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
) {
    val home = destination == CloneDestination.HOME
    Surface(
        Modifier.widthIn(max = 280.dp).fillMaxWidth(0.85f).fillMaxHeight().zIndex(5f),
        color = tokens.home,
        tonalElevation = 2.dp,
        shadowElevation = 8.dp,
    ) {
        CloneText {
        Column(
            Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(stringResource(R.string.clone_preview_app_name), color = tokens.text, fontSize = 24.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(20.dp))
            CloneDrawerRow(
                CloneSymbols.DESCRIPTION,
                stringResource(R.string.clone_all_notes),
                tokens,
                onAllNotes,
                selected = home && homeMode == CloneHomeMode.ALL_NOTES,
            )
            CloneDrawerRow(
                CloneSymbols.DELETE,
                stringResource(R.string.clone_recycle_bin),
                tokens,
                onTrash,
                selected = destination == CloneDestination.TRASH,
            )
            Spacer(Modifier.height(20.dp))
            CloneDrawerRow(
                CloneSymbols.FOLDER,
                stringResource(R.string.clone_folders),
                tokens,
                onHome,
                selected = home && homeMode == CloneHomeMode.FOLDERS,
            )
            CloneDrawerRow(
                CloneSymbols.FOLDER_OPEN,
                stringResource(R.string.clone_manage_folders),
                tokens,
                onManageFolders,
                selected = destination == CloneDestination.FOLDERS,
            )
            CloneDrawerRow(
                CloneSymbols.STAR,
                stringResource(R.string.clone_favorites),
                tokens,
                onFavorites,
                selected = home && homeMode == CloneHomeMode.FAVORITES,
            )
            CloneDrawerRow(
                CloneSymbols.SETTINGS,
                stringResource(R.string.clone_settings),
                tokens,
                onSettings,
                selected = destination == CloneDestination.SETTINGS,
            )
            CloneDrawerRow(
                CloneSymbols.DESCRIPTION,
                stringResource(R.string.clone_about),
                tokens,
                onAbout,
                selected = destination == CloneDestination.ABOUT,
            )
            HorizontalDivider(Modifier.padding(vertical = 16.dp), color = tokens.border)
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.clone_preview_badge), color = tokens.muted, fontSize = 11.sp)
        }
        }
    }
}

@Composable
private fun CloneDrawerRow(
    code: Int,
    label: String,
    tokens: CloneTokens,
    onClick: () -> Unit,
    selected: Boolean = false,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) tokens.accent.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CloneSymbol(code, color = if (selected) tokens.accent else tokens.muted, size = 22.dp)
        Text(
            label,
            color = if (selected) tokens.accent else tokens.text,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 14.dp),
        )
    }
}

@Composable
private fun CloneAboutPanel(tokens: CloneTokens, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(tokens.home)) {
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CloneSymbolButton(
                CloneSymbols.ARROW_BACK,
                stringResource(R.string.clone_back),
                onBack,
                tint = tokens.text,
            )
            Text(
                stringResource(R.string.clone_about),
                color = tokens.text,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)) {
            com.xnotes.ui.AboutPane()
        }
    }
}

internal fun cloneDisplayName(context: android.content.Context, uri: Uri): String = runCatching {
    context.contentResolver.query(
        uri,
        arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
        null,
        null,
        null,
    )?.use { cursor ->
        if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getString(0) else null
    }
}.getOrNull() ?: uri.lastPathSegment ?: "document.pdf"
