package fromcrackpot.kintsugi.svg.parsing

import fromcrackpot.kintsugi.scenegraph.style.Color
import fromcrackpot.kintsugi.scenegraph.style.ShapeDash
import fromcrackpot.kintsugi.scenegraph.style.ShapeStrokeCap
import fromcrackpot.kintsugi.scenegraph.style.ShapeStyle
import fromcrackpot.kintsugi.scenegraph.style.TextAlign

/**
 * SVG 1.1 spec defaults for omitted style attributes. The parser uses them to materialize
 * a fully explicit [ShapeStyle]. After parse no style field is "implicit," so downstream
 * renderers never re-derive SVG semantics.
 * Compare with `:scene-graph`'s `ShapeStyle.defaultFor`, which fills in the sensible-for-CGA
 * defaults at the shape level when no style was specified at all.
 */
internal object SvgDefaults {
    // Per SVG 1.1: <rect>, <circle> default fill = black (opaque), stroke = none, stroke-width = 1.
    val FILL: Color = Color.BLACK
    val STROKE: Color = Color.NONE
    const val STROKE_WIDTH: Double = 1.0

    // Per SVG 1.1: stroke-linecap initial value is `butt`.
    val STROKE_CAP: ShapeStrokeCap = ShapeStrokeCap.BUTT

    // Per SVG 1.1: text-anchor initial value is `start`.
    val TEXT_ALIGN: TextAlign = TextAlign.LEFT

    /**
     * Materialize a concrete [ShapeStyle] for a fill-bearing element: absent fill falls back to
     * SVG 1.1's black, absent stroke to none, absent stroke-width to 1, absent cap to butt.
     */
    fun style(
        fill: Color?,
        stroke: Color?,
        strokeWidth: Double?,
        strokeCap: ShapeStrokeCap? = null,
        dash: ShapeDash? = null,
    ): ShapeStyle = ShapeStyle(
        fill = fill ?: FILL,
        stroke = stroke ?: STROKE,
        strokeWidth = strokeWidth ?: STROKE_WIDTH,
        strokeCap = strokeCap ?: STROKE_CAP,
        dash = dash,
    )

    /**
     * Materialize a concrete [ShapeStyle] for a `<line>`-family element, which ignores `fill`
     * per SVG semantics. Fill stays [Color.NONE].
     */
    fun strokedStyle(
        stroke: Color?,
        strokeWidth: Double?,
        strokeCap: ShapeStrokeCap?,
        dash: ShapeDash?,
    ): ShapeStyle = ShapeStyle(
        stroke = stroke ?: STROKE,
        strokeWidth = strokeWidth ?: STROKE_WIDTH,
        strokeCap = strokeCap ?: STROKE_CAP,
        dash = dash,
    )
}
