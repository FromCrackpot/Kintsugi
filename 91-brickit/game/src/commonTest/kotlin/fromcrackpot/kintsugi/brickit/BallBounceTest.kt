package fromcrackpot.kintsugi.brickit

import fromcrackpot.kintsugi.brickit.entities.BALL_SPEED
import fromcrackpot.kintsugi.cga.d2.shapes.composites.Polygon
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatPoint
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatDirection
import fromcrackpot.kintsugi.cga.d2.transforms.T
import fromcrackpot.kintsugi.cga.d2.transforms.composites.times
import fromcrackpot.kintsugi.scenegraph.nodes.composites.PolygonNode
import fromcrackpot.kintsugi.scenegraph.style.ShapeStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val DT = 1.0 / 120

class BallBounceTest {

    private fun world(): BrickIt = BrickIt(
        BrickItAssets(
            wall = emptyList(),
            paddle = PolygonNode(Polygon.Rectangle(FlatPoint(-50.0, -8.0), FlatPoint(50.0, 8.0))),
            ball = PolygonNode(Polygon.Rectangle(FlatPoint(-8.0, -8.0), FlatPoint(8.0, 8.0))),
            ballCharged = ShapeStyle.POLYGON,
            sounds = TEST_SOUNDS,
        ),
        Progress(),
    )

    private fun step(world: BrickIt, dt: Double) = world.step(dt)

    // Ball centroid to (391.5, 0): right edge 0.5 inside the x = 400 wall, one full step from contact.
    private fun BrickIt.placeBallNearRightWall() {
        ball *= T(391.5 - ball.centroid.px, -ball.centroid.py)
    }

    @Test
    fun `wall hit reflects the velocity once and lands the ball strictly inside`() {
        val world = world()
        world.placeBallNearRightWall()
        val v = world.ball.velocity

        step(world, DT)

        val travel = v.px * DT
        val depth = (391.5 + 8.0 + travel) - 400.0
        assertTrue(depth > 0.0, "scenario must penetrate; depth was $depth")
        assertEquals(FlatDirection(-v.px, v.py), world.ball.velocity)
        // Time-exact continuation: overshoot mirrored, ball strictly inside by `depth`.
        assertEquals(FlatPoint(391.5 + travel - 2.0 * depth, v.py * DT), world.ball.centroid)
    }

    @Test
    fun `the ceiling is the score strip's lower edge`() {
        val world = world()
        world.ball *= T(-world.ball.x, 251.0 - world.ball.y) // 1 below the ceiling at y = 260
        world.ball.velocity = FlatDirection(0.0, BALL_SPEED)

        step(world, DT)

        assertEquals(FlatDirection(0.0, -BALL_SPEED), world.ball.velocity)
        assertEquals(FlatPoint(0.0, 253.0 - BALL_SPEED * DT), world.ball.centroid)
    }

    @Test
    fun `zero-dt remainder after a hit does not re-reflect — the ratchet cannot arm`() {
        val world = world()
        world.placeBallNearRightWall()
        step(world, DT)
        val reflected = world.ball.velocity

        repeat(5) {
            step(world, 0.0) // the old double-flip trigger: a penetration surviving into a zero-dt step
            step(world, DT)
            assertEquals(reflected, world.ball.velocity)
            assertTrue(world.ball.vertices.all { vertex -> vertex.px <= 400.0 }, "ball drifted past the wall")
        }
    }

    @Test
    fun `dt = 0 step is harmless`() {
        val world = world()
        // Entities are values, so captured bindings are true snapshots, never mutated by later
        // steps; velocity is captured separately (equality is fact-exclusive).
        val ball = world.ball
        val ballVelocity = world.ball.velocity
        val paddle = world.paddle

        step(world, 0.0)

        assertEquals(ball, world.ball)
        assertEquals(ballVelocity, world.ball.velocity)
        assertEquals(paddle, world.paddle)
    }
}
