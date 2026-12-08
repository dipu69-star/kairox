package com.example.ui.navigation

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ScheduleScreen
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
import com.example.data.remote.SocialRepository
import com.example.data.remote.SupportRepository
import com.example.ui.components.AppUpdateGate
import com.example.ui.screens.BlockedScreen
import com.example.ui.screens.ChatListScreen
import com.example.ui.screens.CommunityChatScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PostComposerScreen
import com.example.ui.screens.PostDetailScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.WatchRoomScreen
import com.example.ui.screens.WatchRoomsScreen
import com.example.ui.theme.KairoxAccent
import com.example.ui.viewmodel.AnimeDetailViewModel
import com.example.ui.viewmodel.CommunityChatViewModel
import com.example.ui.viewmodel.CommunityViewModel
import com.example.ui.viewmodel.DownloadsViewModel
import com.example.ui.viewmodel.NotificationsViewModel
import com.example.ui.viewmodel.PostComposerViewModel
import com.example.ui.viewmodel.PostDetailViewModel
import com.example.ui.viewmodel.ShopViewModel
import com.example.ui.viewmodel.WatchRoomViewModel
import com.example.ui.viewmodel.WatchRoomsViewModel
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
import kotlinx.coroutines.Job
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
    // one-shot-check blockedUsers/{uid}. BlockCheck fails open on
    // network errors and nothing is persisted, so a failed check is
    // retried on the next app start / sign-in rather than locking
    // anyone out. 1.9.1: while the verdict is unresolved the shell
    // stays composed (see the EntryStep.Main branch below) — only a
    // Blocked verdict replaces it. Un-composing the shell for the
    // check destroyed the NavController on every sign-in and dumped
    // the user at Home behind a spinner (Md's "kicked out of
    // Profile" report).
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

    // Entry flow (1.9.1, AnimeX theme): splash -> Welcome gate -> main
    // shell — the theme's SPLASH → WELCOME → LOGIN/REGISTER → MAIN
    // phases. A persisted Firebase session skips the gate and lands in
    // the shell directly; signed-out users get the Welcome gate
    // (AuthScreen's WELCOME view: Log In / Create Account / Continue
    // as Guest) on every cold start, and Continue as Guest enters the
    // shell for that session only. The old onboarding step is gone
    // from the flow entirely — the theme has none. Sign-in stays
    // optional inside the shell too (offered from Profile and the
    // personal-list screens via the pushed AuthRoute).
    var entryStep by remember { mutableStateOf(EntryStep.Splash) }
    var entryAbout by remember { mutableStateOf(false) }

    when (entryStep) {
        EntryStep.Splash -> SplashScreen(
            preferencesDataStore = preferencesDataStore,
            onFinished = {
                entryStep = if (Firebase.auth.currentUser != null) {
                    EntryStep.Main
                } else {
                    EntryStep.Welcome
                }
            }
        )

        EntryStep.Welcome -> if (entryAbout) {
            AboutScreen(onBack = { entryAbout = false })
        } else {
            AuthScreen(
                onAuthSuccess = { entryStep = EntryStep.Main },
                onOpenAbout = { entryAbout = true },
                onGuestContinue = { entryStep = EntryStep.Main }
            )
        }

        EntryStep.Main -> when {
            // Blocked account: the blocked screen replaces the entire
            // shell — AppShell is never composed, so there is no
            // navigation graph (and no Back path) into Home/Community/
            // Profile behind it.
            currentUser != null && blockGate is BlockGate.Blocked -> BlockedScreen(
                accountEmail = (blockGate as BlockGate.Blocked).email,
                onSignedOut = {
                    currentUser = Firebase.auth.currentUser
                    entryStep = EntryStep.Welcome
                }
            )

            // 1.9.1: the shell is composed unconditionally. It is NOT
            // wrapped in key(uid) anymore and it is NOT swapped for a
            // spinner while the block check resolves: both used to
            // destroy the NavController on every sign-in, so a user
            // who signed in from Profile landed back on Home instead
            // of returning to Profile (Md's kick-out report). Every
            // destination keys its ViewModels by userKey, so an
            // account switch still refreshes all data in place, and a
            // successful sign-in from the pushed AuthRoute simply pops
            // back to the screen the user was on.
            else -> AppShell(
                currentUserId = currentUser?.uid ?: "",
                isSignedIn = currentUser != null,
                widthSizeClass = widthSizeClass,
                preferencesDataStore = preferencesDataStore,
                onSignedOut = {
                    currentUser = Firebase.auth.currentUser
                    // The theme returns to the Welcome phase on logout.
                    entryStep = EntryStep.Welcome
                }
            )
        }
    }
}

private enum class EntryStep { Splash, Welcome, Main }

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

    // AniFam tab set (1.8.0, Phase 1 of the 0.2.18 parity rebuild):
    // Home / Genres / Community / My List / Profile. Search is no
    // longer a tab — it is a pushed route from the Home top bar,
    // exactly as AniFam reaches its Search route.
    val topLevelTabs = remember {
        listOf(
            TopLevelTab(HomeRoute, "Home", Icons.Filled.Home, Icons.Outlined.Home),
            TopLevelTab(GenresRoute, "Genres", Icons.Filled.GridView, Icons.Outlined.GridView),
            TopLevelTab(CommunityRoute, "Community", Icons.Filled.Forum, Icons.Outlined.Forum),
            TopLevelTab(MyListRoute(), "My List", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
            TopLevelTab(ProfileRoute, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
        )
    }

    // The pill stays visible on the Library browse screen too (it is
    // pushed from the Genres tab / Home genre rails and has no back
    // affordance of its own in tab flow); it hides on detail/player
    // and other pushed destinations, including the pushed Search.
    val showNavigationChrome = currentDest?.let { dest ->
        dest.hasRoute<HomeRoute>() ||
            dest.hasRoute<GenresRoute>() ||
            dest.hasRoute<CommunityRoute>() ||
            dest.hasRoute<LibraryRoute>() ||
            dest.hasRoute<MyListRoute>() ||
            dest.hasRoute<ProfileRoute>()
    } ?: true

    // The "Need Help" pill is stricter than the navigation chrome
    // (1.7.7, Md's rule): it appears ONLY on the five top-level tab
    // screens — Home, Genres, Community, My List, Profile — and
    // never floats over the video player, the anime Details screen,
    // or any other pushed destination.
    val showHelpPill = currentDest?.let { dest ->
        dest.hasRoute<HomeRoute>() ||
            dest.hasRoute<GenresRoute>() ||
            dest.hasRoute<CommunityRoute>() ||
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
                    onOpenSearch = { navController.navigate(SearchRoute) },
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
                    onAnimeClick = { animeId -> navController.navigate(AnimeDetailRoute(animeId)) },
                    onBack = { navController.popBackStack() }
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
                    onSignInClick = { navController.navigate(AuthRoute) },
                    onOpenDownloads = { navController.navigate(DownloadsRoute) }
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
                    onOpenAbout = { navController.navigate(AboutRoute) },
                    onOpenShop = { navController.navigate(ShopRoute) },
                    onOpenChat = { navController.navigate(CommunityChatRoute) },
                    onOpenRooms = { navController.navigate(WatchRoomsRoute) },
                    onOpenSupport = { navController.navigate(SupportRoute) },
                    onOpenMyList = { navigateTopLevel(MyListRoute()) },
                    onOpenEditProfile = { navController.navigate(EditProfileRoute) },
                    onAnimeClick = { animeId ->
                        navController.navigate(AnimeDetailRoute(animeId))
                    }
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
                    onAnimeClick = { animeId -> navController.navigate(AnimeDetailRoute(animeId)) }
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
                    onEditPost = { postId -> navController.navigate(PostComposerRoute(postId)) },
                    onOpenChat = { navController.navigate(CommunityChatRoute) },
                    onOpenRooms = { navController.navigate(WatchRoomsRoute) }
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

            // 1.9.0 AnimeX-theme social features: live community chat,
            // Watch Together rooms and the points shop. Same factory
            // pattern as the rest of the graph; guests can read chat
            // and rooms, writes prompt sign-in inside the screens.
            composable<CommunityChatRoute> {
                val roomsVm: WatchRoomsViewModel = viewModel(
                    key = "chat_list_rooms_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            WatchRoomsViewModel(
                                SocialRepository(db),
                                CatalogRepository(db),
                                currentUserId
                            )
                        }
                    }
                )
                ChatListScreen(
                    roomsViewModel = roomsVm,
                    onOpenChat = { navController.navigate(ChatRoomRoute) },
                    onOpenRoom = { roomId ->
                        navController.navigate(WatchRoomRoute(roomId))
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ChatRoomRoute> {
                val chatVm: CommunityChatViewModel = viewModel(
                    key = "chat_room_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            CommunityChatViewModel(SocialRepository(db), currentUserId)
                        }
                    }
                )
                CommunityChatScreen(
                    viewModel = chatVm,
                    onBack = { navController.popBackStack() },
                    onSignInRequired = { navController.navigate(AuthRoute) }
                )
            }

            composable<WatchRoomsRoute> {
                val roomsVm: WatchRoomsViewModel = viewModel(
                    key = "watch_rooms_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            WatchRoomsViewModel(
                                SocialRepository(db),
                                CatalogRepository(db),
                                currentUserId
                            )
                        }
                    }
                )
                WatchRoomsScreen(
                    viewModel = roomsVm,
                    onOpenRoom = { roomId ->
                        navController.navigate(WatchRoomRoute(roomId))
                    },
                    onBack = { navController.popBackStack() },
                    onSignInRequired = { navController.navigate(AuthRoute) }
                )
            }

            composable<WatchRoomRoute> { entry ->
                val args = entry.toRoute<WatchRoomRoute>()
                val roomVm: WatchRoomViewModel = viewModel(
                    key = "watch_room_${args.roomId}_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            WatchRoomViewModel(
                                SocialRepository(db),
                                args.roomId,
                                currentUserId
                            )
                        }
                    }
                )
                WatchRoomScreen(
                    viewModel = roomVm,
                    onBack = { navController.popBackStack() },
                    onPlayEpisode = { animeId, episodeId ->
                        navController.navigate(PlayerRoute(animeId, episodeId, -1L))
                    },
                    onSignInRequired = { navController.navigate(AuthRoute) }
                )
            }

            composable<ShopRoute> {
                val shopVm: ShopViewModel = viewModel(
                    key = "shop_$userKey",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            ShopViewModel(SocialRepository(db), currentUserId)
                        }
                    }
                )
                ShopScreen(
                    viewModel = shopVm,
                    onBack = { navController.popBackStack() },
                    onSignInRequired = { navController.navigate(AuthRoute) }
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
        // Phone shell: floating pill navigation (AnimeX theme, 1.9.0).
        // The pill floats OVER the content exactly as in the AnimeX
        // shell; tab screens carry their own bottom content padding
        // (96.dp in the theme) so their scrollable content ends above
        // the pill instead of hiding behind it.
        Box(modifier = Modifier.fillMaxSize()) {
            navContent(Modifier.fillMaxSize())
            if (showNavigationChrome) {
                FloatingPillNavBar(
                    tabs = topLevelTabs,
                    currentDestination = currentDest,
                    onNavigate = { route -> navigateTopLevel(route) },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }

    // Floating "Need Help" pill (1.7.5, draggable since 1.7.6): shown
    // ONLY on the five top-level tab screens (see showHelpPill above)
    // above the bottom navigation bar (or above the screen edge
    // beside the nav rail on tablets) — never over the player, the
    // Details screen, or the Support screen itself. Visible for
    // guests too — support tickets work signed-out. See
    // DraggableHelpPill below for the drag/dock logic.
    if (showHelpPill) {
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

/**
 * Floating pill navigation — the AnimeX theme's shell bar (1.9.0,
 * replacing the 1.8.0 AniFam-parity pill wholesale per Md's order):
 * a 62dp rounded bar in the surface colour at 96% opacity, inset
 * 18dp from the screen edges; the selected tab is a SOLID accent
 * pill with its label beside the icon in onPrimary; unselected tabs
 * are icon-only. Deliberately minimal: no badges, no extra actions,
 * just the five tabs.
 */
@Composable
private fun FloatingPillNavBar(
    tabs: List<TopLevelTab>,
    currentDestination: androidx.navigation.NavDestination?,
    onNavigate: (Any) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .navigationBarsPadding()
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .height(62.dp)
            .clip(RoundedCornerShape(31.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        tabs.forEach { tab ->
            val selected = currentDestination?.hierarchy?.any {
                it.hasRoute(tab.route::class)
            } == true
            PillNavItem(
                tab = tab,
                selected = selected,
                onClick = { onNavigate(tab.route) }
            )
        }
    }
}

@Composable
private fun PillNavItem(
    tab: TopLevelTab,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else Color.Transparent
            )
            .clickable { onClick() }
            .animateContentSize(animationSpec = tween(durationMillis = 180))
            .padding(
                horizontal = if (selected) 14.dp else 11.dp,
                vertical = 10.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = tab.label,
            tint = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(22.dp)
        )
        if (selected) {
            Text(
                text = "  " + tab.label,
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                maxLines = 1
            )
        }
    }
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
 * The floating "Need Help" pill (1.7.5), draggable since 1.7.6 and
 * reworked in 1.7.7 after Md reported the 1.7.6 pill would not move:
 * that build applied every pointer-move through fire-and-forget
 * `scope.launch { animatable.snapTo(...) }` calls whose stale values
 * raced the release handler, and its settle step then
 * unconditionally docked the pill back at the edge it started from.
 * This version uses the framework's drag detector with the offset
 * held in plain snapshot state, written synchronously from the drag
 * callbacks, so the pill follows the finger 1:1.
 *
 * Behaviour:
 * - TAP (press without real movement) opens the Support screen,
 *   exactly as in 1.7.5 — docked or not. A drag never triggers the
 *   open on release.
 * - DRAG moves the full, opaque pill anywhere inside the safe area:
 *   below the status bar and above the bottom navigation chrome
 *   (the same region the 1.7.5 fixed placement used, now freely
 *   positionable).
 * - DROP: the pill STAYS where it is dropped, fully visible. Only a
 *   drop ending within ~24dp of a side edge DOCKS it into that
 *   edge: ~60% of its width slides off-screen, it turns slightly
 *   translucent, and only the icon + a sliver stays visible, so it
 *   stops covering content. Dragging a docked pill back out and
 *   dropping it mid-screen leaves it there, fully visible.
 * - The resting spot (docked side, or the free x/y position, as
 *   fractions of the free area) persists in DataStore via
 *   [UserPreferencesDataStore], so it survives restarts, rotation
 *   and other screen sizes. Until the first drag ever, the pill
 *   uses the 1.7.5 default: full pill at the bottom-end corner.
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
    // The pill's top-left corner in px, as plain snapshot state.
    // 1.7.6 instead pushed Animatable snapTo()s through scope.launch
    // once per pointer-move event; those queued coroutines raced
    // each other and the release handler, which then docked the pill
    // back at the edge it started from — visibly, the pill never
    // moved. Here the drag callbacks write the offset synchronously,
    // so the pill tracks the finger 1:1.
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var docked by remember { mutableStateOf(false) }
    var dockSide by remember { mutableStateOf(1) }
    var placed by remember { mutableStateOf(false) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    // Wall-clock end of the last drag; the tap detector ignores a
    // tap that trails a drag release within a short window.
    var lastDragEndMs by remember { mutableStateOf(0L) }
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
        // A drop ending within this distance of a side edge docks
        // the pill into that edge; anywhere else it stays put (1.7.7).
        val dockThresholdPx = with(density) { 24.dp.toPx() }

        fun dockedX(side: Int): Float =
            if (side < 0) {
                -pillSize.width * (1f - HELP_PILL_DOCK_VISIBLE_FRACTION)
            } else {
                maxWPx - pillSize.width * HELP_PILL_DOCK_VISIBLE_FRACTION
            }

        // Persist the current resting spot (fractions of the free
        // area, so it survives rotation and other screen sizes). For
        // a docked pill the x fraction is meaningless — the docked
        // restore path derives x from the side — and simply clamps.
        fun persist() {
            val position = HelpPillPosition(
                docked = docked,
                side = dockSide,
                xFraction = if (maxXPx > 0f) {
                    (offsetX / maxXPx).coerceIn(0f, 1f)
                } else {
                    1f
                },
                yFraction = if (yMax > yMin) {
                    ((offsetY - yMin) / (yMax - yMin)).coerceIn(0f, 1f)
                } else {
                    1f
                }
            )
            scope.launch { preferencesDataStore.setHelpPillPosition(position) }
        }

        // Drop behaviour (1.7.7): the pill STAYS where it is dropped,
        // fully visible. Only a drop ending within ~24dp of a side
        // edge glides it into that edge's docked, half-hidden rest.
        fun settle() {
            dragging = false
            val nearLeft = offsetX <= dockThresholdPx
            val nearRight = offsetX >= maxXPx - dockThresholdPx
            if (nearLeft || nearRight) {
                val side = when {
                    nearLeft && nearRight ->
                        if (offsetX + pillSize.width / 2f < maxWPx / 2f) -1 else 1
                    nearLeft -> -1
                    else -> 1
                }
                dockSide = side
                docked = true
                val target = dockedX(side)
                settleJob = scope.launch {
                    animate(
                        initialValue = offsetX,
                        targetValue = target,
                        animationSpec = tween(durationMillis = 250)
                    ) { value, _ -> offsetX = value }
                    persist()
                }
            } else {
                docked = false
                persist()
            }
        }

        // First placement once the saved spot and the pill's measured
        // size are both known; afterwards, keep the pill reachable
        // when the available area changes (rotation, resize).
        LaunchedEffect(savedLoaded, pillSize, maxWPx, maxHPx) {
            if (!savedLoaded || pillSize == IntSize.Zero) return@LaunchedEffect
            val s = saved
            if (!placed) {
                when {
                    s != null && s.docked -> {
                        docked = true
                        dockSide = s.side
                        offsetX = dockedX(s.side)
                        offsetY = (yMin + s.yFraction * (yMax - yMin))
                            .coerceIn(yMin, yMax)
                    }
                    s != null -> {
                        docked = false
                        dockSide = s.side
                        offsetX = (s.xFraction * maxXPx).coerceIn(0f, maxXPx)
                        offsetY = (yMin + s.yFraction * (yMax - yMin))
                            .coerceIn(yMin, yMax)
                    }
                    else -> {
                        // Never dragged: the 1.7.5 default spot.
                        offsetX = maxWPx - pillSize.width - endMarginPx
                        offsetY = yMax
                    }
                }
                placed = true
            } else if (!dragging) {
                offsetX = if (docked) {
                    dockedX(dockSide)
                } else {
                    offsetX.coerceIn(0f, maxXPx)
                }
                offsetY = offsetY.coerceIn(yMin, yMax)
            }
        }

        Surface(
            modifier = Modifier
                .offset {
                    IntOffset(offsetX.roundToInt(), offsetY.roundToInt())
                }
                .alpha(pillAlpha)
                .onSizeChanged { pillSize = it }
                // Tap detector FIRST in the chain (the outer node):
                // the drag detector below is the inner node, so in
                // the Main pass it sees — and consumes — drag
                // movement before this tap detector, which then stays
                // silent for drags. The timestamp guard covers any
                // residual tap that trails a drag release.
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            if (System.currentTimeMillis() - lastDragEndMs > 300L) {
                                onOpenSupport()
                            }
                        }
                    )
                }
                .pointerInput(maxWPx, maxHPx, pillSize, yMin, yMax) {
                    detectDragGestures(
                        onDragStart = {
                            settleJob?.cancel()
                            dragging = true
                            // Full, opaque pill while it is being moved.
                            docked = false
                        },
                        onDragEnd = {
                            lastDragEndMs = System.currentTimeMillis()
                            settle()
                        },
                        onDragCancel = {
                            lastDragEndMs = System.currentTimeMillis()
                            settle()
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            // Synchronous state writes: the pill
                            // follows the finger 1:1. Mid-drag it may
                            // travel as far as its docked overhang on
                            // either side; the drop decides the rest.
                            val minX = -pillSize.width *
                                (1f - HELP_PILL_DOCK_VISIBLE_FRACTION)
                            val maxDragX = maxWPx - pillSize.width *
                                HELP_PILL_DOCK_VISIBLE_FRACTION
                            offsetX = (offsetX + dragAmount.x)
                                .coerceIn(minX, maxDragX)
                            offsetY = (offsetY + dragAmount.y)
                                .coerceIn(yMin, yMax)
                        }
                    )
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
