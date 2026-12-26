package com.xnotes.clone

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xnotes.R
import com.xnotes.ui.theme.LocalPalette
import com.xnotes.ui.theme.toComposeColor

/** Provisional visual roles for the Samsung-inspired preview, not a claim of design parity. */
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
 * The existing Material palette supplies the surfaces and text roles. The coral accent and folder
 * tabs are raster samples from the candidate screenshots and remain ASSUMPTION/UNVERIFIED until a
 * device and version are established. The dark editor chrome is likewise a provisional candidate
 * sample, not a verified Samsung token.
 */
@Composable
internal fun rememberCloneTokens(): CloneTokens {
    val palette = LocalPalette.current
    return remember(palette) {
        val dark = palette.isDark
        CloneTokens(
            home = palette.desk.toComposeColor(),
            chrome = if (dark) Color(0xFF252525) else palette.surface.toComposeColor(),
            onChrome = if (dark) Color(0xFFF5F5F5) else palette.text.toComposeColor(),
            text = palette.text.toComposeColor(),
            muted = palette.textDim.toComposeColor(),
            paper = palette.paper.toComposeColor(),
            border = palette.border.toComposeColor(),
            accent = Color(0xFFF46A4E), // ASSUMPTION: candidate raster sample, not an approved token.
            onAccent = Color(0xFFFFFFFF),
            folderTabs = listOf(
                Color(0xFFFCBE06), // ASSUMPTION: candidate folder-tab samples.
                Color(0xFFA4BDFD),
                Color(0xFFB8B8B8),
                Color(0xFFFB7E7E),
            ),
        )
    }
}

private val symbolFamily = FontFamily(
    Font(R.font.material_symbols_rounded, weight = FontWeight.Normal),
)

/** A real Material Symbols glyph from the bundled, subset font. */
@Composable
internal fun CloneSymbol(
    code: Int,
    modifier: Modifier = Modifier,
    color: Color = Color.Black,
    size: Dp = 24.dp,
) {
    Text(
        text = String(Character.toChars(code)),
        modifier = modifier.size(size),
        color = color,
        fontFamily = symbolFamily,
        fontWeight = FontWeight.Normal,
        fontSize = size.value.sp,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        includeFontPadding = false,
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
