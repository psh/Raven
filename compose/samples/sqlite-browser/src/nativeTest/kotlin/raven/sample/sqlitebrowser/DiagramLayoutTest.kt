package raven.sample.sqlitebrowser

import platform.posix.remove
import raven.compose.foundation.GraphLink
import raven.compose.ui.geometry.Offset
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DiagramLayoutTest {
    private val path = testPath("layout")

    @AfterTest
    fun clean() {
        remove(path)
    }

    /** The shop's diagram, and its boxes and links as the layout saw them. */
    private fun shop(): Triple<Diagram, List<LayoutBox>, List<LayoutLink>> {
        createShop(path)
        val db = Database.open(path)
        try {
            val diagram = readDiagram(db)
            val nodes = diagram.nodes.associateBy { it.key as String }
            val boxes = diagram.nodes.map { diagramBox(it.title, it.inputs, it.outputs) }
            val links = diagram.links.map { link ->
                LayoutLink(
                    link.from.nodeKey as String, nodes.getValue(link.from.nodeKey as String).outputs.indexOfFirst { it.key == link.from.pinKey },
                    link.to.nodeKey as String, nodes.getValue(link.to.nodeKey as String).inputs.indexOfFirst { it.key == link.to.pinKey },
                )
            }
            return Triple(diagram, boxes, links)
        } finally {
            db.close()
        }
    }

    @Test
    fun aForeignKeyIsMarkedOnItsColumnsRowAndNamedOnce() {
        val orders = shop().first.nodes.single { it.key == "orders" }
        // The primary key, the foreign keys, then the rest, each in the table's order (placed is second there).
        assertEquals(listOf("id (PK)", "customer_id", "ship_to", "taken_by", "placed"), orders.outputs.map { it.label })
        assertEquals(listOf("", "", "", "", ""), orders.inputs.map { it.label }, "names only on the right")
        assertEquals(listOf("row:id", "fk:customer_id", "fk:ship_to", "fk:taken_by", "row:placed"), orders.inputs.map { it.key })
        assertEquals(listOf("Hidden", null, null, null, "Hidden"), orders.inputs.map { it.style["Shape"] })
    }

    @Test
    fun eachLinkThatTurnsHasALaneOfItsOwn() {
        val (diagram, _, _) = shop()
        val routed = diagram.links.filter { it.waypoints.isNotEmpty() }
        assertTrue(routed.size >= 20, "${routed.size} of ${diagram.links.size} links routed")
        val lanes = routed.flatMap { link -> link.waypoints.map { it.x } }
        assertEquals(lanes.size, lanes.toSet().size, "no two runs in one lane")
        // A link turned round for the cycle, and the self-references, keep Raven's own shape.
        val plain = diagram.links.filter { it.waypoints.isEmpty() }.map { "${it.from.nodeKey}->${it.to.nodeKey}" }
        assertTrue("customer->customer" in plain && "category->category" in plain)
    }

    /** Each routed link's runs, as Raven draws a Step link through its points: pairs of corners. */
    private fun runs(diagram: Diagram, boxes: List<LayoutBox>): List<Triple<GraphLink, Offset, Offset>> {
        val sizes = boxes.associateBy { it.key }
        val nodes = diagram.nodes.associateBy { it.key as String }
        return diagram.links.filter { it.waypoints.isNotEmpty() }.flatMap { link ->
            val from = nodes.getValue(link.from.nodeKey as String)
            val to = nodes.getValue(link.to.nodeKey as String)
            val start = from.position + Offset(sizes.getValue(from.key as String).width, sizes.getValue(from.key as String).outputs[from.outputs.indexOfFirst { it.key == link.from.pinKey }])
            val end = to.position + Offset(0f, sizes.getValue(to.key as String).inputs[to.inputs.indexOfFirst { it.key == link.to.pinKey }])
            val corners = ArrayList<Offset>()
            corners += start
            var y = start.y
            for (p in link.waypoints) {
                corners += Offset(p.x, y)
                y = p.y
                corners += Offset(p.x, y)
            }
            corners += Offset(link.waypoints.last().x, end.y)
            corners += end
            corners.zipWithNext().map { (a, b) -> Triple(link, a, b) }
        }
    }

    @Test
    fun noSmallJogs() {
        val (diagram, boxes, _) = shop()
        val jogs = runs(diagram, boxes).filter { (_, a, b) -> a.x == b.x && kotlin.math.abs(a.y - b.y) in 0.5f..23.5f }
        assertEquals(emptyList(), jogs.map { (l, a, b) -> "${l.from.nodeKey}->${l.to.nodeKey} at ${a.x}: ${b.y - a.y}" })
    }

    @Test
    fun longLinksKeepClearOfTables() {
        val (diagram, boxes, _) = shop()
        val sizes = boxes.associateBy { it.key }
        val near = runs(diagram, boxes).filter { (_, a, b) -> a.y == b.y }.flatMap { (link, a, b) ->
            diagram.nodes.filter { it.key != link.from.nodeKey && it.key != link.to.nodeKey }.filter { node ->
                val size = sizes.getValue(node.key as String)
                val across = minOf(a.x, b.x) < node.position.x + size.width && maxOf(a.x, b.x) > node.position.x
                across && a.y > node.position.y - 20f && a.y < node.position.y + size.height + 20f
            }.map { "${link.from.nodeKey}->${link.to.nodeKey} at ${a.y} by ${it.key}" }
        }
        assertEquals(emptyList(), near)
    }

    @Test
    fun noTwoTablesOverlap() {
        val (diagram, boxes, _) = shop()
        val sizes = boxes.associateBy { it.key }
        val placed = diagram.nodes.map { it.key as String to it.position }
        for (i in placed.indices) for (j in i + 1 until placed.size) {
            val (a, pa) = placed[i]
            val (b, pb) = placed[j]
            val sa = sizes.getValue(a)
            val sb = sizes.getValue(b)
            val apart = pa.x + sa.width <= pb.x || pb.x + sb.width <= pa.x || pa.y + sa.height <= pb.y || pb.y + sb.height <= pa.y
            assertTrue(apart, "$a at $pa and $b at $pb overlap")
        }
    }

    @Test
    fun linksRunLeftToRightButForTheCycle() {
        val (diagram, _, links) = shop()
        val x = diagram.nodes.associate { it.key as String to it.position.x }
        val backwards = links.filter { it.from != it.to && x.getValue(it.from) >= x.getValue(it.to) }
        // warehouse.manager_id -> employee and employee.warehouse_id -> warehouse: one of the two turns back.
        assertEquals(1, backwards.size, backwards.joinToString { "${it.from} -> ${it.to}" })
        assertTrue(backwards.single().let { setOf(it.from, it.to) == setOf("employee", "warehouse") })
    }

    @Test
    fun theLayoutIsTheSameEveryTime() {
        val first = shop().first.nodes.map { it.key to it.position }
        val second = shop().first.nodes.map { it.key to it.position }
        assertEquals(first, second)
    }

    @Test
    fun fewerCrossingsThanByDepth() {
        val (diagram, boxes, links) = shop()
        val layered = linkCrossings(boxes, links, diagram.nodes.associate { it.key as String to it.position })
        val byDepth = linkCrossings(boxes, links, byDepth(boxes, links))
        println("Shop crossings: by depth $byDepth, layered $layered")
        assertTrue(layered * 2 <= byDepth, "layered $layered against $byDepth by depth")
    }

    /** The layout the diagram had before: columns by how deep a table refers, stacked by name. */
    private fun byDepth(boxes: List<LayoutBox>, links: List<LayoutLink>): Map<String, Offset> {
        val refers = links.groupBy({ it.to }, { it.from })
        val depth = HashMap<String, Int>()
        fun depthOf(table: String, seen: Set<String> = emptySet()): Int = depth.getOrPut(table) {
            val refs = refers[table].orEmpty().filter { it !in seen && it != table }
            if (refs.isEmpty()) 0 else 1 + refs.maxOf { depthOf(it, seen + table) }
        }
        val placed = HashMap<Int, Float>()
        return boxes.sortedBy { it.key }.sortedBy { depthOf(it.key) }.associate { box ->
            val d = depthOf(box.key)
            val y = placed.getOrElse(d) { 0f }
            placed[d] = y + box.height + 28f
            box.key to Offset(40f + d * 300f, 40f + y)
        }
    }
}
