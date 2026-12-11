package raven.compose.ui

/**
 * Compose's opt-in marker for Compose UI's experimental API, accepted so code that opts in compiles unedited. Nothing in
 * compose-raven requires it: it marks only what an app marks with it (spec section 12).
 */
@RequiresOptIn("This API is experimental and is likely to change or be removed in the future.")
@Retention(AnnotationRetention.BINARY)
public annotation class ExperimentalComposeUiApi

/**
 * Compose's marker for API shared between its own modules, accepted so code that opts in compiles
 * unedited. Nothing in compose-raven requires it.
 */
@RequiresOptIn("Unstable API for use only between compose-ui modules sharing the same exact version, subject to change without notice in major, minor, or patch releases.")
@Retention(AnnotationRetention.BINARY)
public annotation class InternalComposeUiApi
