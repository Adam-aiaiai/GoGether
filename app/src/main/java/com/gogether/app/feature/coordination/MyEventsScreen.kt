package com.gogether.app.feature.coordination

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gogether.app.core.model.*
import com.gogether.app.core.ui.*
import com.gogether.app.feature.profile.*
import kotlinx.coroutines.launch

@Composable
fun MyEventsScreen(state: AppSnapshot, now: Long, openInbox: () -> Unit = {},
                   explore: () -> Unit = {}, create: () -> Unit = {}, openEvent: (String) -> Unit) {
    var selected by rememberSaveable(state.currentUserId) { mutableStateOf(PersonalEventTab.JOINED.name) }
    val tab = PersonalEventTab.valueOf(selected)
    val events = personalEvents(state, tab, now)
    val feed = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var returnIndex by rememberSaveable { mutableIntStateOf(0) }
    var returnOffset by rememberSaveable { mutableIntStateOf(0) }
    var restoreOnReturn by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(lifecycle, feed) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && restoreOnReturn) {
                restoreOnReturn = false
                scope.launch { feed.scrollToItem(returnIndex, returnOffset) }
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LazyColumn(Modifier.fillMaxSize().background(RefreshDesign.Colors.Canvas).testTag("personal_events_feed"),
        state = feed, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item(key = "heading") {
            RefreshHeading("Your plans", "The people, places and moments ahead.")
        }
        item(key = "inbox") {
            Surface(onClick = openInbox, modifier = Modifier.fillMaxWidth().testTag("open_inbox"),
                shape = RefreshDesign.Shapes.Card, color = RefreshDesign.Colors.Surface) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = RefreshDesign.Shapes.Field, color = AppUi.SoftAccent) {
                        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Notifications, null, tint = AppUi.OnSoftAccent)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Notifications", style = RefreshDesign.Typography.CardTitle)
                        Text(if (state.unreadNotificationCount > 0) "${state.unreadNotificationCount} unread updates"
                            else "You're all caught up", style = RefreshDesign.Typography.Metadata,
                            color = RefreshDesign.Colors.SecondaryText)
                    }
                    if (state.unreadNotificationCount > 0) Badge { Text(state.unreadNotificationCount.toString()) }
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = RefreshDesign.Colors.SecondaryText)
                }
            }
        }
        item(key = "tabs") {
            AppScrollableTabRow(selectedTabIndex = tab.ordinal) {
                PersonalEventTab.entries.forEach { option ->
                    Tab(selected = option == tab, onClick = {
                        selected = option.name
                        scope.launch { feed.scrollToItem(0) }
                    }, text = { Text(option.label) }, modifier = Modifier.testTag("personal_tab_${option.name}"),
                        selectedContentColor = RefreshDesign.Colors.Primary,
                        unselectedContentColor = RefreshDesign.Colors.SecondaryText)
                }
            }
        }
        item(key = "summary") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text(when (tab) {
                    PersonalEventTab.JOINED -> "Coming up"
                    PersonalEventTab.WAITLISTED -> "On your waitlist"
                    PersonalEventTab.CREATED -> "Hosted by you"
                    PersonalEventTab.HISTORY -> "Past plans"
                }, style = RefreshDesign.Typography.SectionTitle)
                Text("${events.size} ${if (events.size == 1) "activity" else "activities"}",
                    style = RefreshDesign.Typography.Metadata, color = RefreshDesign.Colors.SecondaryText)
            }
        }
        if (events.isEmpty()) item(key = "empty-${tab.name}") {
            RefreshEmptyState(if (tab == PersonalEventTab.CREATED) Category.SOCIAL else Category.OUTDOOR,
                "No ${tab.label.lowercase()} activities yet", when (tab) {
                    PersonalEventTab.JOINED -> "Find an activity in Explore and join when you are ready."
                    PersonalEventTab.WAITLISTED -> "Activities you are waiting to join will appear here."
                    PersonalEventTab.CREATED -> "Your next get-together starts with an idea."
                    PersonalEventTab.HISTORY -> "Ended activities, cancelled plans and withdrawals will appear here."
                }, action = {
                    Button(onClick = if (tab == PersonalEventTab.CREATED) create else explore,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("empty_events_action")) {
                        Text(if (tab == PersonalEventTab.CREATED) "Create an activity" else "Explore activities")
                    }
                })
        }
        items(events, key = { it.id }) { event ->
            PersonalActivityCard(event, state, now, showRating = tab == PersonalEventTab.HISTORY) {
                returnIndex = feed.firstVisibleItemIndex
                returnOffset = feed.firstVisibleItemScrollOffset
                restoreOnReturn = true
                openEvent(event.id)
            }
        }
    }
}
