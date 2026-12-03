package com.gogether.app.navigation

import com.gogether.app.core.ui.PageActionButton
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.gogether.app.core.data.GogetherRepository
import com.gogether.app.core.data.cloud.CloudOperations
import com.gogether.app.core.model.AppSnapshot
import com.gogether.app.core.ui.*
import com.gogether.app.feature.auth.*
import com.gogether.app.feature.social.*
import com.gogether.app.feature.checkin.*
import com.gogether.app.feature.checkin.prototype.*
import com.gogether.app.feature.coordination.*
import com.gogether.app.feature.event.*
import com.gogether.app.feature.explore.*
import com.gogether.app.feature.profile.*
import com.gogether.app.core.account.AccountMode
import com.gogether.app.feature.registration.*
import kotlinx.coroutines.launch

@Composable
fun GogetherApp(repository: GogetherRepository) {
    val source by repository.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val social = remember(repository) { RepositorySocialGateway(context, repository) }
    val attendanceStore = remember { PreferencesPrototypeStore(context.applicationContext) }
    val bridge = remember(repository) { RegistrationAttendanceBridge({ repository.state.value }, attendanceStore) }
    var attendanceRevision by remember { mutableIntStateOf(0) }
    DisposableEffect(context) {
        val preferences = context.getSharedPreferences("checkin_prototype_v1", Context.MODE_PRIVATE)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> attendanceRevision++ }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    ObserveSocialChanges { attendanceRevision++ }
    val state = remember(source, attendanceRevision) { if (repository is CloudOperations) source else social.projectRatings(social.projectNotifications(bridge.withAttendance(source))) }
    val auth: AuthViewModel = viewModel(factory = RepositoryViewModel.factory { AuthViewModel(repository) })
    val busy by auth.busy.collectAsStateWithLifecycle()
    val snackbars = remember { SnackbarHostState() }
    LaunchedEffect(auth) { auth.messages.collect { snackbars.showSnackbar(it.text) } }
    LaunchedEffect(repository) {
        if (repository.accountMode == AccountMode.CONNECTED) auth.restore()
    }
    if (state.sessionRestoring) {
        Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) { CircularProgressIndicator() }
    } else if (state.currentUser == null) {
        Scaffold(snackbarHost = { AppSnackbarHost(snackbars) }) { padding ->
            Box(Modifier.padding(padding)) { AuthScreen(state, busy, auth::login, auth::register,
                repository.accountMode, repository.storageDescription, auth::signIn, auth::signUp, auth::restore) }
        }
    } else {
        // Changing profiles removes all old navigation/form state; only repository data is shared.
        key(state.currentUserId) { CompositionLocalProvider(LocalSocialGateway provides social, LocalSocialRevision provides state.notifications.hashCode(), LocalEventRatings provides state.eventRatings) { SignedInApp(repository, state, auth, snackbars, social) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SignedInApp(repository: GogetherRepository, state: AppSnapshot, auth: AuthViewModel, snackbars: SnackbarHostState, social: RepositorySocialGateway) {
    val nav = rememberNavController()
    val explore: ExploreViewModel = viewModel(key = "explore-${state.currentUserId}", factory = RepositoryViewModel.factory { ExploreViewModel(repository) })
    val eventsVm: EventViewModel = viewModel(
        key = "events-${state.currentUserId}",
        factory = RepositoryViewModel.factory { EventViewModel(repository) },
    )
    val registration: RegistrationViewModel = viewModel(key = "registration-${state.currentUserId}", factory = RepositoryViewModel.factory { RegistrationViewModel(repository) })
    val coordination: CoordinationViewModel = viewModel(key = "coordination-${state.currentUserId}", factory = RepositoryViewModel.factory { CoordinationViewModel(repository,social::markRead,social::markAllRead) })
    val profile: ProfileViewModel = viewModel(key = "profile-${state.currentUserId}",
        factory = RepositoryViewModel.factory { ProfileViewModel(repository) })
    val profileBusy by profile.busy.collectAsStateWithLifecycle()
    LaunchedEffect(profile) { profile.saved.collect { if (nav.currentDestination?.route == "edit-profile") nav.popBackStack() } }
    val now by explore.now.collectAsStateWithLifecycle()
    val events by explore.events.collectAsStateWithLifecycle()
    val filter by explore.filter.collectAsStateWithLifecycle()
    val eventBusy by eventsVm.busy.collectAsStateWithLifecycle()
    val createDraft by eventsVm.createDraft.collectAsStateWithLifecycle()
    val registrationBusy by registration.busy.collectAsStateWithLifecycle()
    val coordinationBusy by coordination.busy.collectAsStateWithLifecycle()
    val authBusy by auth.busy.collectAsStateWithLifecycle()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "explore"
    var eventActionHeight by remember { mutableIntStateOf(0) }
    val actionInset = with(LocalDensity.current) { eventActionHeight.toDp() }
    var selectedRoot by rememberSaveable { mutableStateOf("explore") }
    LaunchedEffect(route) { if (route in AppTopLevelRoutes) selectedRoot = route }
    val subpage = route.contains("{organizerId}") || route.contains("{eventId}") || route == "edit-profile" || route == "notifications" || route == "profile-history" || route == "my-reviews" || route.startsWith("conversation/")
    val scope = rememberCoroutineScope()
    listOf(eventsVm, registration, coordination, profile).forEach { vm ->
        LaunchedEffect(vm) {
            vm.messages.collect { message ->
                message.eventId?.let { id ->
                    explore.filter(ExploreFilter())
                    nav.navigate("event/$id") { popUpTo("explore") }
                }
                scope.launch { snackbars.showSnackbar(message.text) }
            }
        }
    }
    Scaffold(
        topBar = {
            Column {
            if (repository is CloudOperations) {
                val connection by repository.sync.collectAsStateWithLifecycle()
                connection.message?.let { message ->
                    Surface(color = MaterialTheme.colorScheme.errorContainer) {
                        Row(Modifier.fillMaxWidth().padding(8.dp)) {
                            Text(message, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { scope.launch { runCatching { repository.refresh() } } }, enabled = !connection.refreshing) { Text("Retry") }
                        }
                    }
                }
            }
            if (subpage && !route.startsWith("conversation/") && !route.startsWith("check-in") && route !in setOf("edit-profile", "notifications")) {
                AppPageHeader(title = when {
                    route.startsWith("organizer/") -> "Organizer profile"
                    route.startsWith("public-reviews/") -> "Public reviews"
                    route == "profile-history" -> "Activity history"
                    route == "my-reviews" -> "My reviews"
                    route == "notifications" -> "Notifications"
                    route.startsWith("questions") -> "Questions & answers"
                    route.startsWith("manage") -> "Event management"
                    route.startsWith("edit") -> "Edit event"
                    route.startsWith("reuse") -> "Reuse event"
                    else -> "Event details"
                }, onBack = { nav.popBackStack() }, softBackground = !route.startsWith("event/"))
            }
            }
        },
        bottomBar = {
            if (!route.startsWith("check-in") && !route.startsWith("event/")) {
                AppBottomNavigation(selectedRoute = route.takeIf { it in AppTopLevelRoutes } ?: selectedRoot,
                    unreadCount = state.unreadNotificationCount,
                    onNavigate = { destination ->
                        if (route != destination) {
                            if (destination == "explore") {
                                nav.popBackStack("explore", inclusive = false)
                            } else nav.navigate(destination) {
                                popUpTo("explore") { saveState = !subpage }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    })
            }
        }, snackbarHost = {
            // Feedback stays above the fixed detail action, including with larger text.
            Box(Modifier.padding(bottom = if (route.startsWith("event/")) actionInset else 0.dp)) {
                AppSnackbarHost(snackbars)
            }
        },
    ) { padding ->
        CompositionLocalProvider(LocalPageHeaderProvided provides (subpage && !route.startsWith("check-in"))) {
        NavHost(navController = nav, startDestination = "explore", modifier = Modifier.padding(padding)) {
            composable("explore") { ExploreScreen(state, events, filter, now, explore::filter,
                onCreate = { nav.navigate("create") }) { nav.navigate("event/$it") } }
            composable("create") {
                CreateEventScreen(eventBusy, createDraft, eventsVm::retainCreateDraft) {
                    eventsVm.create(it, clearRetainedDraft = true)
                }
            }
            composable("my-events") { MyEventsScreen(state, now, { nav.navigate("notifications") },
                { nav.popBackStack("explore", false) }, { nav.navigate("create") }) { nav.navigate("event/$it") } }
            composable("notifications") {
                InboxContent(state, coordinationBusy, coordination::read, coordination::readAll,
                    { nav.navigate("event/$it") }, { nav.popBackStack("explore", false) },
                    { eventId, questionId -> nav.navigate("questions/$eventId?questionId=$questionId") }, back = { nav.popBackStack() },
                    openConversation = { nav.navigate("conversation/${android.net.Uri.encode(it)}") })
            }
            composable("conversation/{contentId}", arguments=listOf(navArgument("contentId") { type=NavType.StringType })) { entry ->
                SocialThread(social,entry.arguments?.getString("contentId").orEmpty()) { nav.popBackStack() }
            }
            composable("profile") {
                ProfileScreen(state, now, authBusy, repository.accountMode, repository.storageDescription,
                    { nav.navigate("edit-profile") }, auth::login, auth::logout, { nav.navigate("event/$it") }, { nav.navigate("profile-history") }, { nav.navigate("social-settings") },
                    myReviews = { nav.navigate("my-reviews") })
            }
            composable("social-settings") { SocialSettingsScreen(state) { nav.popBackStack() } }
            composable("my-reviews") {
                MyReviewsScreen(repository, openEvent = { nav.navigate("event/${android.net.Uri.encode(it)}") })
            }
            composable("profile-history") {
                ProfileHistoryScreen(state, now) { nav.navigate("event/$it") }
            }
            composable("organizer/{organizerId}", arguments = listOf(navArgument("organizerId") { type = NavType.StringType })) { entry ->
                OrganizerProfileScreen(state, entry.arguments?.getString("organizerId").orEmpty(), now,
                    openEvent = { nav.navigate("event/${android.net.Uri.encode(it)}") },
                    openReviews = { nav.navigate("public-reviews/${android.net.Uri.encode(it)}") })
            }
            composable("public-reviews/{eventId}", arguments = listOf(navArgument("eventId") { type = NavType.StringType })) { entry ->
                PublicEventReviewsScreen(repository, entry.arguments?.getString("eventId").orEmpty())
            }
            composable("edit-profile") {
                state.currentUser?.let { user -> EditProfileScreen(user, profileBusy, profile::save, { nav.popBackStack() }) }
            }
            composable("event/{eventId}", arguments = listOf(navArgument("eventId") { type = NavType.StringType })) { backStack ->
                val id = backStack.arguments?.getString("eventId").orEmpty()
                val event = state.event(id)
                if (event == null) MissingEvent { nav.popBackStack("explore", false) }
                else EventDetailScreen(event, state, now, registrationBusy,
                    { registration.join(id) }, { registration.cancel(id) },
                    { nav.navigate("manage/$id") }, { nav.navigate("check-in/$id") }, { nav.navigate("questions/$id") },
                    onActionAreaHeightChanged = { eventActionHeight = it },
                    onOrganizer = { nav.navigate("organizer/${android.net.Uri.encode(event.organizerId)}") },
                    onPublicReviews = { nav.navigate("public-reviews/${android.net.Uri.encode(id)}") })
            }
            composable("questions/{eventId}?questionId={questionId}", arguments = listOf(
                navArgument("eventId") { type = NavType.StringType },
                navArgument("questionId") { type = NavType.StringType; nullable = true; defaultValue = null },
            )) { backStack ->
                val id = backStack.arguments?.getString("eventId").orEmpty()
                val event = state.event(id)
                if (event == null) MissingEvent { nav.popBackStack("explore", false) }
                else SocialQuestionsScreen(event, state, now, coordinationBusy,
                    { text, saved -> coordination.ask(id, text, saved) })
            }
            composable("manage/{eventId}", arguments = listOf(navArgument("eventId") { type = NavType.StringType })) { backStack ->
                val id = backStack.arguments?.getString("eventId").orEmpty()
                val event = state.event(id)
                if (event == null) MissingEvent { nav.popBackStack("explore", false) }
                else ManagementScreen(event, state, now, coordinationBusy,
                    { nav.navigate("edit/$id") }, { nav.navigate("reuse/$id") }, { coordination.cancel(id) },
                    { text, saved -> coordination.announce(id, text, saved) },
                    { update, saved -> coordination.meeting(id, update, saved) }, { nav.navigate("check-in/$id?attendance=true") }, { nav.navigate("questions/$id") })
            }
            composable("edit/{eventId}", arguments = listOf(navArgument("eventId") { type = NavType.StringType })) { backStack ->
                val id = backStack.arguments?.getString("eventId").orEmpty()
                val event = state.event(id)
                when {
                    event == null -> Page { InfoCard("Event not found", "Return to your event list.") }
                    event.organizerId != state.currentUserId -> Page { InfoCard("Organizer access", "Only this event's organizer can edit it.") }
                    else -> EditEventScreen(event, eventBusy) { eventsVm.update(id, it) }
                }
            }
            composable("reuse/{eventId}", arguments = listOf(navArgument("eventId") { type = NavType.StringType })) { backStack ->
                val id = backStack.arguments?.getString("eventId").orEmpty()
                val event = state.event(id)
                when {
                    event == null -> Page { InfoCard("Event not found", "Return to your event list.") }
                    event.organizerId != state.currentUserId -> Page { InfoCard("Organizer access", "Only this event's organizer can reuse it.") }
                    else -> ReuseEventScreen(event, eventBusy, eventsVm::create)
                }
            }
            composable("check-in/{eventId}?attendance={attendance}", arguments = listOf(
                navArgument("eventId") { type = NavType.StringType },
                navArgument("attendance") { type = NavType.BoolType; defaultValue = false },
            )) { backStack ->
                val id = backStack.arguments?.getString("eventId").orEmpty()
                val event = state.event(id)
                if (event == null) MissingEvent { nav.popBackStack("explore", false) }
                else RepositoryCheckInScreen(repository, id, now, { nav.popBackStack() },
                    attendanceOnly = backStack.arguments?.getBoolean("attendance") == true)
            }
        }
    }
    }
}

@Composable
private fun MissingEvent(explore: () -> Unit) {
    Page {
        InfoCard("Event not found", "This activity is no longer available. Your notification remains in your inbox.")
        PageActionButton(onClick = explore, modifier = Modifier.testTag("missing_event_explore")) { Text("Back to Explore") }
    }
}

@Composable
private fun AppSnackbarHost(state: SnackbarHostState) {
    SnackbarHost(state) { data -> Snackbar(data, Modifier.testTag("snackbar")) }
}
