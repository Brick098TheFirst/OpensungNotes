package com.xnotes.clone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xnotes.R
import com.xnotes.core.model.Rgba
import com.xnotes.ui.BrowseEntry
import com.xnotes.ui.ColorDot
import com.xnotes.ui.PageColorGridPopup
import com.xnotes.ui.codeTint
import com.xnotes.ui.theme.LocalPalette
import com.xnotes.ui.theme.toComposeColor

/** Folder management for the clone home drawer. All persistence goes through the editor APIs. */
@Composable
internal fun CloneManageFolders(
    tokens: CloneTokens,
    folders: List<BrowseEntry>,
    counts: Map<String, Int>,
    onBack: () -> Unit,
    onOpenFolder: (BrowseEntry) -> Unit,
    onNewFolder: () -> Unit,
    onRename: (BrowseEntry) -> Unit,
    onDelete: (BrowseEntry) -> Unit,
    onColor: (BrowseEntry, Rgba?) -> Unit,
) {
    var colourFolder by remember { mutableStateOf<BrowseEntry?>(null) }
    CloneText {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(
            Modifier.fillMaxWidth().height(64.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CloneSymbolButton(
                CloneSymbols.ARROW_BACK,
                stringResource(R.string.clone_back),
                onBack,
                tint = tokens.text,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.clone_manage_folders),
                color = tokens.text,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 4.dp),
            )
            TextButton(onClick = onNewFolder, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text(stringResource(R.string.clone_new_folder), color = tokens.accent)
            }
        }
        if (folders.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(bottom = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CloneSymbol(CloneSymbols.FOLDER, color = tokens.muted, size = 42.dp)
                Text(
                    stringResource(R.string.clone_no_folders),
                    color = tokens.muted,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        } else {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
            ) {
                items(folders, key = { it.documentUri }) { folder ->
                    val palette = LocalPalette.current
                    val selectedColor = folder.color?.toComposeColor()
                    Surface(
                        Modifier.fillMaxWidth(),
                        color = tokens.paper,
                        shape = RoundedCornerShape(12.dp),
                        tonalElevation = 1.dp,
                        border = BorderStroke(1.dp, tokens.border.copy(alpha = 0.45f)),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CloneSymbol(
                                    CloneSymbols.FOLDER,
                                    color = folder.color?.let { codeTint(it, palette) } ?: tokens.muted,
                                    size = 26.dp,
                                )
                                Text(
                                    folder.name,
                                    color = tokens.text,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onOpenFolder(folder) }
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                                Text(
                                    counts[folder.documentUri]?.toString().orEmpty(),
                                    color = tokens.muted,
                                    fontSize = 13.sp,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                tokens.folderTabs.forEach { color ->
                                    ColorDot(
                                        color = color,
                                        selected = selectedColor == color,
                                        onClick = { onColor(folder, Rgba.fromArgb(color.toArgb())) },
                                    )
                                }
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Box {
                                    TextButton(onClick = { colourFolder = folder }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                                        Text(stringResource(R.string.colour_code), color = tokens.accent)
                                    }
                                    if (colourFolder?.documentUri == folder.documentUri) {
                                        PageColorGridPopup(
                                            initial = folder.color,
                                            onDismiss = { colourFolder = null },
                                            onPick = { color ->
                                                onColor(folder, color)
                                                colourFolder = null
                                            },
                                        )
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                TextButton(onClick = { onColor(folder, null) }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                                    Text(stringResource(R.string.none), color = tokens.muted)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { onRename(folder) }) {
                                    Text(stringResource(R.string.clone_rename), color = tokens.text)
                                }
                                TextButton(onClick = { onDelete(folder) }) {
                                    Text(stringResource(R.string.clone_delete), color = tokens.text)
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
    }
}
