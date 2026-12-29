package com.xnotes.clone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.xnotes.R
import com.xnotes.ui.theme.LocalPalette
import com.xnotes.ui.theme.toComposeColor

/** Visual roles for the original OpenSung Notes Material interface. */
internal data class CloneTokens(
    val home: Color,
    val chrome: Color,
    val onChrome: Color,
    val text: Color,
    val muted: Color,
    val paper: Color,
    val border: Color,
    val accent: Color,
    val onAccent: Color,
    val folderTabs: List<Color>,
)

/**
 * OpenSung Notes uses the existing Material palette and its own brand colors. Geometry remains
 * provisional until a device reference is available; these are original, unverified values.
 */
@Composable
internal fun rememberCloneTokens(): CloneTokens {
    val palette = LocalPalette.current
    return remember(palette) {
        val dark = palette.isDark
        CloneTokens(
            home = palette.desk.toComposeColor(),
            chrome = if (dark) palette.desk.toComposeColor() else palette.surface.toComposeColor(),
            onChrome = palette.text.toComposeColor(),
            text = palette.text.toComposeColor(),
            muted = palette.textDim.toComposeColor(),
            paper = palette.paper.toComposeColor(),
            border = palette.border.toComposeColor(),
            accent = palette.accent.toComposeColor(),
            // Material pairs a light dark-theme accent with a dark onPrimary; a hard-coded white
            // here made labels/icons on accent-filled buttons (New note, Create, FAB) unreadable
            // in dark themes with brighter accents.
            onAccent = palette.onAccent.toComposeColor(),
            folderTabs = listOf(
                Color(0xFF6C5CE7),
                Color(0xFF0F766E),
                Color(0xFFB45309),
                Color(0xFFBE123C),
            ),
        )
    }
}

private val symbolFamily = FontFamily(
    Font(R.font.material_symbols_rounded, weight = FontWeight.Normal),
)

/**
 * Clone screens set explicit font sizes on almost every text. Material's bodyLarge carries a
 * fixed 24sp lineHeight, which clips headings larger than ~17sp and double-spaces small labels;
 * clearing the inherited line height lets each size use the font's own proportional metrics.
 */
@Composable
internal fun CloneText(content: @Composable () -> Unit) {
    ProvideTextStyle(LocalTextStyle.current.copy(lineHeight = TextUnit.Unspecified), content = content)
}

/** A real Material Symbols glyph from the bundled, subset font. */
@Composable
internal fun CloneSymbol(
    code: Int,
    modifier: Modifier = Modifier,
    color: Color = Color.Black,
    size: Dp = 24.dp,
) {
    // Compose's sp is scaled by the system font scale while the box is a fixed dp size; using
    // dp-derived sp keeps the glyph inside its box at every accessibility font size instead of
    // growing past it and clipping.
    val glyphSize = with(LocalDensity.current) { size.toSp() }
    Text(
        text = String(Character.toChars(code)),
        modifier = modifier.size(size),
        color = color,
        fontFamily = symbolFamily,
        fontWeight = FontWeight.Normal,
        fontSize = glyphSize,
        lineHeight = glyphSize,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
    )
}

/** A compact icon button used by both preview surfaces. */
@Composable
internal fun CloneSymbolButton(
    code: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    tint: Color = Color.Black,
    selectedBackground: Color = Color.Transparent,
    size: Dp = 40.dp,
    iconSize: Dp = 22.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (selected) selectedBackground else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = description
            },
        contentAlignment = Alignment.Center,
    ) {
        CloneSymbol(
            code = code,
            color = if (enabled) tint else tint.copy(alpha = 0.38f),
            size = iconSize,
        )
    }
}

/** The clone chrome's Material menu surface: rounded, lifted and tinted from the active palette. */
@Composable
internal fun CloneMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    tokens: CloneTokens,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, tokens.border.copy(alpha = 0.55f)),
        content = content,
    )
}

@Composable
internal fun CloneMenuItem(
    text: String,
    tokens: CloneTokens,
    onClick: () -> Unit,
    enabled: Boolean = true,
    /** Draw it dimmed like a disabled entry, while still letting the tap open an install prompt. */
    muted: Boolean = false,
) {
    DropdownMenuItem(
        text = { Text(text) },
        onClick = onClick,
        enabled = enabled,
        colors = MenuDefaults.itemColors(
            textColor = if (muted) tokens.muted.copy(alpha = 0.55f) else tokens.text,
            disabledTextColor = tokens.muted.copy(alpha = 0.55f),
        ),
    )
}

/** The clone chrome's Material dialog: tonal surface, generous corners and palette text. */
@Composable
internal fun CloneDialog(
    onDismissRequest: () -> Unit,
    tokens: CloneTokens,
    title: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    text: (@Composable () -> Unit)? = null,
    dismissButton: (@Composable () -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = title,
        text = text,
        confirmButton = confirmButton,
        dismissButton = dismissButton,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = tokens.text,
        textContentColor = tokens.text.copy(alpha = 0.86f),
        tonalElevation = 2.dp,
    )
}

@Composable
internal fun CloneTextButton(
    label: String,
    tokens: CloneTokens,
    enabled: Boolean = true,
    contentColor: Color = tokens.accent,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(
            contentColor = contentColor,
            disabledContentColor = tokens.muted.copy(alpha = 0.5f),
        ),
    ) {
        Text(label)
    }
}

@Composable
internal fun cloneFieldColors(tokens: CloneTokens) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = tokens.text,
    unfocusedTextColor = tokens.text,
    focusedContainerColor = tokens.paper,
    unfocusedContainerColor = tokens.paper,
    cursorColor = tokens.accent,
    focusedBorderColor = tokens.accent,
    unfocusedBorderColor = tokens.border,
    focusedLabelColor = tokens.accent,
    unfocusedLabelColor = tokens.muted,
    focusedPlaceholderColor = tokens.muted,
    unfocusedPlaceholderColor = tokens.muted,
)
