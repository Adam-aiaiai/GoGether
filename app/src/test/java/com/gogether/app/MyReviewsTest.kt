package com.gogether.app

import com.gogether.app.core.data.*
import com.gogether.app.core.data.cloud.*
import com.gogether.app.core.model.*
import com.gogether.app.feature.checkin.prototype.*
import com.gogether.app.feature.profile.loadMyReviews
import com.gogether.app.feature.social.LocalSocialStore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class MyReviewsTest {
    private val now = System.currentTimeMillis()
    private val seed = DemoData.create(now).copy(currentUserId = "bob")
    private val first = seed.events.first().copy(id = "first", startAt = now - 3000, endAt = now - 2000)
    private val second = first.copy(id = "second", status = EventStatus.CANCELLED)
    private fun summary(event: Event, user: String = "bob") = Feedback("index-${event.id}-$user", event.id, user, 4, "", now)
    private fun snapshot() = seed.copy(events = listOf(first, second), registrations = emptyList(),
        checkIns = emptyList(), feedback = listOf(summary(first), summary(second), summary(first, "carol")))
    private fun own(event: Event, time: Long, user: String = "bob", anonymous: Boolean = false,
        visibility: String = "PUBLIC") = mapOf<String, Any?>("id" to "${event.id}-$user", "publicId" to "public-${event.id}",
        "eventId" to event.id, "userId" to user, "authorName" to if (anonymous) "Anonymous participant 01" else "Bob",
        "rating" to 4, "comment" to "${event.id} comment", "createdAt" to time,
        "details" to mapOf("anonymous" to anonymous, "visibility" to visibility))
    private class Cloud(initial: AppSnapshot) : GogetherRepository by FakeGogetherRepository(initial), CloudOperations {
        override val state = MutableStateFlow(initial)
        override val storage: FirebaseStorage get() = error("No storage needed")
        override val sync = MutableStateFlow(CloudSyncState())
        override suspend fun refresh() = Unit
        val calls = mutableListOf<String>()
        var read: suspend (String) -> Map<String, Any?> = { error("Unexpected request") }
        override suspend fun call(action: String, payload: Map<String, Any?>, requestId: String?): Map<String, Any?> {
            check(action == "eventInfo")
            check(payload.keys == setOf("eventId"))
            val id = payload["eventId"] as String
            calls += id
            return read(id)
        }
    }
    @Test fun cloudUsesOnlyOwnIndexAndKeepsPrivateAnonymousAndCancelledEventReviews() = runBlocking {
        val repo = Cloud(snapshot())
        repo.read = { id -> mapOf("ownFeedback" to if (id == first.id) own(first, 1)
            else own(second, 2, anonymous = true, visibility = "ORGANIZER_ONLY")) }
        val result = loadMyReviews(repo, repo.state.value, null)
        assertEquals(0, result.failedCount)
        assertEquals(listOf(second.id, first.id), result.reviews.map { it.event.id })
        assertEquals(setOf(first.id, second.id), repo.calls.toSet())
        assertEquals(2, repo.calls.size)
        assertTrue(result.reviews.all { it.review.own })
        assertEquals(FeedbackVisibility.ORGANIZER_ONLY, result.reviews.first().review.details.visibility)
        assertEquals("Anonymous participant 01", result.reviews.first().review.authorName)
    }
    @Test fun unexpectedOwnerOrEventIsNeverDisplayed() = runBlocking {
        val repo = Cloud(snapshot())
        repo.read = { id -> mapOf("ownFeedback" to if (id == first.id) own(first, 1, user = "carol") else own(first, 2)) }
        val result = loadMyReviews(repo, repo.state.value, null)
        assertTrue(result.reviews.isEmpty())
        assertEquals(2, result.failedCount)
    }
    @Test fun partialFailureKeepsOtherReviewsAndCanBeRetried() = runBlocking {
        val repo = Cloud(snapshot())
        var unavailable = true
        repo.read = { id ->
            if (id == second.id && unavailable) error("Offline")
            mapOf("ownFeedback" to own(if (id == first.id) first else second, 1))
        }
        val partial = loadMyReviews(repo, repo.state.value, null)
        assertEquals(listOf(first.id), partial.reviews.map { it.event.id })
        assertEquals(1, partial.failedCount)
        unavailable = false
        val retried = loadMyReviews(repo, repo.state.value, null)
        assertEquals(2, retried.reviews.size)
        assertEquals(0, retried.failedCount)
    }
    @Test fun deletedCloudReviewDoesNotReappearFromAnOlderSnapshot() = runBlocking {
        val repo = Cloud(snapshot())
        repo.read = { mapOf("ownFeedback" to null) }
        val result = loadMyReviews(repo, repo.state.value, null)
        assertTrue(result.reviews.isEmpty())
        assertEquals(0, result.failedCount)
    }
    @Test fun accountSwitchDuringRequestDiscardsPreviousPrivateContent() = runBlocking {
        val repo = Cloud(snapshot())
        repo.read = {
            repo.state.value = repo.state.value.copy(currentUserId = "carol")
            mapOf("ownFeedback" to own(first, 1, visibility = "ORGANIZER_ONLY"))
        }
        try { loadMyReviews(repo, snapshot(), null); fail("Expected cancellation") }
        catch (_: CancellationException) { }
    }
    @Test fun localIncludesOwnStoredAndLegacyReviewsButExcludesOthersAndDeletedContent() = runBlocking {
        val initial = snapshot().copy(feedback = listOf(summary(second).copy(comment = "Older own review"),
            summary(first, "carol").copy(comment = "Someone else's review")))
        val repo = FakeGogetherRepository(initial)
        val memory = MemoryPrototypeStore()
        val info = mutableMapOf<String, CheckInActivityInfo>()
        val deleted = mutableSetOf<String>()
        val store = object : PrototypeStore by memory {
            override fun rememberActivityInfo(value: CheckInActivityInfo) { info[value.session.id] = value }
            override fun activityInfo(id: String) = info[id]
            override fun isDeleted(id: String) = id in deleted
            override fun feedback(sessionId: String, userId: String) = memory.feedback(sessionId, userId)?.takeUnless { isDeleted(it.contentId) }
            override fun feedbackForSession(sessionId: String) = memory.feedbackForSession(sessionId).filterNot { isDeleted(it.contentId) }
        }
        val bridge = RegistrationAttendanceBridge({ repo.state.value }, store)
        val session = bridge.prepareFeedback("bob", first.id)
        store.saveFeedback(PrototypeFeedback(session.id, "bob", 5, "Private own review", now,
            FeedbackDetails(anonymous = true, visibility = FeedbackVisibility.ORGANIZER_ONLY),
            publicId = "private-own", anonymousName = "Anonymous participant 01"))
        val result = loadMyReviews(repo, repo.state.value, store)
        assertEquals(setOf("Private own review", "Older own review"), result.reviews.map { it.review.comment }.toSet())
        assertEquals(0, result.failedCount)
        deleted += "private-own"
        deleted += LocalSocialStore.legacyReviewId(summary(second).id)
        assertTrue(loadMyReviews(repo, repo.state.value, store).reviews.isEmpty())
    }
}
