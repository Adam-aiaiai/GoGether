package com.gogether.app

import com.gogether.app.core.data.DemoData
import com.gogether.app.core.model.*
import com.gogether.app.feature.profile.*
import org.junit.Assert.*
import org.junit.Test

class OrganizerHistoryTest {
    private val now = 1_800_000_000_000L
    private val event = DemoData.create(now).events.first().copy(organizerId = "host")
    @Test fun historyIncludesOnlyThisOrganizersCompletedEventsInNewestFirstOrder() {
        val old = event.copy(id = "old", startAt = now - 4000, endAt = now - 3000)
        val recent = event.copy(id = "recent", startAt = now - 2000, endAt = now)
        val events = listOf(old, recent, event.copy(id = "future"), old.copy(id = "other", organizerId = "other"),
            old.copy(id = "cancelled", status = EventStatus.CANCELLED))
        assertEquals(listOf("recent", "old"), organizerHistory(AppSnapshot(events = events), "host", now).map { it.id })
    }
    @Test fun overallStarsAreWeightedByValidReviewsNotByActivities() {
        val events = listOf(event.copy(id = "one"), event.copy(id = "many"))
        val result = organizerRatingSummary(events, mapOf("one" to EventRatingSummary(5, 1), "many" to EventRatingSummary(9, 9)))
        assertEquals(EventRatingSummary(14, 10), result)
        assertEquals("1.4", result!!.displayAverage)
    }
    @Test fun missingRatingsAreNotPresentedAsNoReviewsOrPartialTotals() {
        assertNull(organizerRatingSummary(listOf(event), emptyMap()))
        assertEquals(EventRatingSummary(), organizerRatingSummary(emptyList(), emptyMap()))
        assertEquals(EventRatingSummary(), organizerRatingSummary(listOf(event), mapOf(event.id to EventRatingSummary())))
    }
}
