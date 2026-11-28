package raven.sample.charts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import raven.compose.foundation.Button
import raven.compose.foundation.Gauge
import raven.compose.foundation.GaugeBand
import raven.compose.foundation.Heatmap
import raven.compose.foundation.PieChart
import raven.compose.foundation.PieSlice
import raven.compose.foundation.Sparkline
import raven.compose.foundation.Surface
import raven.compose.foundation.Switch
import raven.compose.foundation.Text
import raven.compose.foundation.layout.Arrangement
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.height
import raven.compose.foundation.layout.padding
import raven.compose.ui.Alignment
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.alpha
import raven.compose.ui.application
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.RoundedCornerShape
import raven.compose.ui.rememberWindowState
import raven.compose.ui.testTag
import raven.compose.ui.theme.RavenTheme
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp
import raven.compose.ui.unit.sp
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.round

// A port of Raven's examples/charts: a small store dashboard.
//
//   Sparkline(values)                        the KPI tiles' last 30 days, a value pushed every second
//   PieChart(slices, selectedSlice, hole)    visits by source; sessions by browser as a donut
//   Gauge(value, range, bands)               the servers' CPU and memory, nudged every second
//   Heatmap(values, onCellClick)             orders by weekday and hour; a click writes the cell under the title
//
// The pointer over a slice lifts it and tells its value and share; over a cell or a point of a
// sparkline, its value. A click on a slice selects it. Shuffle gives every share a new value, and
// the slices and cells glide to it.

fun main() = application { ChartsApp(::exitApplication) }

/** The application: its theme, dark or light from the switch inside the window, and the window; [live] starts the timer on. */
@Composable
fun ChartsApp(onCloseRequest: () -> Unit, live: Boolean = true) {
    var dark by remember { mutableStateOf(true) }
    // Dark or light is the application's: set around the window, from the switch inside it.
    RavenTheme(dark = dark) {
        Window(
            onCloseRequest = onCloseRequest,
            state = rememberWindowState(size = DpSize(1280.dp, 880.dp)),
            title = "Raven charts",
        ) { ChartsSample(dark, { dark = it }, live) }
    }
}

/** The C example's small random number generator: the same data at every run. */
internal class Noise(private var seed: UInt = 2026u) {
    fun next(): Double {
        seed = seed * 1664525u + 1013904223u
        return (seed shr 8).toDouble() / 16777216.0 - 0.5
    }
}

internal const val SparkDays = 30
internal val Days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
internal val Hours = List(24) { "${it.toString().padStart(2, '0')}h" }
internal const val ActivityTitle = "Orders by weekday and hour"

/** A KPI tile: its name, its number and change as written, and the sparkline of its last 30 days. */
internal class Kpi(
    val name: String,
    val tag: String,
    val number: String,
    val change: String,
    val up: Boolean,
    val spread: Double,
    values: DoubleArray,
    val color: Color = Color.Unspecified,
    val format: String = "%g",
    val fill: Boolean = true,
) {
    var values: DoubleArray by mutableStateOf(values)
}

/** The dashboard's data, moved by the timer and Shuffle as the C example moves it. */
@Stable
internal class Dashboard(private val noise: Noise = Noise()) {
    val kpis = listOf(
        Kpi(
            "Revenue", "spark.revenue", "\$48.2k", "+12.4%", up = true, spread = 2.0, format = "\$%.1fk",
            values = doubleArrayOf(31.0, 33.0, 32.0, 35.0, 34.0, 36.0, 38.0, 37.0, 36.0, 39.0, 41.0, 40.0, 42.0, 41.0, 43.0, 45.0, 44.0, 43.0, 46.0, 45.0, 44.0, 47.0, 46.0, 48.0, 47.0, 46.0, 48.0, 49.0, 47.0, 48.2),
        ),
        Kpi(
            "Active users", "spark.users", "3,214", "+5.1%", up = true, spread = 60.0, color = Color(0xFF14B8A6),
            values = doubleArrayOf(2710.0, 2790.0, 2750.0, 2880.0, 2930.0, 2860.0, 2990.0, 3050.0, 2980.0, 3010.0, 3100.0, 3060.0, 2990.0, 3080.0, 3120.0, 3070.0, 3150.0, 3110.0, 3180.0, 3140.0, 3090.0, 3160.0, 3200.0, 3170.0, 3130.0, 3190.0, 3230.0, 3180.0, 3200.0, 3214.0),
        ),
        Kpi(
            "Orders", "spark.orders", "1,082", "-2.3%", up = false, spread = 30.0, color = Color(0xFFF43F5E),
            values = doubleArrayOf(1180.0, 1160.0, 1190.0, 1150.0, 1170.0, 1140.0, 1160.0, 1130.0, 1150.0, 1120.0, 1140.0, 1110.0, 1135.0, 1120.0, 1100.0, 1125.0, 1110.0, 1090.0, 1115.0, 1100.0, 1080.0, 1105.0, 1095.0, 1070.0, 1090.0, 1100.0, 1075.0, 1085.0, 1090.0, 1082.0),
        ),
        Kpi(
            "Response time", "spark.latency", "182 ms", "-8.0%", up = true, spread = 14.0, color = Color(0xFFF59E0B), format = "%.0f ms", fill = false,
            values = doubleArrayOf(214.0, 208.0, 221.0, 203.0, 199.0, 210.0, 196.0, 205.0, 192.0, 201.0, 188.0, 197.0, 190.0, 185.0, 194.0, 187.0, 181.0, 190.0, 184.0, 179.0, 186.0, 183.0, 177.0, 185.0, 180.0, 176.0, 183.0, 179.0, 185.0, 182.0),
        ),
    )

    var traffic: List<PieSlice> by mutableStateOf(
        listOf(PieSlice("Organic search", 18420.0), PieSlice("Direct", 10530.0), PieSlice("Referral", 6580.0), PieSlice("Social", 4830.0), PieSlice("Email", 3510.0)),
    )
    var browsers: List<PieSlice> by mutableStateOf(
        listOf(PieSlice("Chrome", 6420.0), PieSlice("Safari", 2310.0), PieSlice("Firefox", 980.0), PieSlice("Edge", 760.0), PieSlice("Other", 330.0)),
    )
    var cpu: Double by mutableDoubleStateOf(64.0)
    var memory: Double by mutableDoubleStateOf(27.5)
    var activity: List<DoubleArray> by mutableStateOf(orders())

    /** Orders in an hour of a weekday: a morning and an evening peak, quieter weekends, a little noise. */
    private fun ordersAt(day: Int, hour: Int): Double {
        val weekend = if (day >= 5) 0.65 else 1.0
        val morning = exp(-((hour - 11.0) / 2.6).pow(2.0))
        val evening = exp(-((hour - 20.0) / 2.2).pow(2.0)) * (if (day >= 4) 1.35 else 1.0)
        val night = if (hour < 6) 0.15 else 0.35
        // (a float, as Raven keeps a heatmap's cells)
        return floor(((night + morning * 1.6 + evening * 1.2) * 38.0 * weekend * (1.0 + noise.next() * 0.35)).toFloat().toDouble())
    }

    private fun orders(): List<DoubleArray> = List(Days.size) { day -> DoubleArray(Hours.size) { hour -> ordersAt(day, hour) } }

    /** A second on: a new value at the end of each sparkline, near the last one (the oldest goes); the gauges nudged. */
    fun tick() {
        for (kpi in kpis) {
            val last = kpi.values.lastOrNull() ?: 0.0
            kpi.values = (kpi.values + (last + noise.next() * kpi.spread)).takeLast(SparkDays).toDoubleArray()
        }
        cpu = (cpu + noise.next() * 30.0).coerceIn(0.0, 100.0)
        memory = (memory + noise.next() * 4.0).coerceIn(8.0, 32.0)
    }

    /** New shares: every slice moves and glides to its place; the heatmap filled again, the same size. */
    fun shuffle() {
        traffic = traffic.map { it.copy(value = floor(it.value * (1.0 + noise.next() * 0.8))) }
        browsers = browsers.map { it.copy(value = floor(it.value * (1.0 + noise.next() * 0.8))) }
        activity = orders()
    }
}

private val Up = Color(0xFF22C55E)
private val Down = Color(0xFFF43F5E)
private val Tile = RoundedCornerShape(14.dp)

/**
 * The window's content: the bar, the KPI tiles, the shares and levels, and the heatmap. [dark] is
 * the application's theme, which [onDarkChange] asks to change; [live] starts the timer on.
 */
@Composable
fun ChartsSample(dark: Boolean = true, onDarkChange: (Boolean) -> Unit = {}, live: Boolean = true) {
    val dashboard = remember { Dashboard() }
    var isLive by remember { mutableStateOf(live) }

    // A value pushed every second, by the frame clock.
    LaunchedEffect(isLive) {
        if (!isLive) return@LaunchedEffect
        var last = withFrameNanos { it }
        var owed = 0.0
        while (true) {
            val now = withFrameNanos { it }
            owed += (now - last) / 1e9
            last = now
            while (owed >= 1.0) {
                dashboard.tick()
                owed -= 1.0
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Store dashboard", fontSize = 26.sp)
                Text(
                    "Point at a slice, a cell or a sparkline for its value  -  click a slice to select it  -  the data moves every second",
                    Modifier.alpha(0.6f),
                )
            }
            LabelledSwitch("Dark", dark, onDarkChange, "dark")
            LabelledSwitch("Live", isLive, { isLive = it }, "live")
            Button(dashboard::shuffle, Modifier.testTag("shuffle")) { Text("Shuffle") }
        }

        // 1. KPI tiles: a number, its change, and a sparkline of the last 30 days.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            dashboard.kpis.forEach { KpiTile(it, Modifier.weight(1f)) }
        }

        // 2. Shares and levels.
        Row(Modifier.fillMaxWidth().height(276.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Surface(Modifier.weight(1f).fillMaxSize(), shape = Tile) {
                SelectablePie(dashboard.traffic, "Visits by source", Modifier.padding(18.dp).fillMaxSize().testTag("traffic"))
            }
            Surface(Modifier.weight(1f).fillMaxSize(), shape = Tile) {
                // The total in the middle of the donut, written short.
                SelectablePie(
                    dashboard.browsers, "Sessions by browser", Modifier.padding(18.dp).fillMaxSize().testTag("browsers"),
                    initial = 0, hole = 0.62f, centerText = "10.8k", centerCaption = "sessions",
                )
            }
            Surface(Modifier.weight(1f).fillMaxSize(), shape = Tile) {
                Column(Modifier.padding(18.dp).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Servers", Modifier.alpha(0.9f))
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Gauge(
                            dashboard.cpu, Modifier.weight(1f).fillMaxSize().testTag("cpu"), range = 0.0..100.0,
                            bands = CpuBands, title = "CPU", format = "%.0f%%",
                        )
                        Gauge(
                            dashboard.memory, Modifier.weight(1f).fillMaxSize().testTag("memory"), range = 0.0..32.0,
                            bands = MemoryBands, title = "Memory", format = "%.1f GB",
                        )
                    }
                }
            }
        }

        // 3. When the customers come: a click on a cell writes it under the title.
        Surface(Modifier.weight(1f).fillMaxWidth(), shape = Tile) {
            var title by remember { mutableStateOf(ActivityTitle) }
            Heatmap(
                dashboard.activity, Modifier.padding(18.dp).fillMaxSize().testTag("activity"),
                rowLabels = Days, columnLabels = Hours, title = title, format = "%.0f orders",
                onCellClick = { row, column, value -> title = cellTitle(row, column, value) },
            )
        }
    }
}

private val CpuBands = listOf(GaugeBand(0.0, 60.0), GaugeBand(60.0, 85.0), GaugeBand(85.0, 100.0))
private val MemoryBands = listOf(GaugeBand(0.0, 20.0), GaugeBand(20.0, 28.0), GaugeBand(28.0, 32.0))

/** The heatmap's title once a cell is clicked, as the C example writes it. */
internal fun cellTitle(row: Int, column: Int, value: Double): String = "$ActivityTitle  -  ${Days[row]} ${Hours[column]}: ${round(value).toLong()}"

@Composable
private fun KpiTile(kpi: Kpi, modifier: Modifier) {
    Surface(modifier, shape = Tile) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(kpi.name, Modifier.alpha(0.65f))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(kpi.number, fontSize = 26.sp)
                Text(kpi.change, color = if (kpi.up) Up else Down)
            }
            Sparkline(
                kpi.values, Modifier.fillMaxWidth().height(46.dp).testTag(kpi.tag),
                fill = kpi.fill, lastPointMarker = true, color = kpi.color, format = kpi.format,
            )
        }
    }
}

/** A pie whose selection the user makes; each change is printed, as the C example prints it. */
@Composable
private fun SelectablePie(
    slices: List<PieSlice>,
    title: String,
    modifier: Modifier,
    initial: Int? = null,
    hole: Float = 0f,
    centerText: String? = null,
    centerCaption: String? = null,
) {
    var selected by remember { mutableStateOf(initial) }
    PieChart(
        slices, modifier, selectedSlice = selected,
        onSelectedSliceChange = { now ->
            val slice = now ?: selected
            if (slice != null) println("$title: ${slices[slice].label} ${if (now != null) "selected" else "unselected"}")
            selected = now
        },
        hole = hole, centerText = centerText, centerCaption = centerCaption, title = title,
    )
}

@Composable
private fun LabelledSwitch(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, tag: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Switch(checked, onCheckedChange, Modifier.testTag(tag))
        Text(text)
    }
}
