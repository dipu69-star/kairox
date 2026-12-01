package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/** The seven post types in this version of Community (no polls/matchups). */
val COMMUNITY_POST_TYPES: List<Pair<String, String>> = listOf(
    "general" to "General",
    "question" to "Question",
    "discussion" to "Discussion",
    "suggestion" to "Suggestion",
    "feedback" to "Feedback",
    "seasonal" to "Seasonal",
    "recommend" to "Recommend"
)

fun communityPostTypeLabel(type: String): String =
    COMMUNITY_POST_TYPES.firstOrNull { it.first == type }?.second ?: "General"

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String = "",
    val authorRole: String = "user",
    val type: String = "general",
    val title: String = "",
    val body: String = "",
    val animeId: String = "",
    val animeTitle: String = "",
    val posterUrl: String = "",
    val pinned: Boolean = false,
    val upCount: Long = 0L,
    val downCount: Long = 0L,
    val commentCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val score: Long get() = upCount - downCount
}

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String = "",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

/** One doc per user per post: postVotes/{postId}_{uid}. */
@Keep
@IgnoreExtraProperties
data class PostVote(
    @DocumentId val id: String = "",
    val postId: String = "",
    val userId: String = "",
    val value: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
