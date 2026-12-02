package raven.sample.plot

import androidx.compose.runtime.mutableStateMapOf
import raven.compose.foundation.Checkbox
import raven.compose.foundation.PlotSeriesData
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
import raven.compose.foundation.OutlinedButton
import raven.compose.foundation.Plot
import raven.compose.foundation.PlotAxes
import raven.compose.foundation.PlotAxis
import raven.compose.foundation.PlotAxisId
import raven.compose.foundation.PlotLegend
import raven.compose.foundation.PlotLine
import raven.compose.foundation.PlotMarker
import raven.compose.foundation.PlotScale
import raven.compose.foundation.PlotState
import raven.compose.foundation.Switch
import raven.compose.foundation.Text
import raven.compose.foundation.layout.Arrangement
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.padding
import raven.compose.foundation.rememberPlotState
import raven.compose.ui.Alignment
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.alpha
import raven.compose.ui.application
import raven.compose.ui.graphics.Color
import raven.compose.ui.rememberWindowState
import raven.compose.ui.testTag
import raven.compose.ui.theme.RavenTheme
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp
import raven.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin

// A port of Raven's examples/plot: four plots, one per thing they do.
//
//   readings   series with markers, a scatter, a limit the user drags
//   stream     data that streams in (60 points a second appended to PlotSeriesData, the last 600
//              kept), a second Y axis, a box per series kept with the legend
//   bode       a logarithmic X axis; dragging the cutoff computes the curve again
//   large      a million points, thinned as Raven draws them, on a symmetric logarithm
//
//   Plot(state, xAxis = PlotAxis(...)) { series(key, y, x); dragLine(key, axis, value) }
//   rememberPlotState()    the view, which stays Raven's: read back, and fitted again
//
// The mouse: drag to move the view, right drag to zoom into a rectangle, the wheel to zoom (over an
// axis: that axis only), a double click to fit the data again, a click on a name in the legend to
// hide its series.

fun main() = application {
    RavenTheme(dark = true) {
        Window(
            onCloseRequest = ::exitApplication,
            state = rememberWindowState(size = DpSize(1280.dp, 820.dp)),
            title = "Raven plots",
        ) { PlotSample() }
    }
}

/** The C example's small random number generator: the same data at every run. */
internal class Noise(private var seed: UInt = 12345u) {
    fun next(): Double {
        seed = seed * 1664525u + 1013904223u
        return (seed shr 8).toDouble() / 16777216.0 - 0.5
    }
}

/** The points the stream keeps: the last 10 seconds at 60 a second. */
internal const val StreamPoints = 600

/**
 * The stream: a point a sixtieth of a second, appended to each series' [PlotSeriesData], which keeps
 * the last [StreamPoints] as Raven does: only the new points reach the plot each frame.
 */
@Stable
internal class Stream(private val noise: Noise) {
    private var time = 0.0

    val wave = PlotSeriesData(StreamPoints)
    val slow = PlotSeriesData(StreamPoints)
    val temperature = PlotSeriesData(StreamPoints)

    var paused: Boolean by mutableStateOf(false)

    /** Adds the point a sixtieth of a second on. */
    fun tick() {
        time += 1.0 / 60.0
        val t = time
        wave.append(sin(2.0 * PI * 0.5 * t) + noise.next() * 0.25, t)
        slow.append(0.6 * sin(2.0 * PI * 0.13 * t) + 0.3 * sin(2.0 * PI * 1.7 * t), t)
        temperature.append(21.0 + 2.5 * sin(0.21 * t) + noise.next() * 0.1, t)
    }
}

internal const val BodePoints = 400

/** 1 Hz to 100 kHz, at even distances on the logarithmic axis. */
internal val Frequencies = DoubleArray(BodePoints) { 10.0.pow(5.0 * it / (BodePoints - 1)) }

/** A filter's response at [Frequencies]: the gain in dB and the phase in degrees. */
internal class Response(val gain: DoubleArray, val phase: DoubleArray)

/** A first order filter's response, its cutoff at [cutoff] (1 Hz at the least: the line may go further). */
internal fun firstOrder(cutoff: Double): Response {
    val f = cutoff.coerceAtLeast(1.0)
    val ratios = Frequencies.map { it / f }
    return Response(
        DoubleArray(BodePoints) { -10.0 * log10(1.0 + ratios[it] * ratios[it]) },
        DoubleArray(BodePoints) { -atan(ratios[it]) * 180.0 / PI },
    )
}

/** A second order filter's response: 10 kHz, Q 0.7071. */
internal val SecondOrder: Response = run {
    val f0 = 10000.0
    val q = 0.7071
    val gain = DoubleArray(BodePoints)
    val phase = DoubleArray(BodePoints)
    for (i in 0 until BodePoints) {
        val ratio = Frequencies[i] / f0
        val real = 1.0 - ratio * ratio
        val imaginary = ratio / q
        gain[i] = -10.0 * log10(real * real + imaginary * imaginary)
        phase[i] = -atan2(imaginary, real) * 180.0 / PI
    }
    Response(gain, phase)
}

internal const val LargePoints = 1_000_000
private const val MeanRun = 10_000

/** A random walk of a million points that crosses zero, and the mean of each run of 10000, drawn in steps. */
internal class Large(val walk: DoubleArray, val meanX: DoubleArray, val meanY: DoubleArray)

internal fun large(noise: Noise): Large {
    val walk = DoubleArray(LargePoints)
    val meanX = DoubleArray(LargePoints / MeanRun)
    val meanY = DoubleArray(LargePoints / MeanRun)
    var position = 0.0
    var sum = 0.0
    for (i in 0 until LargePoints) {
        position += noise.next() * 2.0
        walk[i] = position
        sum += position
        if ((i + 1) % MeanRun == 0) {
            meanX[i / MeanRun] = (i - (MeanRun - 1)).toDouble()
            meanY[i / MeanRun] = sum / MeanRun
            sum = 0.0
        }
    }
    return Large(walk, meanX, meanY)
}

/** The ranges the response keeps, whatever the cutoff: its axes are locked, so Fit all leaves them. */
internal val GainRange = -80.0..5.0
internal val PhaseRange = -190.0..10.0

private val PhaseBlue = Color(0xFF1F78B5)
private val PhaseOrange = Color(0xFFFF800D)
private val LimitRed = Color(0xFFE5484D)
private val MeanRed = Color(0xFFD92629)
private val LineGrey = Color(0xFF8C8C99)

/** The window's content: the bar above the plots, and the four plots two by two; [paused], the stream waits for Resume. */
@Composable
fun PlotSample(paused: Boolean = false) {
    // The million points first, then the stream, as the C example draws its numbers.
    val noise = remember { Noise() }
    val large = remember { large(noise) }
    val stream = remember { Stream(noise).also { it.paused = paused } }
    val states = List(4) { rememberPlotState() }
    var crosshair by remember { mutableStateOf(false) }
    var symlog by remember { mutableStateOf(true) }

    // 60 points a second, by the clock, published once a frame.
    LaunchedEffect(stream.paused) {
        if (stream.paused) return@LaunchedEffect
        var last = withFrameNanos { it }
        var owed = 0.0
        while (true) {
            val now = withFrameNanos { it }
            owed += (now - last) / 1e9 * 60.0
            last = now
            val ticks = owed.toInt().coerceAtMost(StreamPoints)
            owed -= owed.toInt()
            repeat(ticks) { stream.tick() }
        }
    }

    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Plots", fontSize = 26.sp)
                Text(
                    "Drag to move  -  right drag to zoom into a rectangle  -  wheel to zoom (over an axis: that axis only)  -  " +
                        "double click to fit  -  click a name in the legend to hide it",
                    Modifier.alpha(0.6f),
                )
            }
            LabelledSwitch("Crosshair", crosshair, { crosshair = it }, "crosshair")
            LabelledSwitch("Symmetric log", symlog, { symlog = it }, "symlog")
            OutlinedButton({ stream.paused = !stream.paused }, Modifier.testTag("pause")) {
                Text(if (stream.paused) "Resume" else "Pause")
            }
            Button({ states.forEach(PlotState::fit) }, Modifier.testTag("fit")) { Text("Fit all") }
        }

        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Readings(Modifier.weight(1f).fillMaxSize(), states[0], crosshair)
                LiveSignal(Modifier.weight(1f).fillMaxSize(), states[1], crosshair, stream)
            }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Bode(Modifier.weight(1f).fillMaxSize(), states[2], crosshair)
                Column(Modifier.weight(1f).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MillionPoints(Modifier.weight(1f).fillMaxWidth(), states[3], crosshair, symlog, large)
                    val x = states[3].xRange
                    val y = states[3].yRange
                    Text(
                        "$LargePoints points  -  X from ${x.start.fixed(0)} to ${x.endInclusive.fixed(0)}, " +
                            "Y from ${y.start.fixed(1)} to ${y.endInclusive.fixed(1)}",
                        Modifier.alpha(0.6f).testTag("large.view"),
                    )
                }
            }
        }
    }
}

private val Weeks = DoubleArray(12) { it + 1.0 }
private val SensorA = doubleArrayOf(12.1, 13.4, 15.2, 17.8, 20.3, 23.1, 24.6, 24.0, 21.7, 18.2, 14.9, 12.8)
private val SensorB = doubleArrayOf(8.4, 9.1, 11.6, 14.0, 17.2, 20.5, 22.9, 22.4, 19.0, 15.1, 11.3, 9.0)
private val CheckX = doubleArrayOf(2.5, 4.2, 6.1, 7.8, 9.4, 11.6)
private val CheckY = doubleArrayOf(14.8, 18.9, 24.4, 26.1, 20.7, 13.0)

/** 1. The C example's plot written in XML: series with markers, a scatter, a limit the user drags. */
@Composable
private fun Readings(modifier: Modifier, state: PlotState, crosshair: Boolean) {
    var limit by remember { mutableDoubleStateOf(25.0) }
    Plot(
        modifier.testTag("readings"), state, title = "Readings",
        xAxis = PlotAxis(label = "week", format = "%.0f"), yAxis = PlotAxis(label = "value"),
        legend = PlotLegend.TopLeft, crosshair = crosshair,
    ) {
        series("a", SensorA, x = Weeks, name = "Sensor A", marker = PlotMarker.Circle, lineWidth = 2f)
        series("b", SensorB, x = Weeks, name = "Sensor B", marker = PlotMarker.Square, markerFilled = false, line = PlotLine.Dashed)
        series("checks", CheckY, x = CheckX, name = "Spot checks", line = PlotLine.None, marker = PlotMarker.Diamond, markerSize = 5f)
        dragLine("limit", PlotAxisId.Y, limit, { limit = it }, label = "limit", color = LimitRed)
    }
}

/** 2. Data that streams in: the last 10 seconds, the temperature against a second vertical axis; a box per series, kept with the legend. */
@Composable
private fun LiveSignal(modifier: Modifier, state: PlotState, crosshair: Boolean, stream: Stream) {
    val shown = remember { mutableStateMapOf("wave" to true, "slow" to true, "temperature" to true) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Plot(
            Modifier.weight(1f).fillMaxWidth().testTag("stream"), state, title = "Live signal",
            xAxis = PlotAxis(label = "time (s)"), yAxis = PlotAxis(label = "signal"),
            y2Axis = PlotAxis(label = "temperature", format = "%.1f", grid = false),
            legend = PlotLegend.TopLeft, crosshair = crosshair,
            onSeriesVisibleChange = { key, visible -> shown[key as String] = visible },
        ) {
            series("wave", stream.wave, name = "wave", visible = shown["wave"])
            series("slow", stream.slow, name = "slow", lineWidth = 1.25f, fillOpacity = 0.18f, visible = shown["slow"])
            series("temperature", stream.temperature, name = "temperature", line = PlotLine.Dashed, lineWidth = 2f, axes = PlotAxes.XY2, visible = shown["temperature"])
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            for (key in listOf("wave", "slow", "temperature")) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(shown.getValue(key), { shown[key] = it }, Modifier.testTag("show.$key"))
                    Text(key)
                }
            }
        }
    }
}

/** 3. A logarithmic X: the response of two filters, the first one's cutoff dragged. */
@Composable
private fun Bode(modifier: Modifier, state: PlotState, crosshair: Boolean) {
    var cutoff by remember { mutableDoubleStateOf(1000.0) }
    var level by remember { mutableDoubleStateOf(-3.0) }
    val rc = remember(cutoff.coerceAtLeast(1.0)) { firstOrder(cutoff) }
    Plot(
        modifier.testTag("bode"), state, title = "Frequency response (drag the cutoff)",
        xAxis = PlotAxis(label = "frequency (Hz)", scale = PlotScale.Log),
        // A dB scale that does not jump when the cutoff moves.
        yAxis = PlotAxis(label = "gain (dB)", format = "%g dB", range = GainRange, locked = true),
        y2Axis = PlotAxis(label = "phase (deg)", range = PhaseRange, locked = true, grid = false),
        legend = PlotLegend.BottomLeft, crosshair = crosshair,
    ) {
        series("rc gain", rc.gain, x = Frequencies, name = "RC gain", lineWidth = 2.25f)
        series("2nd gain", SecondOrder.gain, x = Frequencies, name = "2nd order gain", lineWidth = 2.25f)
        // The phases against the axis on the right, dotted, in the colours of their gains.
        series("rc phase", rc.phase, x = Frequencies, name = "RC phase", line = PlotLine.Dotted, lineWidth = 1.75f, color = PhaseBlue, axes = PlotAxes.XY2)
        series(
            "2nd phase", SecondOrder.phase, x = Frequencies, name = "2nd order phase",
            line = PlotLine.Dotted, lineWidth = 1.75f, color = PhaseOrange, axes = PlotAxes.XY2,
        )
        dragLine("cutoff", PlotAxisId.X, cutoff, { cutoff = it }, label = "cutoff")
        dragLine("-3 dB", PlotAxisId.Y, level, { level = it }, label = "-3 dB", color = LineGrey)
    }
}

/** 4. A million points, thinned as they are drawn; Y on a symmetric logarithm when [symlog]. */
@Composable
private fun MillionPoints(modifier: Modifier, state: PlotState, crosshair: Boolean, symlog: Boolean, large: Large) {
    Plot(
        modifier.testTag("large"), state, title = "A million points",
        xAxis = PlotAxis(label = "step"),
        yAxis = PlotAxis(label = "position", scale = if (symlog) PlotScale.Symlog else PlotScale.Linear, linearThreshold = 10.0),
        legend = PlotLegend.TopLeft, crosshair = crosshair,
    ) {
        // No x: the points are numbered 0, 1, 2...
        series("walk", large.walk, name = "random walk", lineWidth = 1f)
        series("mean", large.meanY, x = large.meanX, name = "mean of 10000", step = true, lineWidth = 2.5f, color = MeanRed)
    }
}

@Composable
private fun LabelledSwitch(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, tag: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Switch(checked, onCheckedChange, Modifier.testTag(tag))
        Text(text)
    }
}

/** This number with [decimals] places, as printf's `%.Nf` writes it. */
internal fun Double.fixed(decimals: Int): String {
    val scale = 10.0.pow(decimals)
    val rounded = round(abs(this) * scale).toLong()
    val sign = if (this < 0 && rounded != 0L) "-" else ""
    if (decimals == 0) return "$sign$rounded"
    val unit = scale.toLong()
    return "$sign${rounded / unit}.${(rounded % unit).toString().padStart(decimals, '0')}"
}
