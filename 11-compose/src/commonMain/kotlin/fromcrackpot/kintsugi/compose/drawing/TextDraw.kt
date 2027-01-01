package fromcrackpot.kintsugi.compose.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import fromcrackpot.kintsugi.compose.style.toComposeColor
import fromcrackpot.kintsugi.scenegraph.nodes.TextNode
import fromcrackpot.kintsugi.scenegraph.style.TextAlign

private val UNIT_DENSITY = Density(1f, 1f)

// Compose rounds line metrics to whole px: at the text's own size the baseline is up to half a model unit off.
private const val MEASURE_SIZE = 256f

/**
 * Draws [text] with its baseline on its point, measured at [MEASURE_SIZE] and scaled to its own size.
 * - The glyphs stay sharp: they rasterize under the whole transform, this scale and the pass's fit included.
 * - `TextMotion.Animated` lays glyphs out linearly. Android's default hints advances for the measured size.
 */
internal fun DrawScope.drawText(text: TextNode, measurer: TextMeasurer) {
    if (text.text.isEmpty() || text.size == 0.0) return
    val layout = measurer.measure(
        text = text.text,
        style = TextStyle(
            color = text.color.toComposeColor(),
            fontSize = MEASURE_SIZE.sp,
            fontFamily = FontFamily.SansSerif,
            textMotion = TextMotion.Animated,
        ),
        overflow = TextOverflow.Visible,
        softWrap = false,
        maxLines = 1,
        density = UNIT_DENSITY,
    )
    val width = layout.multiParagraph.maxIntrinsicWidth
    val left = when (text.align) {
        TextAlign.LEFT -> 0f
        TextAlign.CENTER -> width / 2f
        TextAlign.RIGHT -> width
    }
    val at = cgaToCanvas(text.at.px, text.at.py)
    withTransform({
        translate(at.x, at.y)
        scale(text.size.toFloat() / MEASURE_SIZE, pivot = Offset.Zero)
    }) {
        drawText(layout, topLeft = Offset(-left, -layout.firstBaseline))
    }
}
