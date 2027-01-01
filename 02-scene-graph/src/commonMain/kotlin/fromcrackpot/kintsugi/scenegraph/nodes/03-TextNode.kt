package fromcrackpot.kintsugi.scenegraph.nodes

import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatPoint
import fromcrackpot.kintsugi.scenegraph.style.Color
import fromcrackpot.kintsugi.scenegraph.style.TextAlign

/**
 * One line of plain, upright text placed by a point, for a score, a menu or a message.
 *
 * - It is not a CGA shape. Shape operations and [flattenShapes] don't see it.
 * - It draws in the platform's default sans-serif font, so its width differs a little between platforms.
 *
 * @constructor Builds the text at its point.
 * @throws IllegalArgumentException when [text][TextNode.text] holds a line break or another control
 *   character, [at][TextNode.at] is at infinity, or [size][TextNode.size] is negative or not finite.
 */
public data class TextNode(
    /** The characters to draw. An empty text draws nothing. */
    public val text: String,
    /** The point the text sits on: its baseline vertically, its [align][TextNode.align] side horizontally. */
    public val at: FlatPoint,
    /** The font size, in model units. Zero draws nothing. */
    public val size: Double,
    /** The part of the text that sits on [at][TextNode.at], the middle by default. */
    public val align: TextAlign = TextAlign.CENTER,
    /** The color of the letters, opaque white by default. */
    public val color: Color = Color.WHITE,
) : Node {

    init {
        require(text.none { it.isISOControl() }) { "text must be one line without control characters, was \"$text\"" }
        require(!at.isAtInfinity) { "text position must be finite, was $at" }
        require(size.isFinite() && size >= 0.0) { "text size must be finite and >= 0, was $size" }
    }
}
