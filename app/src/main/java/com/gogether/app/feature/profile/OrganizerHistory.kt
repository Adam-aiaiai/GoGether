package com.gogether.app.feature.profile

import com.gogether.app.core.model.*

fun organizerHistory(state: AppSnapshot, organizerId: String, now: Long): List<Event> =
    state.events.filter { it.organizerId == organizerId && it.statusAt(now) == EventStatus.COMPLETED }
        .sortedWith(compareByDescending<Event> { it.startAt }.thenBy { it.id })

/** Weight by valid review count, never by the number of events. Missing totals remain unknown. */
fun organizerRatingSummary(history: List<Event>, ratings: Map<String, EventRatingSummary>): EventRatingSummary? {
    if (history.any { it.id !in ratings }) return null
    return EventRatingSummary(history.sumOf { ratings.getValue(it.id).ratingSum },
        history.sumOf { ratings.getValue(it.id).reviewCount })
}
