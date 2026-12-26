package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.AppPreferences
import com.example.data.LocalPrefsState
import com.example.data.MasjidRepository
import com.example.data.UiState
import com.example.prayer.AdzanAlarmHelper
import com.example.prayer.QiblaSensorManager
import com.example.ui.screens.AboutMosqueScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BannedScreen
import com.example.ui.screens.DkmDashboardScreen
import com.example.ui.screens.HomeScheduleScreen
import com.example.ui.screens.LoadingSplashScreen
import com.example.ui.screens.NotificationsSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.QuranRamadhanScreen
import com.example.ui.screens.ThreadsScreen
import com.example.ui.screens.UsernameSetupScreen
import com.example.ui.theme.MasjidTheme
import com.example.ui.viewmodel.MasjidViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    SCHEDULE(R.string.nav_schedule, Icons.Filled.Schedule, Icons.Outlined.Schedule, "nav_schedule"),
    THREADS(R.string.nav_threads, Icons.Filled.Forum, Icons.Outlined.Forum, "nav_threads"),
    QIBLA(R.string.nav_qibla, Icons.Filled.Explore, Icons.Outlined.Explore, "nav_qibla"),
    QURAN(R.string.nav_quran, Icons.Filled.MenuBook, Icons.Outlined.MenuBook, "nav_quran"),
    PROFILE(R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AdzanAlarmHelper.ensureNotificationChannel(this)

        setContent {
            val prefs = remember { AppPreferences(applicationContext) }
            val prefsState by prefs.prefsFlow.collectAsStateWithLifecycle(
                initialValue = LocalPrefsState(darkMode = false)
            )

            MasjidTheme(darkTheme = prefsState.darkMode) {
                var showSplash by remember { mutableStateOf(true) }
                if (showSplash) {
                    LoadingSplashScreen(onFinished = { showSplash = false })
                } else {
                    MasjidRootApp(preferences = prefs)
                }
            }
        }
    }
}

@Composable
private fun MasjidRootApp(preferences: AppPreferences) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            AuthenticatedMasjidApp(uid = uid, preferences = preferences)
        }
    }
}

@Composable
private fun AuthenticatedMasjidApp(
    uid: String,
    preferences: AppPreferences
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MasjidViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                MasjidViewModel(
                    appContext = appCtx,
                    currentUserId = uid,
                    repository = MasjidRepository(appCtx),
                    preferences = preferences,
                    sensorManager = QiblaSensorManager(appCtx)
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val mosqueConfig by viewModel.mosqueConfig.collectAsStateWithLifecycle()
    val localPrefs by viewModel.localPrefs.collectAsStateWithLifecycle()
    val prayerSchedule by viewModel.prayerSchedule.collectAsStateWithLifecycle()
    val nextPrayerPair by viewModel.nextPrayerCountdown.collectAsStateWithLifecycle()
    val ramadhanCountdown by viewModel.ramadhanCountdown.collectAsStateWithLifecycle()
    val qiblaState by viewModel.qiblaState.collectAsStateWithLifecycle()
    val threadsState by viewModel.threadsState.collectAsStateWithLifecycle()
    val allUsersState by viewModel.allUsersState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val unreadNotificationsCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val nearbyUsersState by viewModel.nearbyUsersState.collectAsStateWithLifecycle()
    val dkmInvitesState by viewModel.dkmInvitesState.collectAsStateWithLifecycle()
    val surahListState by viewModel.surahListState.collectAsStateWithLifecycle()
    val activeSurahState by viewModel.activeSurahState.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> viewModel.setPresenceOnline(true)
                Lifecycle.Event.ON_STOP -> viewModel.setPresenceOnline(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val doSignOut = {
        viewModel.stopQuranAudio()
        signOutUser(
            credentialManager = credentialManager,
            scope = scope,
            onBeforeSignOut = { viewModel.setPresenceOfflineNow() }
        )
    }

    var activeTab by remember { mutableStateOf(AppTab.SCHEDULE) }
    var showDkmDashboard by remember { mutableStateOf(false) }
    var showAboutMosque by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var bannedReadOnlyAccepted by remember { mutableStateOf(false) }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            UsernameSetupScreen(
                isBusy = isBusy,
                onSubmit = { username, displayName, role, label, bio, onErr ->
                    viewModel.createUserProfile(
                        username = username,
                        displayName = displayName,
                        requestedRole = role,
                        selectedLabel = label,
                        bio = bio,
                        onError = onErr,
                        onSuccess = {}
                    )
                },
                onSignOut = doSignOut
            )
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile == null) {
                UsernameSetupScreen(
                    isBusy = isBusy,
                    onSubmit = { username, displayName, role, label, bio, onErr ->
                        viewModel.createUserProfile(
                            username = username,
                            displayName = displayName,
                            requestedRole = role,
                            selectedLabel = label,
                            bio = bio,
                            onError = onErr,
                            onSuccess = {}
                        )
                    },
                    onSignOut = doSignOut
                )
            } else if (profile.banned && !bannedReadOnlyAccepted) {
                BannedScreen(
                    profile = profile,
                    onContinueReadOnly = {
                        bannedReadOnlyAccepted = true
                        activeTab = AppTab.SCHEDULE
                        showDkmDashboard = false
                    },
                    onSignOut = doSignOut
                )
            } else {
                if (!profile.isDkmUser || profile.banned) {
                    showDkmDashboard = false
                }

                // Back handler: exit About -> DKM overlay -> return to Schedule tab
                BackHandler(enabled = showAboutMosque || showDkmDashboard || activeTab != AppTab.SCHEDULE) {
                    when {
                        showAboutMosque -> showAboutMosque = false
                        showDkmDashboard -> showDkmDashboard = false
                        else -> activeTab = AppTab.SCHEDULE
                    }
                }

                val myThreads = remember(threadsState, profile.userId) {
                    (threadsState as? UiState.Success)?.data?.filter { it.authorId == profile.userId } ?: emptyList()
                }
                val totalThreadsCount = (threadsState as? UiState.Success)?.data?.size ?: 0
                val activeAlarmsCount = localPrefs.adzanEnabledMap.values.count { it }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        containerColor = MaterialTheme.colorScheme.background,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (!useRail && !showDkmDashboard && !showAboutMosque) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    AppTab.entries.forEach { tab ->
                                        val selected = activeTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { activeTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.labelRes)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    stringResource(tab.labelRes),
                                                    maxLines = 1
                                                )
                                            },
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail && !showDkmDashboard && !showAboutMosque) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    AppTab.entries.forEach { tab ->
                                        val selected = activeTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { activeTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.labelRes)
                                                )
                                            },
                                            label = { Text(stringResource(tab.labelRes)) },
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                if (showAboutMosque) {
                                    AboutMosqueScreen(
                                        mosqueConfig = mosqueConfig,
                                        onBack = { showAboutMosque = false }
                                    )
                                } else if (showDkmDashboard && profile.isDkmUser && !profile.banned) {
                                    DkmDashboardScreen(
                                        currentUser = profile,
                                        usersState = allUsersState,
                                        dkmInvitesState = dkmInvitesState,
                                        nearbyUsersState = nearbyUsersState,
                                        totalThreadsCount = totalThreadsCount,
                                        mosqueConfig = mosqueConfig,
                                        isBusy = isBusy,
                                        onSetBanStatus = viewModel::setUserBanStatus,
                                        onUpdateRoleAndLabel = viewModel::updateUserRoleAndLabel,
                                        onToggleVerified = viewModel::setUserVerified,
                                        onSaveMosqueConfig = viewModel::saveMosqueConfig,
                                        onAddDkmInvite = viewModel::addDkmInviteByEmail,
                                        onRemoveDkmInvite = viewModel::removeDkmInvite,
                                        onBack = { showDkmDashboard = false }
                                    )
                                } else {
                                    when (activeTab) {
                                        AppTab.SCHEDULE -> HomeScheduleScreen(
                                            profile = profile,
                                            mosqueConfig = mosqueConfig,
                                            localPrefs = localPrefs,
                                            prayerSchedule = prayerSchedule,
                                            nextPrayerPair = nextPrayerPair,
                                            ramadhanCountdown = ramadhanCountdown,
                                            onToggleAdzan = viewModel::toggleAdzanReminder,
                                            onTestAdzan = viewModel::sendTestAdzanNotification,
                                            onSelectMuadzin = viewModel::setMuadzin,
                                            onChangeVolume = viewModel::setAdzanVolume,
                                            onOpenDkmDashboard = { showDkmDashboard = true },
                                            onOpenAboutMosque = { showAboutMosque = true },
                                            unreadNotificationsCount = unreadNotificationsCount,
                                            onOpenNotifications = {
                                                viewModel.markNotificationsRead()
                                                showNotificationsSheet = true
                                            },
                                            onMessage = viewModel::emitMessage
                                        )
                                        AppTab.THREADS -> ThreadsScreen(
                                            currentUser = profile,
                                            threadsState = threadsState,
                                            isBusy = isBusy,
                                            observeLikeState = viewModel::observeLikeState,
                                            observeComments = viewModel::observeComments,
                                            observeAuthorProfile = viewModel::observeAuthorProfile,
                                            onCreateThread = { category, description, media, pinned, onDone ->
                                                viewModel.createThread(profile, category, description, media, pinned, onDone)
                                            },
                                            onPublishStarterPosts = { viewModel.publishStarterMosquePosts(profile) },
                                            onToggleLike = viewModel::toggleLike,
                                            onAddComment = { threadId, text, onDone ->
                                                viewModel.addComment(threadId, profile, text, onDone)
                                            },
                                            onDeleteComment = viewModel::deleteComment,
                                            onDeleteThread = viewModel::deleteThread,
                                            onTogglePin = viewModel::togglePinThread,
                                            unreadNotificationsCount = unreadNotificationsCount,
                                            onOpenNotifications = {
                                                viewModel.markNotificationsRead()
                                                showNotificationsSheet = true
                                            }
                                        )
                                        AppTab.QIBLA -> QiblaScreen(
                                            qiblaState = qiblaState,
                                            prayerSchedule = prayerSchedule,
                                            usingGps = localPrefs.usingGps,
                                            onRequestGps = viewModel::updateLocationFromGps,
                                            onResetDefault = viewModel::resetDefaultLocation,
                                            onBack = { activeTab = AppTab.SCHEDULE },
                                            onMessage = viewModel::emitMessage
                                        )
                                        AppTab.QURAN -> QuranRamadhanScreen(
                                            ramadhanCountdown = ramadhanCountdown,
                                            localPrefs = localPrefs,
                                            surahListState = surahListState,
                                            activeSurahState = activeSurahState,
                                            audioState = audioState,
                                            onSelectSurah = viewModel::loadSurah,
                                            onReloadCatalog = viewModel::loadQuranCatalog,
                                            onPlayAyah = viewModel::playSurahAyah,
                                            onToggleAudio = viewModel::toggleQuranAudio,
                                            onNextAyah = viewModel::nextQuranAyah,
                                            onPreviousAyah = viewModel::previousQuranAyah,
                                            onStopAudio = viewModel::stopQuranAudio,
                                            onSaveBookmark = viewModel::saveQuranBookmark,
                                            onBack = { activeTab = AppTab.SCHEDULE }
                                        )
                                        AppTab.PROFILE -> ProfileScreen(
                                            profile = profile,
                                            myThreads = myThreads,
                                            localPrefs = localPrefs,
                                            activeAlarmsCount = activeAlarmsCount,
                                            isBusy = isBusy,
                                            onToggleDarkMode = viewModel::toggleDarkMode,
                                            onUpdateAvatar = { uri -> viewModel.updateAvatarFromUri(profile, uri) },
                                            onSaveProfile = { newUsername, name, bio, label, onDone ->
                                                viewModel.updateProfile(profile, newUsername, name, bio, label, onDone)
                                            },
                                            onTestAdzan = viewModel::sendTestAdzanNotification,
                                            onOpenDkmDashboard = { showDkmDashboard = true },
                                            onOpenQuranBookmark = {
                                                viewModel.loadSurah(localPrefs.bookmarkSurahNumber)
                                                activeTab = AppTab.QURAN
                                            },
                                            onOpenAboutMosque = { showAboutMosque = true },
                                            onToggleShareLocation = viewModel::toggleShareMyLocation,
                                            onSignOut = doSignOut
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showNotificationsSheet) {
                        NotificationsSheet(
                            currentUser = profile,
                            notificationsState = notificationsState,
                            isBusy = isBusy,
                            onDismiss = { showNotificationsSheet = false },
                            onSendKajian = { title, message, onDone ->
                                viewModel.sendKajianNotification(profile, title, message, onDone)
                            }
                        )
                    }
                }
            }
        }
    }
}
