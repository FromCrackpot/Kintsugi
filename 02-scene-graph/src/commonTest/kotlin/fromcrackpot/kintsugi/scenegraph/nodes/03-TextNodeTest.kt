package fromcrackpot.kintsugi.scenegraph.nodes

import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatDirection
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatPoint
import fromcrackpot.kintsugi.cga.d2.transforms.R
import fromcrackpot.kintsugi.cga.d2.transforms.T
import fromcrackpot.kintsugi.cga.deg
import fromcrackpot.kintsugi.scenegraph.nodes.primitives.FlatPointNode
import fromcrackpot.kintsugi.scenegraph.style.Color
import fromcrackpot.kintsugi.scenegraph.style.TextAlign
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TextNodeTest {

    /*
    CTOR
     */

    @Test
    fun `text is centered and white by default`() {
        val label = TextNode("You win!", FlatPoint(0.0, 0.0), 24.0)
        assertEquals(TextAlign.CENTER, label.align)
        assertEquals(Color.WHITE, label.color)
    }

    @Test
    fun `an empty text and a zero size are legal`() {
        assertEquals("", TextNode("", FlatPoint(0.0, 0.0), 0.0).text)
    }

    @Test
    fun `a line break or a tab throws`() {
        assertFailsWith<IllegalArgumentException> { TextNode("Game\nover", FlatPoint(0.0, 0.0), 24.0) }
        assertFailsWith<IllegalArgumentException> { TextNode("Game\tover", FlatPoint(0.0, 0.0), 24.0) }
    }

    @Test
    fun `a point at infinity throws`() {
        assertFailsWith<IllegalArgumentException> { TextNode("Score", FlatDirection(1.0, 0.0), 24.0) }
    }

    @Test
    fun `a negative or non-finite size throws`() {
        for (size in listOf(-1.0, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertFailsWith<IllegalArgumentException> { TextNode("Score", FlatPoint(0.0, 0.0), size) }
        }
    }

    /*
    TREE
     */

    @Test
    fun `a moved group carries its texts by their point - size and align untouched`() {
        val label = TextNode("Score", FlatPoint(10.0, 0.0), 24.0, TextAlign.LEFT, Color.GREEN)
        val group = GroupNode(FlatPointNode(FlatPoint(1.0, 0.0)), GroupNode(label))

        val moved = group * T(5.0, 2.0)
        assertEquals(
            GroupNode(FlatPointNode(FlatPoint(6.0, 2.0)), GroupNode(label.copy(at = FlatPoint(15.0, 2.0)))),
            moved,
        )

        val turned = group * R(FlatPoint(0.0, 0.0), 90.deg)
        assertEquals(GroupNode(label.copy(at = FlatPoint(0.0, 10.0))), turned.children[1])
    }

    @Test
    fun `flattenShapes and single leave texts out`() {
        val point = FlatPointNode(FlatPoint(1.0, 2.0))
        val group = GroupNode(TextNode("Score", FlatPoint(0.0, 0.0), 24.0), point)
        assertEquals<List<ShapeNode>>(listOf(point), group.flattenShapes())
        assertEquals(point, group.single<FlatPointNode>())
    }
}
