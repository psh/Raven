package raven.compose.ui.tooling.preview

import kotlin.reflect.KClass

/**
 * Compose's preview marker, accepted and doing nothing, so code that marks its previews compiles
 * unedited. A preview that renders is the raven skill's `renderPreview` (spec section 12). The
 * parameters are Compose's, and read by nothing.
 */
@MustBeDocumented
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.ANNOTATION_CLASS, AnnotationTarget.FUNCTION)
@Repeatable
public annotation class Preview(
    val name: String = "",
    val group: String = "",
    val apiLevel: Int = -1,
    val widthDp: Int = -1,
    val heightDp: Int = -1,
    val locale: String = "",
    val fontScale: Float = 1f,
    val showSystemUi: Boolean = false,
    val showBackground: Boolean = false,
    val backgroundColor: Long = 0,
    val uiMode: Int = 0,
    val device: String = "",
    val wallpaper: Int = -1,
)

/** Compose's marker of a preview's parameter, given by [provider]; accepted and doing nothing. */
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.VALUE_PARAMETER)
public annotation class PreviewParameter(val provider: KClass<out PreviewParameterProvider<*>>, val limit: Int = Int.MAX_VALUE)

/** The values a [PreviewParameter] gives a preview, as Compose's. */
public interface PreviewParameterProvider<T> {
    public val values: Sequence<T>
    public val count: Int get() = values.count()
}
