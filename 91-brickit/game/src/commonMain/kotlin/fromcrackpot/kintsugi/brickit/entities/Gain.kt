package fromcrackpot.kintsugi.brickit.entities

import fromcrackpot.kintsugi.cga.d2.shapes.primitives.FlatPoint
import fromcrackpot.kintsugi.gameengine.Step
import fromcrackpot.kintsugi.gameengine.entity.GroupEntity
import fromcrackpot.kintsugi.gameengine.entity.kinematics.Kinematics
import fromcrackpot.kintsugi.gameengine.entity.traits.Kinematic
import fromcrackpot.kintsugi.scenegraph.nodes.Node
import fromcrackpot.kintsugi.scenegraph.nodes.TextNode
import fromcrackpot.kintsugi.scenegraph.style.Color
import kotlin.math.roundToInt

/* TUNING */

internal const val GAIN_SIZE = 20.0
// Seconds, the life of a brick's burst.
internal const val GAIN_FADE = 0.56

class Gain private constructor(private val label: TextNode, private val age: Double) : GroupEntity<TextNode>(listOf(label)) {

    // Digits stand about 0.7 of the size tall.
    constructor(points: Int, center: FlatPoint) :
        this(TextNode("+$points", FlatPoint(center.px, center.py - 0.35 * GAIN_SIZE), GAIN_SIZE), age = 0.0)

    internal fun aged(dt: Double): Gain? {
        val age = age + dt
        if (age >= GAIN_FADE) return null
        val alpha = (255 * (1 - age / GAIN_FADE)).roundToInt()
        return Gain(label.copy(color = Color.rgb(255, 255, 255, alpha)), age)
    }

    override fun rebuild(children: List<TextNode>): Gain = Gain(children.single(), age)
}

class Gains(gains: List<Gain> = emptyList()) : GroupEntity<Gain>(gains), Kinematic {
    override val law: Kinematics get() = Fading
    override fun rebuild(children: List<Gain>): Gains = Gains(children)
}

private object Fading : Kinematics {
    context(step: Step)
    override fun <E : Node> advance(node: E): E {
        val gains = node as? Gains ?: return node
        if (step.dt == 0.0 || gains.children.isEmpty()) return node
        @Suppress("UNCHECKED_CAST")
        return Gains(gains.children.mapNotNull { it.aged(step.dt) }) as E
    }
}
