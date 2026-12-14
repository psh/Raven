package raven.compose.material.icons

/**
 * Compose's Material icons, as `ImageVector`s: the core set's 49 names in five styles, each a
 * getter on one of these objects (`Icons.Filled.Search`, `Icons.TwoTone.Star`), baked when this
 * module is built from Google's drawables. The names Compose mirrors right to left are in
 * [AutoMirrored], and also, deprecated, in each style with mirroring off.
 */
public object Icons {
    /** The default style, [Filled]. */
    public val Default: Filled = Filled

    /** Filled icons, Material's default style. */
    public object Filled

    /** Outlined icons. */
    public object Outlined

    /** Icons with rounded corners. */
    public object Rounded

    /** Icons with sharp corners. */
    public object Sharp

    /** Two-tone icons: an outline over a lighter fill. */
    public object TwoTone

    /** The icons that flip right to left, in each style. */
    public object AutoMirrored {
        /** The default style, [Filled]. */
        public val Default: Filled = Filled

        public object Filled

        public object Outlined

        public object Rounded

        public object Sharp

        public object TwoTone
    }
}
