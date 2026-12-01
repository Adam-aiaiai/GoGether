package com.gogether.app.feature.event

import com.gogether.app.core.ui.AppOutlinedTextField
import com.gogether.app.core.ui.AppCommentField
import com.gogether.app.core.ui.AppUi
import com.gogether.app.core.ui.AppFilterChip
import com.gogether.app.core.ui.PageActionButton
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.gogether.app.core.model.*
import com.gogether.app.core.ui.*
import com.gogether.app.feature.registration.RegistrationEngine
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CreateEventScreen(
    busy: Boolean,
    retainedDraft: CreateEventFormState?,
    onRetainDraft: (CreateEventFormState) -> Unit,
    onCreate: (EventDraft) -> Unit,
) {
    EventFormScreen(null, FormMode.CREATE, busy, onCreate, retainedDraft, onRetainDraft)
}

@Composable
fun EditEventScreen(event: Event, busy: Boolean, onUpdate: (EventDraft) -> Unit) {
    EventFormScreen(event, FormMode.EDIT, busy, onUpdate)
}

@Composable
fun ReuseEventScreen(event: Event, busy: Boolean, onCreate: (EventDraft) -> Unit) {
    val draft = remember(event.id) { event.reuseDraft() }
    val template = remember(event.id) {
        event.copy(id = "reuse-${event.id}", startAt = draft.startAt, endAt = draft.endAt,
            registrationDeadline = draft.registrationDeadline, status = EventStatus.OPEN, demoCheckInOpen = false, meetingAt = null)
    }
    EventFormScreen(template, FormMode.REUSE, busy, onCreate)
}

private enum class FormMode { CREATE, EDIT, REUSE }

@Composable
private fun EventFormScreen(
    initial: Event?,
    mode: FormMode,
    busy: Boolean,
    onSubmit: (EventDraft) -> Unit,
    retainedDraft: CreateEventFormState? = null,
    onRetainDraft: (CreateEventFormState) -> Unit = {},
) {
    val zone = remember { ZoneId.systemDefault() }
    val tomorrow = remember { LocalDate.now().plusDays(1) }
    val defaultStart = remember { tomorrow.atTime(18, 0).atZone(zone).toInstant().toEpochMilli() }
    val editing = mode == FormMode.EDIT
    val prefix = mode.name.lowercase()
    val retained = retainedDraft.takeIf { mode == FormMode.CREATE }
    var title by rememberSaveable(initial?.id) { mutableStateOf(retained?.title ?: initial?.title.orEmpty()) }
    var category by rememberSaveable(initial?.id) { mutableStateOf(retained?.category ?: initial?.category?.name ?: Category.SPORTS.name) }
    var description by rememberSaveable(initial?.id) { mutableStateOf(retained?.description ?: initial?.description.orEmpty()) }
    var startDate by rememberSaveable(initial?.id) { mutableStateOf(retained?.startDate ?: formatDate(initial?.startAt ?: defaultStart, zone)) }
    var startTime by rememberSaveable(initial?.id) { mutableStateOf(retained?.startTime ?: formatClock(initial?.startAt ?: defaultStart, zone)) }
    var endDate by rememberSaveable(initial?.id) { mutableStateOf(retained?.endDate ?: formatDate(initial?.endAt ?: defaultStart + RegistrationEngine.TWO_HOURS, zone)) }
    var endTime by rememberSaveable(initial?.id) { mutableStateOf(retained?.endTime ?: formatClock(initial?.endAt ?: defaultStart + RegistrationEngine.TWO_HOURS, zone)) }
    var location by rememberSaveable(initial?.id) { mutableStateOf(retained?.location ?: initial?.location.orEmpty()) }
    var city by rememberSaveable(initial?.id) { mutableStateOf(retained?.city ?: initial?.city ?: "Suzhou") }
    var capacity by rememberSaveable(initial?.id) { mutableStateOf(retained?.capacity ?: initial?.capacity?.toString() ?: "4") }
    var deadlineDate by rememberSaveable(initial?.id) {
        mutableStateOf(retained?.deadlineDate ?: formatDate(initial?.registrationDeadline ?: defaultStart - 60 * 60 * 1000L, zone))
    }
    var deadlineTime by rememberSaveable(initial?.id) {
        mutableStateOf(retained?.deadlineTime ?: formatClock(initial?.registrationDeadline ?: defaultStart - 60 * 60 * 1000L, zone))
    }
    var notes by rememberSaveable(initial?.id) { mutableStateOf(retained?.notes ?: initial?.notes.orEmpty()) }
    var experience by rememberSaveable(initial?.id) {
        mutableStateOf(retained?.experience ?: initial?.experienceRequirement?.name ?: ExperienceRequirement.NONE.name)
    }
    var beginnerGuidance by rememberSaveable(initial?.id) { mutableStateOf(retained?.beginnerGuidance ?: initial?.beginnerGuidance ?: false) }
    var requiredItems by rememberSaveable(initial?.id) { mutableStateOf(retained?.requiredItems ?: initial?.requiredItems.orEmpty()) }
    var spareEquipment by rememberSaveable(initial?.id) { mutableStateOf(retained?.spareEquipment ?: initial?.spareEquipment.orEmpty()) }
    var imageUri by rememberSaveable(initial?.id) { mutableStateOf(retained?.imageUri ?: initial?.imageUri.orEmpty()) }
    var coverPreview by remember(initial?.id) { mutableStateOf(false) }
    var error by rememberSaveable(initial?.id) { mutableStateOf<String?>(null) }
    var meetingDate by rememberSaveable(initial?.id) { mutableStateOf(initial?.meetingAt?.let { formatDate(it, zone) }.orEmpty()) }
    var meetingTime by rememberSaveable(initial?.id) { mutableStateOf(initial?.meetingAt?.let { formatClock(it, zone) }.orEmpty()) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) imageUri = uri.toString()
    }
    val currentCreateDraft = CreateEventFormState(
        title, category, description, startDate, startTime, endDate, endTime, location, city,
        capacity, deadlineDate, deadlineTime, notes, experience, beginnerGuidance,
        requiredItems, spareEquipment, imageUri,
    )
    LaunchedEffect(mode, currentCreateDraft) {
        if (mode == FormMode.CREATE) onRetainDraft(currentCreateDraft)
    }

    RefreshPage(Modifier.testTag("${prefix}_form")) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!LocalPageHeaderProvided.current) Text(when (mode) {
                FormMode.CREATE -> "Create an event"
                FormMode.EDIT -> "Edit your event"
                FormMode.REUSE -> "Reuse this event"
            }, style = RefreshDesign.Typography.PageTitle,
                fontWeight = FontWeight.Bold)
            Text(when (mode) {
                FormMode.CREATE -> "Bring people together, one plan at a time."
                FormMode.EDIT -> "Keep participants clear on what changed."
                FormMode.REUSE -> "Adjust the copied time and place before publishing."
            }, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        EventCoverSection(imageUri, title, busy, prefix,
            choose = { imagePicker.launch("image/*") }, preview = { coverPreview = true }, remove = { imageUri = "" })
        if (coverPreview && imageUri.isNotBlank()) AppPhotoPreviewDialog(
            onDismiss = { coverPreview = false }, modifier = Modifier.testTag("event_cover_preview"),
        ) { imageModifier ->
            EventImage(imageUri, title.ifBlank { "Event cover" }, imageModifier,
                shape = RectangleShape, contentScale = androidx.compose.ui.layout.ContentScale.Fit)
        }

        EventFormSection("01", "The essentials") {
            FormField("Event title", title, { title = it }, "${prefix}_title",
                placeholder = "e.g. Friday Badminton Session")
            Text("Category", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Category.entries.forEach { option ->
                    AppFilterChip(category == option.name, { category = option.name },
                        label = { Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PreparedCategoryArtwork(option, Modifier.size(24.dp))
                            Text(option.label)
                        } }, modifier = Modifier.testTag("${prefix}_category_${option.name}"))
                }
            }
            FormField("Description", description, { description = it }, "${prefix}_description",
                multiline = true, placeholder = "Tell others what this event is about...")
        }
        EventFormSection("02", "When & where") {
            DateSelectionField("Start date", startDate, { startDate = it }, "${prefix}_date")
            FormFieldPair(
                first = { modifier -> TimeSelectionField("Start time", startTime, { startTime = it }, "${prefix}_time", modifier) },
                second = { modifier -> TimeSelectionField("End time", endTime, { endTime = it }, "${prefix}_end_time", modifier) })
            DateSelectionField("End date", endDate, { endDate = it }, "${prefix}_end_date")
            FormField("Location", location, { location = it }, "${prefix}_location",
                placeholder = "Choose a campus location")
            FormField("City", city, { city = it }, "${prefix}_city", placeholder = "e.g. Suzhou")
            Text("Times use ${zone.id}. Events may last up to 24 hours.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            FormFieldPair( firstWeight = 1.35f, secondWeight = .65f,
                first = { modifier -> DateSelectionField("Registration deadline", deadlineDate, { deadlineDate = it },
                    "${prefix}_deadline_date", modifier) },
                second = { modifier -> TimeSelectionField("Time", deadlineTime, { deadlineTime = it },
                    "${prefix}_deadline_time", modifier) })

            if (editing && initial?.meetingAt != null) {
                Text("Meeting time", style = MaterialTheme.typography.titleMedium)
                Text("Adjust this too if you move the event's end time. The meeting place and notes stay unchanged.", style = MaterialTheme.typography.bodySmall)
                DateSelectionField("Meeting date", meetingDate, { meetingDate = it }, "edit_meeting_date")
                TimeSelectionField("Meeting time", meetingTime, { meetingTime = it }, "edit_meeting_time")
            }
            if (mode == FormMode.REUSE && initial?.meetingLocation != null) {
                InfoCard("Meeting point", "${initial.meetingLocation}\nThe meeting time defaults to this new event's start time. You can adjust it in Manage event.")
            }
        }
        EventFormSection("03", "Joining your activity") {
            AppOutlinedTextField(capacity, { capacity = it }, label = { Text("Maximum participants") },
                placeholder = { Text("e.g. 6") },
                supportingText = { Text("2–50 people, including the organizer") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true,
                shape = AppUi.FieldShape,
                modifier = Modifier.fillMaxWidth().testTag("${prefix}_capacity"))
            Text("Experience level", style = MaterialTheme.typography.labelLarge)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExperienceRequirement.entries.forEach { option ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = experience == option.name,
                            onClick = { experience = option.name })
                        Text(option.formLabel(), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Beginner guidance provided", fontWeight = FontWeight.SemiBold)
                    Text("Someone will explain or demonstrate the basics.",
                        style = MaterialTheme.typography.bodySmall)
                }
                Switch(beginnerGuidance, { beginnerGuidance = it }, modifier = Modifier.testTag("${prefix}_guidance"))
            }
            FormField("Items participants need to bring", requiredItems, { requiredItems = it },
                "${prefix}_required_items", multiline = true)
            FormField("Spare equipment available", spareEquipment, { spareEquipment = it },
                "${prefix}_spare_equipment", multiline = true)
            FormField("Additional notes (optional)", notes, { notes = it }, "${prefix}_notes", multiline = true)
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("${prefix}_error").semantics { liveRegion = LiveRegionMode.Polite }) }
        PageActionButton(onClick = {
            try {
                val missing = listOf(
                    "Start date" to startDate, "Start time" to startTime,
                    "End date" to endDate, "End time" to endTime,
                    "Registration deadline date" to deadlineDate, "Registration deadline time" to deadlineTime,
                ).firstOrNull { it.second.isBlank() }?.first
                require(missing == null) { "Select $missing before publishing." }
                if (editing && initial?.meetingAt != null) {
                    require(meetingDate.isNotBlank() && meetingTime.isNotBlank()) { "Select a meeting date and time before saving." }
                }
                val draft = EventDraft(
                    title = title, category = Category.valueOf(category), description = description,
                    startAt = parseEventDateTime(startDate, startTime), location = location, city = city,
                    capacity = capacity.toIntOrNull() ?: 0,
                    registrationDeadline = parseEventDateTime(deadlineDate, deadlineTime), notes = notes,
                    endAt = parseEventDateTime(endDate, endTime),
                    experienceRequirement = ExperienceRequirement.valueOf(experience),
                    beginnerGuidance = beginnerGuidance, requiredItems = requiredItems,
                    spareEquipment = spareEquipment, imageUri = imageUri,
                    meetingAt = if (editing && initial?.meetingAt != null) parseEventDateTime(meetingDate, meetingTime) else null,
                    meetingLocation = initial?.meetingLocation, meetingNotes = initial?.meetingNotes.orEmpty(),
                )
                RegistrationEngine.validateDraft(draft, System.currentTimeMillis(), allowClosedDeadline = editing)
                error = null
                onSubmit(draft)
            } catch (_: DateTimeException) {
                error = "Select valid dates and 24-hour times."
            } catch (e: IllegalArgumentException) {
                error = e.message
            }
        }, enabled = !busy, modifier = Modifier.fillMaxWidth().testTag(when (mode) {
            FormMode.EDIT -> "save_event"
            FormMode.REUSE -> "publish_reused_event"
            FormMode.CREATE -> "publish_event"
        })) {
            Text(if (mode == FormMode.EDIT) "Save changes" else "Publish event")
        }
        if (mode == FormMode.CREATE) {
            Text("Draft saves automatically when you leave this page.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally).testTag("draft_saved_hint"))
        }
    }
}

private fun formatDate(epoch: Long, zone: ZoneId) = Instant.ofEpochMilli(epoch).atZone(zone)
    .format(DateTimeFormatter.ISO_LOCAL_DATE)

private fun formatClock(epoch: Long, zone: ZoneId) = Instant.ofEpochMilli(epoch).atZone(zone)
    .format(DateTimeFormatter.ofPattern("HH:mm"))

@Composable
private fun FormField(
    label: String,
    value: String,
    change: (String) -> Unit,
    tag: String,
    multiline: Boolean = false,
    placeholder: String? = null,
) {
    if (multiline) {
        AppCommentField(value, change, label = { Text(label) },
            placeholder = placeholder?.let { { Text(it) } }, minLines = 3,
            modifier = Modifier.fillMaxWidth().testTag(tag))
    } else {
        AppOutlinedTextField(value, change, label = { Text(label) }, singleLine = true,
            placeholder = placeholder?.let { { Text(it) } },
            shape = AppUi.FieldShape, modifier = Modifier.fillMaxWidth().testTag(tag))
    }
}

@Composable
private fun DateSelectionField(
    label: String,
    value: String,
    change: (String) -> Unit,
    tag: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    val context = LocalContext.current
    SelectionField(label, value, "YYYY-MM-DD", tag, modifier) {
        val initial = runCatching { LocalDate.parse(value) }.getOrElse { LocalDate.now() }
        AppDatePickerDialog(context, { _, year, month, day ->
            change(LocalDate.of(year, month + 1, day).format(DateTimeFormatter.ISO_LOCAL_DATE))
        }, initial.year, initial.monthValue - 1, initial.dayOfMonth).show()
    }
}

@Composable
private fun TimeSelectionField(
    label: String,
    value: String,
    change: (String) -> Unit,
    tag: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    val context = LocalContext.current
    SelectionField(label, value, "HH:mm", tag, modifier) {
        val initial = runCatching { LocalTime.parse(value) }.getOrElse { LocalTime.of(18, 0) }
        AppTimePickerDialog(context, { _, hour, minute ->
            change(String.format(Locale.ROOT, "%02d:%02d", hour, minute))
        }, initial.hour, initial.minute, true).show()
    }
}

@Composable
private fun SelectionField(
    label: String,
    value: String,
    hint: String,
    tag: String,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    AppOutlinedPickerField(label, value, hint, modifier.testTag(tag), onClick = onClick)
}

private fun ExperienceRequirement.formLabel(): String = when (this) {
    ExperienceRequirement.NONE -> "All levels welcome"
    ExperienceRequirement.BASIC -> "Some experience preferred"
    ExperienceRequirement.EXPERIENCED -> "Experienced participants only"
}

@Composable
private fun EventFormSection(number: String, title: String, content: @Composable ColumnScope.() -> Unit) {
    RefreshSection {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = RefreshDesign.Shapes.Field, color = AppUi.SoftAccent) {
                Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                    Text(number, style = RefreshDesign.Typography.Metadata, color = AppUi.OnSoftAccent)
                }
            }
            Text(title, style = RefreshDesign.Typography.SectionTitle, modifier = Modifier.weight(1f))
        }
        content()
    }
}

@Composable
private fun FormFieldPair(firstWeight: Float = 1f, secondWeight: Float = 1f,
    first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    val scale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < 300.dp || scale > 1.25f) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                first(Modifier.fillMaxWidth()); second(Modifier.fillMaxWidth())
            }
        } else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            first(Modifier.weight(firstWeight)); second(Modifier.weight(secondWeight))
        }
    }
}

@Composable
private fun EventCoverSection(imageUri: String, title: String, busy: Boolean, prefix: String,
    choose: () -> Unit, preview: () -> Unit, remove: () -> Unit) {
    RefreshSection {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Event cover", style = RefreshDesign.Typography.SectionTitle, modifier = Modifier.weight(1f))
            Text("Optional", style = RefreshDesign.Typography.Metadata, color = RefreshDesign.Colors.SecondaryText)
        }
        if (imageUri.isBlank()) {
            Surface(onClick = choose, enabled = !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 132.dp).testTag("${prefix}_choose_image"),
                shape = RefreshDesign.Shapes.Field, color = Color(0xFFFFF5EE)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    PreparedCategoryArtwork(Category.PHOTOGRAPHY, Modifier.size(64.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Add a cover photo", style = RefreshDesign.Typography.CardTitle)
                        Text("Give people a feel for your activity.", style = RefreshDesign.Typography.Body,
                            color = RefreshDesign.Colors.SecondaryText)
                    }
                }
            }
        } else {
            Surface(onClick = preview, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                .testTag("${prefix}_cover_preview"), shape = RefreshDesign.Shapes.Field,
                color = RefreshDesign.Colors.Canvas) {
                Box(contentAlignment = Alignment.Center) {
                    PreparedCategoryArtwork(Category.PHOTOGRAPHY, Modifier.size(64.dp))
                    EventImage(imageUri, title.ifBlank { "Event cover" }, Modifier.matchParentSize(),
                        shape = RefreshDesign.Shapes.Field)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(choose, enabled = !busy, modifier = Modifier.testTag("${prefix}_choose_image")) { Text("Change cover") }
                TextButton(remove, enabled = !busy, modifier = Modifier.testTag("${prefix}_remove_image")) { Text("Remove cover") }
            }
        }
        Text("One photo · 16:9 recommended", style = RefreshDesign.Typography.Metadata,
            color = RefreshDesign.Colors.SecondaryText)
    }
}
