package com.gogether.app.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gogether.app.core.data.GogetherRepository
import com.gogether.app.core.data.cloud.CloudOperations
import com.gogether.app.core.model.AppSnapshot
import com.gogether.app.core.model.Category
import com.gogether.app.core.ui.*
import com.gogether.app.feature.checkin.cloud.CloudReviewCard
import com.gogether.app.feature.checkin.prototype.*
import com.gogether.app.feature.social.ObserveSocialChanges
import com.gogether.app.feature.social.SocialContentActions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun MyReviewsScreen(repository: GogetherRepository, openEvent: (String) -> Unit) {
    val source by repository.state.collectAsStateWithLifecycle()
    val actor = source.currentUserId
    if (actor == null) {
        Page { Text("Sign in to view your reviews.") }
        return
    }
    key(repository, actor) { MyReviewsContent(repository, source, actor, openEvent) }
}

@Composable
private fun MyReviewsContent(repository: GogetherRepository, source: AppSnapshot,
    actor: String, openEvent: (String) -> Unit) {
    val context = LocalContext.current.applicationContext
    val cloud = repository as? CloudOperations
    val store = remember(repository) { if (cloud == null) PreferencesPrototypeStore(context) else null }
    val scope = rememberCoroutineScope()
    var revision by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var result by remember { mutableStateOf(MyReviewsResult(emptyList(), 0)) }
    ObserveSocialChanges { revision++ }
    LaunchedEffect(source.feedback, source.events, source.users, revision) {
        loading = true
        error = ""
        result = MyReviewsResult(emptyList(), 0)
        try { result = loadMyReviews(repository, source, store) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { error = "Could not load your reviews. Try refreshing." }
        finally { loading = false }
    }
    LazyColumn(Modifier.fillMaxSize().background(RefreshDesign.Colors.Canvas).testTag("my_reviews_page"),
        contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            RefreshSection {
                Text("Reviews you have written", style = RefreshDesign.Typography.SectionTitle)
                Text("Your public, anonymous and organizer-only reviews, newest first.",
                    style = RefreshDesign.Typography.Body, color = RefreshDesign.Colors.SecondaryText)
                if (loading || refreshing) LinearProgressIndicator(Modifier.fillMaxWidth())
                else Text("${result.reviews.size} ${if (result.reviews.size == 1) "review" else "reviews"}",
                    style = RefreshDesign.Typography.Metadata, modifier = Modifier.testTag("my_reviews_count"))
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                if (result.failedCount > 0) Text("Some reviews couldn't be loaded. Try refreshing.",
                    color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("my_reviews_error"))
                TextButton(onClick = {
                    scope.launch {
                        refreshing = true
                        try { cloud?.refresh(); revision++ }
                        catch (cancelled: CancellationException) { throw cancelled }
                        catch (_: Exception) { error = "Could not refresh your reviews. Try again." }
                        finally { refreshing = false }
                    }
                }, enabled = !loading && !refreshing, modifier = Modifier.testTag("refresh_my_reviews")) { Text("Refresh") }
            }
        }
        if (!loading && !refreshing && error.isBlank() && result.failedCount == 0 && result.reviews.isEmpty()) item {
            RefreshEmptyState(Category.SOCIAL, "No reviews yet",
                "Reviews you submit after attending an activity will appear here.")
        }
        items(result.reviews, key = { it.event.id }) { item ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("my_review_${item.event.id}")) {
                Surface(onClick = { openEvent(item.event.id) }, shape = RefreshDesign.Shapes.Card,
                    color = RefreshDesign.Colors.Surface,
                    modifier = Modifier.fillMaxWidth().testTag("my_review_event_${item.event.id}")) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        EventCover(item.event, Modifier.size(52.dp), compact = true)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(item.event.title, style = RefreshDesign.Typography.CardTitle)
                            Text("View activity", style = RefreshDesign.Typography.Metadata,
                                color = RefreshDesign.Colors.Primary)
                        }
                    }
                }
                if (item.cloudValue != null) {
                    CloudReviewCard(requireNotNull(cloud), item.cloudValue, true, changed = { revision++ })
                } else {
                    val review = item.review
                    SavedReviewItem(review.authorName, true, review.rating, review.comment, review.createdAt,
                        review.details, avatarUri = review.avatarUri, anonymousName = review.authorName,
                        organizer = review.organizer) {
                        FeedbackPhotoStrip(review.details.photos, actor, requireNotNull(item.localSessionId), showHeader = false)
                    }
                    if (review.id.isNotBlank()) SocialContentActions(review.id) { revision++ }
                }
            }
        }
    }
}
