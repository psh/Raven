package raven.compose.ui.graphics

/**
 * Pixels the app holds itself: [width] by [height] pixels of straight RGBA, row by row from the
 * top, [rgba] being `width * height * 4` bytes. For what goes to other applications, which take
 * pixels rather than a texture: a drag's picture, an image on the clipboard. `ImageBitmap(width,
 * height, rgba)` shows them.
 */
public class RgbaImage(public val width: Int, public val height: Int, public val rgba: ByteArray) {
    init {
        require(width > 0 && height > 0) { "RgbaImage: $width x $height has no pixels" }
        require(rgba.size == width * height * 4) { "RgbaImage: ${rgba.size} bytes for $width x $height pixels" }
    }

    override fun equals(other: Any?): Boolean =
        other is RgbaImage && other.width == width && other.height == height && other.rgba.contentEquals(rgba)

    override fun hashCode(): Int = (width * 31 + height) * 31 + rgba.contentHashCode()

    override fun toString(): String = "RgbaImage($width x $height)"
}
