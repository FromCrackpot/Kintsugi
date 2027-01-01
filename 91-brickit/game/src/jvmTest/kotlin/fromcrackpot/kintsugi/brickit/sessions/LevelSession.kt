package fromcrackpot.kintsugi.brickit.sessions

import fromcrackpot.kintsugi.brickit.ARENA
import fromcrackpot.kintsugi.brickit.BrickIt
import fromcrackpot.kintsugi.brickit.LEVELS
import fromcrackpot.kintsugi.brickit.Progress
import fromcrackpot.kintsugi.brickit.entities.FULL_CHARGE
import fromcrackpot.kintsugi.brickit.harness.SessionLog
import fromcrackpot.kintsugi.brickit.harness.loadBrickIt
import fromcrackpot.kintsugi.cga.d2.operations.queries.onEscape
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatDirection
import fromcrackpot.kintsugi.cga.d2.transforms.T
import fromcrackpot.kintsugi.cga.d2.transforms.composites.times
import fromcrackpot.kintsugi.gameengine.drive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The level loop on the live files, under build/sessions/level-loop/; each row carries the level, the score and the brick count.
class LevelSession {

    // A charged ball per level, on a path its gold can't escape:
    // level-01 → down the fifth column, normal bricks only, into the open vault;
    // level-02 → left along the top row: breaks the steel guarding the gold, returns off the right wall;
    // level-03 → straight up the middle column: one steel per ring, back off the centred paddle each time.
    private fun BrickIt.sendBallAtGold(level: Int) {
        val (x, y, velocity) = when (level) {
            0 -> Triple(0.0, 230.0, FlatDirection(0.0, -400.0))
            1 -> Triple(0.0, 235.0, FlatDirection(-400.0, 0.0))
            else -> Triple(0.0, -200.0, FlatDirection(0.0, 400.0))
        }
        ball *= T(x - ball.x, y - ball.y)
        ball.velocity = velocity
        ball = ball.withCharge(FULL_CHARGE)
    }

    @Test
    fun `every level hangs inside the arena - clear of the score strip`() {
        for (level in LEVELS.indices) {
            val bricks = loadBrickIt(Progress().apply { this.level = level }).bricks.children
            assertTrue(bricks.all { (it onEscape ARENA) == null }, LEVELS[level])
        }
    }

    @Test
    fun `each completed level leads to the next - the last one back to the first`() {
        val walls = LEVELS.indices.map { loadBrickIt(Progress().apply { level = it }).bricks.children.size }
        val progress = Progress()
        val played = mutableListOf<Int>()
        val log = SessionLog<BrickIt>("level-loop") { t, w ->
            """{"t":$t,"level":${progress.level},"score":${progress.score},"bricks":${w.bricks.children.size},"ball":[${w.ball.x},${w.ball.y}]}"""
        }

        drive(
            world = {
                loadBrickIt(progress).also { w ->
                    played += w.bricks.children.size
                    w.sendBallAtGold(progress.level)
                }
            },
            seconds = 10.0,
            onStep = { t, w ->
                log.record(t, w)
                if (w.win != null) w.nextLevel()
            },
        )

        assertEquals(walls + walls.first(), played.take(LEVELS.size + 1))
    }
}
