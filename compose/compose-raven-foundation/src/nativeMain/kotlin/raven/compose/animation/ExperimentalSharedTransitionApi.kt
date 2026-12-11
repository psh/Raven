package raven.compose.animation

/**
 * Compose's opt-in marker for shared transitions, which compose-raven doesn't offer, accepted so code that opts in compiles unedited. Nothing in
 * compose-raven requires it: it marks only what an app marks with it (spec section 12).
 */
@RequiresOptIn("This is an experimental animation API for shared elements.")
@Retention(AnnotationRetention.BINARY)
public annotation class ExperimentalSharedTransitionApi
