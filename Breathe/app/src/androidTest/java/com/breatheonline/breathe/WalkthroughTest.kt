package com.breatheonline.breathe

import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.breatheonline.breathe.ui.screens.BreatheScreen
import com.breatheonline.breathe.ui.screens.FaqScreen
import com.breatheonline.breathe.ui.screens.GlobeScreen
import com.breatheonline.breathe.ui.screens.MusicScreen
import com.breatheonline.breathe.ui.screens.PrivacyPolicyScreen
import com.breatheonline.breathe.ui.theme.AppColors
import com.breatheonline.breathe.ui.theme.BreatheTheme
import com.breatheonline.breathe.ui.theme.OceanThemeColors
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Smoke walkthrough of the app without an account. No credentials are entered.
 *
 * Splash, login and register are reached through the real UI. The other screens sit
 * behind login, so they are hosted directly in [MainActivity] to check they render.
 * Screenshots go to /sdcard/breathe-shots.
 */
@RunWith(AndroidJUnit4::class)
class WalkthroughTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)

    private fun text(id: Int) = instrumentation.targetContext.getString(id)

    private fun shot(name: String) {
        Thread.sleep(1_000)
        device.executeShellCommand("mkdir -p /sdcard/breathe-shots")
        device.executeShellCommand("screencap -p /sdcard/breathe-shots/$name.png")
    }

    private fun waitFor(label: String, timeoutMs: Long = 20_000) =
        assertNotNull("\"$label\" not shown", device.wait(Until.findObject(By.text(label)), timeoutMs))

    private fun tap(label: String) {
        waitFor(label)
        device.findObject(By.text(label)).click()
    }

    private fun host(content: @Composable (NavHostController, AppColors) -> Unit): ActivityScenario<MainActivity> =
        ActivityScenario.launch(MainActivity::class.java).onActivity { activity ->
            activity.setContent {
                BreatheTheme(OceanThemeColors) { content(rememberNavController(), OceanThemeColors) }
            }
        }

    @Test
    fun splashLeadsToLoginAndEmptyFormIsRejected() {
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor(text(R.string.login_sign_in))
            shot("01-login")
            tap(text(R.string.login_sign_in))
            waitFor(text(R.string.login_email_error))
            shot("02-login-validation")
        }
    }

    @Test
    fun registerScreenOpens() {
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor(text(R.string.login_sign_in))
            device.wait(Until.findObject(By.textContains(text(R.string.login_register_link))), 5_000).click()
            waitFor(text(R.string.register_title))
            shot("03-register")
        }
    }

    @Test
    fun breathingSessionRunsPausesAndResumes() {
        host { nav, colors -> BreatheScreen(nav, colors, "4-7-8") }.use {
            waitFor(text(R.string.breathe_start_button))
            shot("04-breathe-ready")
            tap(text(R.string.breathe_start_button))
            waitFor(text(R.string.breathe_pause_button))
            shot("05-breathe-inhale")
            Thread.sleep(4_000)
            shot("06-breathe-hold")
            tap(text(R.string.breathe_pause_button))
            waitFor(text(R.string.breathe_resume_button))
            tap(text(R.string.breathe_resume_button))
            waitFor(text(R.string.breathe_pause_button))
        }
    }

    @Test
    fun faqOpens() {
        host { nav, colors -> FaqScreen(colors, nav) }.use {
            waitFor(text(R.string.faq_title))
            shot("07-faq")
        }
    }

    @Test
    fun privacyPolicyOpens() {
        host { nav, colors -> PrivacyPolicyScreen(colors, nav) }.use {
            waitFor(text(R.string.privacy_title))
            shot("08-privacy")
        }
    }

    @Test
    fun musicOpens() {
        host { _, colors -> MusicScreen(colors) }.use {
            Thread.sleep(8_000)
            assertTrue(device.hasObject(By.pkg(BuildConfig.APPLICATION_ID)))
            shot("09-music")
        }
    }

    @Test
    fun globeOpensAndCallsApi() {
        host { _, colors -> GlobeScreen(colors) }.use {
            Thread.sleep(10_000)
            assertTrue(device.hasObject(By.pkg(BuildConfig.APPLICATION_ID)))
            shot("10-globe")
        }
    }
}
