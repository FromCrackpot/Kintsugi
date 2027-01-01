package fromcrackpot.kintsugi.cga.d2.operations.products

import fromcrackpot.kintsugi.cga.d2.shapes.primitives.Circle
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.Dipole
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatPoint
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.Line
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.RoundPoint

/*
FLAT POINT
 */

/**
 * `FlatPoint dot FlatPoint => Double`<br>
 * Returns the raw inner product of two flat points. It is `−½·d²` for finite points `d` apart, so
 * zero when they coincide.
 *
 * - At infinity there is no distance reading. The value is the plain dot of the carried vectors.
 *
 * @receiver The left flat point.
 * @param other The right flat point.
 * @return The raw inner product.
 */
public infix fun FlatPoint.dot(other: FlatPoint): Double {
    // a·b = −½‖a−b‖², evaluated difference-first: the error scales with the separation.
    // Not via toRound: its lift aw = (px²+py²)/2 loses O(coord²·ε) to cancellation first.
    if (this.isAtInfinity || other.isAtInfinity)
        return this.px * other.px + this.py * other.py + 0.0

    val dx = this.px - other.px
    val dy = this.py - other.py
    return -0.5 * (dx * dx + dy * dy) + 0.0
}

/**
 * `FlatPoint dot RoundPoint => Double`<br>
 * Returns the raw inner product of the flat point and the round point. It is `−½·d²` for points `d`
 * apart, so zero when two finite positions coincide.
 *
 * - The `−½·d²` reading holds for a plain round point. A point carrying its own `aw` shifts the value.
 * - At infinity there is no distance reading.
 *
 * @receiver The flat point.
 * @param point The round point.
 * @return The raw inner product.
 */
public infix fun FlatPoint.dot(point: RoundPoint): Double = this.toRound dot point

/**
 * `FlatPoint dot Line => Double`<br>
 * Returns the line's equation evaluated at the point. The result is the raw signed distance to
 * the line, zero on it.
 *
 * - Positive on the side the line's normal points toward.
 * - A direction at infinity dots with the normal instead. The result is zero when it runs along the line.
 *
 * @receiver The point to evaluate at.
 * @param line The line whose equation is evaluated.
 * @return The raw signed value.
 */
public infix fun FlatPoint.dot(line: Line): Double =
    // F ∨ L (grades 2+3 → 1) = −(px·gx + py·gy + pz·gz)·e4, the only component the
    // right-complement pairing keeps. Returned negated.
    this.px * line.gx + this.py * line.gy + this.pz * line.gz

/**
 * `FlatPoint dot Circle => Double`<br>
 * Returns the raw probe `½·(r² − d²)` of the point against a classic circle: positive inside,
 * zero on the circle, negative outside.
 *
 * - An inside-out circle flips the sign. An imaginary classic circle probes negative everywhere.
 *
 * @receiver The point to probe with.
 * @param circle The circle probed against.
 * @return The raw probe value.
 */
public infix fun FlatPoint.dot(circle: Circle): Double =
    // Lift via toRound: the strict grade-2 𝐆 dot is the constant −pz1·pz2 (no distance info)
    // and F ∨ C isn't a scalar.
    this.toRound dot circle

/*
ROUND POINT
 */

/**
 * `RoundPoint dot RoundPoint => Double`<br>
 * Returns the raw inner product of two round points. It is `−½·d²` for points `d` apart, so zero
 * when two finite positions coincide.
 *
 * - The `−½·d²` reading holds for plain lifted points. A point carrying its own `aw` shifts the value.
 *
 * @receiver The left round point.
 * @param other The right round point.
 * @return The raw inner product.
 */
public infix fun RoundPoint.dot(other: RoundPoint): Double =
    this.ax * other.ax + this.ay * other.ay - this.az * other.aw - this.aw * other.az

/**
 * `RoundPoint dot FlatPoint => Double`<br>
 * Returns the raw inner product of the round point and the flat point. It is `−½·d²` for points `d`
 * apart, so zero when two finite positions coincide.
 *
 * - The `−½·d²` reading holds for a plain round point. A point carrying its own `aw` shifts the value.
 * - At infinity there is no distance reading.
 *
 * @receiver The round point.
 * @param flatPoint The flat point.
 * @return The raw inner product.
 */
public infix fun RoundPoint.dot(flatPoint: FlatPoint): Double = flatPoint dot this

/**
 * `RoundPoint dot Line => Double`<br>
 * Returns the line's equation evaluated at the point. The result is the raw signed distance to
 * the line, zero on it.
 *
 * - Positive on the side the line's normal points toward.
 * - A direction at infinity dots with the normal instead. The result is zero when it runs along the line.
 *
 * @receiver The point to evaluate at.
 * @param line The line whose equation is evaluated.
 * @return The raw signed value.
 */
public infix fun RoundPoint.dot(line: Line): Double =
    // Antiwedge R ∨ L (grades 1+3 = n) under the same right-complement pairing as
    // RoundPoint ∨ Circle.
    this.ax * line.gx + this.ay * line.gy + this.az * line.gz

/**
 * `RoundPoint dot Circle => Double`<br>
 * Returns the raw probe `½·(r² − d²)` of the point against a classic circle: positive inside,
 * zero on the circle, negative outside.
 *
 * - An inside-out circle flips the sign. An imaginary classic circle probes negative everywhere.
 *
 * @receiver The point to probe with.
 * @param circle The circle probed against.
 * @return The raw probe value.
 */
public infix fun RoundPoint.dot(circle: Circle): Double =
    // Antiwedge R ∨ C (grades 1+3 = n, so the strict 𝐆 dot is zero): right-complement pairing
    // e1↔e423, e2↔e431, e3↔e412, e4↔e321 with all-positive signs.
    circle.cx * this.ax + circle.cy * this.ay + circle.cz * this.az + circle.cw * this.aw

/*
LINE
 */

/**
 * `Line dot Line => Double`<br>
 * Returns the raw inner product of two lines. It is zero when they cross at right angles.
 *
 * - Reversing either line negates the value.
 *
 * @receiver The first line.
 * @param other The second line.
 * @return The raw inner product, minus the cosine of the angle between the lines' normals.
 */
public infix fun Line.dot(other: Line): Double =
    -(this.gx * other.gx + this.gy * other.gy) + 0.0

/**
 * `Line dot Circle => Double`<br>
 * Returns the raw inner product of the line and the circle. It is zero when the line runs through
 * the circle's center, crossing it at right angles.
 *
 * - Reversing the line, or flipping the circle inside-out, negates the value.
 *
 * @receiver The line.
 * @param circle The circle.
 * @return The raw inner product, minus the signed distance from a classic circle's center to the line.
 */
public infix fun Line.dot(circle: Circle): Double =
    // Strict grade-3 𝐆 dot with the line's e321 weight at zero.
    -(this.gx * circle.cx + this.gy * circle.cy) + this.gz * circle.cw + 0.0

/*
DIPOLE
 */

/**
 * `Dipole dot Dipole => Double`<br>
 * Returns the raw inner product of two dipoles. It is zero when a circle through the first dipole's
 * endpoints swaps the second's under inversion.
 *
 * - Reversing either dipole negates the value.
 *
 * @receiver The first dipole.
 * @param other The second dipole.
 * @return The raw inner product, minus the squared radius for a dipole with itself.
 */
public infix fun Dipole.dot(other: Dipole): Double =
    // Strict grade-2 𝐆 dot: e23↔e42 = +1, e31↔e41 = −1, e12·e12 = +1, e43·e43 = −1.
    this.gx * other.py + this.py * other.gx - this.gy * other.px - this.px * other.gy +
        this.gz * other.gz - this.pz * other.pz + 0.0

/*
CIRCLE
 */

/**
 * `Circle dot Line => Double`<br>
 * Returns the raw inner product of the circle and the line. It is zero when the line runs through
 * the circle's center, crossing it at right angles.
 *
 * - Reversing the line, or flipping the circle inside-out, negates the value.
 *
 * @receiver The circle.
 * @param line The line.
 * @return The raw inner product, minus the signed distance from a classic circle's center to the line.
 */
public infix fun Circle.dot(line: Line): Double = line dot this

/**
 * `Circle dot Circle => Double`<br>
 * Returns the raw inner product of two circles. It is zero exactly when they cross at right angles.
 *
 * - Flipping one operand inside-out negates the value.
 *
 * @receiver The left circle.
 * @param other The right circle.
 * @return The raw inner product, `½·(d² − r₁² − r₂²)` for classic circles `d` apart.
 */
public infix fun Circle.dot(other: Circle): Double =
    // Strict grade-3 𝐆 dot: e423·e423 = e431·e431 = −1, e321↔e412 = +1.
    -(this.cx * other.cx + this.cy * other.cy) + this.cz * other.cw + this.cw * other.cz
