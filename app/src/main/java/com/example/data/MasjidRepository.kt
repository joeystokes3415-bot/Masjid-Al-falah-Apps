package com.example.data

import android.content.Context
import com.example.R
import com.example.auth.isCurrentUserBootstrapAdmin
import com.google.firebase.Firebase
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
import java.util.Locale

class MasjidRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk terlebih dahulu.")

    fun observeCurrentUserProfile(uid: String): Flow<UserProfile?> = observeUserProfile(uid)

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeMosqueConfig(): Flow<MosqueConfig?> = flow {
        val uid = requireUserId()
        val path = "mosque_config/main"
        emitAll(
            db.collection("mosque_config").document("main")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(MosqueConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeThreads(): Flow<List<ThreadPost>> = flow {
        val uid = requireUserId()
        val path = "threads"
        emitAll(
            db.collection("threads")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ThreadPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<ThreadPost> { it.pinned }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeUserLikeState(threadId: String, uid: String): Flow<Boolean> =
        db.collection("threads").document(threadId)
            .collection("likes").document(uid)
            .snapshots()
            .map { it.exists() }
            .catch { error ->
                logStreamError(error, OperationType.GET, "threads/$threadId/likes/$uid", uid)
                emit(false)
            }

    fun observeComments(threadId: String): Flow<List<ThreadComment>> = flow {
        val uid = requireUserId()
        val path = "threads/$threadId/comments"
        emitAll(
            db.collection("threads").document(threadId)
                .collection("comments")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ThreadComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAllUsersForDkm(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<UserProfile> { it.isDkmUser }
                                .thenBy { it.banned }
                                .thenBy { it.displayName.lowercase(Locale.getDefault()) }
                        )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeNearbyUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users?shareLocation=true"
        emitAll(
            db.collection("users")
                .whereEqualTo("shareLocation", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.latitude != null && it.longitude != null }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeNotifications(): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        val path = "notifications"
        emitAll(
            db.collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeDkmInvites(): Flow<List<DkmInvite>> = flow {
        val uid = requireUserId()
        val path = "dkm_invites"
        emitAll(
            db.collection("dkm_invites")
                .orderBy("addedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DkmInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun getUserProfileOnce(userId: String): Result<UserProfile?> {
        val path = "users/$userId"
        return try {
            requireUserId()
            val snap = db.collection("users").document(userId).get().await()
            val profile = if (snap.exists()) {
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun createUserProfile(
        usernameRaw: String,
        displayNameRaw: String,
        requestedRole: UserRole,
        selectedLabel: String,
        bioRaw: String
    ): Result<UserProfile> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val username = usernameRaw.trim().removePrefix("@")
        val usernameLower = username.lowercase(Locale.ROOT)
        val displayName = displayNameRaw.trim()
        val bio = bioRaw.trim().take(240)

        if (!username.matches(Regex("^[a-zA-Z0-9_.]{3,24}$"))) {
            return Result.failure(IllegalArgumentException("Username harus 3–24 karakter (huruf, angka, titik, atau garis bawah)."))
        }
        if (displayName.isEmpty() || displayName.length > 60) {
            return Result.failure(IllegalArgumentException("Nama lengkap wajib diisi (maks 60 karakter)."))
        }

        val isInvited = isCurrentUserEmailInvitedDkm()
        val effectiveRole = if (
            (requestedRole == UserRole.DKM && (isCurrentUserBootstrapAdmin() || isInvited)) ||
            isInvited
        ) {
            UserRole.DKM
        } else {
            UserRole.JAMAAH
        }
        val effectiveLabel = if (effectiveRole == UserRole.DKM) "DKM" else selectedLabel.take(30).ifBlank { "Jama'ah" }

        val userPath = "users/$uid"
        val usernamePath = "usernames/$usernameLower"
        return try {
            val existingUsername = db.collection("usernames").document(usernameLower).get().await()
            if (existingUsername.exists() && existingUsername.getString("userId") != uid) {
                return Result.failure(IllegalArgumentException("Username @$username sudah digunakan jama'ah lain."))
            }

            val profilePayload = mapOf(
                "userId" to uid,
                "username" to username,
                "usernameLower" to usernameLower,
                "displayName" to displayName,
                "role" to effectiveRole.key,
                "label" to effectiveLabel,
                "bio" to bio,
                "banned" to false,
                "banReason" to "",
                "postCount" to 0L,
                "verified" to false,
                "online" to true,
                "lastSeenAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val usernamePayload = mapOf(
                "userId" to uid,
                "username" to username,
                "createdAt" to FieldValue.serverTimestamp()
            )

            db.runBatch { batch ->
                batch.set(db.collection("users").document(uid), profilePayload)
                if (!existingUsername.exists()) {
                    batch.set(db.collection("usernames").document(usernameLower), usernamePayload)
                }
            }.await()

            Result.success(
                UserProfile(
                    id = uid,
                    userId = uid,
                    username = username,
                    usernameLower = usernameLower,
                    displayName = displayName,
                    role = effectiveRole.key,
                    label = effectiveLabel,
                    bio = bio,
                    banned = false,
                    postCount = 0L
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$userPath | $usernamePath")
            Result.failure(e)
        }
    }

    suspend fun updateOwnProfile(
        displayName: String,
        bio: String,
        label: String,
        role: String,
        avatarBase64: String? = null,
        updateAvatar: Boolean = false,
        currentUsernameLower: String? = null,
        newUsernameRaw: String? = null
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val cleanName = displayName.trim().take(60)
            if (cleanName.isEmpty()) {
                return Result.failure(IllegalArgumentException("Nama tidak boleh kosong."))
            }
            val safeLabel = if (role == UserRole.DKM.key && label == "DKM") "DKM"
            else if (JAMAAH_LABELS.contains(label)) label else "Jama'ah"

            val cleanUsername = newUsernameRaw?.trim()?.removePrefix("@")
            val newUsernameLower = cleanUsername?.lowercase(Locale.ROOT)
            val changingUsername = !cleanUsername.isNullOrEmpty() &&
                newUsernameLower != null &&
                newUsernameLower != currentUsernameLower?.lowercase(Locale.ROOT)

            if (cleanUsername != null && !cleanUsername.matches(Regex("^[a-zA-Z0-9_.]{3,24}$"))) {
                return Result.failure(
                    IllegalArgumentException("Username harus 3–24 karakter (huruf, angka, titik, atau garis bawah).")
                )
            }

            if (changingUsername && newUsernameLower != null) {
                val existingSnap = db.collection("usernames").document(newUsernameLower).get().await()
                if (existingSnap.exists() && existingSnap.getString("userId") != uid) {
                    return Result.failure(IllegalArgumentException("Username @$cleanUsername sudah digunakan pengguna lain."))
                }
            }

            val payload = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "bio" to bio.trim().take(240),
                "label" to safeLabel,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanUsername != null && newUsernameLower != null) {
                payload["username"] = cleanUsername
                payload["usernameLower"] = newUsernameLower
            }
            if (updateAvatar && avatarBase64 != null) {
                payload["avatarBase64"] = avatarBase64
            }

            val userRef = db.collection("users").document(uid)
            if (changingUsername && newUsernameLower != null) {
                val existingNewDoc = db.collection("usernames").document(newUsernameLower).get().await()
                db.runBatch { batch ->
                    batch.update(userRef, payload)
                    if (!existingNewDoc.exists()) {
                        batch.set(
                            db.collection("usernames").document(newUsernameLower),
                            mapOf(
                                "userId" to uid,
                                "username" to cleanUsername!!,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    if (!currentUsernameLower.isNullOrBlank()) {
                        batch.delete(db.collection("usernames").document(currentUsernameLower))
                    }
                }.await()
            } else {
                userRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePresence(online: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "online" to online,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserVerified(targetUserId: String, verified: Boolean): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "verified" to verified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createThread(
        author: UserProfile,
        category: String,
        description: String,
        media: EncodedMedia? = null,
        pinned: Boolean = false
    ): Result<Unit> {
        var path = "threads"
        return try {
            val uid = requireUserId()
            if (author.banned) {
                return Result.failure(IllegalStateException("Akun Anda sedang diblokir oleh DKM."))
            }
            val cleanDesc = description.trim()
            if (cleanDesc.isEmpty() || cleanDesc.length > 1500) {
                return Result.failure(IllegalArgumentException("Deskripsi harus 1–1500 karakter."))
            }
            val safeCategory = if (THREAD_CATEGORIES.contains(category)) category else "Umum"
            val docRef = db.collection("threads").document()
            path = docRef.path

            val payload = mutableMapOf<String, Any?>(
                "authorId" to uid,
                "authorUsername" to author.username,
                "authorName" to author.displayName,
                "authorRole" to author.role,
                "authorLabel" to author.label,
                "category" to safeCategory,
                "description" to cleanDesc,
                "mediaType" to (media?.mediaType ?: "none"),
                "mediaBase64" to media?.base64?.takeIf { it.isNotBlank() },
                "mediaLocalUri" to media?.localUri?.takeIf { it.isNotBlank() },
                "videoDurationSec" to media?.takeIf { it.mediaType == "video" }?.durationSec,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "pinned" to (pinned && author.isDkmUser),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val userRef = db.collection("users").document(uid)
            val notifRef = db.collection("notifications").document()
            val notifPayload = mapOf(
                "type" to "thread",
                "title" to "Postingan Baru · $safeCategory",
                "message" to "${author.displayName} (@${author.username}): ${cleanDesc.take(140)}",
                "authorId" to uid,
                "authorName" to author.displayName,
                "authorRole" to author.role,
                "threadId" to docRef.id,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.runBatch { batch ->
                batch.set(docRef, payload)
                batch.set(notifRef, notifPayload)
                batch.update(
                    userRef,
                    mapOf(
                        "postCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(threadId: String, currentlyLiked: Boolean): Result<Unit> {
        val path = "threads/$threadId/likes"
        return try {
            val uid = requireUserId()
            val threadRef = db.collection("threads").document(threadId)
            val likeRef = threadRef.collection("likes").document(uid)
            db.runBatch { batch ->
                if (currentlyLiked) {
                    batch.delete(likeRef)
                    batch.update(
                        threadRef,
                        mapOf(
                            "likesCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.set(
                        likeRef,
                        mapOf(
                            "userId" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.update(
                        threadRef,
                        mapOf(
                            "likesCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        threadId: String,
        author: UserProfile,
        textRaw: String
    ): Result<Unit> {
        val path = "threads/$threadId/comments"
        return try {
            val uid = requireUserId()
            if (author.banned) {
                return Result.failure(IllegalStateException("Akun Anda sedang diblokir oleh DKM."))
            }
            val cleanText = textRaw.trim()
            if (cleanText.isEmpty() || cleanText.length > 600) {
                return Result.failure(IllegalArgumentException("Komentar harus 1–600 karakter."))
            }
            val threadRef = db.collection("threads").document(threadId)
            val commentRef = threadRef.collection("comments").document()
            val payload = mapOf(
                "threadId" to threadId,
                "authorId" to uid,
                "authorUsername" to author.username,
                "authorName" to author.displayName,
                "authorRole" to author.role,
                "authorLabel" to author.label,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.runBatch { batch ->
                batch.set(commentRef, payload)
                batch.update(
                    threadRef,
                    mapOf(
                        "commentsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(threadId: String, commentId: String): Result<Unit> {
        val path = "threads/$threadId/comments/$commentId"
        return try {
            requireUserId()
            val threadRef = db.collection("threads").document(threadId)
            val commentRef = threadRef.collection("comments").document(commentId)
            db.runBatch { batch ->
                batch.delete(commentRef)
                batch.update(
                    threadRef,
                    mapOf(
                        "commentsCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteThread(threadId: String): Result<Unit> {
        val path = "threads/$threadId"
        return try {
            requireUserId()
            db.collection("threads").document(threadId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePinThread(threadId: String, newPinned: Boolean): Result<Unit> {
        val path = "threads/$threadId"
        return try {
            requireUserId()
            db.collection("threads").document(threadId).update(
                mapOf(
                    "pinned" to newPinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // DKM Admin Operations
    suspend fun setUserBanStatus(
        targetUserId: String,
        banned: Boolean,
        reason: String
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "banned" to banned,
                    "banReason" to if (banned) reason.trim().take(240) else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserRoleAndLabel(
        targetUserId: String,
        role: UserRole,
        label: String
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            val actorUid = requireUserId()
            val cleanLabel = label.trim().take(30).ifBlank { if (role == UserRole.DKM) "DKM" else "Jama'ah" }
            val userRef = db.collection("users").document(targetUserId)
            val adminRef = db.collection("admins").document(targetUserId)
            db.runBatch { batch ->
                batch.update(
                    userRef,
                    mapOf(
                        "role" to role.key,
                        "label" to cleanLabel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (role == UserRole.DKM) {
                    batch.set(
                        adminRef,
                        mapOf(
                            "userId" to targetUserId,
                            "grantedBy" to actorUid,
                            "grantedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.delete(adminRef)
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMosqueConfig(
        mosqueName: String,
        address: String,
        dailyAnnouncement: String,
        ramadhanTargetEpochMs: Long
    ): Result<Unit> {
        val path = "mosque_config/main"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "mosqueName" to mosqueName.trim().take(80).ifBlank { "Masjid Al-Falah Pertani" },
                "address" to address.trim().take(200).ifBlank { LocalPrefsState.DEFAULT_MOSQUE_ADDRESS },
                "dailyAnnouncement" to dailyAnnouncement.trim().take(400),
                "ramadhanTargetEpochMs" to ramadhanTargetEpochMs,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("mosque_config").document("main").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // DKM email invitation (additive: never removes existing DKM)
    suspend fun isCurrentUserEmailInvitedDkm(): Boolean {
        val user = auth.currentUser ?: return false
        if (!user.isEmailVerified) return false
        val emailLower = user.email?.trim()?.lowercase(Locale.ROOT) ?: return false
        return try {
            val snap = db.collection("dkm_invites").document(emailLower).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun promoteSelfIfInvitedDkm(profile: UserProfile): Result<Boolean> {
        if (profile.isDkmUser || profile.banned) return Result.success(false)
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val isEligible = isCurrentUserBootstrapAdmin() || isCurrentUserEmailInvitedDkm()
            if (!isEligible) return Result.success(false)
            db.collection("users").document(uid).update(
                mapOf(
                    "role" to UserRole.DKM.key,
                    "label" to "DKM",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun addDkmInviteByEmail(emailRaw: String, noteRaw: String): Result<Unit> {
        val emailLower = emailRaw.trim().lowercase(Locale.ROOT)
        if (!emailLower.matches(Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$"))) {
            return Result.failure(IllegalArgumentException("Format email tidak valid."))
        }
        val path = "dkm_invites/$emailLower"
        return try {
            val actorUid = requireUserId()
            val payload = mapOf(
                "emailLower" to emailLower,
                "displayNote" to noteRaw.trim().take(120),
                "addedBy" to actorUid,
                "addedAt" to FieldValue.serverTimestamp()
            )
            db.collection("dkm_invites").document(emailLower).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeDkmInvite(emailLower: String): Result<Unit> {
        val normalized = emailLower.trim().lowercase(Locale.ROOT)
        if (normalized == com.example.auth.BOOTSTRAP_DKM_EMAIL.lowercase(Locale.ROOT)) {
            return Result.failure(IllegalStateException("Admin DKM utama tidak dapat dihapus."))
        }
        val path = "dkm_invites/$normalized"
        return try {
            requireUserId()
            db.collection("dkm_invites").document(normalized).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // DKM-only Kajian notification broadcast
    suspend fun sendKajianNotification(
        author: UserProfile,
        titleRaw: String,
        messageRaw: String
    ): Result<Unit> {
        val path = "notifications"
        return try {
            val uid = requireUserId()
            if (!author.isDkmUser || author.banned) {
                return Result.failure(IllegalStateException("Hanya pengurus DKM aktif yang dapat mengirim pemberitahuan kajian."))
            }
            val title = titleRaw.trim().take(100)
            val message = messageRaw.trim().take(400)
            if (title.isEmpty() || message.isEmpty()) {
                return Result.failure(IllegalArgumentException("Judul dan isi pemberitahuan kajian wajib diisi."))
            }
            val docRef = db.collection("notifications").document()
            val payload = mapOf(
                "type" to "kajian",
                "title" to title,
                "message" to message,
                "authorId" to uid,
                "authorName" to author.displayName,
                "authorRole" to author.role,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // Opt-in location sharing update for the current user only
    suspend fun updateMyLocationSharing(
        shareLocation: Boolean,
        latitude: Double? = null,
        longitude: Double? = null,
        addressText: String = ""
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val payload = mutableMapOf<String, Any>(
                "shareLocation" to shareLocation,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (shareLocation && latitude != null && longitude != null) {
                payload["latitude"] = latitude
                payload["longitude"] = longitude
                payload["addressText"] = addressText.trim().take(240)
                payload["locationUpdatedAt"] = FieldValue.serverTimestamp()
            } else if (!shareLocation) {
                payload["addressText"] = ""
            }
            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun logStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
