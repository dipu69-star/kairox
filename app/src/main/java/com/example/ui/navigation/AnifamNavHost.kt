package com.example.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.data.local.HelpPillPosition
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.CatalogRepository
import com.example.data.remote.UserDataRepository
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AnimeDetailScreen
import com.example.ui.screens.AnimeLibraryScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ContinueWatchingScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.LibraryHubScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.EditProfileScreen
import com.example.ui.screens.EpisodesListScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.GenresScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LatestReleasesScreen
import com.example.ui.screens.MyListHubScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.screens.TrendingScreen
import com.example.ui.screens.WatchHistoryScreen
import com.example.ui.screens.WatchlistScreen
import com.example.data.remote.BlockCheck
import com.example.data.remote.CommunityRepository
import com.example.data.remote.InstallHeartbeat
import com.example.data.remote.NotificationRepository
import com.example.data.remote.SupportRepository
import com.example.ui.components.AppUpdateGate
import com.example.ui.screens.BlockedScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PostComposerScreen
import com.example.ui.screens.PostDetailScreen
import com.example.ui.theme.KairoxAccent
import com.example.ui.viewmodel.AnimeDetailViewModel
import com.example.ui.viewmodel.CommunityViewModel
import com.example.ui.viewmodel.DownloadsViewModel
import com.example.ui.viewmodel.NotificationsViewModel
import com.example.ui.viewmodel.PostComposerViewModel
import com.example.ui.viewmodel.PostDetailViewModel
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.LibraryHubViewModel
import com.example.ui.viewmodel.MyListViewModel
import com.example.ui.viewmodel.PlayerViewModel
import com.example.ui.viewmodel.ProfileSettingsViewModel
import com.example.ui.viewmodel.ScheduleViewModel
import com.example.ui.viewmodel.SearchViewModel
import com.example.ui.viewmodel.SupportViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class TopLevelTab(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun AnifamRootApp(
    widthSizeClass: WindowWidthSizeClass,
    preferencesDataStore: UserPreferencesDataStore
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    val context = LocalContext.current

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Anonymous audience heartbeat (installs/{id}); at most once per
    // 6 hours, fire-and-forget, works for guests too.
    LaunchedEffect(Unit) {
        InstallHeartbeat.record(context, preferencesDataStore)
    }

    // Automatically ensure Firestore profile exists when signed in
    LaunchedEffect(currentUser?.uid) {
        val user = currentUser
        if (user != null) {
            val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
            UserDataRepository(db).ensureUserProfile(user)
        }
    }

    // Admin block gate (1.4.3): whenever the signed-in account changes
    // (app start with a persisted session, fresh sign-in, sign-out),
    // one-shot-check blockedUsers/{uid}. The check runs from the root,
    // concurrently with the splash/onboarding steps, so by the time the
    // main shell would show it has normally resolved. While it is
    // unresolved for a signed-in user the shell is NOT composed (see
    // the EntryStep.Main branch below), so no signed-in surface is
    // reachable before the verdict. BlockCheck fails open on network
    // errors and nothing is persisted, so a failed check is retried on
    // the next app start / sign-in rather than locking anyone out.
    var blockGate by remember { mutableStateOf<BlockGate>(BlockGate.Checking) }
    LaunchedEffect(currentUser?.uid) {
        val user = currentUser
        if (user == null) {
            blockGate = BlockGate.Clear
        } else {
            blockGate = BlockGate.Checking
            blockGate = if (BlockCheck.isBlocked(context, user.uid)) {
                BlockGate.Blocked(user.email.orEmpty())
            } else {
                BlockGate.Clear
            }
        }
    }

    // Entry flow: splash -> (first-run onboarding) -> main shell. The shell is
    // always available: signed-out users browse and watch as guests, and
    // sign-in is optional (offered from Profile and the personal-list screens).
    var entryStep by remember { mutableStateOf(EntryStep.Splash) }
    val scope = rememberCoroutineScope()

    when (entryStep) {
        EntryStep.Splash -> SplashScreen(
            preferencesDataStore = preferencesDataStore,
            onFinished = { onboardingCompleted ->
                entryStep = if (onboardingCompleted) EntryStep.Main else EntryStep.Onboarding
            }
        )

        EntryStep.Onboarding -> OnboardingScreen(
            onFinished = {
                scope.launch { preferencesDataStore.setOnboardingCompleted(true) }
                entryStep = EntryStep.Main
            }
        )

        EntryStep.Main -> when {
            // Blocked account: the blocked screen replaces the entire
            // shell — AppShell is never composed, so there is no
            // navigation graph (and no Back path) into Home/Community/
            // Profile behind it.
            currentUser != null && blockGate is BlockGate.Blocked -> BlockedScreen(
                accountEmail = (blockGate as BlockGate.Blocked).email,
                onSignedOut = { currentUser = Firebase.auth.currentUser }
            )

            // Signed in but the block check has not resolved yet: hold
            // on a plain loading screen instead of composing the shell.
            currentUser != null && blockGate != BlockGate.Clear -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = KairoxAccent)
            }

            else -> key(currentUser?.uid ?: "guest") {
                AppShell(
                    currentUserId = currentUser?.uid ?: "",
                    isSignedIn = currentUser != null,
                    widthSizeClass = widthSizeClass,
                    preferencesDataStore = preferencesDataStore,
                    onSignedOut = { currentUser = Firebase.auth.currentUser }
                )
            }
        }
    }
}

private enum class EntryStep { Splash, Onboarding, Main }

/**
 * Verdict of the admin block check for the current account.
 * [Checking] = no verdict yet (initial state, and while a check for a
 * freshly changed account is in flight). [Clear] = guest, or a
 * signed-in user whose blockedUsers/{uid} document does not exist (or
 * whose check failed open). [Blocked] = the document exists.
 */
private sealed interface BlockGate {
    data object Checking : BlockGate
    data object Clear : BlockGate
    data class Blocked(val email: String) : BlockGate
}

@Composable
private fun AppShell(
    currentUserId: String,
    isSignedIn: Boolean,
    widthSizeClass: WindowWidthSizeClass,
    preferencesDataStore: UserPreferencesDataStore,
    onSignedOut: () -> Unit
) {
    val navController = rememberNavController()
    val userKey = currentUserId.ifBlank { "guest" }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val topLevelTabs = remember {
        listOf(
            TopLevelTab(HomeRoute, "Home", Icons.Filled.Home, Icons.Outlined.Home),
            TopLevelTab(SearchRoute, "Discover", Icons.Filled.Search, Icons.Outlined.Search),
            TopLevelTab(CommunityRoute, "Community", Icons.Filled.Forum, Icons.Outlined.Forum),
            TopLevelTab(MyListRoute(), "Library", Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary),
            TopLevelTab(ProfileRoute, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
        )
    }

    // The pill stays visible on Library/Search too (they are pushed screens
    // without their own back affordance); it hides on detail/player/etc.
    val showNavigationChrome = currentDest?.let { dest ->
        dest.hasRoute<HomeRoute>() ||
            dest.hasRoute<GenresRoute>() ||
            dest.hasRoute<CommunityRoute>() ||
            dest.hasRoute<LibraryRoute>() ||
            dest.hasRoute<SearchRoute>() ||
            dest.hasRoute<MyListRoute>() ||
            dest.hasRoute<ProfileRoute>()
    } ?: true

    // Rail vs bottom bar is decided by the SMALLEST screen width, which
    // never changes on rotation. Using the current width size class here
    // was the player controls-glitch root cause: on a phone, portrait is
    // Compact but landscape is Medium/Expanded, so every rotation swapped
    // the Scaffold <-> Row branch below, disposing and recreating the
    // ENTIRE NavHost subtree (player included) mid-rotation — the old and
    // new control layers overlapped for a few frames as doubled/ghost
    // icons. smallestScreenWidthDp is rotation-invariant: phones always
    // get the pill bar, tablets (smallest width >= 600dp) always the rail.
    val useNavRail = LocalConfiguration.current.smallestScreenWidthDp >= 600

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navContent: @Composable (Modifier) -> Unit = { contentModifier ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = contentModifier
        ) {
            composable<HomeRoute> {
                val homeVm: HomeViewModel = viewModel(
                    key = "home_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            HomeViewModel(CatalogRepository(db), UserDataRepository(db), currentUserId)
                        }
                    }
                )
                val notificationsVm: NotificationsViewModel = viewModel(
                    key = "notifications_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            NotificationsViewModel(NotificationRepository(db), currentUserId)
                        }
                    }
                )
                val notificationUnread by notificationsVm.unreadCount
                    .collectAsStateWithLifecycle()
                HomeScreen(
                    viewModel = homeVm,
                    onAnimeClick = { animeId -> navController.navigate(AnimeDetailRoute(animeId)) },
                    onPlayEpisode = { animeId, episodeId, posMs ->
                        navController.navigate(PlayerRoute(animeId, episodeId, posMs))
                    },
                    onOpenSearch = { navigateTopLevel(SearchRoute) },
                    onOpenDownloads = { navController.navigate(DownloadsRoute) },
                    onOpenTrending = { navController.navigate(TrendingRoute) },
                    onOpenLatestReleases = { navController.navigate(LatestReleasesRoute) },
                    onOpenGenres = { navigateTopLevel(GenresRoute) },
                    onOpenGenreFilter = { genreId -> navController.navigate(LibraryRoute(genreId)) },
                    onOpenContinueWatching = { navController.navigate(ContinueWatchingRoute) },
                    onOpenSchedule = { navController.navigate(ScheduleRoute) },
                    onOpenNotifications = { navController.navigate(NotificationsRoute) },
                    notificationUnread = notificationUnread,
                    isSignedIn = isSignedIn
                )
            }

            composable<NotificationsRoute> {
                val notificationsVm: NotificationsViewModel = viewModel(
                    key = "notifications_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            NotificationsViewModel(NotificationRepository(db), currentUserId)
                        }
                    }
                )
                NotificationsScreen(
                    viewModel = notificationsVm,
                    onBack = { navController.popBackStack() },
                    onOpenPost = { postId -> navController.navigate(PostDetailRoute(postId)) }
                )
            }

            composable<LibraryRoute> { entry ->
                val args = entry.toRoute<LibraryRoute>()
                val libVm: LibraryViewModel = viewModel(
                    key = "lib_${userKey}_${args.genreId}",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            LibraryViewModel(CatalogRepository(db), initialGenreId = args.genreId)
                        }
                    }
                )
                AnimeLibraryScreen(
                    viewModel = libVm,
                    widthSizeClass = widthSizeClass,
                    onAnimeClick = { animeId -> navController.navigate(AnimeDetailRoute(animeId)) },
                    onOpenGenres = { navController.navigate(GenresRoute) }
                )
            }

            composable<SearchRoute> {
                val searchVm: SearchViewModel = viewModel(
                    key = "search_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            SearchViewModel(CatalogRepository(db), preferencesDataStore)
                        }
                    }
                )
                DiscoverScreen(
                    viewModel = searchVm,
                    onAnimeClick = { animeId -> navController.navigate(AnimeDetailRoute(animeId)) }
                )
            }

            composable<MyListRoute> {
                val libraryVm: LibraryHubViewModel = viewModel(
                    key = "library_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            LibraryHubViewModel(
                                UserDataRepository(db),
                                preferencesDataStore,
                                currentUserId
                            )
                        }
                    }
                )
                LibraryHubScreen(
                    viewModel = libraryVm,
                    onAnimeClick = { animeId -> navController.navigate(AnimeDetailRoute(animeId)) },
                    onPlayEpisode = { animeId, episodeId, posMs ->
                        navController.navigate(PlayerRoute(animeId, episodeId, posMs))
                    },
                    onSignInClick = { navController.navigate(AuthRoute) }
                )
            }

            composable<ProfileRoute> {
                val profileVm: ProfileSettingsViewModel = viewModel(
                    key = "profile_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            ProfileSettingsViewModel(
                                UserDataRepository(db),
                                CatalogRepository(db),
                                preferencesDataStore,
                                currentUserId
                            )
                        }
                    }
                )
                ProfileScreen(
                    viewModel = profileVm,
                    onSignOutClick = onSignedOut,
                    onSignInClick = { navController.navigate(AuthRoute) },
                    onOpenDownloads = { navController.navigate(DownloadsRoute) },
                    onOpenNotifications = { navController.navigate(NotificationsRoute) },
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    onOpenAbout = { navController.navigate(AboutRoute) }
                )
            }

            composable<EditProfileRoute> {
                val profileVm: ProfileSettingsViewModel = viewModel(
                    key = "edit_profile_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            ProfileSettingsViewModel(
                                UserDataRepository(db),
                                CatalogRepository(db),
                                preferencesDataStore,
                                currentUserId
                            )
                        }
                    }
                )
                EditProfileScreen(
                    viewModel = profileVm,
                    isSignedIn = isSignedIn,
                    onOpenAuth = { navController.navigate(AuthRoute) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<GenresRoute> {
                val libVm: LibraryViewModel = viewModel(
                    key = "genres_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            LibraryViewModel(CatalogRepository(db))
                        }
                    }
                )
                GenresScreen(
                    viewModel = libVm,
                    widthSizeClass = widthSizeClass,
                    onGenreClick = { genreId -> navController.navigate(LibraryRoute(genreId)) },
                    onBack = { navController.popBackStack() },
                    showBackButton = false
                )
            }

            composable<TrendingRoute> {
                val libVm: LibraryViewModel = viewModel(
                    key = "trending_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            LibraryViewModel(CatalogRepository(db))
                        }
                    }
                )
                TrendingScreen(
                    viewModel = libVm,
                    widthSizeClass = widthSizeClass,
                    onAnimeClick = { animeId -> navController.navigate(AnimeDetailRoute(animeId)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<LatestReleasesRoute> {
                val libVm: LibraryViewModel = viewModel(
                    key = "latest_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            LibraryViewModel(CatalogRepository(db))
                        }
                    }
                )
                LatestReleasesScreen(
                    viewModel = libVm,
                    onPlayEpisode = { animeId, episodeId ->
                        navController.navigate(PlayerRoute(animeId, episodeId, -1L))
                    },
                    onAnimeClick = { animeId -> navController.navigate(AnimeDetailRoute(animeId)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ScheduleRoute> {
                val scheduleVm: ScheduleViewModel = viewModel(
                    key = "schedule_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            ScheduleViewModel(CatalogRepository(db))
                        }
                    }
                )
                ScheduleScreen(
                    viewModel = scheduleVm,
                    onAnimeClick = { animeId -> navController.navigate(AnimeDetailRoute(animeId)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<DownloadsRoute> {
                val downloadsVm: DownloadsViewModel = viewModel(
                    key = "downloads_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            DownloadsViewModel(app)
                        }
                    }
                )
                DownloadsScreen(
                    viewModel = downloadsVm,
                    onPlayEpisode = { animeId, episodeId ->
                        navController.navigate(PlayerRoute(animeId, episodeId, -1L))
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<AnimeDetailRoute> { entry ->
                val args = entry.toRoute<AnimeDetailRoute>()
                val detailVm: AnimeDetailViewModel = viewModel(
                    key = "detail_${userKey}_${args.animeId}",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            AnimeDetailViewModel(
                                CatalogRepository(db),
                                UserDataRepository(db),
                                currentUserId,
                                args.animeId,
                                preferencesDataStore = preferencesDataStore
                            )
                        }
                    }
                )
                AnimeDetailScreen(
                    viewModel = detailVm,
                    onPlayEpisode = { animeId, episodeId, posMs ->
                        navController.navigate(PlayerRoute(animeId, episodeId, posMs))
                    },
                    onOpenEpisodesScreen = { animeId, seasonId ->
                        navController.navigate(EpisodesRoute(animeId, seasonId))
                    },
                    onBack = { navController.popBackStack() },
                    onAnimeClick = { animeId ->
                        navController.navigate(AnimeDetailRoute(animeId))
                    }
                )
            }

            composable<EpisodesRoute> { entry ->
                val args = entry.toRoute<EpisodesRoute>()
                val detailVm: AnimeDetailViewModel = viewModel(
                    key = "episodes_${userKey}_${args.animeId}_${args.seasonId}",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            AnimeDetailViewModel(
                                CatalogRepository(db),
                                UserDataRepository(db),
                                currentUserId,
                                args.animeId,
                                args.seasonId,
                                preferencesDataStore
                            )
                        }
                    }
                )
                EpisodesListScreen(
                    viewModel = detailVm,
                    onPlayEpisode = { animeId, episodeId, posMs ->
                        navController.navigate(PlayerRoute(animeId, episodeId, posMs))
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<PlayerRoute> { entry ->
                val args = entry.toRoute<PlayerRoute>()
                val playerVm: PlayerViewModel = viewModel(
                    key = "player_${userKey}_${args.episodeId}",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            PlayerViewModel(
                                CatalogRepository(db),
                                UserDataRepository(db),
                                CommunityRepository(db),
                                preferencesDataStore,
                                currentUserId,
                                args.animeId,
                                args.episodeId,
                                args.startPositionMs
                            )
                        }
                    }
                )
                PlayerScreen(
                    viewModel = playerVm,
                    onBack = { navController.popBackStack() },
                    onSignInClick = { navController.navigate(AuthRoute) }
                )
            }

            composable<WatchlistRoute> {
                val myListVm: MyListViewModel = viewModel(
                    key = "wl_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            MyListViewModel(UserDataRepository(db), currentUserId)
                        }
                    }
                )
                WatchlistScreen(
                    viewModel = myListVm,
                    isSignedIn = isSignedIn,
                    onSignInClick = { navController.navigate(AuthRoute) },
                    onAnimeClick = { animeId -> navController.navigate(AnimeDetailRoute(animeId)) },
                    onExploreLibrary = { navigateTopLevel(LibraryRoute()) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<FavoritesRoute> {
                val myListVm: MyListViewModel = viewModel(
                    key = "fav_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            MyListViewModel(UserDataRepository(db), currentUserId)
                        }
                    }
                )
                FavoritesScreen(
                    viewModel = myListVm,
                    isSignedIn = isSignedIn,
                    onSignInClick = { navController.navigate(AuthRoute) },
                    onAnimeClick = { animeId -> navController.navigate(AnimeDetailRoute(animeId)) },
                    onExploreLibrary = { navigateTopLevel(LibraryRoute()) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<WatchHistoryRoute> {
                val myListVm: MyListViewModel = viewModel(
                    key = "wh_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            MyListViewModel(UserDataRepository(db), currentUserId)
                        }
                    }
                )
                WatchHistoryScreen(
                    viewModel = myListVm,
                    isSignedIn = isSignedIn,
                    onSignInClick = { navController.navigate(AuthRoute) },
                    onPlayEpisode = { animeId, episodeId, posMs ->
                        navController.navigate(PlayerRoute(animeId, episodeId, posMs))
                    },
                    onExploreLibrary = { navigateTopLevel(LibraryRoute()) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ContinueWatchingRoute> {
                val myListVm: MyListViewModel = viewModel(
                    key = "cw_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            MyListViewModel(UserDataRepository(db), currentUserId)
                        }
                    }
                )
                ContinueWatchingScreen(
                    viewModel = myListVm,
                    isSignedIn = isSignedIn,
                    onSignInClick = { navController.navigate(AuthRoute) },
                    onPlayEpisode = { animeId, episodeId, posMs ->
                        navController.navigate(PlayerRoute(animeId, episodeId, posMs))
                    },
                    onExploreLibrary = { navigateTopLevel(LibraryRoute()) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<CommunityRoute> {
                val communityVm: CommunityViewModel = viewModel(
                    key = "community_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            CommunityViewModel(
                                CommunityRepository(db),
                                currentUserId,
                                NotificationRepository(db)
                            )
                        }
                    }
                )
                CommunityScreen(
                    viewModel = communityVm,
                    onOpenPost = { postId -> navController.navigate(PostDetailRoute(postId)) },
                    onCompose = { navController.navigate(PostComposerRoute()) },
                    onSignInRequired = { navController.navigate(AuthRoute) },
                    onAnimeClick = { animeId -> navController.navigate(AnimeDetailRoute(animeId)) },
                    onEditPost = { postId -> navController.navigate(PostComposerRoute(postId)) }
                )
            }

            composable<PostDetailRoute> { entry ->
                val args = entry.toRoute<PostDetailRoute>()
                val postDetailVm: PostDetailViewModel = viewModel(
                    key = "post_detail_${args.postId}_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            PostDetailViewModel(
                                CommunityRepository(db),
                                args.postId,
                                currentUserId,
                                NotificationRepository(db)
                            )
                        }
                    }
                )
                PostDetailScreen(
                    viewModel = postDetailVm,
                    onBack = { navController.popBackStack() },
                    onAnimeClick = { animeId -> navController.navigate(AnimeDetailRoute(animeId)) },
                    onSignInRequired = { navController.navigate(AuthRoute) },
                    onEditPost = { postId -> navController.navigate(PostComposerRoute(postId)) }
                )
            }

            composable<PostComposerRoute> { entry ->
                val args = entry.toRoute<PostComposerRoute>()
                val composerVm: PostComposerViewModel = viewModel(
                    key = "post_composer_${userKey}_${args.postId}",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            PostComposerViewModel(
                                CommunityRepository(db),
                                CatalogRepository(db),
                                currentUserId
                            )
                        }
                    }
                )
                LaunchedEffect(args.postId) {
                    if (args.postId.isNotBlank()) {
                        composerVm.beginEdit(args.postId)
                    }
                }
                PostComposerScreen(
                    viewModel = composerVm,
                    onBack = { navController.popBackStack() },
                    onPublished = { navController.popBackStack() },
                    editingPostId = args.postId
                )
            }

            composable<SettingsRoute> {
                val profileVm: ProfileSettingsViewModel = viewModel(
                    key = "settings_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            ProfileSettingsViewModel(
                                UserDataRepository(db),
                                CatalogRepository(db),
                                preferencesDataStore,
                                currentUserId
                            )
                        }
                    }
                )
                SettingsScreen(
                    viewModel = profileVm,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<AboutRoute> {
                AboutScreen(onBack = { navController.popBackStack() })
            }

            composable<SupportRoute> {
                val supportVm: SupportViewModel = viewModel(
                    key = "support_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            SupportViewModel(
                                app,
                                SupportRepository(db),
                                preferencesDataStore,
                                currentUserId
                            )
                        }
                    }
                )
                SupportScreen(
                    viewModel = supportVm,
                    onBack = { navController.popBackStack() },
                    onOpenSettings = { navController.navigate(SettingsRoute) }
                )
            }

            composable<AuthRoute> {
                AuthScreen(
                    onAuthSuccess = { navController.popBackStack() },
                    onOpenAbout = { navController.navigate(AboutRoute) }
                )
            }
        }
    }

    if (useNavRail) {
        Row(modifier = Modifier.fillMaxSize()) {
            if (showNavigationChrome) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                    topLevelTabs.forEach { tab ->
                        val selected = currentDest?.hierarchy?.any {
                            it.hasRoute(tab.route::class)
                        } == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
            navContent(Modifier.weight(1f).fillMaxSize())
        }
    } else {
        Scaffold(
            bottomBar = {
                if (showNavigationChrome) {
                    // Bottom navigation (1.7.0, spec section 16): a standard
                    // Material 3 NavigationBar with all five labels always
                    // visible \u2014 Home / Discover / Community / Library /
                    // Profile. Replaces the 1.5.0-1.6.0 floating pill.
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        topLevelTabs.forEach { tab ->
                            val selected = currentDest?.hierarchy?.any {
                                it.hasRoute(tab.route::class)
                            } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) {
                                            tab.selectedIcon
                                        } else {
                                            tab.unselectedIcon
                                        },
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = KairoxAccent,
                                    selectedTextColor = KairoxAccent,
                                    indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                                    unselectedIconColor =
                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor =
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            navContent(Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding()))
        }
    }

    // Floating "Need Help" pill (1.7.5, draggable since 1.7.6): shown
    // on the main screens above the bottom navigation bar (or above
    // the screen edge beside the nav rail on tablets). Visible for
    // guests too — support tickets work signed-out. It hides together
    // with the navigation chrome (player, details, the Support screen
    // itself…). See DraggableHelpPill below for the drag/dock logic.
    if (showNavigationChrome) {
        DraggableHelpPill(
            useNavRail = useNavRail,
            preferencesDataStore = preferencesDataStore,
            onOpenSupport = { navController.navigate(SupportRoute) }
        )
    }

    // In-app update prompt (driven by appSettings/mobile). Renders nothing
    // when the installed build is current, so it never blocks browsing.
    AppUpdateGate()
}

/** Fraction of the pill's width that stays visible while it is docked
 *  against a side edge (1.7.6): the rest slides off-screen, leaving the
 *  SupportAgent icon (which sits at the pill's start) and a sliver of
 *  the label showing. */
private const val HELP_PILL_DOCK_VISIBLE_FRACTION = 0.4f

/** Opacity of the pill while docked — slightly translucent so content
 *  underneath still reads through it. */
private const val HELP_PILL_DOCKED_ALPHA = 0.72f

/**
 * The floating "Need Help" pill (1.7.5), made draggable in 1.7.6 at
 * Md's request: in its original fixed bottom-end spot it covered
 * posters and buttons on the right side of the content rails.
 *
 * Behaviour:
 * - TAP (press without real movement) opens the Support screen,
 *   exactly as in 1.7.5 — docked or not.
 * - DRAG (movement past an ~11dp threshold) moves the full, opaque
 *   pill anywhere inside the safe area: below the status bar and
 *   above the bottom navigation chrome (the same region the 1.7.5
 *   fixed placement used, now freely positionable). A drag never
 *   triggers the open on release.
 * - On release the pill animates to the nearest left/right edge and
 *   DOCKS: ~60% of its width slides off-screen, it turns slightly
 *   translucent, and only the icon + a sliver stays visible, so it
 *   stops covering content. Dragging it away un-docks it (full pill
 *   while dragging); releasing re-docks on whichever edge is nearer.
 * - The docked side and the vertical position (as a fraction of the
 *   free vertical range) persist in DataStore via
 *   [UserPreferencesDataStore], so the spot survives restarts,
 *   rotation and other screen sizes. Until the first drag ever, the
 *   pill uses the 1.7.5 default: full pill at the bottom-end corner.
 *
 * The overlay Box itself takes no touches — only the pill does — so
 * content outside the pill is never blocked.
 */
@Composable
private fun DraggableHelpPill(
    useNavRail: Boolean,
    preferencesDataStore: UserPreferencesDataStore,
    onOpenSupport: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var pillSize by remember { mutableStateOf(IntSize.Zero) }
    val animX = remember { Animatable(0f) }
    val animY = remember { Animatable(0f) }
    var dragging by remember { mutableStateOf(false) }
    var docked by remember { mutableStateOf(false) }
    var dockSide by remember { mutableStateOf(1) }
    var placed by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf<HelpPillPosition?>(null) }
    var savedLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        saved = preferencesDataStore.helpPillPosition()
        savedLoaded = true
    }

    val pillAlpha by animateFloatAsState(
        targetValue = when {
            !placed -> 0f
            docked && !dragging -> HELP_PILL_DOCKED_ALPHA
            else -> 1f
        },
        animationSpec = tween(durationMillis = 200),
        label = "helpPillAlpha"
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val maxWPx = with(density) { maxWidth.toPx() }
        val maxHPx = with(density) { maxHeight.toPx() }
        val endMarginPx = with(density) { 16.dp.toPx() }
        // Same bottom clearance the 1.7.5 fixed pill used: 92dp clears
        // the bottom navigation bar on phones; beside the nav rail the
        // pill may rest 16dp above the screen edge.
        val bottomMarginPx = with(density) { (if (useNavRail) 16.dp else 92.dp).toPx() }
        val yMin = WindowInsets.statusBars.getTop(density).toFloat() +
            with(density) { 8.dp.toPx() }
        val yMax = (maxHPx - pillSize.height - bottomMarginPx).coerceAtLeast(yMin)
        val maxXPx = (maxWPx - pillSize.width).coerceAtLeast(0f)

        fun dockedX(side: Int): Float =
            if (side < 0) {
                -pillSize.width * (1f - HELP_PILL_DOCK_VISIBLE_FRACTION)
            } else {
                maxWPx - pillSize.width * HELP_PILL_DOCK_VISIBLE_FRACTION
            }

        // Release after a drag: glide to the nearest edge, dock there,
        // and persist side + vertical fraction for the next launch.
        fun settle() {
            val curX = animX.value
            val curY = animY.value
            val side = if (curX + pillSize.width / 2f < maxWPx / 2f) -1 else 1
            dockSide = side
            docked = true
            dragging = false
            val yFraction = if (yMax > yMin) {
                ((curY - yMin) / (yMax - yMin)).coerceIn(0f, 1f)
            } else {
                1f
            }
            scope.launch {
                preferencesDataStore.setHelpPillPosition(
                    HelpPillPosition(docked = true, side = side, yFraction = yFraction)
                )
            }
            scope.launch {
                animX.animateTo(dockedX(side), tween(durationMillis = 250))
            }
        }

        // First placement once the saved spot and the pill's measured
        // size are both known; afterwards, keep the pill reachable
        // when the available area changes (rotation, resize).
        LaunchedEffect(savedLoaded, pillSize, maxWPx, maxHPx) {
            if (!savedLoaded || pillSize == IntSize.Zero) return@LaunchedEffect
            val s = saved
            if (!placed) {
                if (s != null && s.docked) {
                    docked = true
                    dockSide = s.side
                    animX.snapTo(dockedX(s.side))
                    animY.snapTo(
                        (yMin + s.yFraction * (yMax - yMin)).coerceIn(yMin, yMax)
                    )
                } else {
                    animX.snapTo(maxWPx - pillSize.width - endMarginPx)
                    animY.snapTo(yMax)
                }
                placed = true
            } else if (!dragging) {
                if (docked) animX.snapTo(dockedX(dockSide))
                else animX.snapTo(animX.value.coerceIn(0f, maxXPx))
                animY.snapTo(animY.value.coerceIn(yMin, yMax))
            }
        }

        Surface(
            modifier = Modifier
                .offset {
                    IntOffset(animX.value.roundToInt(), animY.value.roundToInt())
                }
                .alpha(pillAlpha)
                .onSizeChanged { pillSize = it }
                .pointerInput(maxWPx, maxHPx, pillSize, yMin, yMax) {
                    // ~11dp of travel separates a tap from a drag.
                    val thresholdPx = 11.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        var pastThreshold = false
                        var total = Offset.Zero
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes
                                .firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            val delta = change.positionChange()
                            total += delta
                            if (!pastThreshold &&
                                total.getDistance() > thresholdPx
                            ) {
                                pastThreshold = true
                                dragging = true
                            }
                            if (pastThreshold) {
                                val nx = (animX.value + delta.x)
                                    .coerceIn(0f, maxXPx)
                                val ny = (animY.value + delta.y)
                                    .coerceIn(yMin, yMax)
                                scope.launch {
                                    animX.snapTo(nx)
                                    animY.snapTo(ny)
                                }
                            }
                        }
                        if (pastThreshold) settle() else onOpenSupport()
                    }
                },
            shape = RoundedCornerShape(50),
            color = KairoxAccent,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.SupportAgent,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = "Need Help",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
