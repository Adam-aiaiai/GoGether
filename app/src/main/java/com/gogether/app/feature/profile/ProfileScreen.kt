package com.gogether.app.feature.profile

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gogether.app.core.account.AccountMode
import com.gogether.app.core.model.*
import com.gogether.app.core.ui.*
import com.gogether.app.feature.checkin.prototype.PrototypeCheckInActivity

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(state: AppSnapshot, now: Long, busy: Boolean, mode: AccountMode, storageDescription: String,
    edit: () -> Unit, switchUser: (String) -> Unit, logout: () -> Unit,
    openEvent: (String) -> Unit, moreHistory: () -> Unit = {}, socialSettings: () -> Unit = {}, myReviews: () -> Unit = {}) {
    val user = state.currentUser ?: return
    val context = LocalContext.current
    val history = personalEvents(state, PersonalEventTab.HISTORY, now)
    var accountMenu by remember(user.id) { mutableStateOf(false) }
    var confirmLogout by remember(user.id) { mutableStateOf(false) }
    val largeText = LocalDensity.current.fontScale > 1.25f
    RefreshPage(Modifier.testTag("profile_page")) {
        Surface(shape = RefreshDesign.Shapes.Card, color = RefreshDesign.Colors.Surface) {
            Column {
                ProfilePhoto(user.coverUri.ifBlank { defaultCover(context) }, "Profile cover",
                    Modifier.fillMaxWidth().height(136.dp).testTag("profile_cover"))
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ProfileAvatar(user, Modifier.testTag("profile_avatar"), size = 64.dp)
                        if (largeText) Spacer(Modifier.weight(1f))
                        else Column(Modifier.weight(1f)) {
                            Text(user.displayName, fontSize = 23.sp, lineHeight = 28.sp,
                                fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Box {
                            IconButton({ accountMenu = true }, Modifier.size(48.dp).testTag("profile_account_menu")) {
                                Icon(Icons.Default.MoreVert, "Account options", Modifier.size(22.dp))
                            }
                        DropdownMenu(accountMenu, { accountMenu = false }) {
                            DropdownMenuItem({ Text("Privacy & reports") }, { accountMenu = false; socialSettings() }, modifier = Modifier.testTag("social_settings"))
                            if (mode == AccountMode.LOCAL_DEMO) {
                                DropdownMenuItem(text = { Text("Check-in and review records") }, onClick = {
                                    accountMenu = false; context.startActivity(Intent(context, PrototypeCheckInActivity::class.java))
                                }, modifier = Modifier.testTag("checkin_prototype"))
                                state.users.filter { it.id != user.id && it.status == UserStatus.DEMO }.forEach { target ->
                                    DropdownMenuItem(text = { Text("Switch to ${target.displayName}") }, enabled = !busy,
                                        onClick = { accountMenu = false; switchUser(target.id) }, modifier = Modifier.testTag("switch_${target.id}"))
                                }
                            }
                            DropdownMenuItem(text = { Text("Log out") }, enabled = !busy,
                                onClick = { accountMenu = false; confirmLogout = true }, modifier = Modifier.testTag("logout"))
                        }
                        }
                    }
                    if (largeText) Text(user.displayName, fontSize = 23.sp, lineHeight = 28.sp,
                        fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(user.signature.ifBlank { DefaultSignature }, style = RefreshDesign.Typography.Body,
                        color = RefreshDesign.Colors.SecondaryText, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    OutlinedButton(edit, Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("edit_profile"),
                        enabled = !busy, shape = RefreshDesign.Shapes.Field) { Text("Edit profile") }
                    HorizontalDivider(color = RefreshDesign.Colors.Border)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val joined = state.registrations.count { it.userId == user.id && it.status == RegistrationStatus.CONFIRMED }
                        val attended = state.events.count { it.status != EventStatus.CANCELLED &&
                            it.statusAt(now) == EventStatus.COMPLETED && state.activeCheckIn(it.id, user.id) != null }
                        val created = state.events.count { it.organizerId == user.id }
                        listOf(joined to "Joined", attended to "Attended", created to "Created").forEach { (count, label) ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("$count", style = RefreshDesign.Typography.SectionTitle)
                                Text(label, style = RefreshDesign.Typography.Metadata,
                                    color = RefreshDesign.Colors.SecondaryText)
                            }
                        }
                    }
                }
            }
        }
        Surface(onClick = myReviews, shape = RefreshDesign.Shapes.Card,
            color = RefreshDesign.Colors.Surface,
            modifier = Modifier.fillMaxWidth().testTag("profile_my_reviews")) {
            Row(Modifier.padding(16.dp).heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(androidx.compose.material.icons.Icons.Filled.Star, null,
                    tint = RefreshDesign.Colors.Primary)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("My reviews", style = RefreshDesign.Typography.CardTitle)
                    Text("Reviews you have written", style = RefreshDesign.Typography.Metadata,
                        color = RefreshDesign.Colors.SecondaryText)
                }
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(20.dp),
                    tint = RefreshDesign.Colors.SecondaryText)
            }
        }
        RefreshSection(Modifier.testTag("profile_interests")) {
            Text("Interests", style = RefreshDesign.Typography.SectionTitle)
            if (user.interests.isEmpty()) {
                Text("Open to trying something new", style = RefreshDesign.Typography.Body,
                    color = RefreshDesign.Colors.SecondaryText)
                TextButton(edit, enabled = !busy) { Text("Add interests") }
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Category.entries.filter { it in user.interests }.forEach { category ->
                        Surface(shape = RefreshDesign.Shapes.Field, color = category.artworkBackground()) {
                            Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                PreparedCategoryArtwork(category, Modifier.size(24.dp))
                                Text(category.interestLabel(), style = RefreshDesign.Typography.Metadata)
                            }
                        }
                    }
                }
            }
        }
        RefreshSection(Modifier.testTag("profile_history_section")) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Activity history", Modifier.weight(1f), style = RefreshDesign.Typography.SectionTitle)
                TextButton(moreHistory, modifier = Modifier.testTag("profile_history_more")) { Text("View all") }
            }
            if (history.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    PreparedCategoryArtwork(Category.OUTDOOR, Modifier.size(48.dp))
                    Text("Your past activities will appear here.", Modifier.weight(1f),
                        style = RefreshDesign.Typography.Body, color = RefreshDesign.Colors.SecondaryText)
                }
            } else history.take(3).forEachIndexed { index, event ->
                if (index > 0) HorizontalDivider(color = RefreshDesign.Colors.Border)
                Surface(onClick = { openEvent(event.id) }, color = RefreshDesign.Colors.Surface,
                    modifier = Modifier.fillMaxWidth().testTag("history_${event.id}")) {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        EventCover(event, Modifier.size(64.dp), compact = true)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(event.title, style = RefreshDesign.Typography.CardTitle,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(displayTime(event.startAt), style = RefreshDesign.Typography.Metadata,
                                color = RefreshDesign.Colors.SecondaryText)
                            Text(participationSummary(state, event, now), style = RefreshDesign.Typography.Metadata)
                        }
                        EventRatingBadge(state.eventRatings[event.id], event.id)
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(20.dp),
                            tint = RefreshDesign.Colors.SecondaryText)
                    }
                }
            }
        }
    }
    if (confirmLogout) ConfirmDialog("Log out?", "Your saved profile and activity records will remain available.",
        "Log out", { confirmLogout = false }, logout)
}

@Composable
fun ProfileHistoryScreen(state: AppSnapshot, now: Long, openEvent: (String) -> Unit) {
    val history = personalEvents(state, PersonalEventTab.HISTORY, now)
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize().background(RefreshDesign.Colors.Canvas).testTag("profile_history_list"),
        contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (history.isEmpty()) item { RefreshEmptyState(Category.OUTDOOR, "No past activities yet", "Your past activities will appear here.") }
        items(history.size, key = { history[it].id }) { index -> ProfileActivityRow(history[index], state.eventRatings[history[index].id], participationSummary(state, history[index], now)) { openEvent(history[index].id) } }
    }
}
