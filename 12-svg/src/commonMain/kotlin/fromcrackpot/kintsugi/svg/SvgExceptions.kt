package fromcrackpot.kintsugi.svg

/**
 * The violation of the `/v1` format by a document or scene. It is the sealed base of every failure
 * the module's entry points raise.
 *
 * - One catch covers "this text does not load". Only XML well-formedness errors fall outside.
 *
 * @param message The full message, naming the failed condition.
 * @param cause The failure behind this one, or `null`.
 */
public sealed class SvgFormatException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

internal fun at(location: String?): String = location?.let { " at $it" }.orEmpty()

/**
 * The rejection of an SVG element outside the `/v1` vocabulary.
 *
 * - Thrown for a child outside `<rect>`, `<circle>`, `<line>`, `<polygon>`, `<polyline>`, `<text>`, `<g>`, `<use>`.
 * - Thrown for a document whose root element is not `<svg>`.
 *
 * @param location The element's position in the document, or `null` when the reader has none.
 */
public class UnsupportedSvgElementException(
    /** The offending element's local name, without brackets or namespace prefix. */
    public val elementName: String,
    location: String? = null,
) : SvgFormatException("Unsupported SVG element <$elementName>" + at(location))

/** The rejection of input with no `<svg>` element at all, leaving nothing to parse. */
public class MissingSvgRootException :
    SvgFormatException("Document has no <svg> root element")

/**
 * The absence of a viewport on the document or scene root.
 *
 * - Parse: the root `<svg>` has neither `viewBox` nor `width`/`height`. Serialize: the root's bounds is `null`.
 */
public class MissingViewBoxException :
    SvgFormatException("SVG root has no viewBox and no width/height attributes")

/**
 * The rejection of a `<rect>` that fits neither of the element's two readings.
 *
 * - A rectangle needs `x`, `y`, `width`, `height`, positive extents, and no rounded corners.
 * - A flat point (`k:type="flat-point"`) needs a square of positive side, its marker size.
 *
 * @param reason The failed condition, quoted in the message.
 * @param location The element's position in the document, or `null` when the reader has none.
 */
public class MalformedRectException(
    reason: String,
    location: String? = null,
) : SvgFormatException("Malformed <rect>: $reason" + at(location))

/**
 * The rejection of a `<line k:type="line">` missing part of its geometry.
 *
 * - Needs all of `x1`, `y1`, `x2`, `y2`. Coincident points parse into a degenerate line, kept as data.
 *
 * @param reason The failed condition, quoted in the message.
 * @param location The element's position in the document, or `null` when the reader has none.
 */
public class MalformedLineException(
    reason: String,
    location: String? = null,
) : SvgFormatException("Malformed <line>: $reason" + at(location))

/**
 * The rejection of a bare `<line>` that builds no segment.
 *
 * - Needs all of `x1`, `y1`, `x2`, `y2`, naming two distinct points.
 *
 * @param reason The failed condition, quoted in the message.
 * @param location The element's position in the document, or `null` when the reader has none.
 */
public class MalformedSegmentException(
    reason: String,
    location: String? = null,
) : SvgFormatException("Malformed segment <line>: $reason" + at(location))

/**
 * The rejection of a `<polygon>` whose points close no polygon.
 *
 * - Missing or non-numeric `points`, an odd coordinate count, or a vertex list `Polygon` rejects.
 *
 * @param reason The failed condition, quoted in the message.
 * @param location The element's position in the document, or `null` when the reader has none.
 * @param cause The failure behind the rejection, such as `Polygon`'s own, or `null`.
 */
public class MalformedPolygonException(
    reason: String,
    location: String? = null,
    cause: Throwable? = null,
) : SvgFormatException("Malformed <polygon>: $reason" + at(location), cause)

/**
 * The rejection of a `<polyline>` whose points chain into no polyline.
 *
 * - Missing or non-numeric `points`, an odd coordinate count, or a vertex list `Polyline` rejects.
 *
 * @param reason The failed condition, quoted in the message.
 * @param location The element's position in the document, or `null` when the reader has none.
 * @param cause The failure behind the rejection, such as `Polyline`'s own, or `null`.
 */
public class MalformedPolylineException(
    reason: String,
    location: String? = null,
    cause: Throwable? = null,
) : SvgFormatException("Malformed <polyline>: $reason" + at(location), cause)

/**
 * The rejection of a `<circle>` with no usable radius.
 *
 * - Thrown for a missing or non-positive `r`. An imaginary circle persists with a positive `r` and `k:flags`.
 *
 * @param reason The failed condition, quoted in the message.
 * @param location The element's position in the document, or `null` when the reader has none.
 */
public class MalformedCircleException(
    reason: String,
    location: String? = null,
) : SvgFormatException("Malformed <circle>: $reason" + at(location))

/**
 * The rejection of a round point's `<circle k:type="round-point">`, or of a sized point's carrier
 * `<g k:type="round-point">`, that encodes no valid round point.
 *
 * - The `<circle>` needs a positive `r`, which on a round point is the marker's radius.
 * - The carrier needs exactly one such `<circle>`. Only the disc `<circle>` may accompany it.
 *
 * @param reason The failed condition, quoted in the message.
 * @param location The element's position in the document, or `null` when the reader has none.
 */
public class MalformedRoundPointException(
    reason: String,
    location: String? = null,
) : SvgFormatException("Malformed round point: $reason" + at(location))

/**
 * The rejection of a `<text>` that isn't one line of plain characters at one position.
 *
 * - Needs a `font-size`, on the element or on an ancestor. `x` and `y` take one number each.
 * - Child elements are rejected, as are `dx`, `dy`, `rotate`, `textLength`, `lengthAdjust` and `transform`.
 *
 * @param reason The failed condition, quoted in the message.
 * @param location The element's position in the document, or `null` when the reader has none.
 * @param cause The failure behind the rejection, such as `TextNode`'s own, or `null`.
 */
public class MalformedTextException(
    reason: String,
    location: String? = null,
    cause: Throwable? = null,
) : SvgFormatException("Malformed <text>: $reason" + at(location), cause)

/**
 * The rejection of a dipole carrier `<g k:type="dipole">` that encodes no valid dipole.
 *
 * - Without `k:attitude`, it needs exactly two distinct round-point `<circle>` children, in orientation order.
 * - With `k:attitude`, it needs exactly one round-point child. The attitude needs two numbers and a non-zero length.
 * - Only the connector `<line>` may accompany them. The carrier must be closed.
 *
 * @param reason The failed condition, quoted in the message.
 * @param location The element's position in the document, or `null` when the reader has none.
 */
public class MalformedDipoleException(
    reason: String,
    location: String? = null,
) : SvgFormatException("Malformed <g k:type=\"dipole\">: $reason" + at(location))

/**
 * The rejection of a `viewBox` attribute that describes no viewport.
 *
 * - It needs four numbers `min-x min-y width height`, with positive width and height.
 */
public class MalformedViewBoxException(
    /** The attribute text exactly as it appeared in the document. */
    public val raw: String,
) : SvgFormatException("Malformed viewBox value: \"$raw\"")

/**
 * The rejection of a paint value outside the `/v1` color grammar.
 *
 * - Accepts `none`, hex colors, `rgb()` and `rgba()`. Named colors, `currentColor`, `url()` and `hsl()` are rejected.
 *
 * @param location The element's position in the document, or `null` when the reader has none.
 */
public class UnsupportedPaintException(
    /** The paint text exactly as it appeared in the attribute. */
    public val value: String,
    location: String? = null,
) : SvgFormatException("Unsupported paint value: \"$value\"" + at(location))

/**
 * The rejection of a `<use>` that doesn't fit the format's external-template form.
 *
 * - `href` must name an external document. `width` and `height` are rejected, since templates never scale.
 *
 * @param reason The failed condition, quoted in the message.
 * @param location The element's position in the document, or `null` when the reader has none.
 */
public class MalformedUseException(
    reason: String,
    location: String? = null,
) : SvgFormatException("Malformed <use>: $reason" + at(location))

/**
 * The absence of a template document a `<use>` references.
 *
 * - [scanSvgRefs] lists the documents a layout needs, so they can all be fetched before parsing.
 *
 * @param location The element's position in the document, or `null` when the reader has none.
 */
public class MissingTemplateException(
    /** The referenced document path: the `<use>` element's `href` up to any `#`. */
    public val href: String,
    location: String? = null,
) : SvgFormatException("No template document supplied for <use> href=\"$href\"" + at(location))

/**
 * The rejection of a template document that violates the template size contract.
 *
 * - A template must declare `width` and `height` equal to its viewBox extents.
 *
 * @param reason The failed condition, quoted in the message.
 * @param location The element's position in the document, or `null` when the reader has none.
 */
public class MalformedTemplateException(
    reason: String,
    location: String? = null,
) : SvgFormatException("Malformed template: $reason" + at(location))

/** The rejection of template documents that reference each other in a loop. */
public class SvgTemplateCycleException(
    /** The documents in expansion order. The last entry names the document that closed the loop. */
    public val chain: List<String>,
) : SvgFormatException("Template reference cycle: " + chain.joinToString(" -> "))
