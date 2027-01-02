package com.breatheonline.breathe

import com.breatheonline.breathe.data.health.PulseSample
import com.breatheonline.breathe.data.health.latestPulse
import com.breatheonline.breathe.data.health.watchBrand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant

class WatchPulseTest {

    private val now = Instant.parse("2027-01-02T10:00:00Z")

    @Test
    fun `names the watch brand from the app that wrote the pulse`() {
        assertEquals("Garmin", watchBrand("com.garmin.android.apps.connectmobile"))
        assertEquals("Xiaomi", watchBrand("com.mi.health"))
        assertEquals("Xiaomi", watchBrand("com.xiaomi.wearable"))
        assertEquals("Amazfit", watchBrand("com.huami.watch.hmwatchmanager"))
        assertEquals("Huawei", watchBrand("com.huawei.health"))
        assertEquals("Samsung", watchBrand("com.samsung.android.app.shealth"))
        assertEquals("Fitbit", watchBrand("com.fitbit.FitbitMobile"))
        assertNull(watchBrand("com.example.unknown"))
    }

    @Test
    fun `picks the newest reading`() {
        val samples = listOf(
            PulseSample(64, now.minusSeconds(900), "com.garmin.android.apps.connectmobile"),
            PulseSample(71, now.minusSeconds(120), "com.garmin.android.apps.connectmobile"),
            PulseSample(66, now.minusSeconds(600), "com.garmin.android.apps.connectmobile"),
        )
        val latest = latestPulse(samples, now, maxAge = Duration.ofHours(3))
        assertEquals(71, latest?.bpm)
        assertEquals("Garmin", latest?.brand)
    }

    @Test
    fun `ignores readings older than the limit and impossible values`() {
        val samples = listOf(
            PulseSample(70, now.minus(Duration.ofHours(4)), null),
            PulseSample(0, now.minusSeconds(60), null),
            PulseSample(260, now.minusSeconds(30), null),
        )
        assertNull(latestPulse(samples, now, maxAge = Duration.ofHours(3)))
    }
}
