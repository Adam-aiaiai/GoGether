package com.gogether.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.ComposeContentTestRule

/** Follow the visible app navigation and materialize lazy rows before testing an action. */
internal fun ComposeContentTestRule.appNode(tag: String): SemanticsNodeInteraction {
    fun exists(value: String) = onAllNodesWithTag(value).fetchSemanticsNodes().isNotEmpty()
    if ((tag.startsWith("switch_") || tag == "logout") && !exists(tag)) {
        appNode("profile_account_menu").performClick()
        waitForIdle()
    }
    if (tag.startsWith("nav_") && !exists(tag)) {
        // Event details have a fixed primary action; Back returns to root navigation.
        onNodeWithContentDescription("Back").assertIsDisplayed().performClick()
        waitForIdle()
    }
    if (!exists(tag)) {
        when {
            (tag.startsWith("personal_tab_") || tag == "open_inbox") && exists("personal_events_feed") ->
                onNodeWithTag("personal_events_feed").performScrollToIndex(0)
            tag.startsWith("event_") && exists("personal_events_feed") ->
                onNodeWithTag("personal_events_feed").performScrollToNode(hasTestTag(tag))
            (tag.startsWith("event_") || tag in setOf("toggle_filters", "clear_filters")) && exists("explore_feed") ->
                onNodeWithTag("explore_feed").performScrollToNode(hasTestTag(tag))
            tag.startsWith("history_") && exists("profile_history_list") ->
                onNodeWithTag("profile_history_list").performScrollToNode(hasTestTag(tag))
        }
    }
    val node = onNodeWithTag(tag)
    // Fixed footers and toolbar controls have no scroll ancestor.
    if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty())
        node.performScrollTo()
    return node
}
