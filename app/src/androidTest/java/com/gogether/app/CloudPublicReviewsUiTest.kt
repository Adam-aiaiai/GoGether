package com.gogether.app

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.gogether.app.core.data.*
import com.gogether.app.core.data.cloud.*
import com.gogether.app.core.model.CheckInRequiredReviewMessage
import com.gogether.app.feature.checkin.cloud.CloudFeedbackContent
import com.gogether.app.feature.profile.PublicEventReviewsScreen
import com.gogether.app.ui.theme.GogetherTheme
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class CloudPublicReviewsUiTest {
    @get:Rule val compose = createComposeRule()
    private val now = System.currentTimeMillis()
    private val seed = DemoData.create(now).copy(currentUserId = "alice")
    private val event = seed.events.first().copy(endAt = now - 1000)
    private val calls = mutableListOf<String>()
    private fun review(id: String, visibility: String?) = mapOf("id" to id, "authorName" to "Anonymous participant 4321",
        "rating" to 4, "comment" to "$id content", "createdAt" to now, "own" to false,
        "details" to mapOf("visibility" to visibility, "anonymous" to true))
    private val repo = object : GogetherRepository by FakeGogetherRepository(seed.copy(events = listOf(event))), CloudOperations {
        override val storage: FirebaseStorage get() = error("No uploads are expected")
        override val sync = MutableStateFlow(CloudSyncState())
        override suspend fun refresh() = Unit
        override suspend fun call(action: String, payload: Map<String, Any?>, requestId: String?): Map<String, Any?> {
            calls += action
            check(action == "reviews")
            check(payload["eventId"] == event.id)
            return mapOf("ratingSummary" to mapOf("ratingSum" to 4, "reviewCount" to 1),
                "reviews" to listOf(review("public", "PUBLIC"), review("private", "ORGANIZER_ONLY"),
                    review("unknown", "FUTURE_VALUE"), review("missing", null)))
        }
    }
    @Test fun publicViewKeepsAnonymousPublicReviewAndFiltersAllNonPublicDtos() {
        compose.setContent { GogetherTheme { PublicEventReviewsScreen(repo, event.id) } }
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("public_review_public").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("public content").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Anonymous participant 4321").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("public_review_private").assertDoesNotExist()
        compose.onNodeWithTag("public_review_unknown").assertDoesNotExist()
        compose.onNodeWithTag("public_review_missing").assertDoesNotExist()
        compose.onNodeWithTag("feedback_submit").assertDoesNotExist()
        assertTrue(calls.isNotEmpty() && calls.all { it == "reviews" })
    }
    @Test fun confirmedButAbsentCloudParticipantGetsTheSpecificCheckInReason() {
        compose.setContent { GogetherTheme {
            CloudFeedbackContent(repo, event, "bob", false, true, null, emptyList(), false, {}, {}, "Alice", {},
                registrationConfirmed = true)
        } }
        compose.onNodeWithText(CheckInRequiredReviewMessage).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Only confirmed participants can review this event.").assertDoesNotExist()
        compose.onNodeWithTag("cloud_submit_feedback").assertDoesNotExist()
    }
}
