package com.gogether.app

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.gogether.app.core.data.cloud.FirebaseGogetherRepository
import com.gogether.app.core.model.Category
import com.gogether.app.core.model.EventDraft
import com.gogether.app.core.model.EventStatus
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.util.UUID

/**
 * Explicit live-project smoke check on a dedicated Android device.
 * Requires -Pbackend=firebase and BOTH instrumentation arguments:
 * runCloudSmoke=true, expectedFirebaseProject=<the intended Firebase project ID>.
 * Run each method separately, force-stopping the app between them.
 * Creates one fictional account and one event; the second method cancels the event.
 * Passwords stay in memory. This is not the team's two-device acceptance test.
 */
class CloudDeploymentSmokeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun repository(): FirebaseGogetherRepository {
        val args = InstrumentationRegistry.getArguments()
        assumeTrue("Explicit live-project opt-in required", args.getString("runCloudSmoke") == "true")
        check(BuildConfig.BACKEND_MODE == "firebase") { "Use -Pbackend=firebase" }
        check(args.getString("expectedFirebaseProject") == BuildConfig.FIREBASE_PROJECT_ID) {
            "Expected project must match the APK configuration"
        }
        return (compose.activity.application as GogetherApplication).repository as FirebaseGogetherRepository
    }

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val marker get() = context.getSharedPreferences("cloud-deployment-smoke", Context.MODE_PRIVATE)
    private val output get() = File(context.getExternalFilesDir(null), "cloud-deployment-smoke").apply { mkdirs() }

    private fun capture(name: String) {
        compose.waitForIdle()
        File(output, "$name.png").outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun submitAccount() {
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.waitForIdle()
        compose.onNodeWithTag("account_submit").performScrollTo().assertIsEnabled()
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        // Settle the button's bounce before waiting for asynchronous network state.
        compose.waitForIdle()
    }

    private fun awaitAccount(condition: () -> Boolean) {
        compose.waitUntil(120_000) {
            val messages = compose.onAllNodesWithTag("snackbar").fetchSemanticsNodes()
                .flatMap { it.config.getOrElse(SemanticsProperties.Text) { emptyList() } }
                .map { it.text }
            check(messages.all { it == "Signed in." || it.startsWith("Welcome, ") || it == "Account session checked." }) {
                "Account UI reported: ${messages.joinToString()}"
            }
            condition()
        }
    }

    @Test fun registerUploadCreateAndSignIn() {
        val repo = repository()
        check(!marker.contains("uid")) { "Use a fresh dedicated test device; a smoke run already exists." }
        compose.waitUntil(90_000) { !repo.state.value.sessionRestoring }
        check(repo.state.value.currentUserId == null) { "Do not run over an existing signed-in account." }
        capture("01-cloud-sign-in")
        val suffix = UUID.randomUUID().toString().take(8)
        val email = "cloud-smoke-$suffix@example.test"
        val password = "Cloud9!${UUID.randomUUID()}"
        compose.onNodeWithText("Create account").performClick()
        compose.onNodeWithTag("account_email").performTextInput(email)
        compose.onNodeWithTag("account_name").performTextInput("Cloud smoke $suffix")
        compose.onNodeWithTag("account_password").performTextInput(password)
        compose.onNodeWithTag("account_confirm").performScrollTo().performTextInput(password)
        submitAccount()
        awaitAccount { repo.state.value.currentUserId != null && !repo.state.value.sessionRestoring }
        val uid = requireNotNull(repo.state.value.currentUserId)
        check(marker.edit().putString("uid", uid).putString("email", email).commit())
        val cover = File(context.cacheDir, "cloud-smoke-$suffix.png")
        Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply { eraseColor(0xffff8a3d.toInt()) }
            .let { bitmap -> cover.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }; bitmap.recycle() }
        val event = runBlocking { withTimeout(120_000) {
            val now = System.currentTimeMillis()
            val draft = EventDraft("Cloud smoke $suffix", Category.SPORTS,
                "Deployment test only", now + 86_400_000, "Test meeting point", "Suzhou", 4,
                now + 43_200_000, imageUri = Uri.fromFile(cover).toString())
            val created = repo.createEvent(draft).getOrThrow()
            check(marker.edit().putString("eventId", created.id).putString("coverPath", created.imageUri).commit())
            assertTrue(created.imageUri.startsWith("covers/$uid/"))
            assertArrayEquals(cover.readBytes(), repo.storage.reference.child(created.imageUri).getBytes(2 * 1024 * 1024).await())
            val updated = repo.updateEvent(created.id, draft.copy(title = "Verified cloud $suffix", imageUri = created.imageUri)).getOrThrow()
            repo.postAnnouncement(created.id, "Cloud deployment check passed").getOrThrow()
            repo.refresh()
            assertEquals(updated.title, repo.state.value.event(created.id)?.title)
            assertTrue(repo.state.value.announcements.any { it.eventId == created.id })
            updated
        } }
        compose.waitUntil(60_000) { compose.onAllNodesWithTag("event_${event.id}").fetchSemanticsNodes().isNotEmpty() }
        capture("02-cloud-event")
        runBlocking { withTimeout(60_000) { repo.logout().getOrThrow() } }
        compose.waitUntil(60_000) { compose.onAllNodesWithTag("account_email").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("account_email").performTextInput(email)
        compose.onNodeWithTag("account_password").performTextInput(password)
        submitAccount()
        awaitAccount { repo.state.value.currentUserId == uid && repo.state.value.event(event.id) != null }
        assertEquals(email, repo.state.value.currentUser?.email)
        capture("03-signed-in-again")
        File(output, "result.json").writeText(JSONObject().put("projectId", BuildConfig.FIREBASE_PROJECT_ID)
            .put("uid", uid).put("email", email).put("eventId", event.id).put("coverPath", event.imageUri)
            .put("registration", true).put("storageRoundTrip", true).put("eventCreateEditRead", true)
            .put("announcement", true).put("signInAgain", true).toString(2))
    }

    @Test fun restoreAfterProcessRestart() {
        val repo = repository()
        val uid = requireNotNull(marker.getString("uid", null))
        val eventId = requireNotNull(marker.getString("eventId", null))
        compose.waitUntil(120_000) { repo.state.value.currentUserId == uid && repo.state.value.event(eventId) != null && !repo.state.value.sessionRestoring }
        runBlocking { withTimeout(120_000) {
            repo.refresh()
            assertTrue(repo.storage.reference.child(requireNotNull(marker.getString("coverPath", null))).getBytes(2 * 1024 * 1024).await().isNotEmpty())
        } }
        capture("04-session-restored")
        runBlocking { withTimeout(60_000) {
            repo.cancelEvent(eventId).getOrThrow()
            repo.refresh()
            assertEquals(EventStatus.CANCELLED, repo.state.value.event(eventId)?.status)
        } }
        val file = File(output, "result.json")
        file.writeText(JSONObject(file.readText()).put("processRestartSession", true)
            .put("testEventStatus", "CANCELLED").toString(2))
    }
}
