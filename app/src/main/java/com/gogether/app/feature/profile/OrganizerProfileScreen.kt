package com.gogether.app.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.gogether.app.core.model.*
import com.gogether.app.core.ui.*

/** Public identity and hosted events only; no account controls or private participation history. */
@Composable
fun OrganizerProfileScreen(state: AppSnapshot, organizerId: String, now: Long,
    openEvent: (String) -> Unit, openReviews: (String) -> Unit) {
    val user = state.users.find { it.id == organizerId }
    val history = organizerHistory(state, organizerId, now)
    val rating = organizerRatingSummary(history, state.eventRatings)
    LazyColumn(Modifier.fillMaxSize().background(RefreshDesign.Colors.Canvas)
        .testTag("organizer_profile"), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            RefreshSection {
                if (user == null) {
                    Text("Organizer profile unavailable", style = RefreshDesign.Typography.SectionTitle)
                    Text("Their past activities are listed below.", style = RefreshDesign.Typography.Body)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ProfileAvatar(user, size = 64.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(user.displayName, style = RefreshDesign.Typography.SectionTitle,
                                modifier = Modifier.testTag("organizer_name"))
                            Text("Public organizer profile", style = RefreshDesign.Typography.Metadata,
                                color = RefreshDesign.Colors.SecondaryText)
                        }
                    }
                    Text(user.signature.ifBlank { DefaultSignature }, style = RefreshDesign.Typography.Body)
                }
                HorizontalDivider(color = RefreshDesign.Colors.Border)
                Text("${history.size} past ${if (history.size == 1) "activity" else "activities"}",
                    style = RefreshDesign.Typography.CardTitle)
                Text(when {
                    rating == null -> "Overall rating unavailable"
                    rating.reviewCount == 0 -> "No valid public reviews yet"
                    else -> "${rating.displayAverage} / 5 · ${rating.reviewCount} valid ${if (rating.reviewCount == 1) "review" else "reviews"}"
                }, style = RefreshDesign.Typography.Body, modifier = Modifier.testTag("organizer_rating"))
                Text("Based on valid public participant reviews. Private and organizer reviews are excluded from the rating.",
                    style = RefreshDesign.Typography.Metadata, color = RefreshDesign.Colors.SecondaryText)
            }
        }
        item { Text("Past organized activities", style = RefreshDesign.Typography.SectionTitle) }
        if (history.isEmpty()) item {
            RefreshEmptyState(Category.SOCIAL, "No past activities yet",
                "Activities will appear here after they end.")
        }
        items(history, key = { it.id }) { event ->
            RefreshSection(Modifier.testTag("organizer_activity_${event.id}")) {
                ProfileActivityRow(event, state.eventRatings[event.id]) { openEvent(event.id) }
                OutlinedButton(onClick = { openReviews(event.id) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .testTag("organizer_reviews_${event.id}")) { Text("View public reviews") }
            }
        }
    }
}
