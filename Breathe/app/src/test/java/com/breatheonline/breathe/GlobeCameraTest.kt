package com.breatheonline.breathe

import com.breatheonline.breathe.ui.components.GeoPoint
import com.breatheonline.breathe.ui.components.GlobeCamera
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class GlobeCameraTest {
    private val toronto = GeoPoint(43.65, -79.38)

    @Test
    fun `the place the camera looks at is in the centre`() {
        val (x, y) = GlobeCamera(toronto.lat, toronto.lng, 2.75f, 1000f).project(toronto)!!
        assertEquals(0f, x, 0.01f)
        assertEquals(0f, y, 0.01f)
    }

    @Test
    fun `north is up and east is to the right`() {
        val camera = GlobeCamera(0.0, 0.0, 2.75f, 1000f)
        assertTrue(camera.project(GeoPoint(20.0, 0.0))!!.second < 0)
        assertTrue(camera.project(GeoPoint(0.0, 20.0))!!.first > 0)
    }

    @Test
    fun `the far side is hidden`() {
        assertNull(GlobeCamera(toronto.lat, toronto.lng, 2.75f, 1000f).project(GeoPoint(-43.65, 100.62)))
    }

    @Test
    fun `a tap finds the place that is drawn there`() {
        for (lat in listOf(-60.0, 0.0, 43.65, 70.0)) for (lng in listOf(-179.0, -79.0, 0.0, 135.0)) {
            val camera = GlobeCamera(lat, lng, 1.8f, 1000f)
            val place = GeoPoint(lat + 9, GlobeCamera.lngDelta(0.0, lng + 14))
            val (x, y) = camera.project(place)!!
            val found = camera.unproject(x, y)
            assertNotNull("lat $lat lng $lng", found)
            assertEquals(place.lat, found!!.lat, 0.02)
            assertEquals(0.0, GlobeCamera.lngDelta(place.lng, found.lng), 0.05)
        }
    }

    @Test
    fun `a tap outside the globe chooses nothing`() {
        val camera = GlobeCamera(0.0, 0.0, 2.75f, 1000f)
        assertNull(camera.unproject(camera.outlineRadius + 2f, 0f))
        assertNotNull(camera.unproject(camera.outlineRadius - 2f, 0f))
    }

    @Test
    fun `turning crosses the date line the short way`() {
        assertEquals(20.0, GlobeCamera.lngDelta(170.0, -170.0), 1e-9)
        assertEquals(-20.0, GlobeCamera.lngDelta(-170.0, 170.0), 1e-9)
    }

    @Test
    fun `the continent dots file is complete`() {
        val size = File("src/main/assets/globe_dots.bin").length()
        assertEquals(0L, size % 5)
        assertTrue(size / 5 > 10_000)
    }
}
