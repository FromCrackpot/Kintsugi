package logo

import fromcrackpot.kintsugi.cga.d2.operations.products.*
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.*
import fromcrackpot.kintsugi.gameengine.*
import fromcrackpot.kintsugi.scenegraph.SceneBounds
import fromcrackpot.kintsugi.scenegraph.nodes.primitives.*
import fromcrackpot.kintsugi.scenegraph.style.*

// The two points that will generate the line
val ORIGIN = FlatPoint(0.0, 0.0)
val ANCHOR = FlatPoint(-216.0, -216.0)

// Define some styles
val GREEN_LINE = ShapeStyle.LINE.copy(stroke = ShapeColor.GREEN, strokeWidth = 14.0)
val GREEN_RING = ShapeStyle.CIRCLE.copy(stroke = ShapeColor.GREEN, strokeWidth = 14.0, fill = ShapeColor.BLACK)
val GREEN_DOT = ShapeStyle.POINT.copy(fill = ShapeColor.GREEN, size = 22.0)
val GOLD_DIPOLE = ShapeStyle.DIPOLE.copy(fill = ShapeColor.YELLOW, size = 40.0)

class Logo : World(SceneBounds(-240.0, -240.0, 480.0, 480.0)) {
    // Stage the shapes on the world's scene
    private var line by staged(LineNode(ANCHOR join ORIGIN, GREEN_LINE))
    private val circle by staged(CircleNode(Circle(0.0, 0.0, 140.0), GREEN_RING))
    private val center by staged(FlatPointNode(ORIGIN, GREEN_DOT))
    private var meet by staged(DipoleNode(line meet circle, GOLD_DIPOLE))

    context(step: Step)
    override fun update() {
        val pointer = step.input.pointer?.position ?: return
        // A point joined with itself makes no line, and meet would throw
        if (pointer == ANCHOR) return
        line = LineNode(ANCHOR join pointer, GREEN_LINE)
        meet = DipoleNode(line meet circle, GOLD_DIPOLE)
    }
}
