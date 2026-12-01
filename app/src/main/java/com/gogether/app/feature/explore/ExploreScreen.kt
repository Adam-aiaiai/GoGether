package com.gogether.app.feature.explore

import android.content.DialogInterface
import com.gogether.app.core.ui.AppOutlinedTextField
import com.gogether.app.core.ui.AppUi
import com.gogether.app.core.ui.AppFilterChip
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.res.painterResource
import com.gogether.app.R
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.gogether.app.core.model.*
import com.gogether.app.core.ui.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun ExploreScreen(
    state: AppSnapshot,
    events: List<Event>,
    filter: ExploreFilter,
    now: Long,
    onFilter: (ExploreFilter) -> Unit,
    onCreate: () -> Unit = {},
    openEvent: (String) -> Unit,
) {
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    val advancedCount = listOf(
        filter.organizerQuery.isNotBlank(), filter.city.isNotBlank(), filter.categories.isNotEmpty(),
        filter.time != EventTimeFilter.ANY, filter.freeTime != FreeTimeFilter.ANY,
        filter.experienceLevels.isNotEmpty(), filter.guidanceOnly,
        filter.equipment != EquipmentFilter.ANY, filter.spareEquipmentOnly,
    ).count { it }
    val focus = LocalFocusManager.current
    val feedState = rememberLazyListState()
    var returnIndex by rememberSaveable { mutableIntStateOf(0) }
    var returnOffset by rememberSaveable { mutableIntStateOf(0) }
    var restoreOnReturn by rememberSaveable { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    // The shared scaffold changes height during detail navigation. Preserve the position
    // before that resize, then restore it once the returning screen has resumed.
    DisposableEffect(lifecycle, feedState) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && restoreOnReturn) {
                restoreOnReturn = false
                scope.launch { feedState.scrollToItem(returnIndex, returnOffset) }
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxSize().background(RefreshDesign.Colors.Canvas).imePadding()) {
        val columns = if (maxWidth >= 360.dp && fontScale <= 1.25f) 2 else 1
        LazyColumn(state = feedState, modifier = Modifier.fillMaxSize().testTag("explore_feed"),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "discovery-header") {
                Box(Modifier.clipToBounds()) {
                    DiscoveryGlow(Modifier.matchParentSize())
                    Column(Modifier.padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Hello, ${state.currentUser?.displayName.orEmpty()}",
                                modifier = Modifier.weight(1f).padding(end = 12.dp).testTag("discovery_greeting"),
                                maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                style = RefreshDesign.Typography.Body, color = Color(0xFF65575C))
                            Image(painter = painterResource(R.drawable.gogether_wordmark),
                                contentDescription = "GoGether",
                                modifier = Modifier.width(104.dp).height(24.dp).testTag("discovery_brand"),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                        }
                        Text("Your next good plan.", style = RefreshDesign.Typography.PageTitle,
                            color = Color(0xFF332A30))
                        Surface(shape = RefreshDesign.Shapes.Search, color = Color.White.copy(alpha = .94f),
                            border = BorderStroke(1.dp, Color.White), shadowElevation = 3.dp) {
                            TextField(value = filter.query, onValueChange = { onFilter(filter.copy(query = it)) },
                                placeholder = { Text("Find an activity or place", style = RefreshDesign.Typography.Body) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = { filtersExpanded = !filtersExpanded },
                                        modifier = Modifier.testTag("toggle_filters")) {
                                        BadgedBox(badge = { if (advancedCount > 0) Badge { Text(advancedCount.toString()) } }) {
                                            Icon(painterResource(R.drawable.ic_discovery_filter), contentDescription = "Filters")
                                        }
                                    }
                                }, singleLine = true, textStyle = RefreshDesign.Typography.Body,
                                modifier = Modifier.fillMaxWidth().testTag("search"),
                                shape = RefreshDesign.Shapes.Search,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                                colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent))
                        }
                        CategoryPicker(filter.categories) { onFilter(filter.copy(categories = filter.categories.toggle(it))) }
                    }
                    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(16.dp)
                        .background(RefreshDesign.Colors.Canvas, RefreshDesign.Shapes.ContentTop))
                }
            }
            item(key = "discovery-filters") {
                Column(Modifier.padding(horizontal = RefreshDesign.Spacing.PageInset),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilterRow {
                        QuickFilterChip("Today", filter.time == EventTimeFilter.TODAY, "filter_today") {
                            onFilter(filter.copy(time = filter.time.toggle(EventTimeFilter.TODAY)))
                        }
                        QuickFilterChip("Tomorrow", filter.time == EventTimeFilter.TOMORROW, "filter_tomorrow") {
                            onFilter(filter.copy(time = filter.time.toggle(EventTimeFilter.TOMORROW)))
                        }
                        QuickFilterChip("This Weekend", filter.time == EventTimeFilter.THIS_WEEKEND, "filter_weekend") {
                            onFilter(filter.copy(time = filter.time.toggle(EventTimeFilter.THIS_WEEKEND)))
                        }
                        QuickFilterChip("Beginner Friendly", ExperienceRequirement.NONE in filter.experienceLevels, "filter_beginner") {
                            onFilter(filter.copy(experienceLevels = filter.experienceLevels.toggle(ExperienceRequirement.NONE)))
                        }
                    }
                    if (filtersExpanded) AdvancedFilters(filter, onFilter) { filtersExpanded = false }
                    if (filter != ExploreFilter()) {
                        TextButton(onClick = { onFilter(ExploreFilter()) }, modifier = Modifier.testTag("clear_filters")) {
                            Text("Clear all filters")
                        }
                    }
                }
            }
            item(key = "discovery-title") {
                Row(Modifier.fillMaxWidth().padding(horizontal = RefreshDesign.Spacing.PageInset),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Upcoming Activities", style = RefreshDesign.Typography.SectionTitle, modifier = Modifier.weight(1f))
                    Text("${events.size} ${if (events.size == 1) "plan" else "plans"}",
                        style = RefreshDesign.Typography.Metadata, color = RefreshDesign.Colors.SecondaryText)
                }
            }
            if (events.isEmpty()) item(key = "discovery-empty") {
                val hasUpcoming = state.events.any { it.status == EventStatus.OPEN && it.endAt > now }
                Surface(Modifier.padding(horizontal = RefreshDesign.Spacing.PageInset),
                    shape = RefreshDesign.Shapes.Card, color = Color.White) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PreparedCategoryArtwork(Category.OUTDOOR, Modifier.size(72.dp))
                        Text(if (hasUpcoming) "No matching activities" else "Good plans start with you.",
                            style = MaterialTheme.typography.titleMedium)
                        Text(if (hasUpcoming) "Try another date or interest to discover more." else
                            "Bring a few people together for something you enjoy.", style = RefreshDesign.Typography.Body,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            color = RefreshDesign.Colors.SecondaryText)
                        Button(onClick = if (hasUpcoming) ({ onFilter(ExploreFilter()) }) else onCreate,
                            modifier = Modifier.testTag("explore_empty_action")) {
                            Text(if (hasUpcoming) "Clear filters" else "Create an activity")
                        }
                    }
                }
            }
            items(events.chunked(columns), key = { row -> row.joinToString("|") { it.id } }) { row ->
                Row(Modifier.fillMaxWidth().padding(horizontal = RefreshDesign.Spacing.PageInset)
                    .testTag("discovery_row_${row.first().id}"),
                    horizontalArrangement = Arrangement.spacedBy(RefreshDesign.Spacing.GridGap)) {
                    row.forEach { event ->
                        DiscoveryEventCard(event, state, now, {
                            returnIndex = feedState.firstVisibleItemIndex
                            returnOffset = feedState.firstVisibleItemScrollOffset
                            restoreOnReturn = true
                            openEvent(event.id)
                        }, Modifier.weight(1f))
                    }
                    if (row.size < columns) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CategoryPicker(selected: Set<Category>, select: (Category) -> Unit) {
    val cellWidth = RefreshDesign.Category.CellWidth * LocalDensity.current.fontScale.coerceAtLeast(1f)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Category.entries.forEach { category ->
            val active = category in selected
            Surface(onClick = { select(category) }, shape = RefreshDesign.Shapes.Card,
                color = if (active) Color.White.copy(alpha = .65f) else Color.Transparent,
                modifier = Modifier.width(cellWidth)
                    .semantics { this.selected = active }.testTag("category_${category.name.lowercase()}")) {
                Column(Modifier.padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(RefreshDesign.Category.LabelGap)) {
                    Box(Modifier.size(RefreshDesign.Category.ArtworkSlot), contentAlignment = Alignment.Center) {
                        PreparedCategoryArtwork(category)
                    }
                    Text(category.label, style = RefreshDesign.Typography.CategoryLabel,
                        maxLines = 2, minLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        color = if (active) AppUi.SelectedTagText else RefreshDesign.Colors.Text)
                    Box(Modifier.width(18.dp).height(2.dp).background(
                        if (active) AppUi.Primary else Color.Transparent, RoundedCornerShape(1.dp)))
                }
            }
        }
    }
}

@Composable
private fun AdvancedFilters(filter: ExploreFilter, onFilter: (ExploreFilter) -> Unit, onClose: () -> Unit) {
    Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).testTag("advanced_filters")) {
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            AppDivider()
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Filters", style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = onClose, modifier = Modifier.testTag("hide_filters")) { Text("Hide filters") }
                }
                Text("Tap options to filter events. Results update automatically.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppOutlinedTextField(filter.organizerQuery,
                    { onFilter(filter.copy(organizerQuery = it)) }, label = { Text("Organizer") },
                    placeholder = { Text("e.g. Alice") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("organizer_filter"))
                AppOutlinedTextField(filter.city, { onFilter(filter.copy(city = it)) },
                    label = { Text("City or meeting location") }, placeholder = { Text("e.g. Sports Hall") },
                    singleLine = true, modifier = Modifier.fillMaxWidth().testTag("location_filter"))
            }
            FilterSection("Activity start date", "Choose one") {
                FilterOptions {
                    EventTimeFilter.entries.forEach { option ->
                        AdvancedFilterOption(filter.time == option, { onFilter(filter.copy(time = option)) },
                            option.label, "date_${option.name.lowercase()}")
                    }
                }
                if (filter.time == EventTimeFilter.CUSTOM) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterDateField("From", filter.customStartDate,
                            { onFilter(filter.copy(customStartDate = it)) },
                            Modifier.weight(1f).testTag("custom_start_date"))
                        FilterDateField("To", filter.customEndDate,
                            { onFilter(filter.copy(customEndDate = it)) },
                            Modifier.weight(1f).testTag("custom_end_date"))
                    }
                }
            }
            FilterSection("Time of day", "Choose one") {
                FilterOptions {
                    FreeTimeFilter.entries.forEach { option ->
                        AdvancedFilterOption(filter.freeTime == option, { onFilter(filter.copy(freeTime = option)) },
                            option.label, "free_time_${option.name.lowercase()}")
                    }
                }
            }
            FilterSection("Experience level", "Choose any") {
                FilterOptions {
                    ExperienceRequirement.entries.forEach { option ->
                        AdvancedFilterOption(option in filter.experienceLevels,
                            { onFilter(filter.copy(experienceLevels = filter.experienceLevels.toggle(option))) },
                            option.filterLabel(), "experience_${option.name.lowercase()}")
                    }
                }
            }
            FilterSection("Participation support", "Choose any") {
                FilterOptions {
                    AdvancedFilterOption(filter.guidanceOnly,
                        { onFilter(filter.copy(guidanceOnly = !filter.guidanceOnly)) },
                        "Guidance provided", "filter_guidance")
                    AdvancedFilterOption(filter.spareEquipmentOnly,
                        { onFilter(filter.copy(spareEquipmentOnly = !filter.spareEquipmentOnly)) },
                        "Spare gear available", "filter_spare")
                }
            }
            FilterSection("Equipment to bring", "Choose one") {
                FilterOptions {
                    EquipmentFilter.entries.forEach { option ->
                        AdvancedFilterOption(filter.equipment == option,
                            { onFilter(filter.copy(equipment = option)) }, option.label, "equipment_${option.name.lowercase()}")
                    }
                }
            }
            AppDivider()
        }
    }
}

@Composable
private fun FilterDateField(label: String, value: String, onDateChange: (String) -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var showing by remember { mutableStateOf(false) }
    val updateDate by rememberUpdatedState(onDateChange)
    AppOutlinedPickerField(label, value, "date", modifier) {
        focus.clearFocus()
        keyboard?.hide()
        showing = true
    }
    if (showing) DisposableEffect(context) {
        val initial = runCatching { LocalDate.parse(value) }.getOrElse { LocalDate.now() }
        val dialog = AppDatePickerDialog(context, { _, year, month, day ->
            updateDate(LocalDate.of(year, month + 1, day).toString())
        }, initial.year, initial.monthValue - 1, initial.dayOfMonth)
        dialog.setTitle("$label date")
        // Keep the existing ability to filter with only one end of the range set.
        if (value.isNotBlank()) dialog.setButton(DialogInterface.BUTTON_NEUTRAL, "Clear") { _, _ -> updateDate("") }
        dialog.setOnDismissListener { showing = false }
        dialog.show()
        onDispose {
            dialog.setOnDismissListener(null)
            dialog.dismiss()
        }
    }
}

@Composable
private fun QuickFilterChip(label: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    AppFilterChip(selected, onClick, label = { Text(label) }, modifier = Modifier.testTag(tag))
}

@Composable
private fun FilterSection(title: String, choiceHint: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppDivider(Modifier.padding(bottom = 12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(choiceHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        content()
    }
}

@Composable
private fun AdvancedFilterOption(selected: Boolean, onClick: () -> Unit, label: String, tag: String) {
    FilterChip(selected, onClick, label = { Text(label) }, modifier = Modifier.testTag(tag),
        shape = AppUi.TagShape, border = null,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f)
                Color(0xFFF1F2F4) else Color(0xFF303136),
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = AppUi.SelectedTag, selectedLabelColor = AppUi.SelectedTagText,
        ))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterOptions(content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp), content = content)
}

@Composable
private fun FilterRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

private fun <T> Set<T>.toggle(value: T): Set<T> =
    if (value in this) this - value else this + value

private fun EventTimeFilter.toggle(value: EventTimeFilter): EventTimeFilter =
    if (this == value) EventTimeFilter.ANY else value

private fun ExperienceRequirement.filterLabel(): String = when (this) {
    ExperienceRequirement.NONE -> "Beginner Friendly"
    ExperienceRequirement.BASIC -> "Some Experience Required"
    ExperienceRequirement.EXPERIENCED -> "Experienced Players"
}
