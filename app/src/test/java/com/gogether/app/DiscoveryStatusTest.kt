package com.gogether.app

import com.gogether.app.core.data.DemoData
import com.gogether.app.core.model.*
import com.gogether.app.core.ui.discoveryStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class DiscoveryStatusTest {
    private val now = 1_800_000_000_000L
    private val state = DemoData.create(now).copy(currentUserId = "finn")
    private val event = state.events.first()

    @Test fun fullEventOnlyAdvertisesWaitlistWhileRegistrationIsOpen() {
        val full = event.copy(capacity = state.confirmed(event.id).size)
        assertEquals("Waitlist open", discoveryStatus(full, state, now))
        assertEquals("Registration closed", discoveryStatus(full.copy(registrationDeadline = now), state, now))
        assertEquals("Event ended", discoveryStatus(full, state, full.endAt))
    }

    @Test fun activeRegistrationTakesPriorityOverRemainingCapacity() {
        val personal = Registration("preview-registration", event.id, "finn", RegistrationStatus.WAITLISTED,
            now, now, 100)
        val joined = state.copy(registrations = state.registrations + personal)
        assertEquals("On the waitlist", discoveryStatus(event, joined, now))
        val confirmed = joined.copy(registrations = state.registrations + personal.copy(status = RegistrationStatus.CONFIRMED))
        assertEquals("You're going", discoveryStatus(event, confirmed, now))
        assertEquals("Event cancelled", discoveryStatus(event.copy(status = EventStatus.CANCELLED), confirmed, now))
    }

    @Test fun hostAndDeclinedRegistrationAreNotAdvertisedAsAvailablePlaces() {
        assertEquals("Hosting", discoveryStatus(event, state.copy(currentUserId = event.organizerId), now))
        val declined = Registration("declined", event.id, "finn", RegistrationStatus.REJECTED, now, now, 100)
        assertEquals("Registration declined", discoveryStatus(event,
            state.copy(registrations = state.registrations + declined), now))
    }
}
