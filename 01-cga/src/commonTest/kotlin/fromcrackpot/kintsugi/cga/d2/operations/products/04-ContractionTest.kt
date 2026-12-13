package fromcrackpot.kintsugi.cga.d2.operations.products

import fromcrackpot.kintsugi.cga.assertNear
import fromcrackpot.kintsugi.cga.assertSameShape
import fromcrackpot.kintsugi.cga.circle
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.*
import fromcrackpot.kintsugi.cga.d2.exceptions.DegenerateDipoleException
import fromcrackpot.kintsugi.cga.degenerate
import fromcrackpot.kintsugi.cga.dipole
import fromcrackpot.kintsugi.cga.flatPoint
import fromcrackpot.kintsugi.cga.REACH
import fromcrackpot.kintsugi.cga.line
import fromcrackpot.kintsugi.cga.nonNullRoundPoint
import fromcrackpot.kintsugi.cga.realDipole
import fromcrackpot.kintsugi.cga.roundPoint
import fromcrackpot.kintsugi.cga.round
import fromcrackpot.kintsugi.cga.sweep
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ContractionTest {

    /*
    Line contract RoundPoint => Dipole
    */

    @Test
    fun `line contracted by a point centers the dipole at the perpendicular foot`() {
        // (1,3) against y = 0: foot (1,0), radius² = −3² = −9.
        val d = Line(0.0, 1.0, 0.0) contract RoundPoint(1.0, 3.0)
        assertEquals(RoundPoint(1.0, 0.0, 1.0, -4.0), d.center)
        assertEquals(-9.0, d.radius2)
    }

    @Test
    fun `line contracted by a sized point has minus the squared distance less its own squared radius`() = sweep {
        val line = line()
        val point = nonNullRoundPoint()
        val distance = at(point) dot line
        assertNear(-(distance * distance + point.radius2), (line contract point).radius2, "$point against $line")
    }

    @Test
    fun `line contracted by an imaginary point meets the circle of its radius`() = sweep {
        val line = line()
        val (point, around) = imaginaryPoint()
        assertSameShape(line meet around, line contract point)
    }

    @Test
    fun `point on the line contracts to a zero-radius dipole at itself`() {
        val d = Line(0.0, 1.0, 0.0) contract RoundPoint(3.0, 0.0)
        assertEquals(0.0, d.radius2)
        assertEquals(RoundPoint(3.0, 0.0), d.center)
    }

    @Test
    fun `contracting by a point at infinity collapses the dipole`() {
        assertFailsWith<DegenerateDipoleException> {
            Line(0.0, 1.0, 0.0) contract RoundPoint(1.0, 0.0, 0.0, 0.0)
        }
    }

    /*
    Line contract FlatPoint => RoundDirection
    */

    @Test
    fun `line contracted by a flat point is its running direction at infinity`() {
        // y = 2 runs along (−1, 0); aw carries the pairing gx·py − gy·px = −3.
        val a: RoundDirection = Line(0.0, 1.0, -2.0) contract FlatPoint(3.0, 4.0)
        assertEquals(RoundDirection(-1.0, 0.0, -3.0), a)
    }

    /*
    Line contract Dipole => RoundPoint
    */

    @Test
    fun `line contracted by a dipole lands where it crosses the perpendicular bisector`() {
        // 3x + 4y = 0 crosses the bisector x = 1 of {(0,0),(2,0)} at (1, −3/4).
        val d = RoundPoint(0.0, 0.0) join RoundPoint(2.0, 0.0)
        val a = Line(3.0, 4.0, 0.0) contract d
        assertEquals(RoundPoint(1.0, -0.75, 1.0, 0.0), a)
        assertEquals(a.toFlat, Line(3.0, 4.0, 0.0) meet d.cocarrier)
    }

    @Test
    fun `line contracted by a dipole centers the circle through its endpoints on the line`() = sweep {
        val dipole = realDipole()
        if (degenerate()) {
            val a = flatPoint()
            val parallel = a join FlatPoint(a.px - dipole.attitude.ay, a.py + dipole.attitude.ax)
            assertTrue((parallel contract dipole).isAtInfinity, "$parallel parallels the bisector of $dipole")
            return@sweep
        }
        val line = line()
        val center = line contract dipole
        val size = -center.radius2 / (center.az * center.az)
        assertNear(0.0, center.toFlat dot line, "$center on $line")
        assertNear(size, squaredDistance(center, dipole.start), "start of $dipole from $center")
        assertNear(size, squaredDistance(center, dipole.end), "end of $dipole from $center")
    }

    @Test
    fun `line parallel to the bisector contracts to a point at infinity`() {
        // A vertical line parallels the vertical bisector of a horizontal dipole.
        val d = RoundPoint(0.0, 0.0) join RoundPoint(2.0, 0.0)
        assertTrue((Line(1.0, 0.0, 0.0) contract d).isAtInfinity)
    }

    /*
    Circle contract RoundPoint => Dipole
    */

    @Test
    fun `circle contracted by a point carries the radical axis as its carrier`() {
        // (3,0) against the unit circle: inversion (1/3,0), radical axis x = 5/3.
        val circle = Circle(centerX = 0.0, centerY = 0.0, radius = 1.0)
        val d = circle contract RoundPoint(3.0, 0.0)
        assertEquals(Dipole(3.0, 0.0, -5.0, 0.0, -1.5, 0.0), d)
        assertEquals(Line(3.0, 0.0, -5.0), d.carrier)
    }

    @Test
    fun `point on the circle contracts to a zero-radius dipole at itself`() {
        val circle = Circle(centerX = 0.0, centerY = 0.0, radius = 1.0)
        val d = circle contract RoundPoint(1.0, 0.0)
        assertEquals(0.0, d.radius2)
        assertEquals(RoundPoint(1.0, 0.0), d.center)
    }

    @Test
    fun `circle contracted by a point off it is imaginary`() = sweep {
        val circle = circle()
        if (degenerate()) {
            val turn = nextDouble(-PI, PI)
            val on = RoundPoint(at(circle.center).px + circle.radius * cos(turn), at(circle.center).py + circle.radius * sin(turn))
            assertTrue(round((circle contract on).radius2) == 0.0, "$on on $circle")
            return@sweep
        }
        val point = roundPoint()
        assertTrue((circle contract point).isImaginary, "$point against $circle")
    }

    @Test
    fun `circle contracted by an imaginary point meets the circle of its radius`() = sweep {
        val circle = circle()
        val (point, around) = imaginaryPoint()
        assertSameShape(circle meet around, circle contract point)
    }

    @Test
    fun `contracting by the center sends the radical axis to infinity`() {
        val circle = Circle(centerX = 0.0, centerY = 0.0, radius = 1.0)
        assertTrue((circle contract RoundPoint(0.0, 0.0)).isAtInfinity)
    }

    /*
    Circle contract FlatPoint => RoundDirection
    */

    @Test
    fun `circle contracted by a flat point is the tangent bearing at infinity`() {
        // At (3,0)'s bearing the unit circle runs along (0, −1); the point's own radial is (1,0).
        val a: RoundDirection = Circle(centerX = 0.0, centerY = 0.0, radius = 1.0) contract FlatPoint(3.0, 0.0)
        assertEquals(RoundDirection(0.0, -3.0), a)
    }

    @Test
    fun `flat point on the circle contracts to the tangent direction there`() {
        val a = Circle(centerX = 0.0, centerY = 0.0, radius = 1.0) contract FlatPoint(0.0, 1.0)
        assertEquals(RoundDirection(1.0, 0.0), a)
    }

    /*
    Circle contract Dipole => RoundPoint
    */

    @Test
    fun `circle contracted by a dipole lands on the bisector with a vanishing pairing`() {
        // Unit circle against the vertical dipole {(1,0),(1,2)}: result on the bisector y = 1.
        val d = RoundPoint(1.0, 0.0) join RoundPoint(1.0, 2.0)
        val circle = Circle(centerX = 0.0, centerY = 0.0, radius = 1.0)
        val a = circle contract d
        assertEquals(RoundPoint(1.0, 1.0, 1.0, 0.5), a)
        assertEquals(0.0, a dot circle)
    }

    @Test
    fun `circle contracted by a dipole centers the circle through its endpoints crossing it at right angles`() = sweep {
        val dipole = realDipole()
        if (degenerate()) {
            val s = nextDouble(-2.0, 2.0)
            val a = at(dipole.start)
            val b = at(dipole.end)
            val onCarrier = Circle(a.px + s * (b.px - a.px), a.py + s * (b.py - a.py), nextDouble(1.0, 500.0))
            assertTrue((onCarrier contract dipole).isAtInfinity, "$onCarrier centered on the carrier of $dipole")
            return@sweep
        }
        val circle = circle()
        val center = circle contract dipole
        val size = -center.radius2 / (center.az * center.az)
        assertNear(size, squaredDistance(center, dipole.start), "start of $dipole from $center")
        assertNear(size, squaredDistance(center, dipole.end), "end of $dipole from $center")
        assertNear(circle.radius2 + size, squaredDistance(center, circle.center), "$center against $circle")
    }

    @Test
    fun `circle centered on the carrier contracts to a point at infinity`() {
        val d = RoundPoint(1.0, 0.0) join RoundPoint(1.0, 2.0)
        val circle = Circle(centerX = 1.0, centerY = 5.0, radius = 1.0)
        assertTrue((circle contract d).isAtInfinity)
    }

    /*
    Dipole contract RoundPoint => RoundPoint
    */

    @Test
    fun `dipole contracted by a point centers the swap circle with its squared radius negated`() {
        // O = (−½, 0) on the carrier: OA·OB = OP² = 5/4.
        val a = (RoundPoint(0.0, 0.0) join RoundPoint(2.0, 0.0)) contract RoundPoint(0.0, 1.0)
        assertEquals(RoundPoint(-0.5, 0.0, 1.0, -0.5), a)
        assertEquals(-1.25, a.radius2)
    }

    @Test
    fun `point on the bisector contracts to a point at infinity`() {
        val d = RoundPoint(0.0, 0.0) join RoundPoint(2.0, 0.0)
        assertTrue((d contract RoundPoint(1.0, 1.0)).isAtInfinity)
    }

    /*
    FlatPoint contract RoundPoint => RoundPoint
    */

    @Test
    fun `flat point contracted by a point keeps its position sized by minus the squared distance`() {
        val a = FlatPoint(3.0, 0.0) contract RoundPoint(1.0, 0.0)
        assertEquals(RoundPoint(3.0, 0.0, 1.0, 2.5), a)
        assertEquals(-4.0, a.radius2)
    }

    @Test
    fun `coincident operands contract to the plain point itself`() {
        assertEquals(RoundPoint(3.0, 0.0), FlatPoint(3.0, 0.0) contract RoundPoint(3.0, 0.0))
    }

    /*
    DUALITY
    */

    @Test
    fun `every contraction is the right antidual of the expansion with swapped operands`() = sweep {
        val flatPoint = flatPoint()
        val point = roundPoint()
        val line = line()
        val circle = circle()
        val dipole = dipole()
        assertSameShape(point expand line, antidual(line contract point))
        assertSameShape(flatPoint expand line, antidual(line contract flatPoint))
        assertSameShape(point expand circle, antidual(circle contract point))
        assertSameShape(flatPoint expand circle, antidual(circle contract flatPoint))
        // A RoundPoint result is unitized by its signed az, so its antidual keeps no orientation.
        assertSameShape((point expand flatPoint).canonical, antidual(flatPoint contract point).canonical)
        assertSameShape((dipole expand line).canonical, antidual(line contract dipole).canonical)
        assertSameShape((point expand dipole).canonical, antidual(dipole contract point).canonical)
        assertSameShape((dipole expand circle).canonical, antidual(circle contract dipole).canonical)
    }
}

private fun antidual(a: RoundPoint): Circle = Circle(cx = -a.ax, cy = -a.ay, cz = a.aw, cw = a.az)

private fun antidual(a: RoundDirection): Line = Line(gx = -a.ax, gy = -a.ay, gz = a.aw)

private fun antidual(d: Dipole): Dipole = Dipole(gx = -d.gy, gy = d.gx, gz = -d.pz, px = d.py, py = -d.px, pz = d.gz)

private fun Random.imaginaryPoint(): Pair<RoundPoint, Circle> {
    val center = flatPoint()
    val radius = nextDouble(1.0, REACH / 2)
    val lift = (center.px * center.px + center.py * center.py - radius * radius) / 2
    return RoundPoint(center.px, center.py, 1.0, lift) to Circle(centerX = center.px, centerY = center.py, radius = radius)
}

private fun at(point: RoundPoint): FlatPoint = FlatPoint(point.ax / point.az, point.ay / point.az)

private fun squaredDistance(a: RoundPoint, b: RoundPoint): Double {
    val p = at(a)
    val q = at(b)
    return (p.px - q.px) * (p.px - q.px) + (p.py - q.py) * (p.py - q.py)
}
