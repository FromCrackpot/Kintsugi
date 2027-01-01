package fromcrackpot.kintsugi.compose.drawing

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import fromcrackpot.kintsugi.cga.d2.shapes.composites.Polygon
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatPoint
import fromcrackpot.kintsugi.compose.Scene
import fromcrackpot.kintsugi.scenegraph.SceneBounds
import fromcrackpot.kintsugi.scenegraph.nodes.GroupNode
import fromcrackpot.kintsugi.scenegraph.nodes.Node
import fromcrackpot.kintsugi.scenegraph.nodes.TextNode
import fromcrackpot.kintsugi.scenegraph.nodes.composites.PolygonNode
import fromcrackpot.kintsugi.scenegraph.style.Color
import fromcrackpot.kintsugi.scenegraph.style.ShapeStyle
import fromcrackpot.kintsugi.scenegraph.style.TextAlign
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val BOUNDS = SceneBounds(0.0, 0.0, 200.0, 100.0)

// Model units: the letters' ink, Y up like the scene.
private data class Ink(val left: Double, val right: Double, val bottom: Double, val top: Double)

private fun PixelMap.ink(scale: Int): Ink? {
    val xs = (0 until width).filter { x -> (0 until height).any { y -> this[x, y].alpha > 0.5f } }
    val ys = (0 until height).filter { y -> (0 until width).any { x -> this[x, y].alpha > 0.5f } }
    if (xs.isEmpty()) return null
    return Ink(
        left = xs.first() / scale.toDouble() - 100.0,
        right = (xs.last() + 1) / scale.toDouble() - 100.0,
        bottom = 50.0 - (ys.last() + 1) / scale.toDouble(),
        top = 50.0 - ys.first() / scale.toDouble(),
    )
}

private fun render(scale: Int, vararg nodes: Node): PixelMap {
    val scene = ImageComposeScene(200 * scale, 100 * scale, Density(1f)) {
        Scene(GroupNode(nodes.toList(), BOUNDS), Modifier.fillMaxSize())
    }
    return try {
        scene.render().toComposeImageBitmap().toPixelMap()
    } finally {
        scene.close()
    }
}

private fun inkOf(text: TextNode, scale: Int = 8): Ink =
    checkNotNull(render(scale, text).ink(scale)) { "nothing drawn" }

private fun assertNear(expected: Double, actual: Double, tolerance: Double, message: String) =
    assertTrue(abs(expected - actual) <= tolerance, "$message: expected $expected, was $actual")

class TextDrawTest {

    /* PLACEMENT */

    @Test
    fun `the baseline sits on the point whatever the size`() {
        for (size in listOf(4.0, 10.0, 24.0)) {
            assertNear(7.0, inkOf(TextNode("HH", FlatPoint(3.0, 7.0), size)).bottom, 0.2, "size $size")
        }
    }

    @Test
    fun `align puts the left edge or the middle or the right edge on the point`() {
        val at = FlatPoint(10.0, 0.0)
        val left = inkOf(TextNode("HHH", at, 20.0, TextAlign.LEFT))
        val center = inkOf(TextNode("HHH", at, 20.0, TextAlign.CENTER))
        val right = inkOf(TextNode("HHH", at, 20.0, TextAlign.RIGHT))
        // An H keeps a small blank on each side, inside the text's width.
        assertTrue(left.left in 10.0..13.0, "left edge at ${left.left}")
        assertNear(10.0, (center.left + center.right) / 2, 0.3, "middle")
        assertTrue(right.right in 7.0..10.0, "right edge at ${right.right}")
    }

    @Test
    fun `the text scales with the scene`() {
        val text = TextNode("Score 120", FlatPoint(0.0, 0.0), 20.0)
        val small = inkOf(text, scale = 2)
        val large = inkOf(text, scale = 8)
        assertNear(large.left, small.left, 0.6, "left")
        assertNear(large.right, small.right, 0.6, "right")
        assertNear(large.top, small.top, 0.6, "top")
    }

    /* PAINT */

    @Test
    fun `a text inside a group draws in paint order with its own color`() {
        val text = TextNode("HHHHHH", FlatPoint(0.0, -10.0), 30.0, color = Color.GREEN)
        val cover = PolygonNode(
            Polygon.Rectangle(FlatPoint(-100.0, -50.0), FlatPoint(0.0, 50.0)),
            ShapeStyle.POLYGON.copy(fill = Color.BLACK, stroke = Color.NONE),
        )
        val pixels = render(4, GroupNode(text, cover))
        fun hasGreen(xs: IntRange) = xs.any { x -> (0 until pixels.height).any { y -> pixels[x, y] == ComposeColor.Green } }
        assertTrue(!hasGreen(0 until 398), "the later shape covers the left half")
        assertTrue(hasGreen(402 until 800), "the right half shows the text")
    }

    @Test
    fun `an empty text or a zero size draws nothing`() {
        assertNull(render(2, TextNode("", FlatPoint(0.0, 0.0), 20.0)).ink(2))
        assertNull(render(2, TextNode("Score", FlatPoint(0.0, 0.0), 0.0)).ink(2))
    }

    @Test
    fun `a replaced text redraws`() {
        var label by mutableStateOf(TextNode("I", FlatPoint(0.0, 0.0), 20.0))
        val scene = ImageComposeScene(400, 200, Density(1f)) {
            Scene(GroupNode(listOf(label), BOUNDS), Modifier.fillMaxSize())
        }
        try {
            val before = checkNotNull(scene.render().toComposeImageBitmap().toPixelMap().ink(2))
            label = label.copy(text = "IIIIII")
            Snapshot.sendApplyNotifications()
            val after = checkNotNull(scene.render().toComposeImageBitmap().toPixelMap().ink(2))
            assertTrue(after.right - after.left > 3 * (before.right - before.left), "$before then $after")
            assertEquals(before.bottom, after.bottom)
        } finally {
            scene.close()
        }
    }
}
