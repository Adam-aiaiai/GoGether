package com.gogether.app.feature.profile

import com.gogether.app.core.data.GogetherRepository
import com.gogether.app.core.data.cloud.CloudOperations
import com.gogether.app.core.model.AppSnapshot
import com.gogether.app.core.model.Event
import com.gogether.app.feature.checkin.cloud.*
import com.gogether.app.feature.checkin.prototype.*
import kotlinx.coroutines.CancellationException

internal data class MyReview(val event: Event, val review: VisibleFeedback,
    val cloudValue: Map<*, *>? = null, val localSessionId: String? = null)
internal data class MyReviewsResult(val reviews: List<MyReview>, val failedCount: Int)

/** The snapshot indexes submitted reviews; full private content stays behind its existing owner checks. */
internal suspend fun loadMyReviews(repository: GogetherRepository, source: AppSnapshot,
    store: PrototypeStore?): MyReviewsResult {
    val actor = requireNotNull(source.currentUserId)
    fun checkAccount() {
        if (repository.state.value.currentUserId != actor) throw CancellationException("Account changed")
    }
    checkAccount()
    val cloud = repository as? CloudOperations
    val bridge = if (cloud == null) RegistrationAttendanceBridge({ repository.state.value }, requireNotNull(store)) else null
    val index = bridge?.withAttendance(source) ?: source
    val eventIds = index.feedback.filter { it.userId == actor }.sortedByDescending { it.createdAt }
        .map { it.eventId }.distinct()
    val result = mutableListOf<MyReview>()
    var failed = 0
    for (eventId in eventIds) {
        checkAccount()
        try {
            val event = requireNotNull(source.event(eventId)) { "Event unavailable" }
            if (cloud != null) {
                // eventInfo returns only the signed-in account's own review, including private reviews.
                val response = cloud.call("eventInfo", mapOf("eventId" to eventId))
                checkAccount()
                val own = response.map("ownFeedback") ?: continue // Deleted since the snapshot.
                require(own.string("userId") == actor && own.string("eventId") == eventId) { "Unexpected review owner" }
                val detail = details(own.map("details"))
                val organizer = actor == event.organizerId && !detail.anonymous
                val value = own + mapOf("own" to true, "organizer" to organizer)
                val review = VisibleFeedback(own.string("authorName"), detail.anonymous, true,
                    own.number("rating").toInt(), own.string("comment"), own.number("createdAt"), detail,
                    own.string("avatarUri"), own.string("publicId").ifBlank { own.string("id") }, organizer)
                result += MyReview(event, review, cloudValue = value)
            } else {
                val local = requireNotNull(bridge)
                val session = local.prepareFeedback(actor, eventId)
                local.backend.reviews(actor, session).firstOrNull { it.own }?.let {
                    result += MyReview(event, it, localSessionId = session.id)
                }
            }
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { failed++ }
    }
    checkAccount()
    return MyReviewsResult(result.sortedByDescending { it.review.createdAt }, failed)
}
