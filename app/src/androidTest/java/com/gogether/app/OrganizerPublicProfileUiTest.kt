package com.gogether.app

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import com.gogether.app.core.data.*
import com.gogether.app.core.model.*
import com.gogether.app.core.ui.LocalEventRatings
import com.gogether.app.feature.checkin.prototype.*
import com.gogether.app.feature.event.EventDetailScreen
import com.gogether.app.feature.profile.PublicEventReviewsScreen
import com.gogether.app.navigation.GogetherApp
import com.gogether.app.ui.theme.GogetherTheme
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class OrganizerPublicProfileUiTest {
    @get:Rule val compose = createComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val now = System.currentTimeMillis()
    private val seed = DemoData.create(now)
    private val past = seed.event("event-1")!!.copy(id = "organizer-history", title = "Past hosted walk",
        createdAt = System.nanoTime(), startAt = now - 2000, endAt = now - 1000, status = EventStatus.COMPLETED)
    private val store = PreferencesPrototypeStore(context)
    private var recordId: String? = null
    @After fun cleanup() {
        recordId?.let { id ->
            val prefs = context.getSharedPreferences("checkin_prototype_v1", Context.MODE_PRIVATE)
            val edit = prefs.edit()
            prefs.all.keys.filter { it.contains(id) }.forEach(edit::remove)
            edit.commit()
        }
    }
    private fun capture(name: String) {
        compose.waitForIdle()
        val folder = File(context.getExternalFilesDir(null), "organizer-public-profile").apply { mkdirs() }
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(folder, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
    @Test fun avatarAndNameOpenOrganizerHistoryAndPublicReviewsWithoutRegistration() {
        val upcoming = seed.event("event-1")!!
        val snapshot = seed.copy(currentUserId = "finn", events = listOf(upcoming, past),
            users = seed.users.map { if (it.id == upcoming.organizerId) it.copy(email = "private@example.test", avatarUri = "missing-avatar") else it })
        val repo = FakeGogetherRepository(snapshot)
        recordId = RegistrationAttendanceBridge({ repo.state.value }, store).key(past)
        compose.setContent { GogetherTheme { GogetherApp(repo) } }
        compose.onNodeWithTag("event_${upcoming.id}").performScrollTo().performClick()
        compose.onNodeWithTag("open_organizer_avatar", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithTag("organizer_profile").assertIsDisplayed()
        compose.onNodeWithText("private@example.test").assertDoesNotExist()
        compose.onNodeWithTag("edit_profile").assertDoesNotExist()
        compose.onNodeWithTag("organizer_activity_${upcoming.id}").assertDoesNotExist()
        capture("01-organizer-profile")
        compose.onNodeWithTag("organizer_reviews_${past.id}").performScrollTo().performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("No public reviews to show yet").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("public_event_reviews").assertIsDisplayed()
        compose.onNodeWithTag("feedback_submit").assertDoesNotExist()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithTag("organizer_profile").assertIsDisplayed()
        Espresso.pressBack()
        compose.onNodeWithTag("open_organizer_name", useUnmergedTree = true).performScrollTo().performTouchInput { click() }
        compose.onNodeWithTag("organizer_profile").assertIsDisplayed()
    }
    @Test fun endedConfirmedParticipantSeesSeparateStatusesAndCannotEnterReviewForm() {
        val event = seed.event("event-1")!!.copy(createdAt = System.nanoTime(), startAt = now - 2000, endAt = now - 1000)
        val snapshot = seed.copy(currentUserId = "bob", events = listOf(event), checkIns = emptyList(), feedback = emptyList())
        val repo = FakeGogetherRepository(snapshot)
        recordId = RegistrationAttendanceBridge({ repo.state.value }, store).key(event)
        compose.setContent { GogetherTheme { GogetherApp(repo) } }
        compose.onNodeWithTag("nav_my-events").performClick()
        compose.onNodeWithTag("personal_tab_HISTORY").performClick()
        compose.onNodeWithTag("participation_${event.id}").performScrollTo()
            .assertTextContains("Registration confirmed", substring = true).assertTextContains("Not checked in", substring = true)
        compose.onNodeWithTag("event_${event.id}").performClick()
        compose.onNodeWithTag("registration_status").performScrollTo().assertTextEquals("Registration confirmed")
        compose.onNodeWithTag("attendance_status").performScrollTo().assertTextEquals("Not checked in")
        compose.onNodeWithTag("review_eligibility_notice").performScrollTo().assertTextEquals(CheckInRequiredReviewMessage)
        capture("02-registration-and-attendance")
        compose.onNodeWithTag("open_checkin").performScrollTo().performClick()
        compose.onNodeWithText(CheckInRequiredReviewMessage).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("feedback_submit").assertDoesNotExist()
    }
    @Test fun checkedInParticipantKeepsTheReviewEntry() {
        val event = seed.event("event-1")!!.copy(endAt = now - 1000)
        val reg = seed.registration(event.id, "bob")!!
        val snapshot = seed.copy(currentUserId = "bob", events = listOf(event), checkIns = listOf(
            CheckIn("valid", event.id, "bob", now - 2000, CheckInStatus.QR_RECORDED, reg.attendanceKey)))
        var opens = 0
        compose.setContent { GogetherTheme { EventDetailScreen(event, snapshot, now, false, {}, {}, {}, { opens++ }) } }
        compose.onNodeWithTag("attendance_status").performScrollTo().assertTextEquals("Checked in")
        compose.onNodeWithTag("review_eligibility_notice").assertDoesNotExist()
        compose.onNodeWithTag("open_checkin").performScrollTo().performClick()
        compose.waitUntil(5000) { opens == 1 }
        assertEquals(1, opens)
    }
    @Test fun publicLocalReviewsExcludeHostOnlyFeedbackEvenWhenViewedByHost() {
        val snapshot = seed.copy(currentUserId = past.organizerId, events = listOf(past), feedback = emptyList())
        val repo = FakeGogetherRepository(snapshot)
        val bridge = RegistrationAttendanceBridge({ repo.state.value }, store)
        val session = bridge.prepareFeedback(past.organizerId, past.id)
        recordId = session.id
        store.saveFeedback(PrototypeFeedback(session.id, "bob", 5, "Public local review", now,
            FeedbackDetails(anonymous = true), publicId = "public-local", anonymousName = "Anonymous participant 1234"))
        store.saveFeedback(PrototypeFeedback(session.id, "carol", 1, "Private local review", now,
            FeedbackDetails(visibility = FeedbackVisibility.ORGANIZER_ONLY), publicId = "private-local"))
        compose.setContent { GogetherTheme {
            CompositionLocalProvider(LocalEventRatings provides mapOf(past.id to EventRatingSummary(5, 1))) {
                PublicEventReviewsScreen(repo, past.id)
            }
        } }
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Public local review").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Public local review").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Private local review").assertDoesNotExist()
        val anonymousName = requireNotNull(store.feedback(session.id, "bob")).anonymousName
        assertTrue(anonymousName.startsWith("Anonymous participant "))
        compose.onNodeWithText(anonymousName).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Bob").assertDoesNotExist()
        capture("03-public-reviews")
    }
}
