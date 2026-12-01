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
import com.gogether.app.feature.auth.AuthScreen
import com.gogether.app.feature.event.EditEventScreen
import com.gogether.app.feature.event.ReuseEventScreen
import com.gogether.app.feature.profile.EditProfileScreen
import com.gogether.app.feature.social.*
import com.gogether.app.navigation.GogetherApp
import com.gogether.app.ui.theme.GogetherTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Real Compose captures with isolated fixtures, never the preview account's repository. */
@OptIn(ExperimentalTestApi::class)
class StageFourDesignTest {
    @get:Rule val compose = createComposeRule()
    private val now = System.currentTimeMillis()
    private fun fixture() = designPreviewSnapshot(now).let { base -> base.copy(currentUserId = "alice",
        users = base.users.map { if (it.id == "alice") it.copy(signature = "See you on the trail!",
            interests = setOf(Category.SPORTS, Category.OUTDOOR, Category.LANGUAGE)) else it },
        questions = listOf(EventQuestion("stage4-question", "event-1", "bob", "Can beginners borrow a racket?", now - 300000,
            "Yes, we have two spare rackets. Everyone is welcome!", "alice", now - 120000))) }
    private fun content(scale: Float = 1f, block: @Composable () -> Unit) {
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(if (scale > 1) 320.dp else 400.dp, 860.dp)) then
                DeviceConfigurationOverride.FontScale(scale)) { GogetherTheme { block() } }
        }
    }
    private fun tap(tag: String) {
        if (tag.startsWith("event_") && compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty() &&
            compose.onAllNodesWithTag("personal_events_feed").fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithTag("personal_events_feed").performScrollToNode(hasTestTag(tag))
        }
        runCatching { compose.onNodeWithTag(tag).performScrollTo() }
        compose.onNodeWithTag(tag).performClick()
        compose.waitForIdle()
    }
    private fun field(tag: String, value: String) {
        compose.onNodeWithTag(tag).performScrollTo().performTextReplacement(value)
        closeSoftKeyboard(); compose.waitForIdle()
    }
    private fun capture(name: String) {
        compose.waitForIdle()
        repeat(24) {
            if (compose.onAllNodesWithTag("snackbar").fetchSemanticsNodes().isNotEmpty())
                compose.mainClock.advanceTimeBy(500)
        }
        compose.waitForIdle(); android.os.SystemClock.sleep(400)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.getExternalFilesDir(null), "design-stage4").apply { mkdirs() }
        val visiblePage = if (compose.onAllNodesWithTag("social_thread").fetchSemanticsNodes().isNotEmpty())
            compose.onNodeWithTag("social_thread") else compose.onRoot()
        File(directory, "$name.png").outputStream().use {
            visiblePage.captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
    @Test fun profileEditorKeepsOriginalUntilSaveAndIncludesOffscreenInterests() {
        val user = fixture().currentUser!!
        var saved: ProfileUpdate? = null
        content { EditProfileScreen(user, false, { saved = it }, {}) }
        compose.onNodeWithTag("save_profile").assertIsNotEnabled()
        capture("01-edit-profile")
        field("profile_name", "Alice Park")
        field("profile_signature", "Always ready for a new trail.")
        compose.onNodeWithTag("interest_OUTDOOR").performScrollTo().assertIsSelected()
        tap("interest_PHOTOGRAPHY")
        capture("02-edit-interests")
        assertNull(saved)
        tap("save_profile")
        assertEquals("Alice Park", saved!!.name)
        assertEquals("Always ready for a new trail.", saved!!.signature)
        assertTrue(Category.PHOTOGRAPHY in saved!!.interests)
        assertEquals(user.avatarUri, saved!!.avatarUri)
    }
    @Test fun largeTextEditorKeepsAllInterestChoicesAndSaveReachable() {
        val user = fixture().currentUser!!
        var saved: ProfileUpdate? = null
        content(1.6f) { EditProfileScreen(user, false, { saved = it }, {}) }
        field("profile_name", "Alice Park")
        tap("interest_OTHERS")
        capture("03-large-edit-profile")
        compose.onNodeWithTag("save_profile").assertIsDisplayed().performClick()
        compose.waitForIdle()
        assertTrue(Category.OTHERS in saved!!.interests)
    }
    @Test fun editingAndReusingRetainCategoryCoverAndEquipment() {
        val source = fixture().event("event-1")!!.copy(requiredItems = "Water and sports shoes", spareEquipment = "Two rackets")
        var reuse by mutableStateOf(false)
        var edited: EventDraft? = null
        var copied: EventDraft? = null
        content { if (reuse) ReuseEventScreen(source, false, { copied = it }) else EditEventScreen(source, false, { edited = it }) }
        capture("04-edit-event")
        field("edit_title", "An evening of badminton")
        tap("save_event")
        assertEquals("An evening of badminton", edited!!.title)
        assertEquals(source.imageUri, edited!!.imageUri)
        assertEquals(source.requiredItems, edited!!.requiredItems)
        compose.runOnIdle { reuse = true }
        capture("05-reuse-event")
        compose.onNodeWithTag("reuse_category_SPORTS").performScrollTo().assertIsSelected()
        compose.onNodeWithTag("reuse_required_items").performScrollTo().assertTextContains("Water and sports shoes")
        tap("publish_reused_event")
        assertNotNull(copied)
        assertEquals(source.spareEquipment, copied!!.spareEquipment)
        assertEquals(source.title, copied!!.title)
    }
    @Test fun managementPublishesAnnouncementAndOpensQuestionConversation() {
        val repo = FakeGogetherRepository(fixture())
        content { GogetherApp(repo) }
        tap("nav_my-events"); tap("personal_tab_CREATED"); tap("event_event-1"); tap("manage_event")
        capture("06-manage-event")
        compose.onNodeWithText("Your activity").performScrollTo()
        capture("07-management-details")
        field("announcement_input", "Please meet at the east entrance ten minutes early.")
        capture("08-management-announcement")
        tap("post_announcement")
        compose.waitUntil(5000) { repo.state.value.announcements.any { it.content == "Please meet at the east entrance ten minutes early." } }
        tap("manage_questions")
        compose.onNodeWithTag("question_stage4-question").performScrollTo().assertIsDisplayed()
        capture("09-questions")
        tap("social_open_stage4-question")
        compose.waitUntil(5000) { compose.onAllNodesWithTag("social_item_stage4-question").fetchSemanticsNodes().isNotEmpty() }
        capture("10-conversation")
        tap("social_reply_stage4-question")
        compose.onNodeWithTag("social_input").performTextReplacement("Bring water too.")
        closeSoftKeyboard()
        capture("11-reply-editor")
        compose.onNodeWithTag("social_send").assertIsEnabled()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithTag("social_input").assertDoesNotExist()
    }
    @Test fun privacyChoiceUsesTheSelectedUserAndRestrictionKind() {
        val calls = mutableListOf<Pair<String, Map<String, Any?>>>()
        val gateway = object : SocialGateway {
            override suspend fun call(action: String, args: Map<String, Any?>): Map<String, Any?> {
                if (action != "read") calls += action to args
                return mapOf("blocks" to emptyList<Any>(), "reports" to emptyList<Any>())
            }
        }
        content { CompositionLocalProvider(LocalSocialGateway provides gateway) { SocialSettingsScreen(fixture(), {}) } }
        compose.onNodeWithTag("add_block").assertIsNotEnabled()
        capture("12-privacy-reports")
        compose.onNodeWithText("Choose user").performClick()
        compose.onNodeWithText("Bob").performClick()
        tap("add_block")
        assertEquals("blockUser", calls.single().first)
        assertEquals("bob", calls.single().second["targetUserId"])
        assertEquals("PERSONAL", calls.single().second["kind"])
    }
    @Test fun connectedSignInUsesCurrentCredentialsAndHonorsBusyState() {
        var busy by mutableStateOf(false)
        var signedIn: Pair<String, String>? = null
        content { AuthScreen(fixture().copy(currentUserId = null), busy, {}, { _, _ -> }, AccountMode.CONNECTED, "",
            { email, password -> signedIn = email to password }, { _, _, _, _ -> }, {}) }
        capture("13-sign-in")
        field("account_email", "alice@example.test")
        field("account_password", "example-password")
        compose.runOnIdle { busy = true }
        compose.onNodeWithTag("account_submit").performScrollTo().assertIsNotEnabled()
        compose.runOnIdle { busy = false }
        tap("account_submit")
        assertEquals("alice@example.test" to "example-password", signedIn)
    }
    @Test fun demoProfileSelectionKeepsItsIdentity() {
        var selected: String? = null
        content { AuthScreen(fixture().copy(currentUserId = null), false, { selected = it }, { _, _ -> },
            AccountMode.LOCAL_DEMO, "Profiles and activities are saved on this device.", { _, _ -> }, { _, _, _, _ -> }, {}) }
        capture("14-demo-sign-in")
        tap("login_bob")
        assertEquals("bob", selected)
    }
}
