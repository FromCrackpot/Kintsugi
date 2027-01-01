package fromcrackpot.kintsugi.svg

import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatPoint
import fromcrackpot.kintsugi.scenegraph.SceneBounds
import fromcrackpot.kintsugi.scenegraph.nodes.GroupNode
import fromcrackpot.kintsugi.scenegraph.nodes.Node
import fromcrackpot.kintsugi.scenegraph.nodes.TextNode
import fromcrackpot.kintsugi.scenegraph.nodes.primitives.FlatPointNode
import fromcrackpot.kintsugi.scenegraph.style.Color
import fromcrackpot.kintsugi.scenegraph.style.TextAlign
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The `<text>` element: [TextNode]'s carrier, one line of plain text at one position. */
class TextTest {

    private val bounds = SceneBounds(0.0, 0.0, 100.0, 100.0)

    private fun document(body: String): String =
        """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">$body</svg>"""

    private fun parsed(body: String): TextNode = parseSvg(document(body)).children.single() as TextNode

    private fun written(vararg nodes: Node): String = serializeSvg(GroupNode(nodes.toList(), bounds))

    private fun assertRoundTrips(vararg nodes: Node) {
        val scene = GroupNode(nodes.toList(), bounds)
        assertEquals(scene, parseSvg(serializeSvg(scene)))
    }

    /* PARSE */

    @Test fun `a text sits on its baseline point - left aligned and black by default`() {
        assertEquals(
            TextNode("Score 0", FlatPoint(-40.0, 30.0), 12.0, TextAlign.LEFT, Color.BLACK),
            parsed("""<text x="10" y="20" font-size="12">Score 0</text>"""),
        )
    }

    @Test fun `text-anchor maps to align`() {
        val aligns = listOf("start", "middle", "end").map {
            parsed("""<text font-size="12" text-anchor="$it">A</text>""").align
        }
        assertEquals(listOf(TextAlign.LEFT, TextAlign.CENTER, TextAlign.RIGHT), aligns)
    }

    @Test fun `an absent position is the top left corner`() {
        assertEquals(FlatPoint(-50.0, 50.0), parsed("""<text font-size="12">A</text>""").at)
    }

    @Test fun `a px font size reads as user units`() {
        assertEquals(12.5, parsed("""<text font-size="12.5px">A</text>""").size)
    }

    @Test fun `fill and font-size and text-anchor cascade from an enclosing group`() {
        val group = """<g fill="#00ff00" font-size="8" text-anchor="end">""" +
            """<text>A</text><text fill="#ffffff" font-size="9" text-anchor="middle">B</text></g>"""
        val (inherits, overrides) = (parseSvg(document(group)).children.single() as GroupNode).children
        val corner = FlatPoint(-50.0, 50.0)
        assertEquals(TextNode("A", corner, 8.0, TextAlign.RIGHT, Color.GREEN), inherits)
        assertEquals(TextNode("B", corner, 9.0, TextAlign.CENTER, Color.WHITE), overrides)
    }

    @Test fun `an unknown text-anchor or font-size falls back to the group's`() {
        val group = """<g font-size="8" text-anchor="end"><text font-size="2em" text-anchor="center">A</text></g>"""
        val text = (parseSvg(document(group)).children.single() as GroupNode).children.single() as TextNode
        assertEquals(8.0, text.size)
        assertEquals(TextAlign.RIGHT, text.align)
    }

    @Test fun `white space collapses as in viewers`() {
        assertEquals("You win!", parsed("<text font-size=\"12\">\n    You\t\n  win!\n  </text>").text)
        assertEquals("", parsed("<text font-size=\"12\">\n  </text>").text)
        assertEquals("", parsed("<text font-size=\"12\"/>").text)
        assertEquals("a\u00A0\u00A0b", parsed("<text font-size=\"12\">a\u00A0\u00A0b</text>").text)
    }

    @Test fun `preserved white space keeps every space`() {
        assertEquals("  a  b ", parsed("<text font-size=\"12\" xml:space=\"preserve\">  a\n\tb </text>").text)
    }

    @Test fun `entities and comments and CDATA read as their characters`() {
        val body = """<text font-size="12">1 &lt; 2 &amp; 3<!-- note --> &#8594; <![CDATA[<b>]]></text>"""
        assertEquals("1 < 2 & 3 \u2192 <b>", parsed(body).text)
    }

    /* SERIALIZE */

    @Test fun `a text writes one element without inner white space`() {
        val out = written(TextNode("Score 0", FlatPoint(-40.0, 30.0), 12.0, TextAlign.LEFT, Color.GREEN))
        val expected = """<text x="10" y="20" font-size="12" text-anchor="start" fill="#00ff00" """ +
            """font-family="sans-serif">Score 0</text>"""
        assertTrue(expected in out, "actual:\n$out")
    }

    @Test fun `only outer or repeated spaces ask viewers to keep them`() {
        val at = FlatPoint(0.0, 0.0)
        assertFalse("xml:space" in written(TextNode("You win!", at, 12.0)))
        for (text in listOf(" a", "a ", "a  b")) {
            assertTrue("""xml:space="preserve">$text</text>""" in written(TextNode(text, at, 12.0)), "text \"$text\"")
        }
    }

    /* ROUND-TRIP */

    @Test fun `texts round-trip among shapes and groups in source order`() {
        assertRoundTrips(
            TextNode("Score 120", FlatPoint(-12.3, 45.6), 7.5, TextAlign.RIGHT, Color.rgb(1, 2, 3, 128)),
            FlatPointNode(FlatPoint(1.0, 2.0)),
            GroupNode(TextNode("You win!", FlatPoint(0.0, 0.0), 20.0)),
        )
    }

    @Test fun `any characters round-trip`() {
        val at = FlatPoint(0.0, 0.0)
        for (text in listOf("", " ", "  a  ", "1 < 2 & \"3\" > '0'", "]]>", "\u00E9\u00A0\u2192", "\uD83D\uDE00")) {
            assertRoundTrips(TextNode(text, at, 12.0))
        }
    }

    /* FAILURES */

    @Test fun `a text without a font size anywhere throws`() {
        val e = assertFailsWith<MalformedTextException> { parsed("<text>A</text>") }
        assertTrue("font-size" in e.message!!, "message: ${e.message}")
    }

    @Test fun `a child element throws`() {
        val e = assertFailsWith<MalformedTextException> {
            parsed("""<text font-size="12">A <tspan>B</tspan></text>""")
        }
        assertTrue("<tspan>" in e.message!!, "message: ${e.message}")
    }

    @Test fun `an attribute that moves or stretches or turns the glyphs throws`() {
        for (name in listOf("dx", "dy", "rotate", "textLength", "lengthAdjust", "transform")) {
            val e = assertFailsWith<MalformedTextException>(name) {
                parsed("""<text font-size="12" $name="5">A</text>""")
            }
            assertTrue(name in e.message!!, "message: ${e.message}")
        }
    }

    @Test fun `a position that is not one number throws`() {
        assertFailsWith<MalformedTextException> { parsed("""<text x="1 2 3" font-size="12">ABC</text>""") }
        assertFailsWith<MalformedTextException> { parsed("""<text y="50%" font-size="12">ABC</text>""") }
    }

    @Test fun `a control character throws`() {
        assertFailsWith<MalformedTextException> { parsed("<text font-size=\"12\">a&#133;b</text>") }
    }
}
