package com.gogether.app.feature.coordination

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.gogether.app.core.model.*
import com.gogether.app.core.ui.*
import com.gogether.app.feature.checkin.CheckInWindowCard
import com.gogether.app.feature.profile.ParticipantAvatar

@Composable
fun ManagementScreen(event: Event, state: AppSnapshot, now: Long, busy: Boolean,
                     edit: () -> Unit, reuse: () -> Unit, cancel: () -> Unit,
                     announce: (String, () -> Unit) -> Unit,
                     updateMeeting: (MeetingUpdate, () -> Unit) -> Unit, attendance: (() -> Unit)? = null, questions: (() -> Unit)? = null) {
    var confirmation by rememberSaveable { mutableStateOf(false) }
    var announcement by rememberSaveable { mutableStateOf("") }
    if (event.organizerId != state.currentUserId) {
        Page { InfoCard("Organizer access", "Only this event's organizer can manage it.") }
        return
    }
    Page {
        if (!LocalPageHeaderProvided.current) SectionTitle("Manage your plan")
        RefreshEventSummary(event, label = "Hosted by you · ${event.statusAt(now).name.lowercase()}")
        RefreshSection {
            Text("At a glance", style = RefreshDesign.Typography.SectionTitle)
            Text("${state.confirmed(event.id).size} / ${event.capacity} confirmed · ${state.waitlist(event.id).size} waitlisted",
                style = RefreshDesign.Typography.Body)
            Text("${state.confirmed(event.id).count { it.userId != event.organizerId && state.activeCheckIn(event.id, it.userId) != null }} participants checked in",
                style = RefreshDesign.Typography.Metadata, color = RefreshDesign.Colors.SecondaryText)
            attendance?.let { open -> PageActionButton(onClick = open, modifier = Modifier.testTag("manage_attendance")) {
                Text("View check-in and attendance")
            } }
        }
        CheckInWindowCard(event, now)
        MeetingEditor(event, now, busy, updateMeeting)
        RefreshSection {
            Text("Your activity", style = RefreshDesign.Typography.SectionTitle)
            Text("${displayTime(event.startAt)} – ${displayTime(event.endAt)}", style = RefreshDesign.Typography.Body)
            Text("${event.city} · ${event.location}", style = RefreshDesign.Typography.Body)
            if (event.notes.isNotBlank()) Text(event.notes, style = RefreshDesign.Typography.Body,
                color = RefreshDesign.Colors.SecondaryText)
            Text(event.experienceRequirement.label, style = RefreshDesign.Typography.CardTitle)
            Text("Guidance: ${if (event.beginnerGuidance) "Provided" else "Not provided"}\nBring: ${event.requiredItems.ifBlank { "Nothing specific" }}\nSpare equipment: ${event.spareEquipment.ifBlank { "None listed" }}",
                style = RefreshDesign.Typography.Body, color = RefreshDesign.Colors.SecondaryText)
            if (event.status == EventStatus.OPEN && now < event.startAt) {
                OutlinedPageActionButton(onClick = edit, enabled = !busy,
                    modifier = Modifier.testTag("edit_event")) { Text("Edit event") }
            }
            OutlinedPageActionButton(onClick = reuse, enabled = !busy,
                modifier = Modifier.testTag("reuse_event")) { Text("Reuse as a new event") }
        }
        RefreshSection {
            Text("People", style = RefreshDesign.Typography.SectionTitle)
            Text("${state.userName(event.organizerId)} · Organizer", style = RefreshDesign.Typography.CardTitle)
            Text(if (state.activeCheckIn(event.id, event.organizerId) != null) "Arrival confirmed" else "Arrival not yet confirmed",
                style = RefreshDesign.Typography.Metadata, color = RefreshDesign.Colors.SecondaryText)
            HorizontalDivider(color = RefreshDesign.Colors.Border)
            Text("Confirmed participants", style = RefreshDesign.Typography.CardTitle)
            val confirmed = state.confirmed(event.id).filter { it.userId != event.organizerId }
            if (confirmed.isEmpty()) Text("Participants will appear here after joining.", style = RefreshDesign.Typography.Body)
            confirmed.forEach { registration ->
                val user = state.users.find { it.id == registration.userId }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ParticipantAvatar(state.userName(registration.userId), user?.avatarUri.orEmpty(), Modifier.size(36.dp))
                    Column(Modifier.weight(1f)) {
                        Text(state.userName(registration.userId), style = RefreshDesign.Typography.CardTitle)
                        Text(if (state.activeCheckIn(event.id, registration.userId) != null) "Checked in" else "Confirmed",
                            style = RefreshDesign.Typography.Metadata, color = RefreshDesign.Colors.SecondaryText)
                    }
                }
            }
            HorizontalDivider(color = RefreshDesign.Colors.Border)
            Text("Waitlist · first come, first served", style = RefreshDesign.Typography.CardTitle)
            val queue = state.waitlist(event.id)
            if (queue.isEmpty()) Text("Nobody is waiting.", style = RefreshDesign.Typography.Body)
            queue.forEachIndexed { index, registration ->
                Text("${index + 1}. ${state.userName(registration.userId)}", style = RefreshDesign.Typography.Body)
            }
        }
        questions?.let { open -> OutlinedPageActionButton(onClick = open, modifier = Modifier.testTag("manage_questions")) {
            Text("Questions & answers · ${state.questions.count { it.eventId == event.id && it.answer == null }} unanswered")
        } }
        AnnouncementSection(event, state)
        if (event.status == EventStatus.OPEN && now < event.endAt) {
            RefreshSection {
                Text("Keep everyone updated", style = RefreshDesign.Typography.SectionTitle)
                Text("Confirmed participants can check in during the window without a manual switch. Cancelling the event also stops check-in.",
                    style = RefreshDesign.Typography.Body, color = RefreshDesign.Colors.SecondaryText)
                AppCommentField(announcement, { announcement = it }, label = { Text("Organizer announcement") },
                    enabled = !busy, isError = announcement.length > 100,
                    supportingText = { Text("Sent to participant inboxes") }, minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("announcement_input"))
                PageActionButton(onClick = { announce(announcement) { announcement = "" } }, enabled = !busy && announcement.trim().length in 1..100,
                    modifier = Modifier.testTag("post_announcement")) { Text(if (busy) "Publishing…" else "Post announcement") }
            }
            if (now < event.startAt) OutlinedPageActionButton(onClick = { confirmation = true }, enabled = !busy,
                modifier = Modifier.testTag("cancel_event")) { Text("Cancel event", color = MaterialTheme.colorScheme.error) }
        }
    }
    if (confirmation) ConfirmDialog("Cancel this event?", "All active registrations will be cancelled. Everyone receives an in-app Demo notification.",
        "Yes, cancel event", { confirmation = false }, cancel)
}
