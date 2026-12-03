package com.gogether.app.core.model

const val CheckInRequiredReviewMessage =
    "You did not check in. A valid check-in is required to review this event."

fun registrationStatusLabel(status: RegistrationStatus?): String = when (status) {
    RegistrationStatus.CONFIRMED -> "Registration confirmed"
    RegistrationStatus.WAITLISTED -> "Waitlisted"
    RegistrationStatus.CANCELLED -> "Registration cancelled"
    RegistrationStatus.REJECTED -> "Registration declined"
    null -> "Not registered"
}

/** Attendance belongs to the current registration cycle, independently of a reserved place. */
fun AppSnapshot.attendanceStatusLabel(event: Event, now: Long): String = when {
    event.status == EventStatus.CANCELLED -> "Check-in unavailable: event cancelled"
    activeCheckIn(event.id) != null -> "Checked in"
    registration(event.id)?.status != RegistrationStatus.CONFIRMED -> "No confirmed registration"
    event.statusAt(now) == EventStatus.COMPLETED -> "Not checked in"
    else -> "Not checked in yet"
}
