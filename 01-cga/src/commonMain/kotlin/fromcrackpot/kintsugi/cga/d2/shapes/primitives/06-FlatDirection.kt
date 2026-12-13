package fromcrackpot.kintsugi.cga.d2.shapes.primitives

import fromcrackpot.kintsugi.cga.Angle
import fromcrackpot.kintsugi.cga.cached
import fromcrackpot.kintsugi.cga.d2.exceptions.FiniteFlatDirectionException
import kotlin.math.atan2

/**
 * A free vector, with magnitude and orientation but no position. It is the [FlatPoint] refinement
 * guaranteed to lie at infinity, and the flat counterpart of [RoundDirection].
 *
 * - Its weight is exact `0.0`, so no operation can leak a position back in.
 * - Equals a plain [FlatPoint] with the same components. [FlatPoint.toFlatDirection] converts one.
 *
 * @constructor Builds the free vector `(dx, dy)`. The zero direction is legal.
 * @param dx The `e41` component: the vector's x-extent.
 * @param dy The `e42` component: the vector's y-extent.
 */
public class FlatDirection(dx: Double, dy: Double) : FlatPoint(dx, dy, pz = 0.0) {

    /**
     * The raw polar angle of this free vector from the positive X direction, in `(−180°, 180°]`.
     * The zero direction answers `0`.
     */
    public val angle: Angle get() = Angle(atan2(py, px))

    override val toRound: RoundDirection by cached { RoundDirection(px, py) }

    /**
     * Returns this object rebuilt around the replacement geometry [flatPoint], keeping the
     * at-infinity guarantee.
     *
     * @param flatPoint The replacement geometry, a flat point at infinity.
     * @return The replacement geometry as a direction.
     * @throws FiniteFlatDirectionException when [flatPoint] is finite.
     */
    override fun copy(flatPoint: FlatPoint): FlatDirection = flatPoint.toFlatDirection
}

/**
 * `FlatDirection + FlatDirection => FlatDirection`<br>
 * Returns the raw vector sum of the two free vectors, applying both displacements together.
 *
 * @receiver The left direction.
 * @param other The direction added to this one.
 * @return The sum.
 */
public operator fun FlatDirection.plus(other: FlatDirection): FlatDirection =
    FlatDirection(px + other.px, py + other.py)

/**
 * `FlatDirection - FlatDirection => FlatDirection`<br>
 * Returns the raw vector difference of the two free vectors. It is this displacement with [other] undone.
 *
 * @receiver The left direction.
 * @param other The direction subtracted from this one.
 * @return The difference.
 */
public operator fun FlatDirection.minus(other: FlatDirection): FlatDirection =
    FlatDirection(px - other.px, py - other.py)

/**
 * `-FlatDirection => FlatDirection`<br>
 * Returns the opposite free vector, with the same length and the reversed heading.
 *
 * @receiver The direction to negate.
 * @return The negated direction.
 */
public operator fun FlatDirection.unaryMinus(): FlatDirection = FlatDirection(-px, -py)

/**
 * `FlatDirection * Double => FlatDirection`<br>
 * Returns the free vector with both components multiplied by [scalar], raw. A negative [scalar]
 * also reverses the heading.
 *
 * @receiver The direction to scale.
 * @param scalar The factor applied to both components.
 * @return The scaled direction.
 */
public operator fun FlatDirection.times(scalar: Double): FlatDirection =
    FlatDirection(px * scalar, py * scalar)
