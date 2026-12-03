package com.gogether.app

import com.gogether.app.core.data.DemoData
import com.gogether.app.core.model.*
import com.gogether.app.feature.profile.participationSummary
import org.junit.Assert.*
import org.junit.Test

class ParticipationDisplayTest {
    private val now = 1_800_000_000_000L
    private val seed = DemoData.create(now).copy(currentUserId = "bob")
    private val event = seed.event("event-1")!!.copy(startAt = now - 2000, endAt = now - 1000)
    private val state = seed.copy(events = listOf(event), checkIns = emptyList(), feedback = emptyList())
    private val registration = state.registration(event.id)!!
    @Test fun endedConfirmedRegistrationAndMissingAttendanceAreSeparate() {
        val text = participationSummary(state, event, now)
        assertTrue(text.lines().contains("Registration confirmed"))
        assertTrue(text.lines().contains("Not checked in"))
        assertEquals("Not checked in", state.attendanceStatusLabel(event, now))
    }
    @Test fun validReceiptChangesAttendanceButNotRegistration() {
        val checked = state.copy(checkIns = listOf(CheckIn("arrival", event.id, "bob", now - 1500,
            CheckInStatus.QR_RECORDED, registration.attendanceKey)))
        assertEquals("Checked in", checked.attendanceStatusLabel(event, now))
        assertTrue(participationSummary(checked, event, now).contains("Registration confirmed"))
    }
    @Test fun receiptFromEarlierRegistrationCannotImplyAttendance() {
        val stale = state.copy(checkIns = listOf(CheckIn("old", event.id, "bob", now - 1500,
            CheckInStatus.QR_RECORDED, "old-cycle")))
        assertEquals("Not checked in", stale.attendanceStatusLabel(event, now))
    }
    @Test fun waitlistedAndWithdrawnPeopleAreNotPresentedAsConfirmedNoShows() {
        for (status in listOf(RegistrationStatus.WAITLISTED, RegistrationStatus.CANCELLED, RegistrationStatus.REJECTED)) {
            val changed = state.copy(registrations = state.registrations.map {
                if (it.id == registration.id) it.copy(status = status) else it
            })
            val text = participationSummary(changed, event, now)
            assertFalse(text.contains("Registration confirmed"))
            assertFalse(text.contains("Not checked in"))
        }
    }
    @Test fun futureAndCancelledActivitiesHaveDistinctAttendanceMessages() {
        assertEquals("Not checked in yet", state.attendanceStatusLabel(event.copy(endAt = now + 1000), now))
        assertEquals("Check-in unavailable: event cancelled", state.attendanceStatusLabel(event.copy(status = EventStatus.CANCELLED), now))
    }
}
