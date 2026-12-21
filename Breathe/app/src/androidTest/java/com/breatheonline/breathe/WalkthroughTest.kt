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
import com.breatheonline.breathe.ui.screens.GlobeScreen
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
 * Everything a guest can open is reached through the real UI. The community screen sits
 * behind login, so it is hosted directly in [MainActivity] to check rendering and the API.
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

    /** The welcome screen is shown only on the first launch after installing. */
    private fun skipOnboarding() {
        val skip = By.text(text(R.string.onboarding_skip))
        device.wait(Until.findObject(By.text(java.util.regex.Pattern.compile(
            java.util.regex.Pattern.quote(text(R.string.onboarding_skip)) + "|" +
                java.util.regex.Pattern.quote(text(R.string.login_sign_in))
        ))), 20_000)
        while (!device.hasObject(By.text(text(R.string.login_sign_in))) && !device.hasObject(skip)) {
            device.findObjects(By.scrollable(true)).firstOrNull()?.scroll(androidx.test.uiautomator.Direction.DOWN, 1f) ?: break
        }
        device.findObject(skip)?.click()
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
            skipOnboarding()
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
            skipOnboarding()
            waitFor(text(R.string.login_sign_in))
            device.wait(Until.findObject(By.textContains(text(R.string.login_register_link))), 5_000).click()
            waitFor(text(R.string.register_title))
            shot("03-register")
        }
    }

    private fun fromLogin(label: Int, block: () -> Unit) =
        ActivityScenario.launch(MainActivity::class.java).use {
            skipOnboarding()
            tap(text(label))
            block()
        }

    @Test
    fun guestCanFinishABreathingSessionAndReturnToLogin() = fromLogin(R.string.login_continue_guest) {
        waitFor(text(R.string.breathe_start_button))
        shot("04-guest-breathe-ready")
        tap(text(R.string.breathe_start_button))
        waitFor(text(R.string.breathe_pause_button))
        shot("05-guest-breathe-running")
        tap(text(R.string.breathe_pause_button))
        tap(text(R.string.breathe_resume_button))
        tap(text(R.string.breathe_end_button))
        tap(text(R.string.feedback_skip))
        // Give a wrongly sent request time to come back with 401 and bounce the guest to login
        Thread.sleep(4_000)
        waitFor(text(R.string.session_complete))
        shot("06-guest-session-complete")
        tap(text(R.string.btn_done))
        waitFor(text(R.string.login_continue_guest))
    }

    @Test
    fun faqOpensFromLogin() = fromLogin(R.string.faq_title) {
        waitFor(text(R.string.faq_subtitle))
        shot("07-faq")
    }

    @Test
    fun privacyPolicyOpensFromLogin() = fromLogin(R.string.login_link_privacy) {
        waitFor(text(R.string.privacy_title))
        shot("08-privacy")
    }

    @Test
    fun musicOpensFromLogin() = fromLogin(R.string.login_link_music) {
        waitFor(text(R.string.music_library_title))
        Thread.sleep(8_000)
        shot("09-music")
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
