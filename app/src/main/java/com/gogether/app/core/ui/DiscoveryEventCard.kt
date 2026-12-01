package com.gogether.app.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gogether.app.core.model.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun discoveryStatus(event: Event, state: AppSnapshot, now: Long): String {
    val remaining = (event.capacity - state.confirmed(event.id).size).coerceAtLeast(0)
    return when {
        event.statusAt(now) == EventStatus.CANCELLED -> "Event cancelled"
        event.statusAt(now) == EventStatus.COMPLETED -> "Event ended"
        state.currentUserId == event.organizerId -> "Hosting"
        state.registration(event.id)?.status == RegistrationStatus.CONFIRMED -> "You're going"
        state.registration(event.id)?.status == RegistrationStatus.WAITLISTED -> "On the waitlist"
        state.registration(event.id)?.status == RegistrationStatus.REJECTED -> "Registration declined"
        now >= event.startAt -> "In progress"
        !event.acceptsRegistration(now) -> "Registration closed"
        remaining == 0 -> "Waitlist open"
        remaining == 1 -> "1 place left"
        else -> "$remaining places left"
    }
}

private val shortDate = DateTimeFormatter.ofPattern("MMM d · HH:mm", Locale.ENGLISH)

/** Compact discovery presentation. My Events retains its separate full-width EventCard. */
@Composable
fun DiscoveryEventCard(event: Event, state: AppSnapshot, now: Long,
    onClick: () -> Unit, modifier: Modifier = Modifier) {
    val status = discoveryStatus(event, state, now)
    val statusColor = when {
        status == "Waitlist open" || status == "On the waitlist" -> RefreshDesign.Colors.WaitlistText
        status.endsWith("left") || status == "You're going" -> RefreshDesign.Colors.AvailableText
        else -> RefreshDesign.Colors.SecondaryText
    }
    Card(onClick = onClick, modifier = modifier.testTag("event_${event.id}"),
        shape = RefreshDesign.Shapes.Card,
        border = BorderStroke(1.dp, RefreshDesign.Colors.Border),
        colors = CardDefaults.cardColors(containerColor = RefreshDesign.Colors.Surface)) {
        Box {
            EventCover(event, Modifier.fillMaxWidth().aspectRatio(RefreshDesign.CoverAspectRatio), compact = true)
            Surface(Modifier.align(Alignment.TopStart).padding(8.dp),
                color = Color.White.copy(alpha = .96f), shape = RefreshDesign.Shapes.Chip) {
                Text(event.category.label, Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = RefreshDesign.Typography.PhotoBadge, color = RefreshDesign.Colors.Text,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Column(Modifier.padding(horizontal = RefreshDesign.Spacing.CardInset)
            .padding(top = RefreshDesign.Spacing.ImageToTitle, bottom = RefreshDesign.Spacing.CardInset)) {
            Text(event.title, style = RefreshDesign.Typography.CardTitle, color = RefreshDesign.Colors.Text,
                minLines = RefreshDesign.CardTitleLines, maxLines = RefreshDesign.CardTitleLines,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("discovery_title_${event.id}"))
            Spacer(Modifier.height(RefreshDesign.Spacing.TitleToMetadata))
            DiscoveryMetadata(Icons.Outlined.DateRange,
                Instant.ofEpochMilli(event.startAt).atZone(ZoneId.systemDefault()).format(shortDate))
            Spacer(Modifier.height(RefreshDesign.Spacing.MetadataGap))
            DiscoveryMetadata(Icons.Outlined.Place, event.location)
            Spacer(Modifier.height(RefreshDesign.Spacing.MetadataToStatus))
            Text(status, style = RefreshDesign.Typography.Status, color = statusColor,
                maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("discovery_status_${event.id}"))
        }
    }
}

@Composable
private fun DiscoveryMetadata(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(icon, null, Modifier.size(14.dp), tint = Color(0xFF8C746A))
        Text(text, modifier = Modifier.weight(1f), style = RefreshDesign.Typography.Metadata,
            color = RefreshDesign.Colors.SecondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
