package raven.compose.lottie

import platform.posix.usleep
import raven.compose.ui.test.RavenTestScope
import kotlin.test.fail

/** Draws frames until [result] has loaded or failed: the parse runs on another thread. */
internal fun RavenTestScope.awaitLoad(result: () -> LottieCompositionResult?) {
    repeat(400) {
        if (result()?.isComplete == true) return
        usleep(5_000u)
        waitForIdle()
    }
    fail("the composition neither loaded nor failed")
}
