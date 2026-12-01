package com.example.data.remote

import com.example.data.model.Anime
import com.example.data.model.CommunityPost
import com.example.data.model.PostComment
import com.example.data.model.PostVote
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class AuthorIdentity(
    val name: String,
    val photoUrl: String
)

/**
 * Community data layer: posts, comments and votes.
 *
 * Collections (see the Firestore rules contract):
 *  - posts/{postId} (+ posts/{postId}/comments/{commentId})
 *  - postVotes/{postId}_{uid} — one doc per user per post
 *
 * Reads are public (guests included); writes require sign-in and are done by
 * the signed-in user's own identity. Vote/comment counts are kept exact with
 * transactions/batches using FieldValue.increment.
 */
class CommunityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {

    private fun <T> Flow<T>.reportErrors(path: String, op: OperationType): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            handleFirestoreError(firestoreError ?: error, op, path)
            throw error
        }

    /** Feed: pinned first, then newest — filtering by type happens client-side. */
    fun observePosts(): Flow<List<CommunityPost>> = flow {
        emitAll(
            db.collection("posts")
                .orderBy("pinned", Query.Direction.DESCENDING)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CommunityPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .reportErrors("posts", OperationType.LIST)
        )
    }

    fun observePost(postId: String): Flow<CommunityPost?> = flow {
        emitAll(
            db.collection("posts").document(postId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CommunityPost::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .reportErrors("posts/$postId", OperationType.GET)
        )
    }

    fun observeComments(postId: String): Flow<List<PostComment>> = flow {
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PostComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .reportErrors("posts/$postId/comments", OperationType.LIST)
        )
    }

    /** All of the user's votes as postId -> value (1 / -1), for feed badges. */
    fun observeUserVotes(uid: String): Flow<Map<String, Long>> = flow {
        if (uid.isBlank()) {
            emit(emptyMap())
            return@flow
        }
        emitAll(
            db.collection("postVotes")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PostVote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).associate { it.postId to it.value }
                }
                .reportErrors("postVotes", OperationType.LIST)
        )
    }

    /** True when an admins/{uid} doc exists (readable by its owner). */
    suspend fun isAdmin(uid: String): Boolean {
        if (uid.isBlank()) return false
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Display identity for new posts/comments: the users/{uid} profile doc
     * first, then the Firebase Auth profile, then a generic fallback —
     * never blank.
     */
    suspend fun authorIdentity(uid: String): AuthorIdentity {
        val profile = try {
            db.collection("users").document(uid).get().await()
                .toObject(UserProfile::class.java)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        val authUser = auth.currentUser?.takeIf { it.uid == uid }
        val name = profile?.displayName?.takeIf { it.isNotBlank() }
            ?: authUser?.displayName?.takeIf { it.isNotBlank() }
            ?: "KaiRox User"
        val photo = profile?.photoUrl?.takeIf { it.isNotBlank() }
            ?: authUser?.photoUrl?.toString().orEmpty()
        return AuthorIdentity(name, photo)
    }

    suspend fun createPost(
        uid: String,
        type: String,
        title: String,
        body: String,
        anime: Anime?
    ): Result<String> {
        return try {
            val identity = authorIdentity(uid)
            val post = CommunityPost(
                authorId = uid,
                authorName = identity.name,
                authorPhotoUrl = identity.photoUrl,
                authorRole = if (isAdmin(uid)) "admin" else "user",
                type = type,
                title = title.trim(),
                body = body.trim(),
                animeId = anime?.id.orEmpty(),
                animeTitle = anime?.title.orEmpty(),
                posterUrl = anime?.posterUrl.orEmpty()
            )
            val ref = db.collection("posts").add(post).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "posts")
            Result.failure(e)
        }
    }

    /**
     * Tapping an arrow: same direction again removes the vote, the opposite
     * direction switches it. Counts move in the same transaction.
     */
    suspend fun castVote(postId: String, uid: String, direction: Int): Result<Unit> {
        return try {
            val voteRef = db.collection("postVotes").document("${postId}_$uid")
            val postRef = db.collection("posts").document(postId)
            db.runTransaction { txn ->
                val current = txn.get(voteRef)
                    .takeIf { it.exists() }
                    ?.getLong("value")
                    ?.toInt() ?: 0
                val target = if (current == direction) 0 else direction
                var upDelta = 0L
                var downDelta = 0L
                if (current == 1) upDelta -= 1
                if (current == -1) downDelta -= 1
                if (target == 1) upDelta += 1
                if (target == -1) downDelta += 1
                if (upDelta != 0L) {
                    txn.update(postRef, "upCount", FieldValue.increment(upDelta))
                }
                if (downDelta != 0L) {
                    txn.update(postRef, "downCount", FieldValue.increment(downDelta))
                }
                if (target == 0) {
                    txn.delete(voteRef)
                } else {
                    txn.set(
                        voteRef,
                        PostVote(postId = postId, userId = uid, value = target.toLong())
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "postVotes")
            Result.failure(e)
        }
    }

    suspend fun addComment(postId: String, uid: String, body: String): Result<Unit> {
        return try {
            val identity = authorIdentity(uid)
            val postRef = db.collection("posts").document(postId)
            val commentRef = postRef.collection("comments").document()
            val batch = db.batch()
            batch.set(
                commentRef,
                PostComment(
                    authorId = uid,
                    authorName = identity.name,
                    authorPhotoUrl = identity.photoUrl,
                    body = body.trim()
                )
            )
            batch.update(postRef, "commentCount", FieldValue.increment(1))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "posts/$postId/comments")
            Result.failure(e)
        }
    }

    suspend fun deleteComment(postId: String, commentId: String): Result<Unit> {
        return try {
            val postRef = db.collection("posts").document(postId)
            val batch = db.batch()
            batch.delete(postRef.collection("comments").document(commentId))
            batch.update(postRef, "commentCount", FieldValue.increment(-1))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "posts/$postId/comments")
            Result.failure(e)
        }
    }

    suspend fun setPinned(postId: String, pinned: Boolean): Result<Unit> {
        return try {
            db.collection("posts").document(postId)
                .update(
                    mapOf(
                        "pinned" to pinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
            Result.failure(e)
        }
    }

    /** Deletes the post together with its comments and vote docs. */
    suspend fun deletePost(postId: String): Result<Unit> {
        return try {
            val postRef = db.collection("posts").document(postId)
            val comments = postRef.collection("comments").get().await()
            val votes = db.collection("postVotes")
                .whereEqualTo("postId", postId)
                .get()
                .await()
            val refs = comments.documents.map { it.reference } +
                votes.documents.map { it.reference }
            refs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            postRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "posts/$postId")
            Result.failure(e)
        }
    }
}
