package raven.compose.foundation.layout

/**
 * Compose's opt-in marker for Foundation layout's experimental API, accepted so code that opts in compiles unedited. Nothing in
 * compose-raven requires it: it marks only what an app marks with it (spec section 12).
 */
@RequiresOptIn("The API of this layout is experimental and is likely to change in the future.")
@Retention(AnnotationRetention.BINARY)
public annotation class ExperimentalLayoutApi
