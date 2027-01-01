package fromcrackpot.kintsugi.scenegraph.nodes

/**
 * A node of the renderer-neutral scene graph. It is a sealed marker with exactly three kinds:
 *
 * - [ShapeNode], a styled leaf that is itself a CGA shape;
 * - [TextNode], a line of plain text;
 * - [GroupNode], an ordered sub-tree.
 */
public sealed interface Node
