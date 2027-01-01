package fromcrackpot.kintsugi.cga.d2.operations.products

import fromcrackpot.kintsugi.cga.assertNear
import fromcrackpot.kintsugi.cga.circle
import fromcrackpot.kintsugi.cga.d2.operations.queries.measures.angleTo
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.Circle
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatPoint
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.Line
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.RoundPoint
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.unaryMinus
import fromcrackpot.kintsugi.cga.flatPoint
import fromcrackpot.kintsugi.cga.imaginaryCircle
import fromcrackpot.kintsugi.cga.line
import fromcrackpot.kintsugi.cga.nonNullRoundPoint
import fromcrackpot.kintsugi.cga.REACH
import fromcrackpot.kintsugi.cga.roundPoint
import fromcrackpot.kintsugi.cga.sweep
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DotTest {

    /*
    RoundPoint <dot> RoundPoint
    */

    @Test
    fun `self-dot of a euclidean round point is zero`() {
        // Euclidean point has radius² = 0, and self-dot = −radius².
        val p = RoundPoint(3.0, 4.0)
        assertEquals(0.0, p dot p)
    }

    @Test
    fun `two euclidean round points dot to minus half d-squared`() {
        // (0,0) and (3,4): d² = 25 → dot = −12.5
        assertEquals(-12.5, RoundPoint(0.0, 0.0) dot RoundPoint(3.0, 4.0))
    }

    @Test
    fun `round-round dot is symmetric`() {
        val a = RoundPoint(1.0, 2.0)
        val b = RoundPoint(-3.0, 5.0)
        assertEquals(a dot b, b dot a)
    }

    @Test
    fun `self-dot of a non-euclidean round point equals minus radius squared`() {
        // RoundPoint(1, 0, 1, 0): radius² = 2·1·0 − 1² − 0² = −1 (imaginary).
        // Self-dot = ax² + ay² − 2·az·aw = 1 + 0 − 0 = 1 = −radius². ✓
        val p = RoundPoint(1.0, 0.0, 1.0, 0.0)
        assertEquals(-p.radius2, p dot p)
    }

    /*
    FlatPoint <dot> FlatPoint
    */

    @Test
    fun `two finite flat points dot to minus half d-squared`() {
        // (0,0) and (3,4): d² = 25 → dot = −12.5
        assertEquals(-12.5, FlatPoint(0.0, 0.0) dot FlatPoint(3.0, 4.0))
    }

    @Test
    fun `self-dot of a finite flat point is zero`() {
        assertEquals(0.0, FlatPoint(7.0, -2.0) dot FlatPoint(7.0, -2.0))
    }

    @Test
    fun `flat-flat dot is symmetric`() {
        val a = FlatPoint(1.0, 2.0)
        val b = FlatPoint(-3.0, 5.0)
        assertEquals(a dot b, b dot a)
    }

    @Test
    fun `at-infinity flat points dot directionally - no distance meaning`() {
        // At-infinity inputs degenerate to px·qx + py·qy.
        val a = FlatPoint(1.0, 0.0, pz = 0.0)
        val b = FlatPoint(2.0, 3.0, pz = 0.0)
        assertEquals(2.0, a dot b)
    }

    @Test
    fun `at-infinity dot finite flat point uses directional form`() {
        val atInf = FlatPoint(1.0, 0.0, pz = 0.0)
        val finite = FlatPoint(3.0, 4.0)
        assertEquals(3.0, atInf dot finite)
        assertEquals(3.0, finite dot atInf)   // either operand at infinity degenerates
    }

    @Test
    fun `flat-flat dot stays exact at large coordinates - difference-first form`() {
        // Same (3, 4) separation as above but 10⁷ from the origin. The retired toRound
        // route computed aw ≈ 5·10¹³ before subtracting (ULP ~10⁻², above SCALE's 10⁻⁴
        // tolerance); the difference-first form's error scales with the separation.
        val a = FlatPoint(1e7, 0.0)
        val b = FlatPoint(1e7 + 3.0, 4.0)
        assertEquals(-12.5, a dot b)
    }

    /*
    FlatPoint <dot> Line
    */

    @Test
    fun `point on the line dots to zero`() {
        // y = 0 line; point (5, 0) lies on it.
        assertEquals(0.0, FlatPoint(5.0, 0.0) dot Line(0.0, 1.0, 0.0))
    }

    @Test
    fun `point off the line dots to nonzero`() {
        // y = 0 line; point (5, 3) is 3 above it.
        assertEquals(3.0, FlatPoint(5.0, 3.0) dot Line(0.0, 1.0, 0.0))
    }

    @Test
    fun `point dot line carries signed-distance information`() {
        // y = 0 line, points on opposite sides should have opposite-signed dots.
        val above = FlatPoint(0.0, 2.0) dot Line(0.0, 1.0, 0.0)
        val below = FlatPoint(0.0, -2.0) dot Line(0.0, 1.0, 0.0)
        assertEquals(-above, below)
    }

    /*
    RoundPoint <dot> Line
    */

    @Test
    fun `round point on the line dots to zero`() {
        // y = 0 line; point (5, 0) lies on it.
        assertEquals(0.0, RoundPoint(5.0, 0.0) dot Line(0.0, 1.0, 0.0))
    }

    @Test
    fun `round point off the line dots to the signed distance`() {
        // y = 0 line; point (5, 3) is 3 above it, (5, -3) is 3 below.
        assertEquals(3.0, RoundPoint(5.0, 3.0) dot Line(0.0, 1.0, 0.0))
        assertEquals(-3.0, RoundPoint(5.0, -3.0) dot Line(0.0, 1.0, 0.0))
    }

    @Test
    fun `round point dot line agrees with the flat form - aw drops out`() {
        // A Line has no e321 component, so aw never participates. A non-lift aw
        // (here a circle center's semantic weight) must not perturb the result.
        val l = Line(3.0, 4.0, -2.0)
        val p = RoundPoint(1.5, -0.5)
        assertEquals(p.toFlat dot l, p dot l)
        val semanticAw = RoundPoint(1.5, -0.5, 1.0, 42.0)
        assertEquals(p dot l, semanticAw dot l)
    }

    @Test
    fun `at-infinity round point dot line uses directional form`() {
        // az = 0 kills the gz term: only the direction-vs-normal dot survives.
        val l = Line(0.0, 1.0, -7.0)                       // y = 7
        assertEquals(0.0, RoundPoint(1.0, 0.0, 0.0, 0.0) dot l)   // direction along the line
        assertEquals(1.0, RoundPoint(0.0, 1.0, 0.0, 0.0) dot l)   // direction along the normal
    }

    /*
    RoundPoint <dot> Circle
    */

    @Test
    fun `euclidean round point on classic circle dots to zero`() {
        // Unit circle at origin; point (1, 0) lies on it.
        val c = Circle(centerX = 0.0, centerY = 0.0, radius = 1.0)
        assertEquals(0.0, RoundPoint(1.0, 0.0) dot c)
    }

    @Test
    fun `euclidean round point inside classic circle has positive dot`() {
        // Unit circle at origin; (0.5, 0) is inside. Expected ½(r² − d²) = ½(1 − 0.25) = 0.375.
        val c = Circle(centerX = 0.0, centerY = 0.0, radius = 1.0)
        assertEquals(0.375, RoundPoint(0.5, 0.0) dot c)
    }

    @Test
    fun `euclidean round point outside classic circle has negative dot`() {
        // Unit circle at origin; (2, 0) is outside. Expected ½(1 − 4) = −1.5.
        val c = Circle(centerX = 0.0, centerY = 0.0, radius = 1.0)
        assertEquals(-1.5, RoundPoint(2.0, 0.0) dot c)
    }

    @Test
    fun `dot with inside-out circle is the negation of dot with classic`() {
        // Same geometric circle, opposite orientation: every component negates → dot negates.
        val classic = Circle(centerX = 0.0, centerY = 0.0, radius = 1.0)        // (0, 0, 0.5, -1)
        val insideOut = Circle(cx = 0.0, cy = 0.0, cz = -0.5, cw = 1.0)          // negated components
        val p = RoundPoint(0.5, 0.0)
        assertEquals(-(p dot classic), p dot insideOut)
    }

    /*
    FlatPoint <dot> Circle
    */

    @Test
    fun `finite flat point dot circle agrees with round-point dot`() {
        // FlatPoint(p) dot Circle should equal FlatPoint(p).toRound dot Circle for finite points.
        val c = Circle(centerX = 1.0, centerY = -2.0, radius = 3.0)
        val p = FlatPoint(0.5, 0.5)
        assertEquals(p.toRound dot c, p dot c)
    }

    @Test
    fun `finite flat point on circle dots to zero`() {
        val c = Circle(centerX = 0.0, centerY = 0.0, radius = 1.0)
        assertEquals(0.0, FlatPoint(0.0, 1.0) dot c)
    }

    @Test
    fun `at-infinity flat point dot circle uses directional form`() {
        // Branch hits px·cx + py·cy without the conformal aw·cw term.
        val c = Circle(centerX = 0.0, centerY = 0.0, radius = 1.0)   // cx=0, cy=0
        // FlatDirection (1, 0): both cx and cy are 0 here → dot is 0.
        assertEquals(0.0, FlatPoint(1.0, 0.0, pz = 0.0) dot c)
    }

    /*
    FlatPoint <dot> RoundPoint
    */

    @Test
    fun `flat point and plain round point dot to minus half d-squared in both orders`() {
        assertEquals(-12.5, FlatPoint(0.0, 0.0) dot RoundPoint(3.0, 4.0))
        assertEquals(-12.5, RoundPoint(3.0, 4.0) dot FlatPoint(0.0, 0.0))
    }

    @Test
    fun `mixed point dot agrees with the flat form on plain points`() = sweep {
        val flatPoint = flatPoint()
        val point = roundPoint()
        assertNear(flatPoint dot point.toFlat, flatPoint dot point, "$flatPoint dot $point")
        assertNear(flatPoint dot point, point dot flatPoint, "$point dot $flatPoint")
    }

    /*
    Line <dot> Line
    */

    @Test
    fun `perpendicular lines dot to zero`() {
        assertEquals(0.0, Line(0.0, 1.0, 0.0) dot Line(1.0, 0.0, 0.0))
    }

    @Test
    fun `a line dots to minus one with itself and to one with its reverse`() {
        val line = Line(0.0, 1.0, -3.0)
        assertEquals(-1.0, line dot line)
        assertEquals(1.0, line dot -line)
    }

    @Test
    fun `line dot line is minus the cosine of the angle between them`() = sweep {
        val a = line()
        val b = line()
        assertNear(-cos((a angleTo b).radians), a dot b, "$a dot $b")
        assertNear(a dot b, b dot a, "$b dot $a")
    }

    /*
    Line <dot> Circle
    */

    @Test
    fun `line through the circle's center dots to zero`() {
        assertEquals(0.0, Line(1.0, 0.0, 0.0) dot Circle(centerX = 0.0, centerY = 0.0, radius = 1.0))
    }

    @Test
    fun `line dot classic circle is minus the signed distance from the center`() {
        // y = 2 with its normal along +y: the center (0, 0) sits at signed distance −2.
        assertEquals(2.0, Line(0.0, 1.0, -2.0) dot Circle(centerX = 0.0, centerY = 0.0, radius = 1.0))
    }

    @Test
    fun `line dot circle reads the circle's center against the line in both orders`() = sweep {
        val line = line()
        val circle = if (nextBoolean()) circle() else imaginaryCircle()
        assertNear(-(circle.center.toFlat dot line), line dot circle, "$line dot $circle")
        assertNear(line dot circle, circle dot line, "$circle dot $line")
        assertNear(-(line dot circle), line dot -circle, "$line dot inside-out $circle")
    }

    /*
    Dipole <dot> Dipole
    */

    @Test
    fun `self-dot of a dipole equals minus radius squared`() {
        val d = RoundPoint(0.0, 0.0) join RoundPoint(2.0, 0.0)
        assertEquals(-1.0, d dot d)
        assertEquals(1.0, d dot -d)
    }

    @Test
    fun `two collinear dipoles dot through their endpoint distances`() {
        // ¼·(|a−e|²·|b−f|² − |a−f|²·|b−e|²) / (|a−b|·|e−f|) = ¼·(9·4 − 16·1) / (2·1)
        val d = RoundPoint(0.0, 0.0) join RoundPoint(2.0, 0.0)
        val e = RoundPoint(3.0, 0.0) join RoundPoint(4.0, 0.0)
        assertEquals(2.5, d dot e)
    }

    @Test
    fun `dipole dot dipole reads the endpoint distances`() = sweep {
        val a = roundPoint()
        val b = roundPoint()
        val e = roundPoint()
        val f = roundPoint()
        val expected = 0.25 * (sq(a, e) * sq(b, f) - sq(a, f) * sq(b, e)) / sqrt(sq(a, b) * sq(e, f))
        assertNear(expected, (a join b) dot (e join f), "${a join b} dot ${e join f}")
        assertNear((a join b) dot (e join f), (e join f) dot (a join b), "${e join f} dot ${a join b}")
    }

    @Test
    fun `dipoles whose endpoints a circle through the first swaps dot to zero`() = sweep {
        val center = flatPoint()
        val radius = nextDouble(REACH / 20, REACH / 2)
        fun at(distance: Double, turn: Double) =
            RoundPoint(center.px + distance * cos(turn), center.py + distance * sin(turn))
        val a = at(radius, nextDouble(0.1, 0.9) * PI)
        val b = at(radius, nextDouble(1.1, 1.9) * PI)
        val turn = nextDouble(0.0, 2 * PI)
        val t = radius * nextDouble(0.5, 0.8)
        val e = at(t, turn)
        val f = at(radius * radius / t, turn)
        assertNear(0.0, (a join b) dot (e join f), "${a join b} dot ${e join f}")
    }

    /*
    Circle <dot> Circle
    */

    @Test
    fun `self-dot of a unit circle equals minus radius squared`() {
        val c = Circle(centerX = 0.0, centerY = 0.0, radius = 1.0)
        assertEquals(-1.0, c dot c)
        assertEquals(-c.radius2, c dot c)
    }

    @Test
    fun `two unitized classic circles dot to half d-squared minus sum of radii squared`() {
        // c1 at (0,0) r=1, c2 at (3,0) r=1: ½(9 − 1 − 1) = 3.5
        val c1 = Circle(centerX = 0.0, centerY = 0.0, radius = 1.0)
        val c2 = Circle(centerX = 3.0, centerY = 0.0, radius = 1.0)
        assertEquals(3.5, c1 dot c2)
    }

    @Test
    fun `circle-circle dot is symmetric`() {
        val c1 = Circle(centerX = 1.0, centerY = 2.0, radius = 0.5)
        val c2 = Circle(centerX = -1.0, centerY = 0.0, radius = 2.0)
        assertEquals(c1 dot c2, c2 dot c1)
    }

    @Test
    fun `concentric circles have negative dot`() {
        // Concentric: d = 0 → ½(0 − r₁² − r₂²) < 0
        val outer = Circle(centerX = 0.0, centerY = 0.0, radius = 2.0)
        val inner = Circle(centerX = 0.0, centerY = 0.0, radius = 1.0)
        assertTrue((outer dot inner) < 0)
    }

    /*
    DUALITY
    */

    @Test
    fun `the dot of two round points is minus the dot of their dual circles`() = sweep {
        val p = nonNullRoundPoint()
        val q = nonNullRoundPoint()
        assertNear(-(dual(p) dot dual(q)), p dot q, "$p dot $q")
    }
}

private fun dual(a: RoundPoint): Circle = Circle(cx = a.ax, cy = a.ay, cz = -a.aw, cw = -a.az)

private fun sq(p: RoundPoint, q: RoundPoint): Double = (p.ax - q.ax) * (p.ax - q.ax) + (p.ay - q.ay) * (p.ay - q.ay)