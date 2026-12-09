package io.github.riyadmondol2006.idsheetstudio.image

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JpegFitTest {
    /** A plausible encoder: size grows with quality. */
    private fun fakeSize(q: Int) = 1_000 + q * q * 12

    @Test fun picksTheBestQualityWhenEverythingFits() {
        assertEquals(JpegFit.BEST_QUALITY, JpegFit.fitQuality(1_000_000, ::fakeSize))
    }

    @Test fun picksTheHighestQualityUnderTheLimit() {
        for (limit in listOf(8_000, 15_000, 40_000, 90_000)) {
            val q = JpegFit.fitQuality(limit, ::fakeSize)!!
            assertTrue("q=$q fits", fakeSize(q) <= limit)
            if (q < JpegFit.BEST_QUALITY) assertTrue("q+1 must not fit", fakeSize(q + 1) > limit)
        }
    }

    @Test fun returnsNullWhenEvenTheLowestQualityIsTooBig() {
        assertNull(JpegFit.fitQuality(fakeSize(JpegFit.MIN_QUALITY) - 1, ::fakeSize))
        assertEquals(JpegFit.MIN_QUALITY, JpegFit.fitQuality(fakeSize(JpegFit.MIN_QUALITY), ::fakeSize))
    }

    @Test fun usesFewEncodes() {
        var calls = 0
        JpegFit.fitQuality(30_000) { calls++; fakeSize(it) }
        assertTrue("calls=$calls", calls <= 10)
    }
}
