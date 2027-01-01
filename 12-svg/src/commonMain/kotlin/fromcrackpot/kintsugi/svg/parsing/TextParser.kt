package fromcrackpot.kintsugi.svg.parsing

import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatPoint
import fromcrackpot.kintsugi.scenegraph.SceneBounds
import fromcrackpot.kintsugi.scenegraph.nodes.TextNode
import fromcrackpot.kintsugi.scenegraph.style.TextAlign
import fromcrackpot.kintsugi.svg.KATTR_TYPE
import fromcrackpot.kintsugi.svg.MalformedTextException
import fromcrackpot.kintsugi.svg.XML_NS
import fromcrackpot.kintsugi.svg.at
import fromcrackpot.kintsugi.svg.kAttr
import fromcrackpot.kintsugi.svg.svgToCga
import fromcrackpot.kintsugi.svg.warn
import nl.adaptivity.xmlutil.EventType
import nl.adaptivity.xmlutil.XmlReader

private val UNSUPPORTED_ATTRS = listOf("dx", "dy", "rotate", "textLength", "lengthAdjust", "transform")

// Not \s: on wasmJs it also matches the no-break space, which SVG keeps.
private val WHITESPACE_RUN = Regex("[ \\t\\r\\n]+")

/**
 * Parses a `<text>` element (cursor on its START_ELEMENT) into a [TextNode].
 *
 * - One line of plain characters at one position. A child element or an attribute that moves,
 *   stretches or turns the glyphs is malformed: dropping it would draw something else than viewers do.
 * - `font-size` has no portable SVG default, so it is required, on the element or an ancestor.
 * - The font is not data. Every other font property is ignored, as are `stroke` and `k:tags`.
 */
internal fun XmlReader.parseTextElement(viewBox: SceneBounds, inherited: InheritedStyle): TextNode {
    val loc = extLocationInfo?.toString()
    kAttr(KATTR_TYPE)?.let { warn("unknown k:type=\"$it\" on <text>${at(loc)}; treating as a text") }
    UNSUPPORTED_ATTRS.firstOrNull { getAttributeValue(null, it) != null }?.let {
        throw MalformedTextException("$it is not supported", loc)
    }
    val (x, y) = svgToCga(coordinate("x", loc), coordinate("y", loc), viewBox)
    val size = readFontSizeAttr(loc) ?: inherited.fontSize
        ?: throw MalformedTextException("missing required attribute font-size", loc)
    val align = readTextAnchorAttr(loc) ?: inherited.textAlign ?: SvgDefaults.TEXT_ALIGN
    val color = readColorAttr("fill", loc) ?: inherited.fill ?: SvgDefaults.FILL
    val preserveSpace = getAttributeValue(XML_NS, "space") == "preserve"
    val text = readCharacters(loc).let { if (preserveSpace) it.asSpaces() else it.collapsed() }

    return try {
        TextNode(text, FlatPoint(x, y), size, align, color)
    } catch (e: IllegalArgumentException) {
        throw MalformedTextException(e.message.orEmpty(), loc, e)
    }
}

/** Reads `font-size` in user units, a `px` suffix allowed. Any other value warns and reads as absent, as in viewers. */
internal fun XmlReader.readFontSizeAttr(location: String?): Double? =
    getAttributeValue(null, "font-size")?.let { raw ->
        val size = raw.trim().removeSuffix("px").toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
        if (size == null) warn("unrecognized font-size=\"$raw\"${at(location)}; ignoring")
        size
    }

/** Reads `text-anchor`. An unknown keyword warns and reads as absent, as in viewers. */
internal fun XmlReader.readTextAnchorAttr(location: String?): TextAlign? =
    getAttributeValue(null, "text-anchor")?.let { raw ->
        when (raw.trim().lowercase()) {
            "start" -> TextAlign.LEFT
            "middle" -> TextAlign.CENTER
            "end" -> TextAlign.RIGHT
            else -> {
                warn("unrecognized text-anchor=\"$raw\"${at(location)}; ignoring")
                null
            }
        }
    }

private fun XmlReader.coordinate(name: String, location: String?): Double {
    val raw = getAttributeValue(null, name) ?: return 0.0
    return raw.trim().toDoubleOrNull()?.takeIf { it.isFinite() }
        ?: throw MalformedTextException("$name must be one number, was \"$raw\"", location)
}

private fun XmlReader.readCharacters(textLocation: String?): String = buildString {
    while (hasNext()) {
        when (next()) {
            EventType.TEXT, EventType.CDSECT, EventType.ENTITY_REF, EventType.IGNORABLE_WHITESPACE -> append(text)
            EventType.START_ELEMENT -> throw MalformedTextException(
                "must hold plain characters, found child <$localName>", extLocationInfo?.toString(),
            )
            EventType.END_ELEMENT -> return@buildString
            else -> Unit
        }
    }
    throw MalformedTextException("missing </text>", textLocation)
}

private fun String.collapsed(): String = replace(WHITESPACE_RUN, " ").trim(' ')

// `xml:space="preserve"`: every space stays, tabs and line breaks turn into spaces.
private fun String.asSpaces(): String = replace("\r\n", " ").map { if (it in "\t\r\n") ' ' else it }.joinToString("")
