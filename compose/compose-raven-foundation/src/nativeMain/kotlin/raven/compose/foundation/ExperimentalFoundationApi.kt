package raven.compose.foundation

/**
 * Compose's opt-in marker for Foundation's experimental API, accepted so code that opts in compiles unedited. Nothing in
 * compose-raven requires it: it marks only what an app marks with it (spec section 12).
 */
@RequiresOptIn("This foundation API is experimental and is likely to change or be removed in the future.")
@Retention(AnnotationRetention.BINARY)
public annotation class ExperimentalFoundationApi
