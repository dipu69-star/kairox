package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Anime
import com.example.data.model.COMMUNITY_BUILDER_TYPES
import com.example.data.model.CommunityPost
import com.example.data.model.PostComment
import com.example.data.model.TierRow
import com.example.data.model.builderFieldMap
import com.example.data.remote.CatalogRepository
import com.example.data.remote.CommunityRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Feed sort: NEWEST keeps the query order (pinned first, then newest);
 *  TOP ranks by score, newest first on ties (pinned is not forced first). */
enum class FeedSort { NEWEST, TOP }

/** Feed: posts (pinned first, newest next), type filter, the user's votes. */
class CommunityViewModel(
    private val repository: CommunityRepository,
    val currentUserId: String
) : ViewModel() {

    val isSignedIn: Boolean get() = currentUserId.isNotBlank()

    private val _selectedType = MutableStateFlow<String?>(null)
    val selectedType: StateFlow<String?> = _selectedType.asStateFlow()

    private val _sort = MutableStateFlow(FeedSort.NEWEST)
    val sort: StateFlow<FeedSort> = _sort.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val rawPosts: StateFlow<List<CommunityPost>> = repository.observePosts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val posts: StateFlow<List<CommunityPost>> = combine(
        rawPosts,
        _selectedType,
        _sort
    ) { all, type, sort ->
        val filtered = if (type == null) all else all.filter { it.type == type }
        when (sort) {
            FeedSort.NEWEST -> filtered
            FeedSort.TOP -> filtered.sortedWith(
                compareByDescending<CommunityPost> { it.score }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * postId -> the signed-in user's vote (1 / -1); empty for guests.
     * Follows the feed's post ids because the rules only allow reading
     * each own vote doc directly (collection list is denied).
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val userVotes: StateFlow<Map<String, Long>> = rawPosts
        .map { list -> list.map { it.id } }
        .distinctUntilChanged()
        .flatMapLatest { ids -> repository.observeUserVotes(currentUserId, ids) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** postId -> the signed-in user's poll/matchup choice; empty for guests. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val userPollVotes: StateFlow<Map<String, String>> = rawPosts
        .map { list ->
            list.filter { it.type in COMMUNITY_BUILDER_TYPES }.map { it.id }
        }
        .distinctUntilChanged()
        .flatMapLatest { ids -> repository.observeUserPollVotes(currentUserId, ids) }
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

    fun setSort(sort: FeedSort) {
        _sort.value = sort
    }

    /**
     * Pull-to-refresh: the feed is a live Firestore listener, so there is
     * no fetch to redo — the gesture re-reads the current snapshot state
     * and shows the indicator briefly so the user sees it register.
     */
    fun refresh() {
        if (_refreshing.value) return
        viewModelScope.launch {
            _refreshing.value = true
            delay(600L)
            _refreshing.value = false
        }
    }

    fun vote(post: CommunityPost, direction: Int) {
        if (!isSignedIn) return
        viewModelScope.launch { repository.castVote(post.id, currentUserId, direction) }
    }

    /** Poll / matchup vote from the feed card (tap own choice again to remove it). */
    fun builderVote(post: CommunityPost, choice: String) {
        if (!isSignedIn) return
        val fieldMap = post.builderFieldMap()
        if (fieldMap.isEmpty()) return
        viewModelScope.launch { repository.castBuilderVote(post.id, currentUserId, choice, fieldMap) }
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

    val ownVote: StateFlow<Long> = repository.observeUserVote(postId, currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    /** The signed-in user's poll/matchup choice on this post, if any. */
    val ownPollChoice: StateFlow<String?> = repository.observeUserPollVote(postId, currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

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

    /** Poll / matchup vote on this post (tap own choice again to remove it). */
    fun builderVote(choice: String) {
        if (!isSignedIn) return
        val current = post.value ?: return
        val fieldMap = current.builderFieldMap()
        if (fieldMap.isEmpty()) return
        viewModelScope.launch { repository.castBuilderVote(postId, currentUserId, choice, fieldMap) }
    }

    /** Ids of the comments on this post the signed-in user has liked. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val likedCommentIds: StateFlow<Set<String>> = comments
        .map { list -> list.map { it.id } }
        .distinctUntilChanged()
        .flatMapLatest { ids ->
            repository.observeLikedComments(postId, currentUserId, ids)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun addComment(body: String) {
        if (!isSignedIn || body.isBlank() || _sending.value) return
        viewModelScope.launch {
            _sending.value = true
            repository.addComment(postId, currentUserId, body)
            _sending.value = false
        }
    }

    /** One-level reply: [parent] is always a top-level comment. */
    fun addReply(parent: PostComment, body: String) {
        if (!isSignedIn || body.isBlank() || _sending.value) return
        viewModelScope.launch {
            _sending.value = true
            repository.addComment(postId, currentUserId, body, parentId = parent.id)
            _sending.value = false
        }
    }

    fun toggleCommentLike(comment: PostComment) {
        if (!isSignedIn) return
        viewModelScope.launch {
            repository.toggleCommentLike(postId, comment.id, currentUserId)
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

    /** Non-null while the composer is editing an existing post. */
    private val _editingPost = MutableStateFlow<CommunityPost?>(null)
    val editingPost: StateFlow<CommunityPost?> = _editingPost.asStateFlow()

    /** Loads the post being edited (edit route carries only its id). */
    fun beginEdit(postId: String) {
        if (postId.isBlank() || _editingPost.value?.id == postId) return
        viewModelScope.launch {
            _editingPost.value = communityRepository.observePost(postId).firstOrNull()
        }
    }

    fun publish(
        type: String,
        title: String,
        body: String,
        anime: Anime?,
        pollOptions: List<String> = emptyList(),
        matchupA: Anime? = null,
        matchupB: Anime? = null,
        tierRows: List<TierRow> = emptyList(),
        clearAttachment: Boolean = false,
        onDone: (Boolean) -> Unit
    ) {
        if (_publishing.value) return
        viewModelScope.launch {
            _publishing.value = true
            val editing = _editingPost.value
            val result = if (editing != null) {
                communityRepository.updatePost(
                    postId = editing.id,
                    type = type,
                    title = title,
                    body = body,
                    anime = anime,
                    clearAttachment = clearAttachment,
                    pollOptions = pollOptions,
                    tierRows = tierRows
                )
            } else {
                communityRepository.createPost(
                    uid = currentUserId,
                    type = type,
                    title = title,
                    body = body,
                    anime = anime,
                    pollOptions = pollOptions,
                    matchupA = matchupA,
                    matchupB = matchupB,
                    tierRows = tierRows
                ).map { Unit }
            }
            _publishing.value = false
            onDone(result.isSuccess)
        }
    }
}
