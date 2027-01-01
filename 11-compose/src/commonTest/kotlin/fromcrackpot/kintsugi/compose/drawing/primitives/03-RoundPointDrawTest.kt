package fromcrackpot.kintsugi.compose.drawing.primitives

import fromcrackpot.kintsugi.compose.tracing.canvasToTrace
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.RoundPoint
import fromcrackpot.kintsugi.scenegraph.nodes.primitives.RoundPointNode
import fromcrackpot.kintsugi.scenegraph.style.Color
import fromcrackpot.kintsugi.scenegraph.style.ShapeDash
import fromcrackpot.kintsugi.scenegraph.style.ShapeStyle
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Trace snapshots for `drawRoundPoint` through the production `drawShape` dispatch: recorded draw
 * calls asserted against inline goldens. The DEGENERATE section pins the skip+warn
 * contract: the expected trace is empty, never a throw.
 */
class RoundPointDrawTest {

    /* DRAW */

    @Test
    fun `round point renders as filled circle at CGA-to-canvas position with size as diameter`() {
        // CGA (20, −10) → canvas (120, 110). Size 8 → radius 4.
        val shape = RoundPointNode(
            RoundPoint(20.0, -10.0),
            ShapeStyle(fill = Color.rgb(0, 0xff, 0), size = 8.0),
        )
        val expected = "circle  c=(120, 110) r=4  fill=#00ff00"
        assertEquals(expected, canvasToTrace(listOf(shape), 200f, 200f))
    }

    @Test
    fun `authored dash is inert on a real round point`() {
        val shape = RoundPointNode(
            RoundPoint(20.0, -10.0),
            ShapeStyle(fill = Color.rgb(0, 0xff, 0), size = 8.0, dash = ShapeDash(listOf(1.0, 1.0))),
        )
        assertEquals("circle  c=(120, 110) r=4  fill=#00ff00", canvasToTrace(listOf(shape), 200f, 200f))
    }

    /* SIZED */

    @Test
    fun `sized round point draws its disc under the dot at a quarter of the fill alpha`() {
        // aw = (radius² + x² + y²) / 2 = (36 + 400 + 100) / 2 = 268. Disc r = 6.
        val shape = RoundPointNode(
            RoundPoint(20.0, -10.0, 1.0, 268.0),
            ShapeStyle(fill = Color.rgb(0, 0xff, 0), size = 8.0),
        )
        val expected = """
            circle  c=(120, 110) r=6  fill=#4000ff00
            circle  c=(120, 110) r=4  fill=#00ff00
        """.trimIndent()
        assertEquals(expected, canvasToTrace(listOf(shape), 200f, 200f))
    }

    @Test
    fun `disc opacity scales the fill color's own alpha`() {
        val shape = RoundPointNode(
            RoundPoint(20.0, -10.0, 1.0, 268.0),
            ShapeStyle(fill = Color.rgb(0, 0xff, 0, a = 0x80), size = 8.0),
        )
        val expected = """
            circle  c=(120, 110) r=6  fill=#2000ff00
            circle  c=(120, 110) r=4  fill=#8000ff00
        """.trimIndent()
        assertEquals(expected, canvasToTrace(listOf(shape), 200f, 200f))
    }

    @Test
    fun `sub-quantum radius draws no disc`() {
        val shape = RoundPointNode(
            RoundPoint(20.0, -10.0, 1.0, 250.0 + 1e-12),
            ShapeStyle(fill = Color.rgb(0, 0xff, 0), size = 8.0),
        )
        assertEquals("circle  c=(120, 110) r=4  fill=#00ff00", canvasToTrace(listOf(shape), 200f, 200f))
    }

    /* IMAGINARY */

    @Test
    fun `imaginary round point draws its disc under a dashed ring in its fill color`() {
        // aw = (radius² + x² + y²) / 2 = (−4 + 400 + 100) / 2 = 248. Disc r = √4. Ring: r = size / 2, width = size × 0.25.
        val shape = RoundPointNode(
            RoundPoint(20.0, -10.0, 1.0, 248.0),
            ShapeStyle(fill = Color.rgb(0, 0xff, 0), size = 8.0),
        )
        val expected = """
            circle  c=(120, 110) r=2  fill=#4000ff00
            circle  c=(120, 110) r=4  stroke=#00ff00 w=2 dash=on
        """.trimIndent()
        assertEquals(expected, canvasToTrace(listOf(shape), 200f, 200f))
    }

    @Test
    fun `authored dash wins on an imaginary round point ring`() {
        val shape = RoundPointNode(
            RoundPoint(20.0, -10.0, 1.0, 248.0),
            ShapeStyle(fill = Color.rgb(0, 0xff, 0), size = 8.0, dash = ShapeDash.SOLID),
        )
        val expected = """
            circle  c=(120, 110) r=2  fill=#4000ff00
            circle  c=(120, 110) r=4  stroke=#00ff00 w=2
        """.trimIndent()
        assertEquals(expected, canvasToTrace(listOf(shape), 200f, 200f))
    }

    /* DEGENERATE */

    @Test
    fun `round point at infinity emits no draw calls`() {
        val shape = RoundPointNode(RoundPoint(1.0, 0.0, az = 0.0, aw = 1.0), ShapeStyle.POINT)
        assertEquals("", canvasToTrace(listOf(shape), 100f, 100f))
    }
}
