package fromcrackpot.kintsugi.brickit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/* LOOK */

internal val SHADOW = Color.Black.copy(alpha = 0.6f)
internal val GOLD = Color(0xFFFFD700)
private val PANEL = Color(0xFF2E3440)
private val VIOLET = Color(0xFF7C3AED)
private val VIOLET_HOVERED = Color(0xFF8B5CF6)
private val VIOLET_PRESSED = Color(0xFF6D28D9)
private const val FADE_MILLIS = 200

// One shade under every screen: going from one screen to the next never flashes the level.
@Composable
fun BoxScope.Shade(fadeIn: Boolean, screen: @Composable () -> Unit) {
    val shown = remember { Animatable(if (fadeIn) 0f else 1f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(FADE_MILLIS)) }

    Box(
        Modifier.matchParentSize().graphicsLayer { alpha = shown.value }.background(SHADOW)
            .padding(top = STRIP_HEIGHT.dp),
        Alignment.Center,
    ) { screen() }
}

@Composable
fun Bill(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.size(380.dp, 300.dp).background(PANEL).border(3.dp, GOLD).padding(vertical = 26.dp),
        Arrangement.SpaceBetween,
        Alignment.CenterHorizontally,
        content,
    )
}

class Choice(val text: String, val onClick: () -> Unit)

// One button is lit at a time: the first, then the one the mouse moves onto or Up and Down reach.
@Composable
fun Choices(vararg choices: Choice) {
    var lit by remember { mutableIntStateOf(0) }
    val focus = remember { List(choices.size) { FocusRequester() } }
    LaunchedEffect(Unit) { focus[0].requestFocus() }

    Column(
        Modifier.onKeyEvent {
            val next = when (it.key) {
                Key.DirectionUp -> lit - 1
                Key.DirectionDown -> lit + 1
                else -> return@onKeyEvent false
            }
            if (it.type == KeyEventType.KeyDown) focus.getOrNull(next)?.requestFocus()
            true
        },
        Arrangement.spacedBy(16.dp),
    ) {
        choices.forEachIndexed { i, choice ->
            Button(choice, lit == i, focus[i], onLit = { lit = i })
        }
    }
}

@Composable
private fun Button(choice: Choice, lit: Boolean, focus: FocusRequester, onLit: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val pressed by interactions.collectIsPressedAsState()
    val fill = if (pressed) VIOLET_PRESSED else if (!lit) PANEL else if (hovered) VIOLET_HOVERED else VIOLET

    Box(
        Modifier.size(240.dp, 72.dp).background(fill).border(3.dp, if (fill == PANEL) VIOLET else fill)
            .focusRequester(focus).onFocusChanged { if (it.isFocused) onLit() }
            .pointerInput(focus) {
                awaitPointerEventScope {
                    // A mouse at rest where the button appears doesn't light it.
                    // positionChanged() is always false for a mouse with no button down.
                    var last: Offset? = null
                    while (true) {
                        val event = awaitPointerEvent()
                        val at = event.changes.first().position
                        if (event.type == PointerEventType.Move && last != null && at != last) focus.requestFocus()
                        last = at
                    }
                }
            }
            .clickable(interactions, indication = null, role = Role.Button, onClick = choice.onClick),
        Alignment.Center,
    ) {
        BasicText(choice.text, style = TextStyle(Color.White, 28.sp, FontWeight.Bold))
    }
}
