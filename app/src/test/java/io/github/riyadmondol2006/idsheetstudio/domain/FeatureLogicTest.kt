package io.github.riyadmondol2006.idsheetstudio.domain

import io.github.riyadmondol2006.idsheetstudio.core.Margins
import io.github.riyadmondol2006.idsheetstudio.core.RectMm
import io.github.riyadmondol2006.idsheetstudio.core.SizeMm
import io.github.riyadmondol2006.idsheetstudio.domain.layout.LayoutEngine
import io.github.riyadmondol2006.idsheetstudio.domain.layout.SheetComposer
import io.github.riyadmondol2006.idsheetstudio.domain.layout.SheetOp
import io.github.riyadmondol2006.idsheetstudio.domain.model.BackgroundState
import io.github.riyadmondol2006.idsheetstudio.domain.model.BorderSettings
import io.github.riyadmondol2006.idsheetstudio.domain.model.CutGuides
import io.github.riyadmondol2006.idsheetstudio.domain.model.LayoutStrategy
import io.github.riyadmondol2006.idsheetstudio.domain.model.PaperSizes
import io.github.riyadmondol2006.idsheetstudio.domain.model.PhotoItem
import io.github.riyadmondol2006.idsheetstudio.domain.model.PhotoTransform
import io.github.riyadmondol2006.idsheetstudio.domain.model.SheetSettings
import io.github.riyadmondol2006.idsheetstudio.image.CropMath
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureLogicTest {
    private fun photo(id: String, w: Double, h: Double, qty: Int, order: Int = 0) = PhotoItem(
        id = id, projectId = "p", orderIndex = order, originalPath = "/x", cutoutPath = null,
        sourceWidth = 3000, sourceHeight = 4000, presetId = "custom", size = SizeMm(w, h), quantity = qty,
        transform = PhotoTransform(), useCutout = false, backgroundColor = PhotoItem.WHITE,
        backgroundState = BackgroundState.ORIGINAL, backgroundError = null, label = id, revision = 0,
    )

    // ---- Fill the page ----

    @Test fun fillsAnA4PageWithPassportPhotosExactly() {
        val settings = SheetSettings(strategy = LayoutStrategy.ROWS)
        val photos = listOf(photo("a", 35.0, 45.0, 1))
        // Printable 200 x 287 mm at 2 mm spacing: 5 columns x 6 rows.
        assertEquals(30, LayoutEngine.maxQuantityWithinPages(photos, "a", settings))
    }

    @Test fun filledQuantityLaysOutOnOnePageAndOneMoreNeedsASecond() {
        for (strategy in LayoutStrategy.entries) {
            val settings = SheetSettings(strategy = strategy)
            val photos = listOf(photo("a", 35.0, 45.0, 3), photo("b", 20.0, 25.0, 5, 1))
            val q = LayoutEngine.maxQuantityWithinPages(photos, "a", settings)
            val filled = photos.map { if (it.id == "a") it.copy(quantity = q) else it }
            val ok = LayoutEngine.layout(filled, settings)
            assertEquals("$strategy pages", 1, ok.pageCount)
            assertTrue("$strategy unplaced", ok.unplaced.isEmpty())
            val more = LayoutEngine.layout(photos.map { if (it.id == "a") it.copy(quantity = q + 1) else it }, settings)
            assertTrue("$strategy one more must not fit on one page", more.pageCount > 1 || more.unplaced.isNotEmpty())
        }
    }

    @Test fun fillKeepsTheCurrentPageCountWhenAlreadyOnTwoPages() {
        val settings = SheetSettings(strategy = LayoutStrategy.ROWS)
        val photos = listOf(photo("a", 35.0, 45.0, 31)) // 31 passport photos need 2 pages
        val q = LayoutEngine.maxQuantityWithinPages(photos, "a", settings)
        assertEquals(60, q)
    }

    @Test fun photoThatCannotBePlacedKeepsItsQuantity() {
        val settings = SheetSettings()
        val photos = listOf(photo("huge", 400.0, 400.0, 3))
        assertEquals(3, LayoutEngine.maxQuantityWithinPages(photos, "huge", settings))
        assertEquals(0, LayoutEngine.maxQuantityWithinPages(photos, "missing", settings))
    }

    @Test fun tinyPhotosAreCappedAtTheMaximumQuantity() {
        val settings = SheetSettings(paperId = PaperSizes.LEGAL.id, strategy = LayoutStrategy.ROWS, spacingMm = 0.0, margins = Margins.all(0.0))
        val photos = listOf(photo("dot", 5.0, 5.0, 1))
        assertEquals(PhotoItem.MAX_QUANTITY, LayoutEngine.maxQuantityWithinPages(photos, "dot", settings))
    }

    // ---- Effective resolution ----

    @Test fun effectiveDpiMatchesHandCalculation() {
        // 3000 px across 35 mm (1.378 in) when the width limits the cover scale -> 2177 DPI.
        val dpi = CropMath.effectiveDpi(3000, 4000, 35.0, 45.0, PhotoTransform())
        assertEquals((3000 / (35.0 / 25.4)).toInt(), dpi)
        // Zooming in 2x halves the resolution; zooming out doubles it.
        val zoomedIn = CropMath.effectiveDpi(3000, 4000, 35.0, 45.0, PhotoTransform(zoom = 2.0))
        assertTrue("zoomedIn=$zoomedIn dpi=$dpi", kotlin.math.abs(zoomedIn - dpi / 2) <= 1)
        assertTrue(CropMath.effectiveDpi(3000, 4000, 35.0, 45.0, PhotoTransform(zoom = 0.5)) > dpi)
    }

    @Test fun smallSourceIsFlaggedAndDegenerateInputIsSafe() {
        assertTrue(CropMath.effectiveDpi(400, 500, 35.0, 45.0, PhotoTransform()) < CropMath.LOW_DPI)
        assertTrue(CropMath.effectiveDpi(200, 250, 35.0, 45.0, PhotoTransform()) < CropMath.VERY_LOW_DPI)
        assertEquals(Int.MAX_VALUE, CropMath.effectiveDpi(0, 0, 35.0, 45.0, PhotoTransform()))
        // Rotation by 90 degrees uses the other source side.
        val upright = CropMath.effectiveDpi(1000, 2000, 35.0, 45.0, PhotoTransform())
        val sideways = CropMath.effectiveDpi(1000, 2000, 35.0, 45.0, PhotoTransform(rotation = 90.0))
        assertTrue(upright != sideways)
    }

    // ---- Calibration ruler ----

    private fun rulerLines(settings: SheetSettings): List<SheetOp.Line> {
        val size = settings.pageSize
        val layout = LayoutEngine.layout(listOf(photo("a", 35.0, 45.0, 4)), settings)
        return SheetComposer.composePage(0, size, layout.placementsOn(0), settings).ops.filterIsInstance<SheetOp.Line>()
            .filter { it.stroke.widthMm == SheetComposer.RULER_WIDTH_MM }
    }

    @Test fun rulerIsExactlyFiftyMillimetresWithSixTicks() {
        val lines = rulerLines(SheetSettings(calibrationRuler = true, cutGuides = CutGuides.NONE))
        val base = lines.single { it.y1 == it.y2 }
        assertEquals(50.0, base.x2 - base.x1, 1e-9)
        assertEquals(105.0 - 25.0, base.x1, 1e-9)               // centred on A4
        val ticks = lines.filter { it.x1 == it.x2 }
        assertEquals(6, ticks.size)
        assertEquals(listOf(0.0, 10.0, 20.0, 30.0, 40.0, 50.0), ticks.map { it.x1 - base.x1 })
        val page = RectMm(0.0, 0.0, 210.0, 297.0)
        assertTrue(lines.all { page.containsPoint(it.x1, it.y1) && page.containsPoint(it.x2, it.y2) })
        // Inside the bottom margin, below the printable area (297 - 5 = 292).
        assertTrue(lines.all { it.y1 >= 292.0 && it.y2 <= 297.0 })
    }

    @Test fun rulerIsAbsentWhenOffOrWhenThereIsNoRoom() {
        assertTrue(rulerLines(SheetSettings(calibrationRuler = false)).isEmpty())
        assertTrue(rulerLines(SheetSettings(calibrationRuler = true, margins = Margins(5.0, 5.0, 2.0, 5.0))).isEmpty())
        // A page border takes room from the bottom band: 5 mm margin - (3 mm inset + 0.3 mm) leaves too little.
        val bordered = SheetSettings(calibrationRuler = true, pageBorder = BorderSettings(enabled = true, thicknessMm = 0.3, insetMm = 3.0))
        assertTrue(rulerLines(bordered).isEmpty())
        val roomy = bordered.copy(margins = Margins(5.0, 5.0, 12.0, 5.0))
        assertFalse(rulerLines(roomy).isEmpty())
    }

    @Test fun oldProjectsDecodeWithoutTheRuler() {
        val json = Json { ignoreUnknownKeys = true }
        assertFalse(json.decodeFromString(SheetSettings.serializer(), """{"paperId":"a4"}""").calibrationRuler)
    }
}
