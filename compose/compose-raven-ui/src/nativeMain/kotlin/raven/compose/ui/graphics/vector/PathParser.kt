package raven.compose.ui.graphics.vector

/**
 * Reads SVG path data (`"M12 3L2 12h3v8z"`) into [PathNode]s, as Compose's: every SVG command,
 * absolute and relative, numbers with or without separators (`"-1-2"`, `"1.5.5"`, exponents), arc
 * flags written together (`"a1 1 0 011 1"`), and the implicit line-to after a move-to. A letter that
 * is no SVG command, or a command short of its numbers, throws [IllegalArgumentException].
 */
public class PathParser {
    private val nodes = ArrayList<PathNode>()

    /** Forgets the nodes read so far. */
    public fun clear() {
        nodes.clear()
    }

    /** Reads [pathData] in place of what was read before. */
    public fun parsePathString(pathData: String): PathParser = apply {
        nodes.clear()
        PathReader(pathData).readInto(nodes)
    }

    /** Adds [nodes] after those read so far. */
    public fun addPathNodes(nodes: List<PathNode>): PathParser = apply { this.nodes.addAll(nodes) }

    /** The nodes read, as a list of their own. */
    public fun toNodes(): List<PathNode> = nodes.toList()
}

/** [pathStr] read into [PathNode]s, as Compose's: none for null or an empty string. */
public fun addPathNodes(pathStr: String?): List<PathNode> = PathParser().parsePathString(pathStr ?: "").toNodes()

/** One pass over a path string. */
private class PathReader(private val text: String) {
    private var at = 0

    fun readInto(out: MutableList<PathNode>) {
        var command: Char? = null
        while (true) {
            skipSeparators()
            if (at >= text.length) return
            val c = text[at]
            if (c.isLetter()) {
                require(c in COMMANDS) { "'$c' at $at is no SVG path command, in \"$text\"" }
                at++
                command = c
                if (c == 'Z' || c == 'z') {
                    out += PathNode.Close
                    continue
                }
            } else {
                requireNotNull(command) { "a number before any command at $at, in \"$text\"" }
                require(command != 'Z' && command != 'z') { "a number after Z at $at, in \"$text\"" }
            }
            out += node(command)
            // Pairs after a move-to are lines, as SVG says.
            if (command == 'M') command = 'L' else if (command == 'm') command = 'l'
        }
    }

    private fun node(command: Char): PathNode = when (command) {
        'M' -> PathNode.MoveTo(number(), number())
        'm' -> PathNode.RelativeMoveTo(number(), number())
        'L' -> PathNode.LineTo(number(), number())
        'l' -> PathNode.RelativeLineTo(number(), number())
        'H' -> PathNode.HorizontalTo(number())
        'h' -> PathNode.RelativeHorizontalTo(number())
        'V' -> PathNode.VerticalTo(number())
        'v' -> PathNode.RelativeVerticalTo(number())
        'C' -> PathNode.CurveTo(number(), number(), number(), number(), number(), number())
        'c' -> PathNode.RelativeCurveTo(number(), number(), number(), number(), number(), number())
        'S' -> PathNode.ReflectiveCurveTo(number(), number(), number(), number())
        's' -> PathNode.RelativeReflectiveCurveTo(number(), number(), number(), number())
        'Q' -> PathNode.QuadTo(number(), number(), number(), number())
        'q' -> PathNode.RelativeQuadTo(number(), number(), number(), number())
        'T' -> PathNode.ReflectiveQuadTo(number(), number())
        't' -> PathNode.RelativeReflectiveQuadTo(number(), number())
        'A' -> PathNode.ArcTo(number(), number(), number(), flag(), flag(), number(), number())
        'a' -> PathNode.RelativeArcTo(number(), number(), number(), flag(), flag(), number(), number())
        else -> throw IllegalArgumentException("'$command' is no SVG path command")
    }

    private fun skipSeparators() {
        while (at < text.length && (text[at].isWhitespace() || text[at] == ',')) at++
    }

    /** An arc's flag: one digit, 0 or 1, which needs no separator after it. */
    private fun flag(): Boolean {
        skipSeparators()
        require(at < text.length && (text[at] == '0' || text[at] == '1')) { "an arc flag, 0 or 1, expected at $at, in \"$text\"" }
        return text[at++] == '1'
    }

    private fun number(): Float {
        skipSeparators()
        val start = at
        if (at < text.length && (text[at] == '-' || text[at] == '+')) at++
        var digits = false
        while (at < text.length && text[at].isDigit()) { at++; digits = true }
        if (at < text.length && text[at] == '.') {
            at++
            while (at < text.length && text[at].isDigit()) { at++; digits = true }
        }
        require(digits) { "a number expected at $start, in \"$text\"" }
        if (at < text.length && (text[at] == 'e' || text[at] == 'E')) {
            val mark = at
            at++
            if (at < text.length && (text[at] == '-' || text[at] == '+')) at++
            if (at < text.length && text[at].isDigit()) {
                while (at < text.length && text[at].isDigit()) at++
            } else {
                at = mark // an "e" with no exponent isn't part of the number
            }
        }
        return text.substring(start, at).toFloat()
    }

    private companion object {
        const val COMMANDS = "MmLlHhVvCcSsQqTtAaZz"
    }
}
