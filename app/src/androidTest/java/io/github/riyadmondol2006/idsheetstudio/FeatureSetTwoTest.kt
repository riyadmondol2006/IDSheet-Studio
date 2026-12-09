package io.github.riyadmondol2006.idsheetstudio

import android.graphics.BitmapFactory
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.riyadmondol2006.idsheetstudio.domain.layout.LayoutEngine
import io.github.riyadmondol2006.idsheetstudio.domain.model.CutGuides
import io.github.riyadmondol2006.idsheetstudio.domain.model.SheetSettings
import io.github.riyadmondol2006.idsheetstudio.image.DigitalPhotoExporter
import io.github.riyadmondol2006.idsheetstudio.image.SizeLimitException
import io.github.riyadmondol2006.idsheetstudio.pdf.PdfInspector
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Fill the page, calibration ruler, low-resolution warning and single-photo export. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class FeatureSetTwoTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val container get() = TestPhotos.targetContext.appContainer
    private val created = mutableListOf<String>()
    private var scenario: ActivityScenario<MainActivity>? = null

    @Before fun setUp() = runBlocking<Unit> {
        container.settings.completeOnboarding()
        container.settings.setAutoUpdateCheck(false)
        container.settings.setNotificationPermissionAsked()
    }

    @After fun tearDown() = runBlocking<Unit> {
        scenario?.close()
        created.forEach { container.projects.delete(it) }
        container.settings.setAutoUpdateCheck(true)
    }

    private suspend fun project(name: String, settings: SheetSettings = SheetSettings(), width: Int = 1200, height: Int = 1600): String {
        val id = container.projects.createProject(name, settings).also { created += it }
        container.projects.importPhotos(id, listOf(TestPhotos.synthetic("$name-img", width, height)), "passport_35x45")
        return id
    }

    @Test fun fillThePageFromTheEditorFillsExactlyOnePage() = runBlocking<Unit> {
        val id = project("Fill editor")
        scenario = ActivityScenario.launch(MainActivity::class.java)
        compose.waitUntilAtLeastOneExists(hasText("Fill editor"), 20_000)
        compose.onNodeWithText("Fill editor").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("photo_card"), 20_000)
        compose.onNodeWithText("Photo 1", useUnmergedTree = true).performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("editor_fill_page"), 20_000)
        compose.onNodeWithTag("editor_fill_page").performScrollTo().performClick()
        // The stepper shows the draft quantity; it leaves the default of 4 once the fill finishes.
        compose.waitUntil(30_000) { compose.onAllNodes(hasContentDescription("4 copies")).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("editor_save").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("photos_list"), 20_000)

        val project = container.projects.getProject(id)!!
        val quantity = project.photos.single().quantity
        assertTrue("quantity should have grown from 4: $quantity", quantity > 4)
        val full = LayoutEngine.layout(project.photos, project.settings)
        assertEquals(1, full.pageCount)
        assertTrue(full.unplaced.isEmpty())
        val one = LayoutEngine.layout(project.photos.map { it.copy(quantity = quantity + 1) }, project.settings)
        assertTrue("one more copy must not fit on the page", one.pageCount > 1)
    }

    @Test fun fillThePageFromTheMenuOnTheProjectScreen() = runBlocking<Unit> {
        val id = project("Fill menu")
        scenario = ActivityScenario.launch(MainActivity::class.java)
        compose.waitUntilAtLeastOneExists(hasText("Fill menu"), 20_000)
        compose.onNodeWithText("Fill menu").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("photo_menu"), 20_000)
        compose.onNodeWithTag("photo_menu").performClick()
        compose.onNodeWithTag("menu_fill_page").performClick()
        compose.waitUntil(30_000) { runBlocking { container.projects.getProject(id)!!.photos.single().quantity } > 4 }
        compose.waitUntilAtLeastOneExists(hasText("1 page", substring = true), 10_000)
    }

    @Test fun calibrationRulerAddsSevenLinesToThePdf() = runBlocking<Unit> {
        val id = project("Ruler", SheetSettings(cutGuides = CutGuides.NONE))
        scenario = ActivityScenario.launch(MainActivity::class.java)
        fun lines(): Int {
            val p = runBlocking { container.projects.getProject(id)!! }
            val r = runBlocking { container.exporter.export(p, 300) }
            assertTrue(r.verification.maxErrorMm < 0.001)
            return Regex(" l S").findAll(PdfInspector.inspect(r.file.readBytes()).pages.single().content).count()
        }
        val without = lines()
        compose.waitUntilAtLeastOneExists(hasText("Ruler"), 20_000)
        compose.onNodeWithText("Ruler").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("tab_paper"), 20_000)
        compose.onNodeWithTag("tab_paper").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("ruler_switch"), 20_000)
        compose.onNodeWithTag("ruler_switch").performScrollTo().performClick()
        compose.waitUntil(10_000) { runBlocking { container.projects.getProject(id)!!.settings.calibrationRuler } }
        assertEquals(without + 7, lines()) // baseline + ticks at 0, 10, 20, 30, 40 and 50 mm
    }

    @Test fun lowResolutionPhotosAreReportedOnExport() = runBlocking<Unit> {
        val sharp = project("Sharp", width = 2400, height = 3200)
        val blurry = project("Blurry", width = 240, height = 320)
        val sharpResult = container.exporter.export(container.projects.getProject(sharp)!!, 300)
        val blurryResult = container.exporter.export(container.projects.getProject(blurry)!!, 300)
        assertTrue(sharpResult.lowResolution.isEmpty())
        val warned = blurryResult.lowResolution.single()
        assertTrue("dpi=${warned.dpi}", warned.dpi in 150..299 || warned.dpi < 150)
        assertTrue(warned.dpi < 300)
    }

    @Test fun digitalPhotoHasTheRequestedSizeAndStaysUnderTheLimit() = runBlocking<Unit> {
        val id = project("Digital")
        val photo = container.projects.getProject(id)!!.photos.single()
        val exporter = DigitalPhotoExporter(container.renderer)

        val free = exporter.render(photo, 413, null)
        assertEquals(413, free.widthPx)
        assertEquals(531, free.heightPx) // 35 x 45 mm proportions
        val decoded = BitmapFactory.decodeByteArray(free.bytes, 0, free.bytes.size)
        assertEquals(413, decoded.width)
        assertEquals(531, decoded.height)

        val limit = free.bytes.size / 2
        val small = exporter.render(photo, 413, limit)
        assertTrue("size ${small.bytes.size} must be <= $limit", small.bytes.size <= limit)
        assertTrue(small.quality < free.quality)
        val smallDecoded = BitmapFactory.decodeByteArray(small.bytes, 0, small.bytes.size)
        assertEquals(413, smallDecoded.width)

        try {
            exporter.render(photo, 413, 300)
            fail("A 300 byte limit cannot be met")
        } catch (e: SizeLimitException) {
            assertNotEquals(0, e.smallestBytes)
        }
    }
}
