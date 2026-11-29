package logo

import fromcrackpot.kintsugi.cga.d2.operations.queries.predicates.on
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatPoint
import fromcrackpot.kintsugi.gameengine.input.Input
import fromcrackpot.kintsugi.gameengine.input.Pointer
import fromcrackpot.kintsugi.scenegraph.nodes.primitives.DipoleNode
import fromcrackpot.kintsugi.scenegraph.nodes.primitives.LineNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

private const val DT = 1.0 / 120

private val Logo.meet: DipoleNode get() = root.children.filterIsInstance<DipoleNode>().single()
private val Logo.line: LineNode get() = root.children.filterIsInstance<LineNode>().single()

private fun Logo.pointAt(point: FlatPoint) = step(DT, Input.of(listOf(Pointer.of(point))))

private fun Logo.pointAt(x: Double, y: Double) = pointAt(FlatPoint(x, y))

class LogoTest {

    /* REST */

    @Test
    fun `at rest the line runs through the origin and meets the circle`() {
        val logo = Logo()
        assertFalse(logo.meet.isImaginary)
        assertTrue(ORIGIN on logo.line)
    }

    @Test
    fun `no pointer keeps the line`() {
        val logo = Logo()
        val line = logo.line
        logo.step(DT)
        assertSame(line, logo.line)
    }

    /* POINTER */

    @Test
    fun `the line joins the anchor and the pointer`() {
        val logo = Logo().apply { pointAt(100.0, -40.0) }
        assertTrue(ANCHOR on logo.line)
        assertTrue(FlatPoint(100.0, -40.0) on logo.line)
    }

    @Test
    fun `a line missing the circle meets it in an imaginary dipole`() {
        val logo = Logo().apply { pointAt(216.0, -216.0) }
        assertTrue(logo.meet.isImaginary)
    }

    @Test
    fun `a line back across the circle meets it for real again`() {
        val logo = Logo().apply {
            pointAt(216.0, -216.0)
            pointAt(100.0, 100.0)
        }
        assertFalse(logo.meet.isImaginary)
    }

    @Test
    fun `the pointer on the anchor keeps the line`() {
        val logo = Logo().apply { pointAt(50.0, 0.0) }
        val line = logo.line
        logo.pointAt(ANCHOR)
        assertEquals(line, logo.line)
    }
}
