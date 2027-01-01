package fromcrackpot.kintsugi.brickit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import fromcrackpot.kintsugi.brickit.entities.*
import fromcrackpot.kintsugi.brickit.generated.resources.Res
import fromcrackpot.kintsugi.cga.d2.operations.constraints.coerceIn
import fromcrackpot.kintsugi.cga.d2.operations.constraints.coerceOn
import fromcrackpot.kintsugi.cga.d2.operations.products.dot
import fromcrackpot.kintsugi.cga.d2.operations.queries.invoke
import fromcrackpot.kintsugi.cga.d2.operations.queries.onCollide
import fromcrackpot.kintsugi.cga.d2.operations.queries.onEscape
import fromcrackpot.kintsugi.cga.d2.shapes.composites.Polygon
import fromcrackpot.kintsugi.cga.d2.shapes.composites.RectSide.BOTTOM
import fromcrackpot.kintsugi.cga.d2.shapes.composites.RectSide.TOP
import fromcrackpot.kintsugi.cga.d2.shapes.composites.get
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatDirection
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatPoint
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.times
import fromcrackpot.kintsugi.cga.d2.transforms.T
import fromcrackpot.kintsugi.cga.d2.transforms.composites.times
import fromcrackpot.kintsugi.cga.round
import fromcrackpot.kintsugi.gameengine.*
import fromcrackpot.kintsugi.gameengine.entity.GroupEntity
import fromcrackpot.kintsugi.gameengine.entity.kinetics.bounce
import fromcrackpot.kintsugi.gameengine.entity.kinetics.times
import fromcrackpot.kintsugi.gameengine.entity.minus
import fromcrackpot.kintsugi.gameengine.entity.traits.explode
import fromcrackpot.kintsugi.gameengine.input.FollowInputX
import fromcrackpot.kintsugi.scenegraph.SceneBounds
import fromcrackpot.kintsugi.scenegraph.nodes.composites.PolygonNode
import fromcrackpot.kintsugi.scenegraph.style.Color
import fromcrackpot.kintsugi.scenegraph.style.ShapeStyle
import kotlin.math.sign
import androidx.compose.ui.graphics.Color as ComposeColor

/* BOOT */

// The scene is the arena under a strip holding the score; the levels are drawn in the scene's frame.
internal const val STRIP_HEIGHT = 40.0
private val SCENE = SceneBounds(minX = -400.0, minY = -300.0, width = 800.0, height = 600.0)
internal val ARENA = Polygon.Rectangle(FlatPoint(-400.0, -300.0), FlatPoint(400.0, 300.0 - STRIP_HEIGHT))
private val ARENA_STYLE = ShapeStyle.POLYGON.copy(fill = Color.BLACK, stroke = Color.NONE)

internal val LEVELS = listOf("files/level-01.svg", "files/level-02.svg", "files/level-03.svg")

// Outlives the worlds: what a restart() carries over.
class Progress(var atMenu: Boolean = false) {
    var level = 0
    var score = 0
}

// The ball-charged asset is loaded for its style only (the charged look).
class BrickItAssets(
    val wall: List<PolygonNode>,
    val paddle: PolygonNode,
    val ball: PolygonNode,
    val ballCharged: ShapeStyle,
    val sounds: BrickItSounds,
)

class BrickItSounds(
    val paddle: Sound,
    val ballCharge: Sound,
    val wall: Sound,
    val ballDischarge: Sound,
    val brickSteel: Sound,
    val brickNormalShatter: Sound,
    val brickSteelShatter: Sound,
    val levelCompleted: Sound,
)

@Composable
fun App(
    alignment: Alignment = Alignment.Center,
    onFirstFrame: () -> Unit = {},
    onFailure: (Throwable) -> Unit = {},
    onQuit: (() -> Unit)? = null,
) {
    val progress = remember { Progress(atMenu = true) }
    var muted by remember { mutableStateOf(false) }
    Game(
        modifier = Modifier.fillMaxSize().background(ComposeColor(0xFF2E3440)),
        alignment = alignment,
        preferredFrameRate = 90.0,
        muted = muted,
        onFirstFrame = onFirstFrame,
        onFailure = onFailure,
        overlay = { world ->
            // Read out here: the world stays the same instance, so a screen given it would be skipped.
            val game = world.value
            val atMenu = game.atMenu
            val leaveAsked = game.leaveAsked
            val win = game.win
            NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = !atMenu) {
                game.back()
            }
            val screenUp = atMenu || leaveAsked || win != null
            Score(game.score)
            MenuButton(enabled = !screenUp, onClick = { game.back() })
            if (screenUp) Shade(fadeIn = !atMenu) {
                when {
                    atMenu -> MenuScreen(onStart = { game.start() }, onQuit)
                    leaveAsked -> LeaveScreen(onStay = { game.back() }, onLeave = { game.leave() })
                    win != null -> WinScreen(win, onNextLevel = { game.nextLevel() })
                }
            }
            // Drawn over the shade, so it works on every screen.
            SoundButton(muted, onClick = { muted = !muted })
        },
        pauseOverlay = {
            if (!progress.atMenu) {
                Spacer(Modifier.matchParentSize().background(SHADOW))
                BasicText("Touch to resume", Modifier.align(Alignment.Center), TextStyle(color = ComposeColor.White, fontSize = 32.sp))
            }
        },
    ) {
        AssetScope(Res::readBytes).run {
            BrickIt(
                BrickItAssets(
                    wall = loadAll<PolygonNode>(LEVELS[progress.level]),
                    paddle = load<PolygonNode>("files/paddle.svg"),
                    ball = load<PolygonNode>("files/ball.svg"),
                    ballCharged = load<PolygonNode>("files/ball-charged.svg").style,
                    sounds = BrickItSounds(
                        paddle = loadSound("files/sounds/paddle.bfxr"),
                        ballCharge = loadSound("files/sounds/ball-charge.bfxr"),
                        wall = loadSound("files/sounds/wall.bfxr"),
                        ballDischarge = loadSound("files/sounds/ball-discharge.bfxr"),
                        brickSteel = loadSound("files/sounds/brick-steel.bfxr"),
                        brickNormalShatter = loadSound("files/sounds/brick-normal-shatter.bfxr"),
                        brickSteelShatter = loadSound("files/sounds/brick-steel-shatter.bfxr"),
                        levelCompleted = loadSound("files/sounds/level-completed.bfxr"),
                    ),
                ),
                progress,
            )
        }
    }
}

/* WORLD */

// After the gold breaks, seconds: the last piece of a burst is gone at about 0.56.
internal const val WIN_DELAY = 0.6

data class Win(val score: Int, val gained: Int)

class BrickIt(assets: BrickItAssets, private val progress: Progress) : World(SCENE) {

    // Staging order is draw order
    internal val arena by staged(PolygonNode(ARENA, ARENA_STYLE))
    internal var bricks by staged(GroupEntity(assets.wall.map(::Brick)))
    internal var gains by staged(Gains())
    internal var paddle by staged(Paddle(assets.paddle) * T(0.0, PADDLE_Y))
    internal var ball by staged(Ball(assets.ball, assets.ballCharged) coerceOn paddle)

    private val paddleControl =
        FollowInputX(PADDLE_SPEED, left = Key.DirectionLeft, right = Key.DirectionRight, dragGain = PADDLE_DRAG_GAIN)
    private val ballPaddleExtent = ball.edges[TOP].radius + paddle.edges[TOP].radius
    private val sounds = assets.sounds

    private val scoreBefore = progress.score
    private var completed = false
    private var sinceCompleted = 0.0
    private var movingOn = false
    private var leaving = false

    val atMenu: Boolean get() = progress.atMenu
    val score: Int get() = progress.score

    var leaveAsked = false
        private set

    // The completed level's result, once its bricks have burst.
    val win: Win?
        get() = if (completed && sinceCompleted >= WIN_DELAY) Win(progress.score, progress.score - scoreBefore) else null

    fun start() {
        progress.atMenu = false
    }

    // The first back asks whether to leave, the next one stays.
    fun back() {
        leaveAsked = !leaveAsked
    }

    fun leave() {
        leaving = true
    }

    fun nextLevel() {
        movingOn = true
    }

    context(step: Step)
    override fun update() {
        if (leaving) {
            progress.atMenu = true
            progress.level = 0
            progress.score = 0
            restart()
        }

        // At the menu, or asked whether to leave, the world holds still
        if (atMenu || leaveAsked) {
            paddleControl.dx(paddle.x) // dropped: a finger moved meanwhile must not jump the paddle
            return
        }

        // A completed level holds still until the player moves on
        if (completed) {
            sinceCompleted += step.dt
            if (movingOn) {
                progress.level = (progress.level + 1) % LEVELS.size
                restart()
            }
            return
        }

        // Move the paddle relatively to inputX
        paddle *= T(paddleControl.dx(paddle.x), 0.0)

        // Ensure paddle stay inside the arena
        paddle = paddle coerceIn arena

        // Move the ball
        ball *= T(ball.velocity * step.dt)

        // Paddle line: a ball climbing past it is "loose" until the paddle plays it;
        // a partial charge count is lost above it.
        val above = ball.y > paddle.y
        if (above && ball.velocity.py > 0.0) ball.loose = true
        if (above && ball.charge in 1 until FULL_CHARGE) ball = ball.withCharge(0)

        // Paddle contact: a long face returns the ball by where it was hit, the hit end dips through the servo
        (ball onCollide paddle) { p ->
            // Decide whether the ball is really hitting the paddle,
            // or whether the paddle moved into a ball that was already leaving.
            val hit = ball.velocity dot p.normal < 0.0
            // Normalized impact offset from the paddle center [-1, 1]
            val hitOffset = ((ball.x - paddle.x) / ballPaddleExtent).coerceIn(-1.0, 1.0)

            ball *= bounce(p)

            if (!hit) return@invoke // pushed by the swinging or sliding paddle

            sounds.paddle.play()
            val wasCharged = ball.charged
            paddle.tiltTarget = PADDLE_MAX_TILT * -sign(round(hitOffset))
            // The underside counts up to a full charge, a side charges at once, both play the ball;
            // a long face returns by the hit point at constant vertical speed: outward on top, inward underneath
            when (p.edge) {
                paddle.edges[TOP] -> ball.velocity = FlatDirection(PADDLE_TIP_VX * hitOffset, BALL_SPEED)
                paddle.edges[BOTTOM] -> {
                    ball = ball.withCharge((ball.charge + 1).coerceAtMost(FULL_CHARGE))
                    ball.loose = false
                    ball.velocity = FlatDirection(-PADDLE_TIP_VX * hitOffset, -BALL_SPEED)
                }
                else -> {
                    ball = ball.withCharge(FULL_CHARGE)
                    ball.loose = false
                }
            }
            if (ball.charged && !wasCharged) sounds.ballCharge.play()
        }

        // Check ball/brick collisions, deepest penetration first.
        val contacts = bricks.children.mapNotNull { brick -> (ball onCollide brick)?.let { brick to it.depth } }
        for ([brick, _] in contacts.sortedByDescending { it.second }) {
            (ball onCollide brick) { p ->
                if (brick.gold) {
                    award(brick)
                    sounds.levelCompleted.play()
                    bricks.children.forEach { it.explode() }
                    bricks = GroupEntity(emptyList())
                    completed = true
                    return@invoke
                }
                val hit = ball.velocity dot p.normal < 0.0
                // charged ball:
                // normal brick → flown through;
                // steel brick → broken and bounced off, the charge kept
                if (!ball.charged || brick.steel) ball *= bounce(p)
                if (!brick.steel || ball.charged) {
                    bricks -= brick
                    award(brick)
                    brick.explode()
                    (if (brick.steel) sounds.brickSteelShatter else sounds.brickNormalShatter).play()
                } else if (hit) sounds.brickSteel.play()
            }
            if (completed) return
        }

        // Arena boundary last: it always wins the step; the floor discharge a loose ball
        (ball onEscape arena) { p ->
            val hit = ball.velocity dot p.normal < 0.0
            ball *= bounce(p)
            if (hit) sounds.wall.play()
            if (ball.loose && p.edge == arena.edges[BOTTOM]) {
                if (ball.charged) sounds.ballDischarge.play()
                ball = ball.withCharge(0)
            }
        }
    }

    private fun award(brick: Brick) {
        progress.score += brick.points
        gains = Gains(gains.children + Gain(brick.points, brick.centroid))
    }
}
