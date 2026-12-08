package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object SplashRoute

@Serializable
data object OnboardingRoute

@Serializable
data object AuthRoute

@Serializable
data object HomeRoute

@Serializable
data class LibraryRoute(val genreId: String? = null)

@Serializable
data object SearchRoute

@Serializable
data class MyListRoute(val initialTab: Int = 0)

@Serializable
data object ProfileRoute

@Serializable
data object EditProfileRoute

@Serializable
data object GenresRoute

@Serializable
data object CommunityRoute

@Serializable
data class PostDetailRoute(val postId: String)

/** Composer route: blank postId = new post; a postId opens the composer in edit mode. */
@Serializable
data class PostComposerRoute(val postId: String = "")

@Serializable
data object TrendingRoute

@Serializable
data object LatestReleasesRoute

@Serializable
data object ScheduleRoute

@Serializable
data object DownloadsRoute

@Serializable
data object NotificationsRoute

@Serializable
data class AnimeDetailRoute(val animeId: String)

@Serializable
data class EpisodesRoute(val animeId: String, val seasonId: String? = null)

@Serializable
data class PlayerRoute(
    val animeId: String,
    val episodeId: String,
    val startPositionMs: Long = -1L
)

@Serializable
data object WatchlistRoute

@Serializable
data object FavoritesRoute

@Serializable
data object WatchHistoryRoute

@Serializable
data object ContinueWatchingRoute

@Serializable
data object SettingsRoute

@Serializable
data object AboutRoute

@Serializable
data object SupportRoute

/** 1.9.0 (AnimeX theme): chat list (public room + watch rooms). */
@Serializable
data object CommunityChatRoute

/** 1.9.0 (AnimeX theme): the live public community chat room. */
@Serializable
data object ChatRoomRoute

/** 1.9.0 (AnimeX theme): Watch Together room list. */
@Serializable
data object WatchRoomsRoute

/** 1.9.0 (AnimeX theme): one Watch Together room. */
@Serializable
data class WatchRoomRoute(val roomId: String)

/** 1.9.0 (AnimeX theme): points Rewards & Shop. */
@Serializable
data object ShopRoute
