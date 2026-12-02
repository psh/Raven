package raven.compose.ui

import raven.cinterop.R_DIRECTION_AUTO
import raven.cinterop.R_DIRECTION_LTR
import raven.cinterop.R_DIRECTION_RTL
import raven.cinterop.Rset_layout_direction

/** The direction of the windows, as `RavenLocale.layoutDirection` sets it. */
public enum class LocaleDirection { Auto, Ltr, Rtl }

/** Raven's locale: the windows' direction. */
@OptIn(InternalComposeRavenApi::class)
public object RavenLocale {
    /**
     * The direction of every window: [LocaleDirection.Auto] (the language's, the default),
     * left to right or right to left (`Rset_layout_direction`). `LocalLayoutDirection` follows it.
     */
    public var layoutDirection: LocaleDirection = LocaleDirection.Auto
        set(value) {
            field = value
            Rset_layout_direction(
                when (value) {
                    LocaleDirection.Auto -> R_DIRECTION_AUTO
                    LocaleDirection.Ltr -> R_DIRECTION_LTR
                    LocaleDirection.Rtl -> R_DIRECTION_RTL
                },
            )
            RavenHost.running?.refreshLayoutDirection()
        }
}
