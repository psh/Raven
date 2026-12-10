package raven.sample.sqlitebrowser

import raven.compose.ui.geometry.Offset

// A layered (Sugiyama) layout of the diagram's tables, a plain function of their sizes and links:
//
//   1. cycles broken by reversing a depth-first search's back edges (for the layout only);
//   2. layers by longest path, a table referred to from one place pulled next to it;
//   3. a placeholder in each layer a long link crosses, so it keeps a lane of its own;
//   4. each layer ordered by where its links come from (barycentres of pin rows, down and up);
//   5. each table moved so its pins line up with those they link to, a layer's overlaps pushed
//      apart in order (one-dimensional VPSC: blocks merged where they collide);
//   6. in each gap between layers, a lane for each link that goes up or down there, ordered so
//      that the links leaving higher run outside the others; the layers spaced by their widest
//      table and the lanes of the gap after;
//   7. each link's route: a point per lane (its x, and the height it leaves the lane at), a long
//      link going across the layers between at its placeholders' heights. Raven draws a `Step`
//      link square through them (Rnode_graph_set_link_waypoints).
//
// Tables are boxes with pins at heights from their top; links run from an output (a referred
// column, on the right) to an input (a foreign key, on the left), so the referred table is to the left.

/** A table to lay out: its size, and the heights from its top of its input (left) and output (right) pins. */
class LayoutBox(val key: String, val width: Float, val height: Float, val inputs: List<Float>, val outputs: List<Float>)

/** A link from output [fromPin] of [from] to input [toPin] of [to]. */
class LayoutLink(val from: String, val fromPin: Int, val to: String, val toPin: Int)

/**
 * The spacing: between tables in a layer, between two long links' placeholders, between a
 * placeholder and a table (the clearance of a long link across a layer), between layers (at
 * least), between the lanes of a gap, the most a link is moved to run straight, and the margin.
 */
class LayoutSpacing(
    val node: Float = 28f,
    val lane: Float = 12f,
    val clearance: Float = 28f,
    val layer: Float = 110f,
    val route: Float = 14f,
    val jog: Float = 24f,
    val margin: Float = 40f,
)

/**
 * A layout: where each box's top-left corner goes, and for each link given, in order, the points
 * its route goes through (none for a self-reference, for a link turned round to break a cycle, and
 * for one that runs straight across).
 */
class DiagramLayout(val positions: Map<String, Offset>, val routes: List<List<Offset>>)

fun layeredLayout(boxes: List<LayoutBox>, links: List<LayoutLink>, spacing: LayoutSpacing = LayoutSpacing()): DiagramLayout =
    Layered(boxes, links, spacing).layout()

private const val LaneInset = 16f

private class Layered(private val boxes: List<LayoutBox>, private val links: List<LayoutLink>, private val spacing: LayoutSpacing) {
    private val index = boxes.withIndex().associate { (i, b) -> b.key to i }
    private val n = boxes.size

    // A link between two boxes (the [link]-th given), with the heights of its ends on each, left end
    // first once laid out ([reversed] if that turned it round); its segments, left to right.
    private class Edge(val link: Int, var u: Int, var uOff: Float, var v: Int, var vOff: Float) {
        var reversed = false
        val chain = ArrayList<Segment>()
    }

    private val edges = links.withIndex().mapNotNull { (i, link) ->
        val u = index[link.from] ?: return@mapNotNull null
        val v = index[link.to] ?: return@mapNotNull null
        if (u == v) return@mapNotNull null // a self-reference: drawn, but no part of the layout
        Edge(i, u, boxes[u].outputs.getOrElse(link.fromPin) { boxes[u].height / 2 }, v, boxes[v].inputs.getOrElse(link.toPin) { boxes[v].height / 2 })
    }

    // Vertices: the boxes, then the placeholders of long links (no size).
    private val layer = ArrayList<Int>()
    private val height = ArrayList<Float>()
    private val dummy = ArrayList<Boolean>()

    // Segments between adjacent layers: u in layer L, v in L + 1.
    private class Segment(val u: Int, val uOff: Float, val v: Int, val vOff: Float)
    private val segments = ArrayList<Segment>()
    private lateinit var into: List<List<Segment>>
    private lateinit var outOf: List<List<Segment>>
    private val y = ArrayList<Float>()

    // Each segment's lane, its x from the left of its gap (absent: it runs straight across).
    private val laneX = HashMap<Segment, Float>()

    fun layout(): DiagramLayout {
        if (n == 0) return DiagramLayout(emptyMap(), links.map { emptyList() })
        breakCycles()
        assignLayers()
        splitLongEdges()
        val order = orderLayers()
        placeVertically(order)
        val gaps = assignLanes(order)
        val (x, gapLeft) = layerX(order, gaps)
        val top = (0 until n).minOf { y[it] } - spacing.margin
        val positions = boxes.indices.associate { boxes[it].key to Offset(x[layer[it]], y[it] - top) }
        val routes = MutableList(links.size) { emptyList<Offset>() }
        for (e in edges) {
            if (e.reversed) continue
            val points = e.chain.mapNotNull { s -> laneX[s]?.let { Offset(gapLeft[layer[s.u]] + it, y[s.v] + s.vOff - top) } }
            if (points.size <= 16) routes[e.link] = points
        }
        return DiagramLayout(positions, routes)
    }

    /** 1. A depth-first search from each box in turn; a link back to a box on its path is turned round. */
    private fun breakCycles() {
        val out = List(n) { ArrayList<Edge>() }
        edges.forEach { out[it.u] += it }
        val state = IntArray(n) // 0 not seen, 1 on the path, 2 done
        val reversed = HashSet<Edge>()
        fun visit(v: Int) {
            state[v] = 1
            for (e in out[v]) when (state[e.v]) {
                0 -> visit(e.v)
                1 -> reversed += e
            }
            state[v] = 2
        }
        for (v in 0 until n) if (state[v] == 0) visit(v)
        reversed.forEach { e ->
            e.u = e.v.also { e.v = e.u }
            e.uOff = e.vOff.also { e.vOff = e.uOff }
            e.reversed = true
        }
    }

    /** 2. Longest path from the boxes nothing points into; one pointing only rightwards sits just left of its nearest. */
    private fun assignLayers() {
        val preds = List(n) { ArrayList<Int>() }
        val succs = List(n) { ArrayList<Int>() }
        edges.forEach { preds[it.v] += it.u; succs[it.u] += it.v }
        val l = IntArray(n) { -1 }
        fun layerOf(v: Int): Int {
            if (l[v] < 0) l[v] = if (preds[v].isEmpty()) 0 else 1 + preds[v].maxOf(::layerOf)
            return l[v]
        }
        for (v in 0 until n) layerOf(v)
        // From the right, so a chain of sources moves together.
        for (v in (0 until n).sortedByDescending { l[it] }) {
            if (preds[v].isEmpty() && succs[v].isNotEmpty()) l[v] = succs[v].minOf { l[it] } - 1
        }
        val lowest = l.min()
        for (v in 0 until n) {
            layer += l[v] - lowest
            height += boxes[v].height
            dummy += false
        }
    }

    /** 3. A link across several layers becomes a chain through a placeholder in each. */
    private fun splitLongEdges() {
        for (e in edges) {
            var from = e.u
            var fromOff = e.uOff
            for (l in layer[e.u] + 1 until layer[e.v]) {
                val d = layer.size
                layer += l
                height += 0f
                dummy += true
                e.chain += Segment(from, fromOff, d, 0f)
                from = d
                fromOff = 0f
            }
            e.chain += Segment(from, fromOff, e.v, e.vOff)
            segments += e.chain
        }
        into = List(layer.size) { v -> segments.filter { it.v == v } }
        outOf = List(layer.size) { v -> segments.filter { it.u == v } }
        repeat(layer.size) { y += 0f }
    }

    private fun gap(a: Int, b: Int) = when {
        dummy[a] && dummy[b] -> spacing.lane
        dummy[a] || dummy[b] -> spacing.clearance
        else -> spacing.node
    }

    /** Tops of a layer's vertices stacked in [order]. */
    private fun stack(order: List<Int>) {
        var at = 0f
        order.forEachIndexed { i, v ->
            if (i > 0) at += gap(order[i - 1], v)
            y[v] = at
            at += height[v]
        }
    }

    /** 4. Barycentre sweeps, down then up, keeping the order with the fewest crossings. */
    private fun orderLayers(): List<MutableList<Int>> {
        val layers = List(layer.max() + 1) { ArrayList<Int>() }
        // Start in a depth-first order from the left, so linked boxes start near each other.
        val seen = BooleanArray(layer.size)
        fun visit(v: Int) {
            if (seen[v]) return
            seen[v] = true
            layers[layer[v]] += v
            outOf[v].forEach { visit(it.v) }
            into[v].forEach { visit(it.u) }
        }
        (0 until layer.size).sortedBy { layer[it] }.forEach(::visit)
        layers.forEach(::stack)
        var best = layers.map { it.toList() }
        var fewest = crossings(layers)
        for (round in 0 until 24) {
            if (fewest == 0) break
            val down = round % 2 == 0
            val sequence = if (down) 1 until layers.size else layers.size - 2 downTo 0
            for (l in sequence) {
                val wanted = layers[l].associateWith { v ->
                    val segs = if (down) into[v] else outOf[v]
                    if (segs.isEmpty()) y[v] + height[v] / 2
                    else segs.sumOf { s -> if (down) (y[s.u] + s.uOff - s.vOff).toDouble() else (y[s.v] + s.vOff - s.uOff).toDouble() }.toFloat() / segs.size + height[v] / 2
                }
                layers[l].sortWith(compareBy({ wanted.getValue(it) }, { it }))
                stack(layers[l])
            }
            val count = crossings(layers)
            if (count < fewest) {
                fewest = count
                best = layers.map { it.toList() }
            }
        }
        return best.map { it.toMutableList() }.onEach(::stack)
    }

    /** Pairs of segments between adjacent layers that cross, by their ends' heights. */
    private fun crossings(layers: List<List<Int>>): Int {
        var count = 0
        for (l in 0 until layers.size - 1) {
            val between = layers[l].flatMap { outOf[it] }.map { (y[it.u] + it.uOff) to (y[it.v] + it.vOff) }
            for (i in between.indices) for (j in i + 1 until between.size) {
                val (a1, b1) = between[i]
                val (a2, b2) = between[j]
                if ((a1 - a2) * (b1 - b2) < 0) count++
            }
        }
        return count
    }

    /**
     * 5. Each vertex towards the median of where its links want it, each layer's overlaps pushed
     * apart in order: down and up in turn, then down, so a vertex lines up with one link from the
     * left exactly (a chain runs straight); then the small jogs left taken out where there's room.
     */
    private fun placeVertically(layers: List<List<Int>>) {
        for (round in 0 until 13) {
            val down = round % 2 == 0
            val both = round in 8 until 12
            val sequence = if (down) layers.indices else layers.indices.reversed()
            for (l in sequence) {
                val order = layers[l]
                val wanted = FloatArray(order.size) { i ->
                    val v = order[i]
                    val targets = ArrayList<Float>()
                    if (down || both) into[v].forEach { targets += y[it.u] + it.uOff - it.vOff }
                    if (!down || both) outOf[v].forEach { targets += y[it.v] + it.vOff - it.uOff }
                    if (targets.isEmpty()) y[v] else median(targets)
                }
                pack(order, wanted)
            }
        }
        straighten(layers)
    }

    /** The middle value, the upper of two: one of the values, so a link to it runs straight. */
    private fun median(values: MutableList<Float>): Float {
        values.sort()
        return values[(values.size - 1) / 2]
    }

    /**
     * A segment whose ends are less than a jog apart becomes straight: either end moves, pushing
     * the neighbours in its way in the layer, when that leaves them fewer small jogs (a link that
     * ran straight may bend, by a jog or more). One that can't becomes a step of a whole jog.
     */
    private fun straighten(layers: List<List<Int>>) {
        val position = HashMap<Int, Int>()
        layers.forEach { order -> order.forEachIndexed { i, v -> position[v] = i } }
        fun dy(s: Segment) = kotlin.math.abs(start(s) - end(s))
        fun around(v: Int) = into[v] + outOf[v]
        fun jogs(v: Int) = around(v).count { dy(it) >= 0.5f && dy(it) < spacing.jog }
        // v and the neighbours it would push, moved together by `by` (in the order of the layer).
        fun group(v: Int, by: Float): List<Int> {
            val order = layers[layer[v]]
            val moved = arrayListOf(v)
            var i = position.getValue(v)
            if (by > 0) {
                while (i < order.size - 1 && y[order[i]] + by + height[order[i]] + gap(order[i], order[i + 1]) > y[order[i + 1]] + 0.01f) moved += order[++i]
            } else {
                while (i > 0 && y[order[i]] + by < y[order[i - 1]] + height[order[i - 1]] + gap(order[i - 1], order[i]) - 0.01f) moved += order[--i]
            }
            return moved
        }
        // A placeholder moves with the others of its long link, so the link keeps its height across them.
        fun chain(v: Int): List<Int> {
            if (!dummy[v]) return listOf(v)
            val found = linkedSetOf(v)
            var at = v
            while (into[at].single().u.let { dummy[it] }) at = into[at].single().u.also { found += it }
            at = v
            while (outOf[at].single().v.let { dummy[it] }) at = outOf[at].single().v.also { found += it }
            return found.toList()
        }
        fun tryMove(v: Int, by: Float): Boolean {
            val moved = chain(v).flatMap { group(it, by) }.distinct()
            val jogsBefore = moved.sumOf(::jogs)
            moved.forEach { y[it] += by }
            // (a straight link may bend, by a row or more: a jog it would make counts against)
            if (moved.sumOf(::jogs) < jogsBefore) return true
            moved.forEach { y[it] -= by }
            return false
        }
        repeat(6) {
            for (s in segments) {
                val d = start(s) - end(s)
                if (kotlin.math.abs(d) < 0.5f || kotlin.math.abs(d) >= spacing.jog) continue
                if (tryMove(s.v, d) || tryMove(s.u, -d)) continue
                // Not straight, then a step of a whole jog, which reads as meant.
                val widen = kotlin.math.sign(d) * (spacing.jog - kotlin.math.abs(d))
                if (!tryMove(s.v, -widen)) tryMove(s.u, widen)
            }
        }
    }

    /**
     * Tops as near [wanted] as the order allows (least squares), each at least its height and the
     * gap below the one before: blocks of vertices that touch move as one, to their mean.
     */
    private fun pack(order: List<Int>, wanted: FloatArray) {
        class Block(val first: Int, var last: Int, var sum: Float, var count: Int) {
            val start get() = sum / count
        }
        // Each vertex's offset from the top of its block, as if the block began with it.
        val offset = FloatArray(order.size)
        val blocks = ArrayList<Block>()
        for (i in order.indices) {
            var block = Block(i, i, wanted[i], 1)
            offset[i] = 0f
            while (blocks.isNotEmpty()) {
                val before = blocks.last()
                val end = before.start + offset[before.last] + height[order[before.last]] + gap(order[before.last], order[block.first])
                if (end <= block.start) break
                // Merge: the block's vertices sit below the one before, its offsets shifted.
                val shift = offset[before.last] + height[order[before.last]] + gap(order[before.last], order[block.first])
                for (k in block.first..block.last) offset[k] += shift
                before.sum += block.sum - shift * block.count
                before.count += block.count
                before.last = block.last
                blocks.removeAt(blocks.size - 1)
                block = before
            }
            blocks += block
        }
        for (b in blocks) for (k in b.first..b.last) y[order[k]] = b.start + offset[k]
    }

    /**
     * 6. The lanes of each gap (after layer L): the segments that go down, the one leaving highest
     * outermost (rightmost), then those that go up, the one leaving lowest outermost; so that runs
     * leaving one above the other don't cross. Returns each gap's number of lanes.
     */
    private fun assignLanes(layers: List<List<Int>>): IntArray {
        val counts = IntArray(layers.size)
        for (l in 0 until layers.size - 1) {
            val turning = layers[l].flatMap { outOf[it] }.filter { s -> kotlin.math.abs(start(s) - end(s)) >= 0.5f }
            val down = turning.filter { end(it) > start(it) }.sortedWith(compareByDescending<Segment> { start(it) }.thenByDescending { end(it) })
            val up = turning.filter { end(it) < start(it) }.sortedWith(compareBy<Segment> { start(it) }.thenBy { end(it) })
            (down + up).forEachIndexed { i, s -> laneX[s] = i.toFloat() }
            counts[l] = turning.size
        }
        return counts
    }

    private fun start(s: Segment) = y[s.u] + s.uOff
    private fun end(s: Segment) = y[s.v] + s.vOff

    /** Each layer's left edge, and the left edge of the gap after it; the lanes spread across their gap. */
    private fun layerX(layers: List<List<Int>>, lanes: IntArray): Pair<FloatArray, FloatArray> {
        val x = FloatArray(layers.size)
        val gapLeft = FloatArray(layers.size)
        var at = spacing.margin
        for (l in layers.indices) {
            x[l] = at
            gapLeft[l] = at + (layers[l].filter { !dummy[it] }.maxOfOrNull { boxes[it].width } ?: 0f)
            // (the lanes kept clear of the gap's sides, as the boxes' widths are estimates)
            val width = maxOf(spacing.layer, (lanes[l] + 1) * spacing.route + 2 * LaneInset)
            for (s in layers[l].flatMap { outOf[it] }) laneX[s]?.let { laneX[s] = LaneInset + (it + 1) * (width - 2 * LaneInset) / (lanes[l] + 1) }
            at = gapLeft[l] + width
        }
        return x to gapLeft
    }
}

/** Pairs of links whose straight lines between their pins cross, for a layout's [positions]. */
fun linkCrossings(boxes: List<LayoutBox>, links: List<LayoutLink>, positions: Map<String, Offset>): Int {
    val byKey = boxes.associateBy { it.key }
    val lines = links.filter { it.from != it.to }.map { link ->
        val a = byKey.getValue(link.from)
        val b = byKey.getValue(link.to)
        val pa = positions.getValue(link.from)
        val pb = positions.getValue(link.to)
        floatArrayOf(pa.x + a.width, pa.y + a.outputs[link.fromPin], pb.x, pb.y + b.inputs[link.toPin])
    }
    fun side(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float) = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax)
    var count = 0
    for (i in lines.indices) for (j in i + 1 until lines.size) {
        val p = lines[i]
        val q = lines[j]
        val d1 = side(p[0], p[1], p[2], p[3], q[0], q[1])
        val d2 = side(p[0], p[1], p[2], p[3], q[2], q[3])
        val d3 = side(q[0], q[1], q[2], q[3], p[0], p[1])
        val d4 = side(q[0], q[1], q[2], q[3], p[2], p[3])
        if (d1 * d2 < 0 && d3 * d4 < 0) count++
    }
    return count
}
