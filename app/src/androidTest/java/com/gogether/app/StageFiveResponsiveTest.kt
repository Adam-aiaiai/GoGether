package com.gogether.app

import android.graphics.Bitmap
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.platform.app.InstrumentationRegistry
import com.gogether.app.core.data.FakeGogetherRepository
import com.gogether.app.core.model.*
import com.gogether.app.feature.event.CreateEventFormState
import com.gogether.app.feature.event.CreateEventScreen
import com.gogether.app.feature.social.*
import com.gogether.app.navigation.GogetherApp
import com.gogether.app.ui.theme.GogetherTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Responsive contracts across real app navigation, with no writes to preview data. */
@OptIn(ExperimentalTestApi::class)
class StageFiveResponsiveTest {
    @get:Rule val compose = createComposeRule()
    private val now = System.currentTimeMillis()
    private var viewportWidth = 0.dp
    private fun capture(name: String) {
        compose.waitForIdle(); android.os.SystemClock.sleep(350)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.getExternalFilesDir(null), "design-stage5").apply { mkdirs() }
        File(directory, "$name.png").outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG,100,it)
        }
    }
    private fun readable(node: SemanticsNodeInteraction) {
        node.assertIsDisplayed()
        withinPage(node)
        val layouts = mutableListOf<TextLayoutResult>()
        node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertTrue("Text must be fully readable: ${layouts.map { "${it.layoutInput.text.text}: size=${it.size}, heightOverflow=${it.didOverflowHeight}, lines=${(0 until it.lineCount).map { line -> listOf(it.getLineLeft(line), it.getLineRight(line), it.getLineBottom(line), it.isLineEllipsized(line)) }}" }}", layouts.isNotEmpty() && layouts.all { layout ->
            !layout.didOverflowHeight && (0 until layout.lineCount).all { line ->
                // Center-aligned paragraphs can report an origin outside their wrapped text box.
                // Compare the line's extent, then use semantics bounds to verify screen placement.
                !layout.isLineEllipsized(line) &&
                    layout.getLineRight(line) - layout.getLineLeft(line) <= layout.size.width + 1f
            }
        })
    }
    private fun withinPage(node: SemanticsNodeInteraction) {
        val b=node.getUnclippedBoundsInRoot(); val root=compose.onRoot().getUnclippedBoundsInRoot()
        assertTrue("Control extends past the left edge: $b",b.left>=root.left-1.dp)
        val rightEdge = if (viewportWidth > 0.dp) viewportWidth else root.right
        assertTrue("Control extends past the right edge ($rightEdge): $b",b.right<=rightEdge+1.dp)
    }
    private fun tap(tag: String) {
        runCatching { compose.onNodeWithTag(tag).performScrollTo() }
        compose.onNodeWithTag(tag).assertIsDisplayed().performClick(); compose.waitForIdle()
    }
    @Test fun longNamesKeepTheBrandAndAllRootDestinationsUsableAcrossSizes() {
        data class Viewport(val label: String,val width: Int,val height: Int,val scale: Float)
        val sizes=listOf(Viewport("phone",400,860,1f),Viewport("small-large",320,720,1.6f),
            Viewport("landscape",740,360,1f),Viewport("tablet",840,1100,1f))
        var size by mutableStateOf(sizes.first())
        viewportWidth = size.width.dp
        val seed=designPreviewSnapshot(now).let {it.copy(users=it.users.map {user ->
            if(user.id=="finn") user.copy(displayName="Alexandra Chen-Williams") else user})}
        val repo=FakeGogetherRepository(seed)
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(size.width.dp,size.height.dp)) then
                DeviceConfigurationOverride.FontScale(size.scale)) { GogetherTheme { GogetherApp(repo) } }
        }
        for (viewport in sizes) {
            compose.runOnIdle {size=viewport; viewportWidth=viewport.width.dp}
            compose.onNodeWithTag("explore_feed").performScrollToIndex(0)
            compose.onNodeWithTag("discovery_brand").assertIsDisplayed().assertContentDescriptionEquals("GoGether")
            withinPage(compose.onNodeWithTag("discovery_brand"))
            val greeting=compose.onNodeWithTag("discovery_greeting").getUnclippedBoundsInRoot()
            val brand=compose.onNodeWithTag("discovery_brand").getUnclippedBoundsInRoot()
            assertTrue("Long names must not displace the brand",greeting.right<=brand.left)
            capture("01-home-${viewport.label}")
            listOf("Explore","Create","My Events","Profile").forEach {label ->
                readable(compose.onNodeWithText(label,useUnmergedTree=true))
            }
            tap("nav_my-events")
            compose.onNodeWithTag("empty_events_action").performScrollTo().assertIsDisplayed()
            tap("nav_profile")
            compose.onNodeWithTag("edit_profile").performScrollTo().assertIsDisplayed()
            tap("nav_explore")
        }
    }
    @Test fun smallLargeTextPrivacyChoicesAreReadableAndKeepTheirCorrectMeaning() {
        viewportWidth = 320.dp
        val calls=mutableListOf<Pair<String,Map<String,Any?>>>()
        val gateway=object:SocialGateway {
            override suspend fun call(action:String,args:Map<String,Any?>):Map<String,Any?> {
                if(action!="read")calls+=action to args
                return mapOf("blocks" to emptyList<Any>(),"reports" to emptyList<Any>())
            }
        }
        val state=designPreviewSnapshot(now).copy(currentUserId="alice")
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(320.dp,720.dp)) then
                DeviceConfigurationOverride.FontScale(1.6f)) { GogetherTheme {
                CompositionLocalProvider(LocalSocialGateway provides gateway) {SocialSettingsScreen(state,{})}
            } }
        }
        compose.onNodeWithText("Registration").performScrollTo().assertIsDisplayed()
        readable(compose.onNodeWithText("Registration",useUnmergedTree=true))
        withinPage(compose.onNodeWithText("Registration"))
        compose.onNodeWithText("Registration").performClick().assertIsSelected()
        capture("02-privacy-large")
        compose.onNodeWithText("Choose user").performScrollTo().performClick()
        compose.onNodeWithText("Bob").performClick()
        tap("add_block")
        assertEquals("REGISTRATION",calls.last().second["kind"])
        compose.onNodeWithText("Personal").performScrollTo().performClick().assertIsSelected()
        tap("add_block")
        assertEquals("PERSONAL",calls.last().second["kind"])
        assertTrue(calls.all {it.second["targetUserId"]=="bob"})
    }
    @Test fun formSurvivesPortraitLandscapeAndKeyboardWithoutPublishingOrLosingFields() {
        var size by mutableStateOf(DpSize(400.dp,860.dp))
        var retained:CreateEventFormState?=null
        var submissions=0
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(size)) {
                GogetherTheme {CreateEventScreen(false,null,{retained=it},{submissions++})}
            }
        }
        compose.onNodeWithTag("create_title").performScrollTo().performTextReplacement("An easy walk around the lake")
        closeSoftKeyboard()
        tap("create_category_OUTDOOR")
        compose.onNodeWithTag("create_description").performScrollTo().performTextReplacement("Meet new people and take photographs along the way.")
        closeSoftKeyboard()
        compose.runOnIdle {size=DpSize(740.dp,360.dp)}
        compose.onNodeWithTag("create_location").performScrollTo().performTextReplacement("Jinji Lake east gate")
        closeSoftKeyboard()
        capture("03-landscape-form")
        compose.onNodeWithTag("publish_event").performScrollTo().assertIsDisplayed()
        compose.runOnIdle {size=DpSize(400.dp,860.dp)}
        compose.onNodeWithTag("create_title").performScrollTo().assertTextContains("An easy walk around the lake")
        compose.onNodeWithTag("create_category_OUTDOOR").performScrollTo().assertIsSelected()
        compose.onNodeWithTag("create_description").performScrollTo().assertTextContains("Meet new people", substring = true)
        compose.onNodeWithTag("create_location").performScrollTo().assertTextContains("Jinji Lake east gate")
        assertEquals("Jinji Lake east gate",retained!!.location)
        assertEquals(0,submissions)
        capture("04-restored-form")
    }
    @Test fun compactDetailKeepsItsPrimaryActionVisibleAndRestoresDiscoveryAfterBack() {
        viewportWidth = 320.dp
        val repo=FakeGogetherRepository(designPreviewSnapshot(now))
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(320.dp,720.dp)) then
                DeviceConfigurationOverride.FontScale(1.6f)) { GogetherTheme {GogetherApp(repo)} }
        }
        compose.onNodeWithTag("explore_feed").performScrollToNode(hasTestTag("event_event-2"))
        tap("event_event-2")
        compose.onNodeWithTag("join_event").assertIsDisplayed().assertIsEnabled()
        withinPage(compose.onNodeWithTag("join_event"))
        capture("05-detail-large")
        tap("join_event")
        compose.waitUntil(5000) {repo.state.value.registration("event-2")?.status==RegistrationStatus.CONFIRMED}
        compose.onNodeWithTag("cancel_registration").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithTag("event_event-2").assertIsDisplayed()
        compose.onNodeWithTag("nav_profile").assertIsDisplayed()
    }
    @Test fun unavailableCoversKeepAnActivityIdentifiableAndOpenable() {
        val base=designPreviewSnapshot(now)
        val original=base.event("event-2")!!
        val event=original.copy(imageUri="content://com.gogether.unavailable/removed-photo")
        val repo=FakeGogetherRepository(base.copy(events=listOf(event),registrations=base.registrations.filter { it.eventId == event.id }))
        compose.setContent { GogetherTheme {GogetherApp(repo)} }
        compose.onNodeWithTag("event_event-2").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("discovery_title_event-2", useUnmergedTree = true).assertTextEquals(event.title)
        capture("06-missing-cover")
        tap("event_event-2")
        compose.onNodeWithTag("join_event").assertIsDisplayed().assertIsEnabled()
        compose.onNodeWithText(event.title).performScrollTo().assertIsDisplayed()
        capture("07-missing-cover-detail")
    }
}
