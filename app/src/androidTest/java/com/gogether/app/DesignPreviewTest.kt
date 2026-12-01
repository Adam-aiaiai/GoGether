package com.gogether.app

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.gogether.app.core.data.DemoData
import com.gogether.app.core.data.FakeGogetherRepository
import com.gogether.app.core.data.FileSnapshotStore
import com.gogether.app.core.model.*
import com.gogether.app.navigation.GogetherApp
import com.gogether.app.feature.explore.ExploreScreen
import com.gogether.app.feature.explore.ExploreFilter
import com.gogether.app.ui.theme.GogetherTheme
import java.io.File
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

/** Only explicit test/preview fixtures; production seed data is unchanged. */
internal fun designPreviewSnapshot(now: Long = System.currentTimeMillis()): AppSnapshot {
    val original = DemoData.create(now)
    val photos = mapOf("event-1" to R.drawable.preview_badminton,
        "event-2" to R.drawable.preview_board_games, "event-5" to R.drawable.preview_outdoor)
    val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources
    return original.copy(currentUserId = "finn", events = original.events.map { event ->
        photos[event.id]?.let { event.copy(imageUri =
            "android.resource://com.gogether.app/drawable/${resources.getResourceEntryName(it)}") } ?: event
    })
}

/** One-time repair of known numeric fixture URIs; never changes dates, registrations or user photos. */
class DesignPreviewAssetMigration {
    @Test fun migrateKnownPreviewPhotoUris() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("migrateDesignAssets") == "true")
        check(BuildConfig.BACKEND_MODE == "demo")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        check(File(context.filesDir, "design-preview-v1.txt").exists())
        val file = File(context.filesDir, "integrated-snapshot-v1.json")
        val store = FileSnapshotStore(file)
        val existing = checkNotNull(store.load())
        val oldPhotos = mapOf("2130968635" to "preview_badminton",
            "2130968636" to "preview_board_games", "2130968637" to "preview_outdoor")
        val events = existing.events.map { event ->
            val oldId = event.imageUri.removePrefix("android.resource://com.gogether.app/")
            if (event.imageUri == "android.resource://com.gogether.app/$oldId" && oldId in oldPhotos)
                event.copy(imageUri = "android.resource://com.gogether.app/drawable/${oldPhotos.getValue(oldId)}")
            else event
        }
        if (events != existing.events) {
            val backup = File(context.filesDir, "design-preview-before-named-assets.json")
            check(!backup.exists()) { "A migration backup already exists; inspect before retrying." }
            file.copyTo(backup)
            store.save(existing.copy(events = events))
        }
    }
}

class DesignPreviewSetup {
    @Test fun prepareLocalPreview() {
        assumeTrue("Use -e prepareDesignPreview true", InstrumentationRegistry.getArguments()
            .getString("prepareDesignPreview") == "true")
        check(BuildConfig.BACKEND_MODE == "demo")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.filesDir, "integrated-snapshot-v1.json")
        val marker = File(context.filesDir, "design-preview-v1.txt")
        if (marker.exists()) return
        val store = FileSnapshotStore(file)
        val existing = store.load()
        if (existing != null) {
            // Rendering the first screen can persist the stock seed before setup runs.
            // Accept only a byte-equivalent model, never a signed-in or edited session.
            val seedTime = existing.events.firstOrNull()?.createdAt
            check(seedTime != null && existing == DemoData.create(seedTime)) {
                "Use a fresh dedicated AVD; existing user data will not be replaced."
            }
            file.copyTo(File(context.filesDir, "design-preview-original-seed.json"), overwrite = false)
        }
        store.save(designPreviewSnapshot())
        marker.writeText("Local UI preview. Sample photographs are illustrative.\n")
    }
}

/** Behavior checks for redesigned navigation, empty states and fixed primary actions. */
class DesignPreviewTest {
    @get:Rule val compose = createComposeRule()

    private fun capture(name: String) {
        compose.waitForIdle()
        android.os.SystemClock.sleep(600)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val folder = File(context.getExternalFilesDir(null), "design-preview").apply { mkdirs() }
        File(folder, "$name.png").outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test fun discoveryFiltersAndFixedWaitlistActionWork() {
        val repo = FakeGogetherRepository(designPreviewSnapshot())
        compose.setContent { GogetherTheme { GogetherApp(repo) } }
        compose.onNodeWithTag("event_event-1").assertExists()
        capture("01-home")
        compose.onNodeWithTag("category_others").performScrollTo()
        capture("09-additional-categories")
        compose.onNodeWithTag("category_study").performScrollTo().performClick()
        compose.onNodeWithText("No matching activities").assertExists()
        compose.onNodeWithTag("explore_empty_action").performScrollTo().performClick()
        compose.onNodeWithTag("event_event-1").performScrollTo().performClick()
        compose.onNodeWithTag("join_event").assertIsDisplayed()
        capture("02-event-details")
        compose.onNodeWithTag("join_event").performClick()
        compose.waitUntil(5000) { repo.state.value.registration("event-1")?.status == RegistrationStatus.WAITLISTED }
        compose.onNodeWithTag("cancel_registration").assertIsDisplayed()
        compose.onNodeWithTag("waitlist_position").performScrollTo().assertTextContains("2", substring = true)
        capture("03-waitlist-state")
    }

    @Test fun emptyDiscoveryOpensCreate() {
        val repo = FakeGogetherRepository(designPreviewSnapshot().copy(events = emptyList(), registrations = emptyList()))
        compose.setContent { GogetherTheme { GogetherApp(repo) } }
        compose.onNodeWithTag("explore_empty_action").performScrollTo()
        capture("04-empty-state")
        compose.onNodeWithTag("explore_empty_action").performClick()
        compose.onNodeWithTag("create_title").assertExists()
    }

    @Test fun availableEventJoinsAndBackReturnsToDiscovery() {
        val repo = FakeGogetherRepository(designPreviewSnapshot())
        compose.setContent { GogetherTheme { GogetherApp(repo) } }
        compose.onNodeWithTag("event_event-2").performScrollTo().performClick()
        compose.onNodeWithTag("join_event").assertIsDisplayed().performClick()
        compose.waitUntil(5000) { repo.state.value.registration("event-2")?.status == RegistrationStatus.CONFIRMED }
        compose.onNodeWithTag("cancel_registration").assertIsDisplayed().assertIsEnabled()
        val feedback = compose.onNodeWithTag("snackbar").fetchSemanticsNode().boundsInRoot
        val cancel = compose.onNodeWithTag("cancel_registration").fetchSemanticsNode().boundsInRoot
        assertTrue("Feedback must not cover the fixed action", feedback.bottom <= cancel.top)
        capture("08-registration-confirmed")
        compose.onNodeWithTag("cancel_registration").performClick()
        compose.onNodeWithTag("confirm_registration_cancel").performClick()
        compose.waitUntil(5000) { repo.state.value.registration("event-2")?.status == RegistrationStatus.CANCELLED }
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithTag("search").assertExists()
        compose.onNodeWithTag("nav_my-events").assertIsDisplayed()
    }

    @Test fun discoveryUsesTwoColumnsAndRestoresScrollAfterDetail() {
        val repo = FakeGogetherRepository(designPreviewSnapshot())
        compose.setContent { GogetherTheme { GogetherApp(repo) } }
        val first = compose.onNodeWithTag("event_event-1").fetchSemanticsNode().boundsInRoot
        val second = compose.onNodeWithTag("event_event-2").fetchSemanticsNode().boundsInRoot
        assertEquals(first.top, second.top, 1f)
        assertTrue(second.left > first.right)
        compose.onNodeWithTag("explore_feed").performScrollToNode(hasTestTag("event_event-5"))
        val before = compose.onNodeWithTag("event_event-5").fetchSemanticsNode().boundsInRoot.top
        capture("05-scrolled-home")
        compose.onNodeWithTag("event_event-5").performClick()
        compose.onNodeWithTag("join_event").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        val after = compose.onNodeWithTag("event_event-5").fetchSemanticsNode().boundsInRoot.top
        assertEquals(before, after, 2f)
    }

    private fun showResponsiveDiscovery(width: Int, fontScale: Float) {
        val now = System.currentTimeMillis()
        val state = designPreviewSnapshot(now)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                Box(Modifier.width(width.dp)) {
                    GogetherTheme {
                        ExploreScreen(state, state.events.filter { it.acceptsRegistration(now) },
                            ExploreFilter(), now, onFilter = {}, openEvent = {})
                    }
                }
            }
        }
        compose.onNodeWithTag("explore_feed").performScrollToNode(hasTestTag("event_event-1"))
        val card = compose.onNodeWithTag("event_event-1").fetchSemanticsNode().boundsInRoot
        val feed = compose.onNodeWithTag("explore_feed").fetchSemanticsNode().boundsInRoot
        assertTrue("Fallback should use the full row", card.width > feed.width * .8f)
        compose.onNodeWithTag("discovery_status_event-1", useUnmergedTree = true).assertTextEquals("Waitlist open")
    }

    @Test fun narrowScreenUsesReadableSingleColumn() {
        showResponsiveDiscovery(320, 1f)
        capture("06-narrow-screen")
    }

    @Test fun largeTextUsesReadableSingleColumn() {
        showResponsiveDiscovery(390, 1.6f)
        capture("07-large-text")
    }
}
