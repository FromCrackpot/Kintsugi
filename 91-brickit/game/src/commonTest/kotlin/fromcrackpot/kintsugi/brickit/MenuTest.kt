package fromcrackpot.kintsugi.brickit

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.pointer.PointerType
import fromcrackpot.kintsugi.brickit.entities.BALL_SPEED
import fromcrackpot.kintsugi.cga.d2.shapes.composites.Polygon
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatDirection
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatPoint
import fromcrackpot.kintsugi.cga.d2.transforms.T
import fromcrackpot.kintsugi.cga.d2.transforms.composites.times
import fromcrackpot.kintsugi.gameengine.Restart
import fromcrackpot.kintsugi.gameengine.input.Input
import fromcrackpot.kintsugi.gameengine.input.Pointer
import fromcrackpot.kintsugi.scenegraph.nodes.composites.PolygonNode
import fromcrackpot.kintsugi.scenegraph.style.ShapeStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

private const val DT = 1.0 / 120

class MenuTest {

    // One gold brick: x [-30, 30], y [105, 135].
    private fun world(progress: Progress = Progress()) = BrickIt(
        BrickItAssets(
            wall = listOf(PolygonNode(Polygon.Rectangle(FlatPoint(-30.0, 105.0), FlatPoint(30.0, 135.0)), tags = setOf("brick", "gold"))),
            paddle = PolygonNode(Polygon.Rectangle(FlatPoint(-50.0, -8.0), FlatPoint(50.0, 8.0))),
            ball = PolygonNode(Polygon.Rectangle(FlatPoint(-8.0, -8.0), FlatPoint(8.0, 8.0))),
            ballCharged = ShapeStyle.POLYGON,
            sounds = TEST_SOUNDS,
        ),
        progress,
    )

    private fun BrickIt.assertStill() {
        val (ball, paddle) = ball to paddle
        repeat(60) { step(DT, Input.of(keysDown = setOf(Key.DirectionRight))) }
        assertSame(ball, this.ball)
        assertSame(paddle, this.paddle)
    }

    private fun BrickIt.assertPlays() {
        val (ball, paddle) = ball to paddle
        step(DT, Input.of(keysDown = setOf(Key.DirectionRight)))
        assertNotEquals(ball, this.ball)
        assertNotEquals(paddle, this.paddle)
    }

    /* MENU */

    @Test
    fun `the world holds still at the menu until the start`() {
        val w = world(Progress(atMenu = true))
        w.assertStill()

        w.start()

        assertFalse(w.atMenu)
        w.assertPlays()
    }

    /* LEAVING */

    @Test
    fun `back asks whether to leave and holds still - back again plays on`() {
        val w = world()
        w.step(DT)

        w.back()
        assertTrue(w.leaveAsked)
        w.assertStill()

        w.back()
        assertFalse(w.leaveAsked)
        w.assertPlays()
    }

    @Test
    fun `a finger moved while asked doesn't jump the paddle`() {
        fun finger(x: Double) = Input.of(pointers = listOf(Pointer.of(FlatPoint(x, 0.0), isDown = true, type = PointerType.Touch)))
        val w = world()
        w.step(DT, finger(0.0))
        val paddle = w.paddle

        w.back()
        w.step(DT, finger(80.0))
        w.back()
        w.step(DT, finger(80.0))

        assertEquals(paddle, w.paddle)
    }

    @Test
    fun `leaving starts over at the menu - on the first level with no score`() {
        val progress = Progress().apply {
            level = 2
            score = 100
        }
        val w = world(progress)
        w.back()
        w.leave()

        assertFailsWith<Restart> { w.step(DT) }

        assertTrue(progress.atMenu)
        assertEquals(0, progress.level)
        assertEquals(0, progress.score)
        assertFalse(world(progress).leaveAsked)
    }

    @Test
    fun `back over the win screen asks too - and playing on brings the win back`() {
        val w = world()
        w.ball *= T(-w.ball.x, 96.5 - w.ball.y)
        w.ball.velocity = FlatDirection(0.0, BALL_SPEED)
        w.step(DT)
        assertNull(w.win)

        w.back()
        w.step(WIN_DELAY)
        assertNull(w.win, "the delay waits for the answer")

        w.back()
        w.step(WIN_DELAY)
        val win = assertNotNull(w.win)

        w.back()
        assertTrue(w.leaveAsked)
        w.step(DT)
        w.back()
        assertEquals(win, w.win)
    }
}
