package com.xnotes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.xnotes.R
import com.xnotes.ui.theme.LocalPalette
import com.xnotes.ui.theme.toComposeColor

/** The transient laser-pointer mode. It is deliberately not a document [com.xnotes.core.tools.Tool]: pointing never creates ink. */
object LaserPointer {
    var enabled by mutableStateOf(false)
        private set

    /** The current pointer in window pixels, and the pane that owns the active gesture. */
    internal var point by mutableStateOf<Offset?>(null)
        private set
    internal var owner by mutableStateOf<Any?>(null)
        private set

    fun toggle() {
        if (enabled) {
            disable()
            return
        }
        // The two transient tools must not compete for the same gesture.
        Eyedropper.end()
        point = null
        owner = null
        enabled = true
    }

    fun disable() {
        enabled = false
        point = null
        owner = null
    }

    internal fun begin(gestureOwner: Any, at: Offset) {
        if (!enabled) return
        owner = gestureOwner
        point = at
    }

    internal fun move(gestureOwner: Any, at: Offset) {
        if (enabled && owner === gestureOwner) point = at
    }

    internal fun end(gestureOwner: Any) {
        if (owner === gestureOwner) {
            point = null
            owner = null
        }
    }
}

/**
 * A red dot over the classic note or canvas. The pointer input lives in the content area, not at
 * activity level, so the toolbar and its menus still receive their own touches while this is armed.
 * All pointers in the gesture are consumed; in particular, a second finger cannot start a canvas
 * pan or zoom underneath the laser.
 */
@Composable
fun LaserPointerOverlay(showHint: Boolean = true) {
    if (!LaserPointer.enabled) return
    val owner = remember { Any() }
    val where = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val origin = remember { arrayOf(Offset.Zero) }
    val density = LocalDensity.current
    val palette = LocalPalette.current
    val at = LaserPointer.point
    val pointing = LaserPointer.owner === owner && at != null

    fun window(at: Offset): Offset = where[0]?.takeIf { it.isAttached }?.localToWindow(at) ?: at

    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned {
                where[0] = it
                origin[0] = it.positionInWindow()
            }
            .pointerInput(LaserPointer.enabled) {
                if (!LaserPointer.enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val id = down.id
                    LaserPointer.begin(owner, window(down.position))
                    down.consume()
                    var tracking = true
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            event.changes.forEach { it.consume() }
                            val change = event.changes.firstOrNull { it.id == id }
                            if (tracking && change != null) {
                                LaserPointer.move(owner, window(change.position))
                                if (!change.pressed) {
                                    tracking = false
                                    LaserPointer.end(owner)
                                }
                            }
                            // Keep consuming a second finger until every pointer has lifted.
                            if (event.changes.none { it.pressed }) break
                        }
                    } finally {
                        LaserPointer.end(owner)
                    }
                }
            },
    ) {
        if (pointing) {
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val center = at!! - origin[0]
                        val red = Color(0xFFFF3B30)
                        drawCircle(red.copy(alpha = 0.20f), with(density) { 18.dp.toPx() }, center)
                        drawCircle(red, with(density) { 6.dp.toPx() }, center)
                        drawCircle(Color.White.copy(alpha = 0.90f), with(density) { 1.5.dp.toPx() }, center)
                    },
            )
        } else if (showHint && LaserPointer.owner == null) {
            // A small hint is shown only in the focused pane, not once in every split pane.
            Text(
                stringResource(R.string.laser_pointer_hint),
                color = palette.text.toComposeColor(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 72.dp)
                    .background(palette.menuBg.toComposeColor(), MaterialTheme.shapes.large)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}
