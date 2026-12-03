package com.example.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.CatalogRepository
import com.example.data.remote.UserDataRepository
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AnimeDetailScreen
import com.example.ui.screens.AnimeLibraryScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ContinueWatchingScreen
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
import com.example.ui.screens.TrendingScreen
import com.example.ui.screens.WatchHistoryScreen
import com.example.ui.screens.WatchlistScreen
import com.example.data.remote.BlockCheck
import com.example.data.remote.CommunityRepository
import com.example.data.remote.InstallHeartbeat
import com.example.data.remote.NotificationRepository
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
import com.example.ui.viewmodel.MyListViewModel
import com.example.ui.viewmodel.PlayerViewModel
import com.example.ui.viewmodel.ProfileSettingsViewModel
import com.example.ui.viewmodel.ScheduleViewModel
import com.example.ui.viewmodel.SearchViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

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
            TopLevelTab(GenresRoute, "Discover", Icons.Filled.Explore, Icons.Outlined.Explore),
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
                SearchScreen(
                    viewModel = searchVm,
                    widthSizeClass = widthSizeClass,
                    onAnimeClick = { animeId -> navController.navigate(AnimeDetailRoute(animeId)) }
                )
            }

            composable<MyListRoute> { entry ->
                val args = entry.toRoute<MyListRoute>()
                val myListVm: MyListViewModel = viewModel(
                    key = "mylist_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            MyListViewModel(UserDataRepository(db), currentUserId)
                        }
                    }
                )
                MyListHubScreen(
                    viewModel = myListVm,
                    isSignedIn = isSignedIn,
                    onSignInClick = { navController.navigate(AuthRoute) },
                    initialTab = args.initialTab,
                    onAnimeClick = { animeId -> navController.navigate(AnimeDetailRoute(animeId)) },
                    onPlayEpisode = { animeId, episodeId, posMs ->
                        navController.navigate(PlayerRoute(animeId, episodeId, posMs))
                    },
                    onExploreLibrary = { navigateTopLevel(LibraryRoute()) }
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
                    isSignedIn = isSignedIn,
                    onOpenAuth = { navController.navigate(AuthRoute) },
                    onOpenWatchlist = { navController.navigate(WatchlistRoute) },
                    onOpenFavorites = { navController.navigate(FavoritesRoute) },
                    onOpenContinueWatching = { navController.navigate(ContinueWatchingRoute) },
                    onOpenWatchHistory = { navController.navigate(WatchHistoryRoute) },
                    onOpenDownloads = { navController.navigate(DownloadsRoute) },
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    onOpenAbout = { navController.navigate(AboutRoute) },
                    onOpenEditProfile = { navController.navigate(EditProfileRoute) },
                    onSignedOut = onSignedOut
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
                                args.animeId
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
                    onBack = { navController.popBackStack() }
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
                                args.seasonId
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
                    // Floating pill navigation (1.5.0, made "Classic
                    // Light" in 1.5.1, kept by the 1.6.0 violet theme): a
                    // SOLID opaque surface
                    // capsule — no translucency or glass effect, so it
                    // costs one flat fill on low-end phones. The selected
                    // tab is a filled accent capsule with icon + label, the
                    // rest are icon-only. It lives in the Scaffold
                    // bottomBar slot so screen content keeps clear of it.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 4.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                topLevelTabs.forEach { tab ->
                                    val selected = currentDest?.hierarchy?.any {
                                        it.hasRoute(tab.route::class)
                                    } == true
                                    Surface(
                                        onClick = { navigateTopLevel(tab.route) },
                                        shape = RoundedCornerShape(20.dp),
                                        color = if (selected) KairoxAccent else Color.Transparent
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            if (selected) {
                                                Text(
                                                    text = tab.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            navContent(Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding()))
        }
    }

    // In-app update prompt (driven by appSettings/mobile). Renders nothing
    // when the installed build is current, so it never blocks browsing.
    AppUpdateGate()
}
