package raven.sample.lottie

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import compose_raven.samples.lottie.generated.resources.Res
import raven.compose.foundation.Button
import raven.compose.foundation.Canvas
import raven.compose.foundation.Slider
import raven.compose.foundation.Text
import raven.compose.ui.Alignment
import raven.compose.foundation.layout.Arrangement
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.padding
import raven.compose.foundation.layout.size
import raven.compose.foundation.layout.width
import raven.compose.lottie.LottieAnimation
import raven.compose.lottie.LottieCompositionSpec
import raven.compose.lottie.LottieConstants
import raven.compose.lottie.animateLottieCompositionAsState
import raven.compose.lottie.rememberLottieComposition
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.application
import raven.compose.ui.geometry.Offset
import raven.compose.ui.graphics.Color
import raven.compose.ui.testTag
import raven.compose.ui.theme.RavenTheme
import raven.compose.ui.unit.dp
import kotlin.math.roundToInt

// compose-raven-lottie: a Lottie animation drawn by ThorVG into an image, an ordinary widget.
//
//   rememberLottieComposition(JsonString(json))     the animation, parsed off the UI thread
//   animateLottieCompositionAsState(...)            its progress on the frame clock
//   LottieAnimation(composition, { progress })      drawn at the widget's size in pixels
//
// The animation is files/orbit.json, made by hand; the Canvas behind it shows through.

fun main() = application {
    RavenTheme(dark = true) {
        Window(onCloseRequest = ::exitApplication, title = "Raven - Lottie") { LottieSample() }
    }
}

/** The window's content: the animation over a canvas, and its controls. */
@Composable
fun LottieSample() {
    var json by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { json = Res.readBytes("files/orbit.json").decodeToString() }
    var playing by remember { mutableStateOf(true) }
    var speed by remember { mutableFloatStateOf(1f) }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Button({ playing = !playing }, Modifier.testTag("play")) { Text(if (playing) "Pause" else "Play", Modifier.testTag("play label")) }
            Text("Speed")
            Slider(speed, { speed = it }, Modifier.width(200.dp).testTag("speed"), valueRange = 0.25f..3f)
            Text(speedText(speed), Modifier.testTag("speed label"))
        }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            // Behind the animation: a grid, showing through where it draws nothing.
            Canvas(Modifier.fillMaxSize().testTag("canvas")) {
                val step = 24f
                var x = 0f
                while (x < size.width) {
                    drawLine(Color(1f, 1f, 1f, 0.08f), Offset(x, 0f), Offset(x, size.height))
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(Color(1f, 1f, 1f, 0.08f), Offset(0f, y), Offset(size.width, y))
                    y += step
                }
                drawCircle(Color(0.49f, 0.36f, 1f, 0.15f), radius = size.minDimension / 3, center = Offset(size.width / 2, size.height / 2))
            }
            json?.let { Orbit(it, playing, speed) }
        }
    }
}

/** The animation of [json], looping while [playing] at [speed]. */
@Composable
fun Orbit(json: String, playing: Boolean, speed: Float) {
    val composition by rememberLottieComposition(LottieCompositionSpec.JsonString(json))
    val progress by animateLottieCompositionAsState(
        composition, isPlaying = playing, restartOnPlay = false, iterations = LottieConstants.IterateForever, speed = speed,
    )
    // (progress is read in the lambda, not here: the animation doesn't recompose the sample)
    LottieAnimation(composition, { progress }, Modifier.fillMaxSize().testTag("orbit"))
    LaunchedEffect(Unit) { snapshotFlow { progress }.collect { SampleProgress.value = it } }
}

/** The progress last shown, for the tests. */
internal object SampleProgress {
    var value: Float = 0f
}

/** The speed beside the slider: "1.5x". */
internal fun speedText(speed: Float): String = "${(speed * 100f).roundToInt() / 100f}x"
