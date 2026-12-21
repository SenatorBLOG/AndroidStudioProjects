package com.breatheonline.breathe

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.net.HttpURLConnection
import java.net.URL

/**
 * The whole signed-in life of a user, against the website's real backend code running
 * locally with an empty database. Never runs against production.
 *
 * Build with -PapiBaseUrl=http://10.0.2.2:5000/api/
 */
@RunWith(AndroidJUnit4::class)
class SignedInTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val api = BuildConfig.API_BASE_URL

    private val email = "qa${System.currentTimeMillis()}@example.com"
    private val password = "throwaway-local-1"

    private fun text(id: Int, vararg args: Any) = instrumentation.targetContext.getString(id, *args)

    private fun shot(name: String) {
        Thread.sleep(1_200)
        device.executeShellCommand("mkdir -p /sdcard/breathe-shots")
        device.executeShellCommand("screencap -p /sdcard/breathe-shots/$name.png")
    }

    private fun find(selector: BySelector, timeoutMs: Long = 20_000): UiObject2 =
        device.wait(Until.findObject(selector), timeoutMs)
            ?: run { shot("failure"); throw AssertionError("$selector not shown") }

    private fun waitFor(label: String) = find(By.text(label))
    private fun tap(label: String) = waitFor(label).click()
    private fun tapDesc(id: Int) = find(By.desc(text(id))).click()

    private fun scrollTo(label: String): UiObject2 {
        repeat(15) {
            device.findObject(By.text(label))?.let { return it }
            device.findObjects(By.scrollable(true)).maxByOrNull { it.visibleBounds.height() }?.scroll(Direction.DOWN, 0.6f)
            device.waitForIdle(1_000)
        }
        return waitFor(label)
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

    private fun type(index: Int, value: String) {
        find(By.clazz("android.widget.EditText"))
        device.findObjects(By.clazz("android.widget.EditText"))[index].text = value
    }

    private fun http(method: String, path: String, token: String? = null, body: JSONObject? = null): Pair<Int, String> {
        val c = URL(api + path).openConnection() as HttpURLConnection
        c.requestMethod = method
        token?.let { c.setRequestProperty("Authorization", "Bearer $it") }
        body?.let {
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { out -> out.write(it.toString().toByteArray()) }
        }
        val stream = if (c.responseCode < 400) c.inputStream else c.errorStream
        return c.responseCode to stream?.bufferedReader()?.readText().orEmpty()
    }

    private fun login() = http("POST", "auth/login", body = JSONObject().put("email", email).put("password", password))

    private fun serverSessions(token: String) = JSONArray(http("GET", "sessions", token).second)

    private fun eventually(what: String, check: () -> Boolean) {
        repeat(20) { if (check()) return; Thread.sleep(1_000) }
        shot("failure")
        throw AssertionError(what)
    }

    @Test
    fun accountLifeFromSignUpToDeletion() {
        assumeTrue("Needs a local test server", api.startsWith("http://10.0.2.2"))

        ActivityScenario.launch(MainActivity::class.java).use {
            // ── A wrong password is explained and stays on screen ─────────────
            skipOnboarding()
            waitFor(text(R.string.login_sign_in))
            type(0, email)
            type(1, "wrong-password")
            tap(text(R.string.login_sign_in))
            waitFor("Email or password is incorrect.")
            shot("20-wrong-password")

            // ── Sign up ───────────────────────────────────────────────────────
            find(By.textContains(text(R.string.login_register_link))).click()
            find(By.text(text(R.string.register_confirm_password)))
            type(0, "QA Tester")
            type(1, email)
            type(2, password)
            type(3, password)
            device.findObjects(By.text(text(R.string.register_create_button))).last().click()
            find(By.desc(text(R.string.tab_stats)))
            shot("21-home")

            val token = JSONObject(login().second).getString("token")

            // ── Website to phone: this session appears after the next sync ────
            http(
                "POST", "sessions", token,
                JSONObject().put("sessionDate", "2026-01-09T10:00:00Z").put("sessionLength", 12.5).put("cycles", 9),
            )

            // ── Phone to website ──────────────────────────────────────────────
            tapDesc(R.string.tab_breathe)
            tap(text(R.string.breathe_start_button))
            waitFor(text(R.string.breathe_pause_button))
            Thread.sleep(6_000)
            tap(text(R.string.breathe_end_button))
            tap(text(R.string.feedback_skip))
            waitFor(text(R.string.session_complete))
            eventually("Session from the phone did not reach the server") { serverSessions(token).length() == 2 }
            shot("22-session-complete")
            tap(text(R.string.btn_done))

            val fromPhone = (0 until 2).map { serverSessions(token).getJSONObject(it) }.single { it.getDouble("sessionLength") < 1 }
            assertTrue("Skipped feedback must not invent a mood", fromPhone.isNull("moodBefore"))
            val age = System.currentTimeMillis() - java.time.Instant.parse(fromPhone.getString("sessionDate")).toEpochMilli()
            assertTrue("Session time is wrong by $age ms", age in 0..120_000)

            // ── Stats and history show both sessions ──────────────────────────
            tapDesc(R.string.tab_stats)
            shot("23-stats")
            scrollTo(text(R.string.stats_session_history)).click()
            waitFor(text(R.string.history_title))
            waitFor("12 min")   // the website session, with its real length
            assertEquals(2, device.findObjects(By.desc(text(R.string.history_delete))).size)
            shot("23b-history")

            // Deleting the older session on the phone deletes it on the website
            device.findObjects(By.desc(text(R.string.history_delete))).maxByOrNull { it.visibleBounds.top }!!.click()
            waitFor(text(R.string.history_delete_title))
            tap(text(R.string.history_delete))
            eventually("Deleted session is still on the server") { serverSessions(token).length() == 1 }
            device.pressBack()

            // ── Profile, every tab ────────────────────────────────────────────
            tapDesc(R.string.tab_profile)
            find(By.text("QA Tester"))
            shot("24-profile")
            listOf(
                R.string.profile_journal_title      to R.string.journal_title,
                R.string.profile_achievements_title to R.string.achievements_subtitle_text,
            ).forEach { (card, title) ->
                tap(text(card))
                waitFor(text(title))
                shot("24-" + text(card).lowercase())
                device.pressBack()
            }
            tap(text(R.string.profile_community_title))
            waitFor(text(R.string.globe_share_journey))

            // ── Community: post, comment, delete ──────────────────────────────
            tapDesc(R.string.globe_new_post)
            type(0, "It's my first post")
            device.wait(Until.findObject(By.text(text(R.string.globe_post_button))), 5_000)?.click()
                ?: run { shot("failure"); throw AssertionError("Share button not shown") }
            waitFor("It's my first post")
            tapDesc(R.string.comments_title)
            waitFor(text(R.string.comments_empty))
            type(0, "Nice to be here")
            tapDesc(R.string.support_send)
            waitFor("Nice to be here")
            shot("25-comments")
            device.pressBack()
            if (device.hasObject(By.text(text(R.string.comments_title)))) device.pressBack()
            tapDesc(R.string.post_menu)
            tap(text(R.string.post_delete))
            assertTrue(device.wait(Until.gone(By.text("It's my first post")), 10_000))
            device.pressBack()

            // ── Account: privacy policy, export, deletion ─────────────────────
            find(By.desc(text(R.string.tab_stats)))
            scrollTo(text(R.string.account_delete))
            shot("26-account")
            tap(text(R.string.account_delete))
            waitFor(text(R.string.account_delete_title))
            type(0, text(R.string.account_delete_word))
            shot("27-delete-account")
            tap(text(R.string.account_delete_confirm))
            waitFor(text(R.string.login_continue_guest))
            assertEquals("The account must be gone", 400, login().first)

            // The next person on this phone must not see the old sessions
            tap(text(R.string.login_continue_guest))
            waitFor(text(R.string.breathe_start_button))
            waitFor("0d")
            shot("28-clean-after-deletion")
        }
    }
}
