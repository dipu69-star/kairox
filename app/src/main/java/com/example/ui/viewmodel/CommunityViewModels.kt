package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Anime
import com.example.data.model.CommunityPost
import com.example.data.model.PostComment
import com.example.data.remote.CatalogRepository
import com.example.data.remote.CommunityRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Feed: posts (pinned first, newest next), type filter, the user's votes. */
class CommunityViewModel(
    private val repository: CommunityRepository,
    val currentUserId: String
) : ViewModel() {

    val isSignedIn: Boolean get() = currentUserId.isNotBlank()

    private val _selectedType = MutableStateFlow<String?>(null)
    val selectedType: StateFlow<String?> = _selectedType.asStateFlow()

    val posts: StateFlow<List<CommunityPost>> = combine(
        repository.observePosts(),
        _selectedType
    ) { all, type ->
        if (type == null) all else all.filter { it.type == type }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** postId -> the signed-in user's vote (1 / -1); empty for guests. */
    val userVotes: StateFlow<Map<String, Long>> = repository.observeUserVotes(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    init {
        if (isSignedIn) {
            viewModelScope.launch { _isAdmin.value = repository.isAdmin(currentUserId) }
        }
    }

    fun selectType(type: String?) {
        _selectedType.value = type
    }

    fun vote(post: CommunityPost, direction: Int) {
        if (!isSignedIn) return
        viewModelScope.launch { repository.castVote(post.id, currentUserId, direction) }
    }

    fun deletePost(post: CommunityPost) {
        viewModelScope.launch { repository.deletePost(post.id) }
    }

    fun setPinned(post: CommunityPost, pinned: Boolean) {
        viewModelScope.launch { repository.setPinned(post.id, pinned) }
    }
}

/** Post detail: the post, its comments, and the user's own vote on it. */
class PostDetailViewModel(
    private val repository: CommunityRepository,
    val postId: String,
    val currentUserId: String
) : ViewModel() {

    val isSignedIn: Boolean get() = currentUserId.isNotBlank()

    val post: StateFlow<CommunityPost?> = repository.observePost(postId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val comments: StateFlow<List<PostComment>> = repository.observeComments(postId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val ownVote: StateFlow<Long> = combine(
        repository.observeUserVotes(currentUserId),
        post
    ) { votes, _ -> votes[postId] ?: 0L }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _sending = MutableStateFlow(false)
    val sending: StateFlow<Boolean> = _sending.asStateFlow()

    init {
        if (isSignedIn) {
            viewModelScope.launch { _isAdmin.value = repository.isAdmin(currentUserId) }
        }
    }

    fun vote(direction: Int) {
        if (!isSignedIn) return
        viewModelScope.launch { repository.castVote(postId, currentUserId, direction) }
    }

    fun addComment(body: String) {
        if (!isSignedIn || body.isBlank() || _sending.value) return
        viewModelScope.launch {
            _sending.value = true
            repository.addComment(postId, currentUserId, body)
            _sending.value = false
        }
    }

    fun deleteComment(comment: PostComment) {
        viewModelScope.launch { repository.deleteComment(postId, comment.id) }
    }

    fun deletePost() {
        viewModelScope.launch { repository.deletePost(postId) }
    }

    fun setPinned(pinned: Boolean) {
        viewModelScope.launch { repository.setPinned(postId, pinned) }
    }
}

/** Composer: catalog picker data + publish. */
class PostComposerViewModel(
    private val communityRepository: CommunityRepository,
    catalogRepository: CatalogRepository,
    val currentUserId: String
) : ViewModel() {

    val catalog: StateFlow<List<Anime>> = catalogRepository.observePublishedAnime(200L)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _publishing = MutableStateFlow(false)
    val publishing: StateFlow<Boolean> = _publishing.asStateFlow()

    fun publish(
        type: String,
        title: String,
        body: String,
        anime: Anime?,
        onDone: (Boolean) -> Unit
    ) {
        if (_publishing.value) return
        viewModelScope.launch {
            _publishing.value = true
            val result = communityRepository.createPost(
                uid = currentUserId,
                type = type,
                title = title,
                body = body,
                anime = anime
            )
            _publishing.value = false
            onDone(result.isSuccess)
        }
    }
}
