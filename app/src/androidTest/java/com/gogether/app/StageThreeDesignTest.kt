package com.gogether.app

import android.graphics.Bitmap
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.platform.app.InstrumentationRegistry
import com.gogether.app.core.account.AccountMode
import com.gogether.app.core.data.FakeGogetherRepository
import com.gogether.app.core.model.*
import com.gogether.app.feature.coordination.MyEventsScreen
import com.gogether.app.feature.event.CreateEventFormState
import com.gogether.app.feature.event.CreateEventScreen
import com.gogether.app.feature.profile.ProfileScreen
import com.gogether.app.navigation.GogetherApp
import com.gogether.app.ui.theme.GogetherTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

/** UI-only fixtures: none of these interactions modify the installed preview's repository. */
@OptIn(ExperimentalTestApi::class)
class StageThreeDesignTest {
    @get:Rule val compose = createComposeRule()
    private val now = System.currentTimeMillis()
    private fun fixture(): AppSnapshot {
        val base = designPreviewSnapshot(now)
        fun registration(id: String, status: RegistrationStatus, order: Long) =
            Registration("stage3-$id", id, "finn", status, now, now, order)
        return base.copy(
            users = base.users.map { if (it.id == "finn") it.copy(
                interests = setOf(Category.SPORTS, Category.BOARD_GAMES, Category.OUTDOOR),
                signature = "Always up for a good game and a new trail.") else it },
            events = base.events.map { if (it.id == "event-5") it.copy(organizerId = "finn") else it },
            registrations = base.registrations.filterNot { it.eventId == "event-5" && it.userId == "alice" } + listOf(
                registration("event-2", RegistrationStatus.CONFIRMED, 20),
                registration("event-1", RegistrationStatus.WAITLISTED, 21),
                registration("event-5", RegistrationStatus.CONFIRMED, 22),
                registration("event-history", RegistrationStatus.CONFIRMED, 23)))
    }
    private fun launch(repo: FakeGogetherRepository) {
        compose.setContent { GogetherTheme { GogetherApp(repo) } }
    }
    private fun tap(tag: String) {
        runCatching { compose.onNodeWithTag(tag).performScrollTo() }
        compose.onNodeWithTag(tag).performClick()
        compose.waitForIdle()
    }
    private fun text(tag: String, text: String) {
        compose.onNodeWithTag(tag).performScrollTo().performTextReplacement(text)
        closeSoftKeyboard()
    }
    private fun capture(name: String) {
        compose.waitForIdle()
        android.os.SystemClock.sleep(400)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(context.getExternalFilesDir(null), "design-stage3").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test fun draftSurvivesMainPagesAndPublishesWithSelectedCategory() {
        val repo = FakeGogetherRepository(fixture())
        launch(repo)
        tap("nav_create")
        capture("01-create")
        text("create_title", "A sunset walk together")
        tap("create_category_OUTDOOR")
        text("create_description", "An easy walk along the lake. Bring water and comfortable shoes.")
        text("create_location", "Jinji Lake east gate")
        compose.onNodeWithText("When & where").performScrollTo()
        capture("02-create-dates")
        tap("nav_my-events")
        tap("nav_profile")
        capture("06-profile")
        tap("nav_create")
        compose.onNodeWithTag("create_title").performScrollTo().assertTextContains("A sunset walk together")
        compose.onNodeWithTag("create_category_OUTDOOR").performScrollTo().assertIsSelected()
        compose.onNodeWithTag("create_location").performScrollTo().assertTextContains("Jinji Lake east gate")
        compose.onNodeWithText("Joining your activity").performScrollTo()
        capture("03-create-participation")
        tap("publish_event")
        compose.waitUntil(5_000) { repo.state.value.events.any { it.title == "A sunset walk together" } }
        val published = repo.state.value.events.single { it.title == "A sunset walk together" }
        assertEquals(Category.OUTDOOR, published.category)
        assertEquals(RegistrationStatus.CONFIRMED, repo.state.value.registration(published.id)?.status)
        compose.onNodeWithTag("manage_event").assertIsDisplayed()
    }

    @Test fun personalPlansKeepStatusTabsAndReturnToTheSelectedList() {
        val repo = FakeGogetherRepository(fixture())
        launch(repo)
        tap("nav_my-events")
        compose.onNodeWithTag("participation_event-2").assertTextContains("Upcoming", substring = true)
        capture("04-my-events")
        tap("personal_tab_WAITLISTED")
        compose.onNodeWithTag("participation_event-1").assertTextContains("Waitlist position 2", substring = true)
        capture("05-waitlisted")
        tap("event_event-1")
        compose.onNodeWithTag("cancel_registration").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithTag("personal_tab_WAITLISTED").assertIsSelected()
        tap("personal_tab_HISTORY")
        compose.onNodeWithTag("participation_event-history").assertTextContains("Ended", substring = true)
        tap("personal_tab_CREATED")
        compose.onNodeWithTag("event_event-5").assertExists()
        tap("open_inbox")
        compose.onNodeWithTag("inbox_activity").assertExists()
    }

    @Test fun noPlansStillOpensExploreAndCreate() {
        var explores = 0
        var creates = 0
        compose.setContent { GogetherTheme { MyEventsScreen(designPreviewSnapshot(now), now,
            explore = { explores++ }, create = { creates++ }, openEvent = {}) } }
        tap("empty_events_action")
        assertEquals(1, explores)
        tap("personal_tab_CREATED")
        capture("07-empty-plans")
        tap("empty_events_action")
        assertEquals(1, creates)
    }

    @Test fun coverCanBePreviewedAndRemovedAndInvalidDraftCannotPublish() {
        var retained: CreateEventFormState? = null
        var published = 0
        val seed = CreateEventFormState(imageUri = "android.resource://com.gogether.app/drawable/preview_outdoor")
        compose.setContent { GogetherTheme { CreateEventScreen(false, seed, { retained = it }, { published++ }) } }
        compose.onNodeWithTag("create_cover_preview").performScrollTo()
        capture("08-create-cover")
        tap("create_cover_preview")
        compose.onNodeWithTag("event_cover_preview").assertExists()
        compose.onNodeWithContentDescription("Close photo").performClick()
        tap("create_remove_image")
        compose.runOnIdle { assertEquals("", retained?.imageUri) }
        compose.onNodeWithTag("create_choose_image").assertExists()
        tap("publish_event")
        compose.onNodeWithTag("create_error").assertTextContains("Select Start date", substring = true)
        assertEquals(0, published)
    }

    @Test fun largeTextProfileWrapsInterestsAndKeepsEditAccessible() {
        val state = fixture().let { it.copy(events = emptyList(), users = it.users.map { u ->
            if (u.id == "finn") u.copy(displayName = "Finn Alexander", interests = Category.entries.toSet()) else u }) }
        var edits = 0
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(320.dp, 860.dp)) then
                DeviceConfigurationOverride.FontScale(1.6f)) {
                GogetherTheme { ProfileScreen(state, now, false, AccountMode.LOCAL_DEMO, "",
                    edit = { edits++ }, switchUser = {}, logout = {}, openEvent = {}) }
            }
        }
        compose.onNodeWithTag("edit_profile").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(1, edits)
        compose.onNodeWithTag("profile_cover").performScrollTo()
        capture("11-large-profile-header")
        compose.onNodeWithText("Book Clubs").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Others").performScrollTo().assertIsDisplayed()
        capture("09-large-profile")
        compose.onNodeWithTag("profile_history_more").performScrollTo().assertIsDisplayed()
    }

    @Test fun narrowLargeTextFormKeepsDateAndTimeFieldsSeparate() {
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(320.dp, 860.dp)) then
                DeviceConfigurationOverride.FontScale(1.6f)) {
                GogetherTheme { CreateEventScreen(false, null, {}, {}) }
            }
        }
        compose.onNodeWithTag("create_time").performScrollTo().assertIsDisplayed()
        val start = compose.onNodeWithTag("create_time").getUnclippedBoundsInRoot()
        val end = compose.onNodeWithTag("create_end_time").getUnclippedBoundsInRoot()
        assertTrue("Large text times must not compete for one narrow row", end.top >= start.bottom)
        compose.onNodeWithTag("create_end_time").performScrollTo().assertIsDisplayed()
        capture("10-large-create")
        compose.onNodeWithTag("create_deadline_date").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("create_deadline_time").performScrollTo().assertIsDisplayed()
    }
}
