package raven.compose.foundation

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * How a composable shows its interactions, as Compose's. compose-raven draws its own default,
 * [LocalIndication]'s: the theme's hover and press shades over the composable (spec section 6,
 * Interaction and semantics). An app's own `Indication` isn't drawn (spec section 12).
 */
public interface Indication

/** compose-raven's default indication: Raven's hover and press shades. */
internal object RavenIndication : Indication

/** The indication `clickable` draws unless given one, as Compose's: Raven's shades by default. */
public val LocalIndication: ProvidableCompositionLocal<Indication> = staticCompositionLocalOf { RavenIndication }
