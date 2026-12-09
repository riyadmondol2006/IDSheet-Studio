package io.github.riyadmondol2006.idsheetstudio.image

/** Picks the JPEG quality that gets an image under a file-size limit. */
object JpegFit {
    const val BEST_QUALITY = 95
    const val MIN_QUALITY = 20

    /**
     * Highest quality in [MIN_QUALITY]..[BEST_QUALITY] whose encoded size is at most [maxBytes], or
     * null when even [MIN_QUALITY] is too large. Encoded size grows with quality, so this is a
     * binary search; [encodedSize] is called at most 8 times.
     */
    fun fitQuality(maxBytes: Int, encodedSize: (quality: Int) -> Int): Int? {
        if (encodedSize(BEST_QUALITY) <= maxBytes) return BEST_QUALITY
        if (encodedSize(MIN_QUALITY) > maxBytes) return null
        var low = MIN_QUALITY      // fits
        var high = BEST_QUALITY    // does not fit
        while (high - low > 1) {
            val mid = (low + high) / 2
            if (encodedSize(mid) <= maxBytes) low = mid else high = mid
        }
        return low
    }
}
