package fromcrackpot.kintsugi.svg.serializing

import fromcrackpot.kintsugi.scenegraph.SceneBounds
import fromcrackpot.kintsugi.scenegraph.nodes.TextNode
import fromcrackpot.kintsugi.scenegraph.style.TextAlign
import fromcrackpot.kintsugi.svg.SVG_NS
import fromcrackpot.kintsugi.svg.XML_NS
import fromcrackpot.kintsugi.svg.cgaToSvg
import nl.adaptivity.xmlutil.XmlWriter

/**
 * TextNode → `<text>`, its baseline on the point as in SVG.
 * - `font-family` is written for viewers alone. Their own default is a serif font.
 * - Viewers collapse spaces, so a text with outer or repeated ones carries `xml:space="preserve"`.
 */
internal fun XmlWriter.writeTextElement(node: TextNode, viewBox: SceneBounds) {
    val (x, y) = cgaToSvg(node.at.px, node.at.py, viewBox)
    val content = node.text

    startTag(SVG_NS, "text", "")
    attribute(null, "x", null, x.formatSvgNumber())
    attribute(null, "y", null, y.formatSvgNumber())
    attribute(null, "font-size", null, node.size.formatSvgNumber())
    attribute(null, "text-anchor", null, node.align.formatAnchor())
    colorAttr("fill", node.color)
    attribute(null, "font-family", null, "sans-serif")
    if (content.startsWith(' ') || content.endsWith(' ') || "  " in content) {
        attribute(XML_NS, "space", "xml", "preserve")
    }
    text(content)
    endTag(SVG_NS, "text", "")
}

private fun TextAlign.formatAnchor(): String = when (this) {
    TextAlign.LEFT -> "start"
    TextAlign.CENTER -> "middle"
    TextAlign.RIGHT -> "end"
}
