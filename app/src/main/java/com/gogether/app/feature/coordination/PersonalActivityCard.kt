package com.gogether.app.feature.coordination

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gogether.app.core.model.*
import com.gogether.app.core.ui.*
import com.gogether.app.feature.profile.participationSummary

/** Single-column plans emphasize personal status, with a compact photo and one detail entry. */
@Composable
internal fun PersonalActivityCard(event: Event, state: AppSnapshot, now: Long,
    showRating: Boolean, open: () -> Unit) {
    val waitlisted = state.registration(event.id)?.status == RegistrationStatus.WAITLISTED
    val ended = event.statusAt(now) != EventStatus.OPEN
    Card(onClick = open, modifier = Modifier.fillMaxWidth().testTag("event_${event.id}"),
        shape = RefreshDesign.Shapes.Card, border = BorderStroke(1.dp, RefreshDesign.Colors.Border),
        colors = CardDefaults.cardColors(containerColor = RefreshDesign.Colors.Surface)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                EventCover(event, Modifier.size(88.dp), compact = true)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(event.category.label, style = RefreshDesign.Typography.PhotoBadge,
                        color = RefreshDesign.Colors.SecondaryText)
                    Text(event.title, style = RefreshDesign.Typography.CardTitle,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.DateRange, null, Modifier.size(14.dp), tint = RefreshDesign.Colors.SecondaryText)
                        Text(displayTime(event.startAt), style = RefreshDesign.Typography.Metadata,
                            color = RefreshDesign.Colors.SecondaryText)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Place, null, Modifier.size(14.dp), tint = RefreshDesign.Colors.SecondaryText)
                        Text(event.location, style = RefreshDesign.Typography.Metadata,
                            color = RefreshDesign.Colors.SecondaryText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            HorizontalDivider(color = RefreshDesign.Colors.Border)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(participationSummary(state, event, now), modifier = Modifier.weight(1f)
                    .testTag("participation_${event.id}").semantics(mergeDescendants = true) {}, style = RefreshDesign.Typography.Status,
                    color = when { ended -> RefreshDesign.Colors.SecondaryText
                        waitlisted -> RefreshDesign.Colors.WaitlistText
                        else -> RefreshDesign.Colors.AvailableText })
                if (showRating) EventRatingBadge(state.eventRatings[event.id], event.id)
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(20.dp),
                    tint = RefreshDesign.Colors.SecondaryText)
            }
            Text(if (waitlisted) "View waitlist details" else "View activity details",
                style = RefreshDesign.Typography.Metadata, color = RefreshDesign.Colors.WaitlistText)
        }
    }
}
