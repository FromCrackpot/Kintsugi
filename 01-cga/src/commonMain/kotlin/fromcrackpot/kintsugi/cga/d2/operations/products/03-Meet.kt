package fromcrackpot.kintsugi.cga.d2.operations.products

import fromcrackpot.kintsugi.cga.d2.shapes.primitives.*
import fromcrackpot.kintsugi.cga.d2.shapes.composites.Segment
import fromcrackpot.kintsugi.cga.d2.exceptions.DegenerateDipoleException
// Upward reach by design. The `d2/` tiers are a reading order, not a dependency DAG.
import fromcrackpot.kintsugi.cga.d2.operations.queries.predicates.on

/*
FLAT POINT
 */

/**
 * `FlatPoint meet Circle => RoundPoint`<br>
 * Returns the flat point's position as a round point sized by the circle. Its squared radius is
 * the circle's squared radius minus the squared distance to the circle's center.
 *
 * @receiver The flat point placing the result.
 * @param circle The circle sizing the result.
 * @return The raw round point, real inside the circle, zero-radius on it and imaginary outside.
 */
public infix fun FlatPoint.meet(circle: Circle): RoundPoint = circle meet this

/*
LINE
 */

/**
 * `Line meet Line => FlatPoint`<br>
 * Returns the point where the two lines cross. Parallel lines meet at infinity, along their shared
 * direction.
 *
 * - Coincident lines give the all-zero flat point, not an error.
 *
 * @receiver The first line.
 * @param other The second line.
 * @return The raw crossing point.
 */
public infix fun Line.meet(other: Line): FlatPoint = FlatPoint(
    px = this.gz * other.gy - this.gy * other.gz, // e41
    py = this.gx * other.gz - this.gz * other.gx, // e42
    pz = this.gy * other.gx - this.gx * other.gy  // e43
)

/**
 * `Line meet Circle => Dipole`<br>
 * Returns the dipole of the two points where the line crosses the circle. It is imaginary when the
 * line misses.
 *
 * - Tangency gives a zero-radius dipole centered at the tangent point, never an error.
 * - `Circle meet Line` negates every component. The crossing points stay, the orientation flips.
 *
 * @receiver The line.
 * @param circle The circle.
 * @return The raw dipole with the crossing points as endpoints.
 * @throws DegenerateDipoleException when the line is all-zero, for example the `join` of two coincident points.
 */
public infix fun Line.meet(circle: Circle): Dipole = Dipole(
    gx = this.gx * circle.cw, // e23
    gy = this.gy * circle.cw, // e31
    gz = this.gz * circle.cw, // e12

    px = this.gz * circle.cy - this.gy * circle.cz, // e41
    py = this.gx * circle.cz - this.gz * circle.cx, // e42
    pz = this.gy * circle.cx - this.gx * circle.cy  // e43
)

/**
 * `Line meet Dipole => RoundPoint`<br>
 * Returns the point where the line crosses the dipole's carrier.
 *
 * - The result is sized: real between the dipole's endpoints, zero-radius at one, imaginary beyond.
 * - Parallel carriers give a round point at infinity.
 *
 * @receiver The line.
 * @param dipole The dipole whose carrier is crossed.
 * @return The raw round point at the crossing.
 */
public infix fun Line.meet(dipole: Dipole): RoundPoint = RoundPoint(
    ax = this.gz * dipole.gy - this.gy * dipole.gz,                            // e1
    ay = this.gx * dipole.gz - this.gz * dipole.gx,                            // e2
    az = this.gy * dipole.gx - this.gx * dipole.gy,                            // e3
    aw = -(this.gx * dipole.px + this.gy * dipole.py + this.gz * dipole.pz),   // e4
)

/**
 * `Line meet Segment => RoundPoint?`<br>
 * Returns the point where the line crosses the segment, or `null` when it misses.
 *
 * - A parallel or collinear line answers `null`.
 *
 * @receiver The line.
 * @param segment The segment.
 * @return The raw crossing point, or `null` when none lies within the segment, endpoints included.
 */
public infix fun Line.meet(segment: Segment): RoundPoint? =
    // `!isAtInfinity` is not redundant with `!isImaginary`. Parallel carriers land imaginary, but a
    // collinear line zeroes every component (radius² = 0) and would pass the realness gate alone.
    (this meet segment.toDipole).takeIf { !it.isAtInfinity && !it.isImaginary }

/*
DIPOLE
 */

/**
 * `Dipole meet Line => RoundPoint`<br>
 * Returns the point where the dipole's carrier crosses the line.
 *
 * - The result is sized: real between the dipole's endpoints, zero-radius at one, imaginary beyond.
 * - Parallel carriers give a round point at infinity.
 *
 * @receiver The dipole whose carrier is crossed.
 * @param line The line.
 * @return The raw round point at the crossing.
 */
public infix fun Dipole.meet(line: Line): RoundPoint = line meet this

/**
 * `Dipole meet Circle => RoundPoint`<br>
 * Returns the center of the circle that crosses the given circle at right angles and swaps the
 * dipole's endpoints under inversion. It carries that circle's squared radius, negated.
 *
 * - The result lies on the dipole's carrier. It is real between the endpoints, zero-radius at one.
 * - A circle through both endpoints gives the all-zero round point, not an error.
 *
 * @receiver The dipole whose endpoints the result swaps.
 * @param circle The circle crossed at right angles.
 * @return The raw round point, at infinity when the circle's center is equidistant from the endpoints.
 */
public infix fun Dipole.meet(circle: Circle): RoundPoint = circle meet this

/*
CIRCLE
 */

/**
 * `Circle meet FlatPoint => RoundPoint`<br>
 * Returns the flat point's position as a round point sized by the circle. Its squared radius is
 * the circle's squared radius minus the squared distance to the circle's center.
 *
 * @receiver The circle sizing the result.
 * @param flatPoint The flat point placing the result.
 * @return The raw round point, real inside the circle, zero-radius on it and imaginary outside.
 */
public infix fun Circle.meet(flatPoint: FlatPoint): RoundPoint = RoundPoint(
    ax = this.cw * flatPoint.px,                                                        // e1
    ay = this.cw * flatPoint.py,                                                        // e2
    az = this.cw * flatPoint.pz,                                                        // e3
    aw = -(this.cx * flatPoint.px + this.cy * flatPoint.py + this.cz * flatPoint.pz),   // e4
)

/**
 * `Circle meet Line => Dipole`<br>
 * Returns the dipole of the two points where the circle crosses the line. It is imaginary when
 * they miss.
 *
 * - Negates `Line meet Circle`. The crossing points stay, the orientation flips.
 *
 * @receiver The circle.
 * @param line The line.
 * @return The raw dipole with the crossing points as endpoints.
 * @throws DegenerateDipoleException when [line] is all-zero, for example the `join` of two coincident points.
 */
public infix fun Circle.meet(line: Line): Dipole = Dipole(
    gx = -this.cw * line.gx, // e23
    gy = -this.cw * line.gy, // e31
    gz = -this.cw * line.gz, // e12

    px = this.cz * line.gy - this.cy * line.gz, // e41
    py = this.cx * line.gz - this.cz * line.gx, // e42
    pz = this.cy * line.gx - this.cx * line.gy  // e43
)

/**
 * `Circle meet Circle => Dipole`<br>
 * Returns the dipole of the two points where the circles cross. It is imaginary when they don't
 * touch.
 *
 * - Tangent circles give a zero-radius dipole. Concentric ones give a raw dipole at infinity.
 * - Swapping the operands negates every component. The points stay, the orientation flips.
 *
 * @receiver The first circle.
 * @param other The second circle.
 * @return The raw dipole with the crossing points as endpoints.
 * @throws DegenerateDipoleException when the circles coincide, in either orientation.
 */
public infix fun Circle.meet(other: Circle): Dipole = Dipole(
    gx = this.cx * other.cw - this.cw * other.cx, // e23
    gy = this.cy * other.cw - this.cw * other.cy, // e31
    gz = this.cz * other.cw - this.cw * other.cz, // e12

    px = this.cz * other.cy - this.cy * other.cz, // e41
    py = this.cx * other.cz - this.cz * other.cx, // e42
    pz = this.cy * other.cx - this.cx * other.cy  // e43
)

/**
 * `Circle meet Dipole => RoundPoint`<br>
 * Returns the center of the circle that crosses this circle at right angles and swaps the dipole's
 * endpoints under inversion. It carries that circle's squared radius, negated.
 *
 * - The result lies on the dipole's carrier. It is real between the endpoints, zero-radius at one.
 * - A circle through both endpoints gives the all-zero round point, not an error.
 *
 * @receiver The circle crossed at right angles.
 * @param dipole The dipole whose endpoints the result swaps.
 * @return The raw round point, at infinity when the circle's center is equidistant from the endpoints.
 */
public infix fun Circle.meet(dipole: Dipole): RoundPoint = RoundPoint(
    ax = this.cz * dipole.gy - this.cy * dipole.gz + this.cw * dipole.px,       // e1
    ay = this.cx * dipole.gz - this.cz * dipole.gx + this.cw * dipole.py,       // e2
    az = this.cy * dipole.gx - this.cx * dipole.gy + this.cw * dipole.pz,       // e3
    aw = -(this.cx * dipole.px + this.cy * dipole.py + this.cz * dipole.pz),    // e4
)

/*
SEGMENT
 */

/**
 * `Segment meet Line => RoundPoint?`<br>
 * Returns the point where the line crosses the segment, or `null` when it misses.
 *
 * @receiver The segment.
 * @param line The line.
 * @return The raw crossing point, or `null`.
 */
public infix fun Segment.meet(line: Line): RoundPoint? = line meet this

/**
 * `Segment meet Segment => RoundPoint?`<br>
 * Returns the point where the two segments cross, or `null` when they don't.
 *
 * - A collinear overlap answers `null`, since it is not a point.
 *
 * @receiver The first segment.
 * @param other The second segment.
 * @return The raw crossing point, or `null` when none lies within both segments, endpoints included.
 */
public infix fun Segment.meet(other: Segment): RoundPoint? =
    // The meet's realness encodes bounds wrt `other`'s dipole only, so the receiver's side
    // needs its own `on` probe.
    (this.carrier meet other)?.takeIf { it on this }
