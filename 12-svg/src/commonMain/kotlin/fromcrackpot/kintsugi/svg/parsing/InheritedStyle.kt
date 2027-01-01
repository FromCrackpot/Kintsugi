package fromcrackpot.kintsugi.svg.parsing

import fromcrackpot.kintsugi.scenegraph.style.Color
import fromcrackpot.kintsugi.scenegraph.style.ShapeStrokeCap
import fromcrackpot.kintsugi.scenegraph.style.TextAlign
import fromcrackpot.kintsugi.svg.kTags
import fromcrackpot.kintsugi.svg.presentationAsDouble
import nl.adaptivity.xmlutil.XmlReader

/**
 * The presentation attributes (`fill`, `stroke`, `stroke-width`, `stroke-linecap`,
 * `stroke-dasharray`, `stroke-dashoffset`, `font-size`, `text-anchor`) inherited from ancestor
 * `<g>`/`<svg>`/`<use>` elements:
 * SVG's attribute-inheritance model, materialized.
 *
 * - Per-property resolution at each shape: own attr → this inherited chain (nearest ancestor
 *   first) → [SvgDefaults]. Attributes an element's `k:chrome` lists read as absent.
 * - Resolved at parse time into each shape's concrete
 *   [fromcrackpot.kintsugi.scenegraph.style.ShapeStyle]. **NOT** stored on
 *   [fromcrackpot.kintsugi.scenegraph.nodes.GroupNode], which stays purely structural per
 *   `:scene-graph`'s "no style cascade" rule.
 * - Scoped to the attributes each element's parser already consumes (flat-point rect→fill;
 *   rectangle→fill/stroke/stroke-width; round-point→fill; circle→fill/stroke/stroke-width;
 *   line→stroke/stroke-width/stroke-linecap; text→fill/font-size/text-anchor). The dash pair
 *   applies to every shape element.
 * - [dashArray]: empty = authored `none`; `null` = unset.
 */
internal data class InheritedStyle(
    val fill: Color? = null,
    val stroke: Color? = null,
    val strokeWidth: Double? = null,
    val strokeCap: ShapeStrokeCap? = null,
    val dashArray: List<Double>? = null,
    val dashOffset: Double? = null,
    val fontSize: Double? = null,
    val textAlign: TextAlign? = null,
    val tags: Set<String> = emptySet(),
) {
    /**
     * The inherited style a child sees: the child element's own attrs overlaid on this chain.
     * Style fields resolve nearest-wins (`?:`). [tags] **union** instead: a leaf accumulates every
     * ancestor's `k:tags`, baked in at parse like the style cascade and never stored on `GroupNode`.
     */
    fun child(own: InheritedStyle): InheritedStyle =
        InheritedStyle(
            fill = own.fill ?: fill,
            stroke = own.stroke ?: stroke,
            strokeWidth = own.strokeWidth ?: strokeWidth,
            strokeCap = own.strokeCap ?: strokeCap,
            dashArray = own.dashArray ?: dashArray,
            dashOffset = own.dashOffset ?: dashOffset,
            fontSize = own.fontSize ?: fontSize,
            textAlign = own.textAlign ?: textAlign,
            tags = tags + own.tags,
        )
}

/**
 * Read the eight inheritable presentation attributes off the current element (`<svg>` root, a `<g>`
 * or a `<use>`) into an [InheritedStyle] layer. Used to seed the chain at the root and to overlay
 * each nested element's own attrs via [InheritedStyle.child].
 */
internal fun XmlReader.readInheritedStyle(location: String?): InheritedStyle =
    InheritedStyle(
        fill = readColorAttr("fill", location),
        stroke = readColorAttr("stroke", location),
        strokeWidth = presentationAsDouble("stroke-width"),
        strokeCap = readStrokeCapAttr("stroke-linecap", location),
        dashArray = readDashArrayAttr(location),
        dashOffset = readDashOffsetAttr(location),
        fontSize = readFontSizeAttr(location),
        textAlign = readTextAnchorAttr(location),
        tags = kTags(),
    )
