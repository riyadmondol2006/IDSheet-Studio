package io.github.riyadmondol2006.idsheetstudio.image

import android.graphics.Bitmap
import io.github.riyadmondol2006.idsheetstudio.domain.model.PhotoItem
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlin.math.roundToInt

/** One finished photo for online applications. */
class DigitalPhoto(val bytes: ByteArray, val widthPx: Int, val heightPx: Int, val quality: Int)

/** The size limit can't be met even at the lowest quality; [smallestBytes] is the best possible. */
class SizeLimitException(val smallestBytes: Int) : IOException("Can't reach the size limit at this resolution")

/**
 * Renders a single photo exactly as it would be printed (crop, rotation, background colour) as a
 * JPEG of a chosen pixel width, optionally under a maximum file size, as many online passport and
 * visa forms require. The height follows the photo's own aspect ratio.
 */
class DigitalPhotoExporter(private val renderer: PhotoRenderer) {

    fun heightFor(photo: PhotoItem, widthPx: Int): Int =
        (widthPx * photo.size.height / photo.size.width).roundToInt().coerceAtLeast(1)

    @Throws(IOException::class)
    fun render(photo: PhotoItem, widthPx: Int, maxBytes: Int?): DigitalPhoto {
        require(widthPx in MIN_WIDTH..MAX_WIDTH) { "Width must be $MIN_WIDTH–$MAX_WIDTH px" }
        val heightPx = heightFor(photo, widthPx)
        val bitmap = renderer.render(photo, widthPx, heightPx) ?: throw IOException("Could not read the photo.")
        try {
            fun encode(quality: Int): ByteArray = ByteArrayOutputStream(widthPx * heightPx / 4).also {
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, it)
            }.toByteArray()

            if (maxBytes == null) return DigitalPhoto(encode(JpegFit.BEST_QUALITY), widthPx, heightPx, JpegFit.BEST_QUALITY)
            val quality = JpegFit.fitQuality(maxBytes) { encode(it).size }
                ?: throw SizeLimitException(encode(JpegFit.MIN_QUALITY).size)
            return DigitalPhoto(encode(quality), widthPx, heightPx, quality)
        } finally {
            bitmap.recycle()
        }
    }

    companion object {
        const val MIN_WIDTH = 50
        const val MAX_WIDTH = 4000
    }
}
