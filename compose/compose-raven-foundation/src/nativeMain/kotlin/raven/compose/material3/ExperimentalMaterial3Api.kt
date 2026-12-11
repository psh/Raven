package raven.compose.material3

/**
 * Compose's opt-in marker for Material 3's experimental API (Material 3 itself is on hold), accepted so code that opts in compiles unedited. Nothing in
 * compose-raven requires it: it marks only what an app marks with it (spec section 12).
 */
@RequiresOptIn("This material API is experimental and is likely to change or to be removed in the future.")
@Retention(AnnotationRetention.BINARY)
public annotation class ExperimentalMaterial3Api
