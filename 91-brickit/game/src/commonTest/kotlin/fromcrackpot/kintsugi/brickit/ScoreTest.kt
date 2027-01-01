package fromcrackpot.kintsugi.brickit

import fromcrackpot.kintsugi.brickit.entities.BALL_SPEED
import fromcrackpot.kintsugi.brickit.entities.FULL_CHARGE
import fromcrackpot.kintsugi.brickit.entities.GAIN_FADE
import fromcrackpot.kintsugi.cga.d2.shapes.composites.Polygon
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatDirection
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatPoint
import fromcrackpot.kintsugi.cga.d2.transforms.T
import fromcrackpot.kintsugi.cga.d2.transforms.composites.times
import fromcrackpot.kintsugi.gameengine.Restart
import fromcrackpot.kintsugi.scenegraph.nodes.TextNode
import fromcrackpot.kintsugi.scenegraph.nodes.composites.PolygonNode
import fromcrackpot.kintsugi.scenegraph.style.ShapeStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

private const val DT = 1.0 / 120

class ScoreTest {

    private val progress = Progress()

    // Bricks at y [105, 135]: gold x [-100, -40], normal x [-30, 30], steel x [40, 100].
    private fun brick(left: Double, vararg tags: String): PolygonNode =
        PolygonNode(Polygon.Rectangle(FlatPoint(left, 105.0), FlatPoint(left + 60.0, 135.0)), tags = tags.toSet())

    private fun world(): BrickIt = BrickIt(
        BrickItAssets(
            wall = listOf(brick(-100.0, "brick", "gold"), brick(-30.0, "brick", "normal"), brick(40.0, "brick", "steel")),
            paddle = PolygonNode(Polygon.Rectangle(FlatPoint(-50.0, -8.0), FlatPoint(50.0, 8.0))),
            ball = PolygonNode(Polygon.Rectangle(FlatPoint(-8.0, -8.0), FlatPoint(8.0, 8.0))),
            ballCharged = ShapeStyle.POLYGON,
            sounds = TEST_SOUNDS,
        ),
        progress,
    )

    // One step up into the brick above x.
    private fun BrickIt.hitBrickAt(x: Double) {
        ball *= T(x - ball.x, 96.5 - ball.y)
        ball.velocity = FlatDirection(0.0, BALL_SPEED)
        step(DT)
    }

    @Test
    fun `the score starts at zero`() {
        assertEquals(0, world().score)
    }

    @Test
    fun `a broken brick adds its points - 5 for normal and 10 for steel`() {
        val w = world()

        w.hitBrickAt(0.0)
        assertEquals(5, w.score)

        w.ball = w.ball.withCharge(FULL_CHARGE)
        w.hitBrickAt(70.0)
        assertEquals(15, w.score)
    }

    @Test
    fun `steel deflecting the ball adds nothing`() {
        val w = world()

        w.hitBrickAt(70.0)

        assertEquals(0, w.score)
    }

    @Test
    fun `gold adds 25 - and the bricks it takes along nothing`() {
        val w = world()
        w.hitBrickAt(0.0)

        w.hitBrickAt(-70.0)

        assertEquals(30, w.score)
    }

    @Test
    fun `the win shows the total and what the level added`() {
        progress.score = 100
        val w = world()
        w.hitBrickAt(0.0)
        w.hitBrickAt(-70.0)

        w.step(WIN_DELAY)

        assertEquals(Win(score = 130, gained = 30), w.win)
    }

    @Test
    fun `the score carries on to the next level`() {
        val w = world()
        w.hitBrickAt(-70.0)
        w.nextLevel()
        assertFailsWith<Restart> { w.step(DT) }

        assertEquals(25, world().score)
    }

    /* GAINS */

    private val BrickIt.gained: List<TextNode> get() = gains.children.map { it.children.single() }

    @Test
    fun `a broken brick shows the points it adds in its middle`() {
        val w = world()

        w.hitBrickAt(0.0)
        w.ball = w.ball.withCharge(FULL_CHARGE)
        w.hitBrickAt(70.0)

        assertEquals(listOf("+5", "+10"), w.gained.map { it.text })
        assertEquals(listOf(FlatPoint(0.0, 113.0), FlatPoint(70.0, 113.0)), w.gained.map { it.at })
    }

    @Test
    fun `steel deflecting the ball shows no points`() {
        val w = world()

        w.hitBrickAt(70.0)

        assertTrue(w.gained.isEmpty())
    }

    @Test
    fun `gold shows its own points only - and they fade on the completed level`() {
        val w = world()
        w.hitBrickAt(-70.0)
        assertEquals(listOf("+25"), w.gained.map { it.text })

        w.step(GAIN_FADE)

        assertTrue(w.gained.isEmpty())
    }

    @Test
    fun `the points fade out with the burst`() {
        val w = world()
        w.hitBrickAt(0.0)
        assertEquals(255, w.gained.single().color.a)

        w.step(GAIN_FADE / 2)
        assertEquals(128, w.gained.single().color.a)

        w.step(GAIN_FADE / 2)
        assertTrue(w.gained.isEmpty())
    }
}
