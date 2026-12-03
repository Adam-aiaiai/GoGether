package com.gogether.app.feature.event

import com.gogether.app.core.ui.AppUi
import com.gogether.app.core.ui.PageActionButton
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Person
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gogether.app.core.model.*
import com.gogether.app.core.ui.*
import com.gogether.app.feature.registration.ParticipantsCard
import com.gogether.app.feature.registration.registrationConflicts
import com.gogether.app.feature.coordination.AnnouncementSection
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun EventDetailScreen(
    event: Event,
    state: AppSnapshot,
    now: Long,
    busy: Boolean,
    onJoin: () -> Unit,
    onCancel: () -> Unit,
    onManage: () -> Unit,
    onCheckIn: () -> Unit,
    onQuestions: () -> Unit = {},
    onActionAreaHeightChanged: (Int) -> Unit = {},
    onOrganizer: () -> Unit = {},
    onPublicReviews: () -> Unit = {},
) {
    var confirmCancel by rememberSaveable { mutableStateOf(false) }
    var confirmConflict by rememberSaveable(event.id, state.currentUserId) { mutableStateOf(false) }
    val registration = state.registration(event.id)
    val organizer = state.currentUserId == event.organizerId
    val active = registration?.status == RegistrationStatus.CONFIRMED ||
        registration?.status == RegistrationStatus.WAITLISTED
    val confirmed = state.confirmed(event.id).size
    val remaining = (event.capacity - confirmed).coerceAtLeast(0)
    val conflicts = state.registrationConflicts(event, now)
    val canJoin = !organizer && !active && state.currentUserId != null && event.acceptsRegistration(now)
    LaunchedEffect(canJoin) { if (!canJoin) confirmConflict = false }

    Column(Modifier.fillMaxSize().background(RefreshDesign.Colors.Canvas)) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = RefreshDesign.Spacing.PageInset, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)) {
            EventHero(event)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                StatusPill(event.category.label)
                if (event.experienceRequirement == ExperienceRequirement.NONE) {
                    Text("Beginner friendly", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(event.title, style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold)
            }

            DetailSection {
                DetailFact(Icons.Outlined.DateRange, detailDate(event.startAt),
                    "${detailClock(event.startAt)} – ${detailClock(event.endAt)}")
                AppDivider()
                DetailFact(Icons.Outlined.Place, event.location, event.city)
            }
            ParticipantsCard(event, state, containerColor = Color.White)

            DetailSection {
                Text("Before you join", style = RefreshDesign.Typography.SectionTitle)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DetailTile("Experience", event.experienceRequirement.detailLabel(), Modifier.weight(1f))
                    DetailTile("Guidance", if (event.beginnerGuidance) "Available" else "Not provided",
                        Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DetailTile("Equipment", event.requiredItems.takeIf { it.isNotBlank() }
                        ?.let { "Bring: $it" } ?: "Nothing required", Modifier.weight(1f))
                    DetailTile("Group size", "Up to ${event.capacity} people", Modifier.weight(1f))
                }
                if (event.spareEquipment.isNotBlank()) {
                    DetailTile("Available to borrow", "Spare equipment: ${event.spareEquipment}",
                        Modifier.fillMaxWidth())
                }

            }

            DetailSection {
                Text("About this event", style = RefreshDesign.Typography.SectionTitle)
                Text(event.description, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (event.notes.isNotBlank()) {
                    Text(event.notes, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

            }

            DetailSection {
                Text("Hosted by", style = RefreshDesign.Typography.SectionTitle)
                HostRow(state.userName(event.organizerId), state.users.find { it.id == event.organizerId }?.avatarUri.orEmpty(), onOrganizer)
            }

            if (event.statusAt(now) == EventStatus.COMPLETED) {
                DetailSection {
                    EventRatingOverview(event.id)
                    OutlinedPageActionButton(onClick = onPublicReviews,
                        modifier = Modifier.fillMaxWidth().testTag("open_public_reviews")) {
                        Text("View public reviews")
                    }
                }
            }

            if (organizer || active) {
                InfoCard("Meeting point", "${displayTime(event.meetingAt ?: event.startAt)}\n${event.meetingLocation ?: event.location}\n${event.meetingNotes}")
            }
            AnnouncementSection(event, state)
            OutlinedPageActionButton(onClick = onQuestions, modifier = Modifier.fillMaxWidth().testTag("open_questions")) {
                Text("Questions & answers (${state.questions.count { it.eventId == event.id }})")
            }

            DetailSection {
                Text("Registration closes ${displayTime(event.registrationDeadline)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(registrationStatusLabel(registration?.status), modifier = Modifier.testTag("registration_status"),
                    style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                if (registration?.status == RegistrationStatus.CONFIRMED) {
                    Text(state.attendanceStatusLabel(event, now), modifier = Modifier.testTag("attendance_status"),
                        style = MaterialTheme.typography.bodyMedium)
                    if (event.statusAt(now) == EventStatus.COMPLETED && state.activeCheckIn(event.id) == null) {
                        Text(CheckInRequiredReviewMessage, modifier = Modifier.testTag("review_eligibility_notice"),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (registration?.status == RegistrationStatus.WAITLISTED) {
                    Text("Your waitlist position: ${state.waitlist(event.id)
                        .indexOfFirst { it.userId == state.currentUserId } + 1}",
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("waitlist_position"))
                }

                if (registration?.status == RegistrationStatus.CONFIRMED &&
                    event.status != EventStatus.CANCELLED) {
                    PageActionButton(onClick = onCheckIn,
                        modifier = Modifier.fillMaxWidth().testTag("open_checkin")) {
                        Text(if (event.statusAt(now) == EventStatus.COMPLETED) {
                            if (state.activeCheckIn(event.id) != null) "Leave feedback" else "View reviews"
                        } else "Check-in & meeting")
                    }
                }
            }
        }
        Surface(color = Color.White, shadowElevation = 4.dp,
            modifier = Modifier.onSizeChanged { onActionAreaHeightChanged(it.height) }) {
            Box(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                EventActionArea(event, organizer, active, remaining, busy, now, registration?.status, onManage,
                    { confirmCancel = true }, { if (conflicts.isEmpty()) onJoin() else confirmConflict = true })
            }
        }
    }
    if (confirmConflict && canJoin) {
        SquareActionDialog(
            onDismiss = { confirmConflict = false },
            title = "Schedule conflict",
            compact = true,
            actions = {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f)) {
                        OutlinedPageActionButton(onClick = { confirmConflict = false },
                            modifier = Modifier.testTag("dismiss_conflicting_join")) { Text("Go back") }
                    }
                    Box(Modifier.weight(1f)) {
                        PageActionButton(onClick = { confirmConflict = false; onJoin() }, enabled = !busy,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("confirm_conflicting_join")) {
                            Text(if (remaining == 0) "Join waitlist anyway" else "Join anyway")
                        }
                    }
                }
            },
            content = {
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("This event overlaps with your other activities. You can still join if you choose.")
                    conflicts.forEach { other ->
                        val status = when {
                            other.organizerId == state.currentUserId -> "Hosting"
                            state.registration(other.id)?.status == RegistrationStatus.WAITLISTED -> "Waitlisted (place not guaranteed)"
                            else -> "Confirmed"
                        }
                        Text("${other.title}\n${displayTime(other.startAt)} – ${displayTime(other.endAt)}\n$status")
                    }
                    if (remaining == 0) Text("This event is full. Continuing will add you to its waitlist.")
                }
            },
        )
    }

    if (confirmCancel) {
        val waitlisted = registration?.status == RegistrationStatus.WAITLISTED
        SquareActionDialog(
            title = if (waitlisted) "Leave the waitlist?" else "Cancel your registration?",
            onDismiss = { confirmCancel = false },
            modifier = Modifier.testTag("registration_cancel_dialog"),
            compact = true,
            actions = {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f)) {
                        OutlinedPageActionButton(onClick = { confirmCancel = false },
                            modifier = Modifier.testTag("dismiss_registration_cancel")) {
                            Text(if (waitlisted) "Stay on list" else "Keep my place")
                        }
                    }
                    Box(Modifier.weight(1f)) {
                        PageActionButton(onClick = { confirmCancel = false; onCancel() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("confirm_registration_cancel")) {
                            Text(if (waitlisted) "Leave waitlist" else "Yes, cancel")
                        }
                    }
                }
            },
        ) {
            Text(if (waitlisted) "You will lose your current position in the queue."
                else "Your place may go to the first person on the waitlist.")
        }
    }
}

@Composable
private fun EventHero(event: Event) {
    EventCover(event, Modifier.fillMaxWidth().aspectRatio(16f / 10f))
}

@Composable
private fun DetailSection(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RefreshDesign.Shapes.Card, color = Color.White) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

@Composable
private fun DetailFact(icon: ImageVector, title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFFFF0E7)) {
            Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(21.dp), tint = Color(0xFFB44E2D))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = RefreshDesign.Typography.Body,
                fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DetailTile(label: String, value: String, modifier: Modifier) {
    Surface(modifier = modifier, shape = AppUi.CardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun HostRow(name: String, avatarUri: String, openProfile: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClickLabel = "View organizer profile", onClick = openProfile)
        .testTag("open_organizer_profile"), horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        com.gogether.app.feature.profile.ParticipantAvatar(name, avatarUri, Modifier.size(44.dp).testTag("open_organizer_avatar"), onClick = openProfile)
        Column {
            Text(name, fontWeight = FontWeight.SemiBold, modifier = Modifier.testTag("open_organizer_name"))
            Text("View public profile", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EventActionArea(
    event: Event,
    organizer: Boolean,
    active: Boolean,
    remaining: Int,
    busy: Boolean,
    now: Long,
    personalStatus: RegistrationStatus?,
    onManage: () -> Unit,
    onCancel: () -> Unit,
    onJoin: () -> Unit,
) {
    Surface(shape = AppUi.CardShape,
        color = Color.White,
        modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(when {
                    event.statusAt(now) == EventStatus.CANCELLED -> "Event cancelled"
                    event.statusAt(now) == EventStatus.COMPLETED -> "Event ended"
                    organizer -> "Your activity"
                    personalStatus == RegistrationStatus.CONFIRMED -> "You're going"
                    personalStatus == RegistrationStatus.WAITLISTED -> "On the waitlist"
                    !event.acceptsRegistration(now) -> "Registration closed"
                    remaining == 0 -> "Waitlist available"
                    else -> "$remaining spots left"
                },
                    style = RefreshDesign.Typography.CardTitle)
                Text(if (active && event.statusAt(now) == EventStatus.OPEN) "View your status above"
                    else if (event.acceptsRegistration(now)) "Free to join"
                    else event.statusAt(now).name.lowercase().replaceFirstChar(Char::uppercase),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            when {
                organizer -> Button(onClick = onManage,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("manage_event")) { Text("Manage") }
                active && event.status == EventStatus.OPEN && now < event.startAt ->
                    OutlinedButton(onClick = onCancel, enabled = !busy,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("cancel_registration")) {
                        Text("Cancel")
                    }
                !active && event.acceptsRegistration(now) ->
                    Button(onClick = onJoin, enabled = !busy,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("join_event")) {
                        Text(if (remaining == 0) "Join Waitlist" else "Join Event")
                    }
                else -> Text("Registration closed", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

private fun ExperienceRequirement.detailLabel(): String = when (this) {
    ExperienceRequirement.NONE -> "All levels"
    ExperienceRequirement.BASIC -> "Some experience"
    ExperienceRequirement.EXPERIENCED -> "Experienced only"
}

private fun detailDate(epoch: Long): String = Instant.ofEpochMilli(epoch)
    .atZone(ZoneId.systemDefault())
    .format(DateTimeFormatter.ofPattern("EEEE, MMMM d", java.util.Locale.ENGLISH))

private fun detailClock(epoch: Long): String = Instant.ofEpochMilli(epoch)
    .atZone(ZoneId.systemDefault())
    .format(DateTimeFormatter.ofPattern("HH:mm"))
