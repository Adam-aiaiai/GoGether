package com.gogether.app

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.gogether.app.core.data.*
import com.gogether.app.core.data.cloud.*
import com.gogether.app.core.model.*
import com.gogether.app.feature.checkin.prototype.*
import com.gogether.app.feature.profile.MyReviewsScreen
import com.gogether.app.navigation.GogetherApp
import com.gogether.app.ui.theme.GogetherTheme
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class MyReviewsUiTest {
    @get:Rule val compose = createComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val now = System.currentTimeMillis()
    private val seed = DemoData.create(now).copy(currentUserId = "bob")
    private val event = seed.events.first().copy(id = "my-reviews-test-${System.nanoTime()}",
        title = "Weekend board games", startAt = now - 3000, endAt = now - 2000, createdAt = System.nanoTime())
    private val store = PreferencesPrototypeStore(context)
    private var sessionId: String? = null
    @After fun cleanup() {
        sessionId?.let { id ->
            val prefs = context.getSharedPreferences("checkin_prototype_v1", Context.MODE_PRIVATE)
            val edit = prefs.edit()
            prefs.all.keys.filter { it.contains(id) }.forEach(edit::remove)
            edit.commit()
        }
    }
    private fun capture(name: String) {
        compose.waitForIdle()
        val folder = File(context.getExternalFilesDir(null), "my-reviews").apply { mkdirs() }
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(folder, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
    @Test fun profileEntryShowsOwnPrivateReviewAndLinksToTheActivityWithWorkingBackNavigation() {
        val repo = FakeGogetherRepository(seed.copy(events = listOf(event), feedback = emptyList()))
        val bridge = RegistrationAttendanceBridge({ repo.state.value }, store)
        val session = bridge.prepareFeedback("bob", event.id)
        sessionId = session.id
        store.saveFeedback(PrototypeFeedback(session.id, "bob", 4, "A welcoming group. More time for introductions would help.", now,
            FeedbackDetails(anonymous = true, visibility = FeedbackVisibility.ORGANIZER_ONLY), publicId = "mine-${event.id}"))
        store.saveFeedback(PrototypeFeedback(session.id, "carol", 5, "Other participant's review", now,
            FeedbackDetails(), publicId = "other-${event.id}"))
        compose.setContent { GogetherTheme { GogetherApp(repo) } }
        compose.onNodeWithTag("nav_profile").performClick()
        compose.onNodeWithTag("profile_my_reviews").performScrollTo().assertIsDisplayed()
        capture("01-profile-entry")
        compose.onNodeWithTag("profile_my_reviews").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("my_review_${event.id}").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Organizer only").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("A welcoming group. More time for introductions would help.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Other participant's review").assertDoesNotExist()
        compose.onNodeWithTag("my_reviews_count").performScrollTo().assertTextEquals("1 review")
        capture("02-my-reviews")
        compose.onNodeWithTag("my_review_event_${event.id}").performScrollTo().performClick()
        compose.onNodeWithTag("open_organizer_name", useUnmergedTree = true).performScrollTo().assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithTag("my_reviews_page").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithTag("profile_my_reviews").performScrollTo().assertIsDisplayed()
    }
    @Test fun unreviewedAccountGetsAnEmptyStateWithoutAReviewEditor() {
        val repo = FakeGogetherRepository(seed.copy(events = listOf(event), feedback = emptyList()))
        compose.setContent { GogetherTheme { MyReviewsScreen(repo, {}) } }
        compose.onNodeWithText("No reviews yet").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("feedback_submit").assertDoesNotExist()
        compose.onNodeWithTag("cloud_submit_feedback").assertDoesNotExist()
    }
    @Test fun cloudFailureCanRetryAndSwitchingAccountsRemovesThePreviousPrivateReview() {
        val snapshot = seed.copy(events = listOf(event), feedback = listOf(Feedback("cloud-index", event.id, "bob", 5, "", now)))
        val states = MutableStateFlow(snapshot)
        var fail = true
        var refreshes = 0
        val repo = object : GogetherRepository by FakeGogetherRepository(snapshot), CloudOperations {
            override val state = states
            override val storage: FirebaseStorage get() = error("No uploads")
            override val sync = MutableStateFlow(CloudSyncState())
            override suspend fun refresh() { refreshes++ }
            override suspend fun call(action: String, payload: Map<String, Any?>, requestId: String?): Map<String, Any?> {
                check(action == "eventInfo")
                check(payload["eventId"] == event.id)
                if (fail) error("Temporary connection failure")
                return mapOf("ownFeedback" to mapOf("id" to "mine", "publicId" to "public-mine",
                    "eventId" to event.id, "userId" to "bob", "rating" to 5, "createdAt" to now,
                    "comment" to "Cloud private review", "authorName" to "Anonymous participant 01",
                    "details" to mapOf("anonymous" to true, "visibility" to "ORGANIZER_ONLY")))
            }
        }
        compose.setContent { GogetherTheme { MyReviewsScreen(repo, {}) } }
        compose.onNodeWithTag("my_reviews_error").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("No reviews yet").assertDoesNotExist()
        compose.runOnIdle { fail = false }
        compose.onNodeWithTag("refresh_my_reviews").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("my_review_${event.id}").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Cloud private review").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Organizer only").performScrollTo().assertIsDisplayed()
        assertEquals(1, refreshes)
        compose.runOnIdle { states.value = snapshot.copy(currentUserId = "carol", feedback = emptyList()) }
        compose.onNodeWithText("No reviews yet").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Cloud private review").assertDoesNotExist()
        compose.onNodeWithTag("my_review_${event.id}").assertDoesNotExist()
    }
}
