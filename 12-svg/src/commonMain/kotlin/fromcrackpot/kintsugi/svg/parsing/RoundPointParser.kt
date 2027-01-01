package fromcrackpot.kintsugi.svg.parsing

import fromcrackpot.kintsugi.scenegraph.SceneBounds
import fromcrackpot.kintsugi.scenegraph.nodes.primitives.RoundPointNode
import fromcrackpot.kintsugi.svg.KATTR_TYPE
import fromcrackpot.kintsugi.svg.KTYPE_ROUND_POINT
import fromcrackpot.kintsugi.svg.MalformedRoundPointException
import fromcrackpot.kintsugi.svg.kAttr
import fromcrackpot.kintsugi.svg.kTags
import fromcrackpot.kintsugi.svg.warnUnknownChrome
import nl.adaptivity.xmlutil.EventType
import nl.adaptivity.xmlutil.XmlReader

/**
 * Reads the children of a sized round point's `<g k:type="round-point">` carrier (already entered via
 * START_ELEMENT) up to the matching END_ELEMENT.
 *
 * - Exactly one `<circle k:type="round-point">` child, the point, parsed by [parseRoundPointCircle].
 * - Any other `<circle>` is the disc chrome, ignored entirely. Any other element throws.
 * - [carrier] is the carrier's own attrs over the inherited chain, as for a bare `<g>`: the point's
 *   fallback `fill` and dash, and tags unioned with the child's.
 */
internal fun XmlReader.parseRoundPointGroup(
    viewBox: SceneBounds,
    carrier: InheritedStyle,
    groupLocation: String?,
): RoundPointNode {
    var point: RoundPointNode? = null
    while (hasNext()) {
        when (next()) {
            EventType.START_ELEMENT -> {
                val loc = extLocationInfo?.toString()
                warnUnknownChrome(loc)
                if (localName != "circle") {
                    throw MalformedRoundPointException(
                        "unsupported child element <$localName> in the carrier <g>", loc,
                    )
                }
                if (kAttr(KATTR_TYPE) == KTYPE_ROUND_POINT) {
                    if (point != null) throw MalformedRoundPointException(expectedChild("more"), loc)
                    point = parseRoundPointCircle(viewBox, carrier, carrier.tags + kTags())
                }
            }
            EventType.END_ELEMENT -> {
                if (localName == "g") {
                    return point ?: throw MalformedRoundPointException(expectedChild("0"), groupLocation)
                }
            }
            else -> Unit
        }
    }
    throw MalformedRoundPointException("missing </g>", groupLocation)
}

private fun expectedChild(found: String): String =
    "the carrier <g> needs exactly 1 <circle k:type=\"round-point\"> child, found $found"
