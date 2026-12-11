package raven.compose.ui.res

/**
 * Compose's opt-in marker for Compose Multiplatform resources' experimental API, accepted so code that opts in compiles unedited. Nothing in
 * compose-raven requires it: it marks only what an app marks with it (spec section 12).
 */
@RequiresOptIn("This API is experimental and is likely to change or to be removed in the future.")
@Retention(AnnotationRetention.BINARY)
public annotation class ExperimentalResourceApi
