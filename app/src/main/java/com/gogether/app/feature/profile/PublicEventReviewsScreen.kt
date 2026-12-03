package com.gogether.app.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gogether.app.core.data.GogetherRepository
import com.gogether.app.core.data.cloud.CloudDto
import com.gogether.app.core.data.cloud.CloudOperations
import com.gogether.app.core.model.*
import com.gogether.app.core.ui.*
import com.gogether.app.feature.checkin.cloud.*
import com.gogether.app.feature.checkin.prototype.*
import com.gogether.app.feature.social.ObserveSocialChanges
import com.gogether.app.feature.social.SocialContentActions
import kotlinx.coroutines.CancellationException

/** Reuses access-filtered review DTOs; even the author/host sees only public content here. */
@Composable
fun PublicEventReviewsScreen(repository: GogetherRepository, eventId: String) {
    val source by repository.state.collectAsStateWithLifecycle()
    val event = source.event(eventId)
    val actor = source.currentUserId
    if (event == null || actor == null) {
        Page { Text("This event or account is no longer available.") }
        return
    }
    key(repository, actor, eventId) { PublicReviewsContent(repository, source, event, actor) }
}

@Composable
private fun PublicReviewsContent(repository: GogetherRepository, source: AppSnapshot, event: Event, actor: String) {
    val context = LocalContext.current.applicationContext
    val cloud = repository as? CloudOperations
    val bridge = remember(repository) {
        if (cloud == null) RegistrationAttendanceBridge({ repository.state.value }, PreferencesPrototypeStore(context)) else null
    }
    var revision by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var remote by remember { mutableStateOf<List<Map<*, *>>>(emptyList()) }
    var local by remember { mutableStateOf<List<VisibleFeedback>>(emptyList()) }
    var serverRating by remember { mutableStateOf<EventRatingSummary?>(null) }
    val localRating = LocalEventRatings.current[event.id]
    ObserveSocialChanges { revision++ }
    LaunchedEffect(source, revision) {
        loading = true; error = ""; remote = emptyList(); local = emptyList(); serverRating = null
        try {
            if (cloud != null) {
                val response = cloud.call("reviews", mapOf("eventId" to event.id))
                // The server normalizes visibility. Fail closed for missing/unknown values.
                remote = response.rows("reviews").filter { it.map("details")?.string("visibility") == "PUBLIC" }
                serverRating = response["ratingSummary"]?.let { CloudDto.ratingSummary(CloudDto.objectValue(it)) }
            } else {
                val localBridge = requireNotNull(bridge)
                val session = localBridge.prepareFeedback(actor, event.id)
                local = localBridge.backend.reviews(actor, session).filter { it.details.visibility == FeedbackVisibility.PUBLIC }
            }
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (failure: Exception) { error = failure.message ?: "Could not load public reviews. Try again." }
        finally { loading = false }
    }
    LazyColumn(Modifier.fillMaxSize().background(RefreshDesign.Colors.Canvas).testTag("public_event_reviews"),
        contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            RefreshSection {
                Text(event.title, style = RefreshDesign.Typography.SectionTitle)
                EventRatingOverview(event.id, if (cloud != null) serverRating else localRating)
                Text("Only public reviews are shown. The rating counts valid participant reviews.",
                    style = RefreshDesign.Typography.Metadata, color = RefreshDesign.Colors.SecondaryText)
                TextButton(onClick = { revision++ }, enabled = !loading,
                    modifier = Modifier.testTag("refresh_public_reviews")) { Text("Refresh") }
            }
        }
        if (loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        else if (error.isNotEmpty()) item {
            Text(error, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { revision++ }) { Text("Retry") }
        } else if (remote.isEmpty() && local.isEmpty()) item {
            Text("No public reviews to show yet", style = RefreshDesign.Typography.Body)
        }
        items(remote, key = { it.string("id") }) { review ->
            RefreshSection {
                CloudReviewCard(requireNotNull(cloud), review, review["own"] == true,
                    Modifier.testTag("public_review_${review.string("id")}"), changed = { revision++ })
            }
        }
        items(local, key = { it.id }) { review ->
            RefreshSection {
                SavedReviewItem(review.authorName, review.own, review.rating, review.comment, review.createdAt,
                    review.details, Modifier.testTag("public_review_${review.id}"), avatarUri = review.avatarUri,
                    anonymousName = review.authorName, organizer = review.organizer) {
                    FeedbackPhotoStrip(review.details.photos, actor, requireNotNull(bridge).key(event), showHeader = false)
                }
                if (review.id.isNotBlank()) SocialContentActions(review.id) { revision++ }
            }
        }
    }
}
