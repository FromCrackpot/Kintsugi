package fromcrackpot.kintsugi.compose.drawing

import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import fromcrackpot.kintsugi.cga.d2.shapes.primitives.Circle
import fromcrackpot.kintsugi.scenegraph.nodes.GroupNode
import fromcrackpot.kintsugi.scenegraph.nodes.Node
import fromcrackpot.kintsugi.scenegraph.nodes.ShapeNode
import fromcrackpot.kintsugi.scenegraph.nodes.TextNode

/** Draws [node] and everything under it in paint order: shapes through [drawShape], texts through [drawText]. */
internal fun DrawScope.drawNode(node: Node, worldBorder: Circle, measurer: TextMeasurer) {
    when (node) {
        is ShapeNode -> drawShape(node, worldBorder)
        is TextNode -> drawText(node, measurer)
        is GroupNode -> node.children.forEach { drawNode(it, worldBorder, measurer) }
    }
}
