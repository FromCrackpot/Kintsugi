package fromcrackpot.kintsugi.brickit

import androidx.compose.ui.input.key.Key
import fromcrackpot.kintsugi.brickit.entities.BALL_SPEED
import fromcrackpot.kintsugi.brickit.entities.BRICK_FRAGMENTS
import fromcrackpot.kintsugi.cga.d2.shapes.composites.Polygon
import fromcrackpot.kintsugi.cga.d2.shapes.composites.split
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatDirection
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatPoint
import fromcrackpot.kintsugi.cga.d2.transforms.T
import fromcrackpot.kintsugi.cga.d2.transforms.composites.times
import fromcrackpot.kintsugi.gameengine.Restart
import fromcrackpot.kintsugi.gameengine.input.Input
import fromcrackpot.kintsugi.scenegraph.nodes.GroupNode
import fromcrackpot.kintsugi.scenegraph.nodes.composites.PolygonNode
import fromcrackpot.kintsugi.scenegraph.nodes.flattenShapes
import fromcrackpot.kintsugi.scenegraph.style.Color
import fromcrackpot.kintsugi.scenegraph.style.ShapeStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

private const val DT = 1.0 / 120

class BrickDestructionTest {

    // Bricks: gold spans x [-100, -40],
    // normal x [-30, 30], steel x [40, 100]; all at y [105, 135].
    private fun world(
        wall: List<PolygonNode> = listOf(
            PolygonNode(Polygon.Rectangle(FlatPoint(-100.0, 105.0), FlatPoint(-40.0, 135.0)), tags = setOf("brick", "gold")),
            PolygonNode(Polygon.Rectangle(FlatPoint(-30.0, 105.0), FlatPoint(30.0, 135.0)), ShapeStyle.POLYGON.copy(fill = Color.WHITE)),
            PolygonNode(Polygon.Rectangle(FlatPoint(40.0, 105.0), FlatPoint(100.0, 135.0)), tags = setOf("brick", "steel")),
        ),
        progress: Progress = Progress(),
    ): BrickIt = BrickIt(
        BrickItAssets(
            wall = wall,
            paddle = PolygonNode(Polygon.Rectangle(FlatPoint(-50.0, -8.0), FlatPoint(50.0, 8.0))),
            ball = PolygonNode(Polygon.Rectangle(FlatPoint(-8.0, -8.0), FlatPoint(8.0, 8.0))),
            ballCharged = ShapeStyle.POLYGON,
            sounds = TEST_SOUNDS,
        ),
        progress,
    )

    private fun step(world: BrickIt, dt: Double) = world.step(dt)

    // Ball centroid to (x, 96.5): top edge 0.5 below the bricks' bottom face at y = 105, one
    // full step from contact; velocity straight up so only the aimed brick is hit.
    private fun BrickIt.aimBallUpAt(x: Double) {
        ball *= T(x - ball.centroid.px, 96.5 - ball.centroid.py)
        ball.velocity = FlatDirection(0.0, BALL_SPEED)
    }

    @Test
    fun `a normal brick dies on contact — removed by identity - ball reflected`() {
        val world = world()
        val target = world.bricks.children.first { !it.steel && !it.gold }
        val steel = world.bricks.children.first { it.steel }
        world.aimBallUpAt(0.0)

        step(world, DT)

        val travel = BALL_SPEED * DT
        val depth = (96.5 + 8.0 + travel) - 105.0
        assertTrue(depth > 0.0, "scenario must penetrate; depth was $depth")
        assertTrue(world.bricks.children.none { it === target }, "the hit brick left the wall")
        assertTrue(world.bricks.children.any { it === steel }, "the unhit brick stayed")
        assertEquals(FlatDirection(0.0, -BALL_SPEED), world.ball.velocity)
        // Time-exact continuation: overshoot mirrored, ball strictly below the wall by `depth`.
        assertEquals(FlatPoint(0.0, 96.5 + travel - 2.0 * depth), world.ball.centroid)
    }

    @Test
    fun `a destroyed brick explodes into its split - in its style - drawn over the scene`() {
        val world = world()
        val target = world.bricks.children.first { !it.steel && !it.gold }
        world.aimBallUpAt(0.0)
        step(world, DT)
        val debris = world.root.children.last() as GroupNode
        val expected = target.split(BRICK_FRAGMENTS).map { PolygonNode(it, target.style) }
        assertEquals(expected, debris.flattenShapes(), "the pieces fly as split, in the brick's style")
    }

    @Test
    fun `a steel brick deflects and survives`() {
        val world = world()
        val steel = world.bricks.children.first { it.steel }
        world.aimBallUpAt(70.0)

        step(world, DT)

        val travel = BALL_SPEED * DT
        val depth = (96.5 + 8.0 + travel) - 105.0
        assertTrue(world.bricks.children.any { it === steel }, "steel survived the hit")
        assertEquals(3, world.bricks.children.size, "nothing left the wall")
        assertEquals(FlatDirection(0.0, -BALL_SPEED), world.ball.velocity)
        assertEquals(FlatPoint(70.0, 96.5 + travel - 2.0 * depth), world.ball.centroid)
    }

    /* WIN */

    private fun completed(progress: Progress = Progress()) = world(progress = progress).apply {
        aimBallUpAt(-70.0)
        step(this, DT)
    }

    @Test
    fun `a gold brick explodes the whole wall at once`() {
        val wall = world().bricks.children
        val world = completed()

        assertTrue(world.bricks.children.isEmpty(), "every brick left the wall")
        val expected = wall.flatMap { brick -> brick.split(BRICK_FRAGMENTS).map { PolygonNode(it, brick.style) } }
        assertEquals(expected, (world.root.children.last() as GroupNode).flattenShapes(), "every brick's split is in flight")
    }

    @Test
    fun `a completed level holds the ball and the paddle still`() {
        val world = completed()
        val (ball, paddle) = world.ball to world.paddle

        repeat(240) { world.step(DT, Input.of(keysDown = setOf(Key.DirectionRight))) }

        assertSame(ball, world.ball)
        assertSame(paddle, world.paddle)
    }

    @Test
    fun `the win waits for the last piece of the burst`() {
        val world = completed()
        assertNull(world.win)

        while (world.root.children.last() is GroupNode) {
            assertNull(world.win, "pieces are still in flight")
            step(world, DT)
        }
        repeat(12) { step(world, DT) }

        assertNotNull(world.win, "a tenth of a second later at most")
    }

    @Test
    fun `a completed level restarts only on next level`() {
        val world = completed()
        step(world, 60.0)

        world.nextLevel()

        assertFailsWith<Restart> { step(world, DT) }
    }

    /* LEVELS */

    @Test
    fun `a completed level moves on to the next - the last one back to the first`() {
        val progress = Progress()
        val played = List(LEVELS.size + 1) {
            progress.level.also { level ->
                val world = completed(progress)
                assertEquals(level, progress.level, "the level stays until the player moves on")
                world.nextLevel()
                assertFailsWith<Restart> { step(world, DT) }
            }
        }

        assertEquals(LEVELS.indices + 0, played)
    }

    @Test
    fun `steel and normal bricks leave the level alone`() {
        val progress = Progress()
        for (x in listOf(0.0, 70.0)) {
            val world = world(progress = progress)
            world.aimBallUpAt(x)
            step(world, DT)
        }

        assertEquals(0, progress.level)
    }

    /* CONTACT ORDER */

    private fun brickAt(left: Double, bottom: Double, vararg tags: String): PolygonNode =
        PolygonNode(Polygon.Rectangle(FlatPoint(left, bottom), FlatPoint(left + 60.0, bottom + 30.0)), tags = tags.toSet())

    // Wall order, corner at (0, 120): the far brick above-left of it, its arms right of and below the far brick.
    private fun cornerWorld(vararg farTags: String): BrickIt = world(
        listOf(
            brickAt(-60.0, 120.0, *farTags),
            brickAt(0.0, 120.0, "brick", "steel"),
            brickAt(-60.0, 90.0, "brick", "steel"),
        ),
    )

    // The step lands the ball's top-left corner at (-1, 122): a sliver past x = 0, a rise past y = 120. Depth 1 < 2.
    private fun BrickIt.landAcross(vx: Double) {
        ball *= T(7.0 - vx * DT - ball.centroid.px, 114.0 - BALL_SPEED * DT - ball.centroid.py)
        ball.velocity = FlatDirection(vx, BALL_SPEED)
        step(this, DT)
    }

    @Test
    fun `an uncharged ball at a steel corner leaves the brick across it alive`() {
        val world = cornerWorld()

        world.landAcross(-300.0)

        assertEquals(3, world.bricks.children.size, "the far brick stayed")
        assertEquals(FlatDirection(300.0, -BALL_SPEED), world.ball.velocity, "both steel faces returned the ball")
    }

    @Test
    fun `a gold brick behind a steel corner does not complete the level`() {
        val world = cornerWorld("brick", "gold")

        world.landAcross(-300.0)

        assertEquals(1, world.bricks.children.count { it.gold })
        assertEquals(FlatDirection(300.0, -BALL_SPEED), world.ball.velocity)
    }

    @Test
    fun `a sliver over a neighbouring brick kills only the brick hit`() {
        val world = world(listOf(brickAt(-60.0, 120.0), brickAt(0.0, 120.0)))
        val neighbour = world.bricks.children[0]

        world.landAcross(0.0)

        assertEquals(listOf(neighbour), world.bricks.children, "the neighbour stayed")
        assertEquals(FlatDirection(0.0, -BALL_SPEED), world.ball.velocity)
    }
}
