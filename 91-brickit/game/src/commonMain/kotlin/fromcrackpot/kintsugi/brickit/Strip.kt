package fromcrackpot.kintsugi.brickit

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// The left edge on level-02's first column.
@Composable
fun BoxScope.Score(score: Int) {
    Box(
        Modifier.align(AbsoluteAlignment.TopLeft).height(STRIP_HEIGHT.dp).absolutePadding(left = 10.dp),
        AbsoluteAlignment.CenterLeft,
    ) { BasicText("Score $score", style = TextStyle(Color.White, 20.sp)) }
}

/* BUTTONS */

// Scene units: about Android's 48 dp on a landscape phone. Taller than the strip, it reaches into the arena.
private val TOUCH_SIZE = 72.dp

@Composable
fun BoxScope.MenuButton(enabled: Boolean, onClick: () -> Unit) {
    StripButton("Menu", fromRight = 0.dp, enabled, onClick) { color ->
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(3) { Spacer(Modifier.size(24.dp, 3.dp).background(color)) }
        }
    }
}

@Composable
fun BoxScope.SoundButton(muted: Boolean, onClick: () -> Unit) {
    val description = if (muted) "Turn sound on" else "Turn sound off"
    StripButton(description, fromRight = TOUCH_SIZE, enabled = true, onClick) { color ->
        Image(if (muted) SOUND_OFF else SOUND_ON, contentDescription = null, colorFilter = ColorFilter.tint(color))
    }
}

// Never focused: a click leaves the keyboard to the game, or to the lit button of the screen underneath.
@Composable
private fun BoxScope.StripButton(
    description: String,
    fromRight: Dp,
    enabled: Boolean,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()

    Box(
        Modifier.align(AbsoluteAlignment.TopRight).absoluteOffset(x = -fromRight).size(TOUCH_SIZE)
            .focusProperties { canFocus = false }
            .clickable(interactions, indication = null, enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .absolutePadding(right = 10.dp, bottom = TOUCH_SIZE - STRIP_HEIGHT.dp),
        AbsoluteAlignment.CenterRight,
    ) { icon(if (pressed) Color.Gray else Color.White) }
}

/* ICONS */

private val SOUND_ON = speaker("M15.4 5.5 A6 6 0 0 1 15.4 14.5 M18.4 1 A12 12 0 0 1 18.4 19")
private val SOUND_OFF = speaker("M15 6 L23 14 M23 6 L15 14")

private fun speaker(strokes: String): ImageVector =
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 20.dp, viewportWidth = 24f, viewportHeight = 20f)
        .addPath(addPathNodes("M0 6 H5 L12 0 V20 L5 14 H0 Z"), fill = SolidColor(Color.White))
        .addPath(addPathNodes(strokes), stroke = SolidColor(Color.White), strokeLineWidth = 3f)
        .build()
