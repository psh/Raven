@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui.theme

import raven.compose.ui.graphics.painter.Painter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.LocalRavenHost
import raven.compose.ui.LocalSubtreeSettings
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.Material
import raven.compose.ui.text.LocalTextStyle
import raven.compose.ui.text.font.FontFamily
import raven.compose.ui.text.font.LocalFontFamily
import raven.compose.ui.text.font.font

/** How every widget is drawn, app-wide: Raven's own looks and those that imitate a platform. */
public enum class Look {
    /** Raven, flat and dense, for tools. The look at start. */
    Raven,

    /** Raven in glass: translucent capsules that refract and blur what is behind them. */
    Glass,

    /** Black and white, thick borders and larger text, for low vision. */
    HighContrast,

    /** Windows 11 (Fluent). */
    Windows,

    /** macOS Sequoia (Aqua). */
    Macos,

    /** GNOME (libadwaita). */
    Gnome,

    /** The look of the platform the app runs on: Windows, macOS (macOS Glass from macOS 26) or GNOME. */
    Native,

    /** macOS 26 Tahoe (Liquid Glass). */
    MacosGlass,
}

/**
 * Raven's look and theme, in two places.
 *
 * At application level, around the windows (`application { RavenTheme(...) { Window(...) { } } }`,
 * or the outermost `RavenTheme` of `singleWindowApplication`'s content), it emits no node and makes
 * the app-wide settings: [look] and [dark] as one look, [theme] as the app theme, [accent], from
 * which Raven derives the hovered and pressed shades, the focus outline, the selection and the
 * links, [material], what every widget without one of its own is made of, [fontFamily], the font
 * of every text that has none of its own (`Rtheme_set_font`), and [metrics], Raven's theme metrics
 * (a compact density, larger text), a metric left out going back to the look's. A look or theme
 * change resets Raven's accent, material and metrics, so they and the font are applied again after
 * one. A changed [ThemeMetric.FontSize] resizes [Typography.fromTheme]'s roles.
 *
 * Also app-wide: [styles], colours, metrics and materials for the widgets of a Raven type or of a
 * class (`Modifier.styleClass`), in place of a theme file's `<Style>`s once given; and
 * [wallpaper], drawn behind the content of every window that has no background of its own, where
 * null keeps the look's. Taking the wallpaper away again sets the look again, so the look's comes
 * back, and the rest is applied again after it.
 *
 * Inside a window, [theme] gives the content its own theme. As `MaterialTheme`, it emits no node,
 * so the content is laid out as if it were not there: every node of the content gives its own
 * widget the theme, and Raven passes it on to the widgets inside. [fontFamily] goes to the content
 * the same way (`Rwidget_set_font`), for its texts that have no font of their own; Raven-drawn text
 * such as menus opened from the content follows it. The innermost theme and family win. A name
 * Raven doesn't know is reported once, by Raven, and leaves the widgets' themes as they were. The
 * app-wide settings can't be made there: setting [look], [dark], [accent], [material] or [metrics]
 * logs an error and does nothing.
 *
 * In either place, [typography] gives the content its text roles, `RavenTheme.typography`, and its
 * `body` as the text style; null keeps the outer one, or [Typography.fromTheme].
 *
 * A null setting leaves Raven's as it is. [theme] names a theme from [loadTheme], a built-in one or
 * a look ("WindowsLight"). [Material.Default] is the material the look and theme give. Only Raven's
 * own looks are made of glass: the others keep [Material.Solid], and Raven warns.
 */
@Composable
public fun RavenTheme(
    look: Look? = null,
    dark: Boolean? = null,
    theme: String? = null,
    accent: Color? = null,
    material: Material? = null,
    fontFamily: FontFamily? = null,
    typography: Typography? = null,
    metrics: Map<ThemeMetric, Float> = emptyMap(),
    styles: List<ThemeStyle> = emptyList(),
    wallpaper: Painter? = null,
    content: @Composable () -> Unit,
) {
    // Bold and italic text without a family of its own follows the innermost family given.
    val family = fontFamily ?: LocalFontFamily.current
    val typographyLocals = if (typography == null) emptyArray() else arrayOf(
        LocalTypography provides typography,
        LocalTextStyle provides LocalTextStyle.current.merge(typography.body),
    )
    when (LocalThemePlacement.current) {
        ThemePlacement.Application -> {
            ApplyAppTheme(look, dark, theme, accent, material, fontFamily, metrics, styles, wallpaper)
            CompositionLocalProvider(LocalFontFamily provides family, *typographyLocals, content = content)
        }
        ThemePlacement.TopOfSingleWindow -> {
            ApplyAppTheme(look, dark, theme, accent, material, fontFamily, metrics, styles, wallpaper)
            CompositionLocalProvider(
                LocalThemePlacement provides ThemePlacement.Window, LocalFontFamily provides family, *typographyLocals, content = content,
            )
        }
        ThemePlacement.Window -> {
            if (look != null || dark != null || accent != null || material != null || metrics.isNotEmpty() || styles.isNotEmpty() || wallpaper != null) {
                DisposableEffect(look, dark, accent, material, metrics, styles, wallpaper) {
                    themeErrorSink("RavenTheme: look, dark, accent, material, metrics, styles and wallpaper are app-wide, and only an application-level RavenTheme may set them")
                    onDispose { }
                }
            }
            // Provided even when null, so changing the theme to or from null keeps the content's state.
            val subtree = LocalSubtreeSettings.current
            val settings = subtree.copy(theme = theme ?: subtree.theme, font = fontFamily ?: subtree.font)
            CompositionLocalProvider(LocalSubtreeSettings provides settings, LocalFontFamily provides family, *typographyLocals, content = content)
        }
    }
}

@Composable
private fun ApplyAppTheme(
    look: Look?,
    dark: Boolean?,
    theme: String?,
    accent: Color?,
    material: Material?,
    fontFamily: FontFamily?,
    metrics: Map<ThemeMetric, Float>,
    styles: List<ThemeStyle>,
    wallpaper: Painter?,
) {
    val host = LocalRavenHost.current
    // An effect, not a SideEffect: it runs before the windows' own effects create and fill them.
    DisposableEffect(look, dark, theme, accent, material, fontFamily, metrics, styles, wallpaper) {
        host.theme.apply(look, dark, theme, accent, material, fontFamily?.let { host.font(it) }, metrics, styles, wallpaper)
        onDispose { }
    }
}

/** What the app theme has, for the composition. */
public object RavenTheme {
    /**
     * The app theme's colours. Readers recompose when the look or theme changes. Subtree themes
     * aren't seen here.
     */
    public val colors: RavenColors
        @Composable
        @ReadOnlyComposable
        get() = LocalRavenColors.current

    /**
     * Every named theme Raven has, the built-in ones included, as snapshot state: it follows
     * [loadTheme], a look change, and Raven's reload of a theme file, which can rename it. It is
     * valid only while Raven runs, on its UI thread.
     */
    public val themeNames: List<String>
        get() = runningHost("RavenTheme.themeNames").theme.themeNames

    /** The text roles the innermost `RavenTheme(typography)` gives, or else [Typography.fromTheme]. */
    public val typography: Typography
        @Composable
        @ReadOnlyComposable
        get() = LocalTypography.current ?: Typography.fromTheme()
}

/** The app theme's colours, provided by the host to the application composition and every window. */
internal val LocalRavenColors = compositionLocalOf<RavenColors> { error("no RavenHost") }

/**
 * Where a [RavenTheme] is, which decides whether it may make the app-wide settings: in the
 * application composition, at the top of `singleWindowApplication`'s content, or in a window.
 */
internal enum class ThemePlacement { Application, TopOfSingleWindow, Window }

internal val LocalThemePlacement = staticCompositionLocalOf { ThemePlacement.Application }

/** Where [RavenTheme]'s errors go. */
internal var themeErrorSink: (String) -> Unit = { println("compose-raven: error: $it") }
