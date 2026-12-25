package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.firebase.unwrapFirestoreException
import com.example.data.model.BlockRecord
import com.example.data.model.ChatMessage
import com.example.data.model.FavoriteRecord
import com.example.data.model.LikeAction
import com.example.data.model.LikeRecord
import com.example.data.model.MatchRecord
import com.example.data.model.MatchStatus
import com.example.data.model.MessageType
import com.example.data.model.PublicProfile
import com.example.data.model.ReportReason
import com.example.data.model.ReportRecord
import com.example.data.model.ReportStatus
import com.example.data.model.ReportTargetType
import com.example.data.model.UserAccount
import com.example.data.model.buildLikeId
import com.example.data.model.buildPairId
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NexoraRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.logAndRethrow(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val fsError = error.unwrapFirestoreException()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // ─── Realtime Streams ───

    fun observeUserAccount(uid: String): Flow<UserAccount?> = flow {
        require(uid.isNotBlank()) { "UID required" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .logAndRethrow(uid, OperationType.GET, path)
        )
    }

    fun observeMyPublicProfile(uid: String): Flow<PublicProfile?> = flow {
        require(uid.isNotBlank()) { "UID required" }
        val path = "publicProfiles/$uid"
        emitAll(
            db.collection("publicProfiles").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .logAndRethrow(uid, OperationType.GET, path)
        )
    }

    fun observeDiscoverableProfiles(uid: String): Flow<List<PublicProfile>> = flow {
        require(uid.isNotBlank()) { "UID required" }
        val path = "publicProfiles"
        emitAll(
            db.collection("publicProfiles")
                .whereEqualTo("discoverable", true)
                .whereEqualTo("suspended", false)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId != uid && it.age >= 18L }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeOutgoingLikes(uid: String): Flow<List<LikeRecord>> = flow {
        val path = "likes"
        emitAll(
            db.collection("likes")
                .whereEqualTo("fromUid", uid)
                .snapshots()
                .map { it.toObjects(LikeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeIncomingLikes(uid: String): Flow<List<LikeRecord>> = flow {
        val path = "likes"
        emitAll(
            db.collection("likes")
                .whereEqualTo("toUid", uid)
                .whereEqualTo("action", LikeAction.LIKE.wireValue)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LikeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeFavorites(uid: String): Flow<List<FavoriteRecord>> = flow {
        val path = "users/$uid/favorites"
        emitAll(
            db.collection("users").document(uid).collection("favorites")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FavoriteRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeBlocks(uid: String): Flow<List<BlockRecord>> = flow {
        val path = "users/$uid/blocks"
        emitAll(
            db.collection("users").document(uid).collection("blocks")
                .snapshots()
                .map { it.toObjects(BlockRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeMatches(uid: String): Flow<List<MatchRecord>> = flow {
        val path = "matches"
        emitAll(
            db.collection("matches")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == MatchStatus.ACTIVE.wireValue }
                        .sortedByDescending { it.lastMessageAt ?: it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeMessages(matchId: String, uid: String): Flow<List<ChatMessage>> = flow {
        val path = "matches/$matchId/messages"
        emitAll(
            db.collection("matches").document(matchId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeMatch(matchId: String, uid: String): Flow<MatchRecord?> = flow {
        val path = "matches/$matchId"
        emitAll(
            db.collection("matches").document(matchId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(MatchRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .logAndRethrow(uid, OperationType.GET, path)
        )
    }

    fun observeAdminReports(uid: String): Flow<List<ReportRecord>> = flow {
        val path = "reports"
        emitAll(
            db.collection("reports")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReportRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    suspend fun getPublicProfile(targetUid: String): PublicProfile? = try {
        requireUserId()
        if (targetUid.isBlank()) null
        else {
            val snap = db.collection("publicProfiles").document(targetUid).get().await()
            if (snap.exists()) snap.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            else null
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "publicProfiles/$targetUid")
        null
    }

    // ─── Onboarding & Profile Mutations ───

    suspend fun completeOnboarding(
        displayName: String,
        birthYear: Int,
        gender: String,
        lookingFor: String,
        bio: String,
        city: String,
        intention: String,
        interests: List<String>,
        languages: List<String>,
        approxLat: Double,
        approxLng: Double,
        hasLocation: Boolean,
        showDistance: Boolean,
        showOnlineStatus: Boolean,
        showAge: Boolean,
        showCity: Boolean,
        photoUrl: String?,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
            val age = currentYear - birthYear
            require(age in 18..120) { "You must be 18 or older to join Nexora." }
            require(birthYear in 1900..2008) { "Birth year must indicate an adult (18+)." }
            val cleanName = displayName.trim().take(40)
            require(cleanName.length >= 2) { "Display name must be at least 2 characters." }
            val cleanBio = bio.trim().take(300)
            val cleanCity = city.trim().take(60)
            val email = auth.currentUser?.email?.take(254).orEmpty()

            val userRef = db.collection("users").document(currentUid)
            val existingUser = userRef.get().await()
            if (!existingUser.exists()) {
                val userPayload = mapOf(
                    "userId" to currentUid,
                    "email" to email.ifBlank { null },
                    "ageVerified" to true,
                    "birthYear" to birthYear,
                    "termsAccepted" to true,
                    "privacyAccepted" to true,
                    "notifyMessages" to true,
                    "notifyMatches" to true,
                    "notifyLikes" to true,
                    "notifySecurity" to true,
                    "readReceiptsEnabled" to true,
                    "darkThemeEnabled" to true,
                    "onboardingCompleted" to true,
                    "accountStatus" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                userRef.set(userPayload).await()
            } else {
                userRef.update(
                    mapOf(
                        "ageVerified" to true,
                        "birthYear" to birthYear,
                        "termsAccepted" to true,
                        "privacyAccepted" to true,
                        "onboardingCompleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            val photos = listOfNotNull(photoUrl?.trim()?.take(500)?.takeIf { it.startsWith("https://") })
            val profileRef = db.collection("publicProfiles").document(currentUid)
            val existingProfile = profileRef.get().await()
            if (!existingProfile.exists()) {
                val profilePayload = mapOf(
                    "userId" to currentUid,
                    "displayName" to cleanName,
                    "age" to age,
                    "gender" to gender,
                    "lookingFor" to lookingFor,
                    "bio" to cleanBio,
                    "interests" to interests.take(12),
                    "intention" to intention,
                    "languages" to languages.take(8),
                    "city" to cleanCity,
                    "approxLat" to approxLat,
                    "approxLng" to approxLng,
                    "hasLocation" to hasLocation,
                    "showDistance" to showDistance,
                    "showOnlineStatus" to showOnlineStatus,
                    "showAge" to showAge,
                    "showCity" to showCity,
                    "discoverable" to true,
                    "photoUrls" to photos,
                    "verified" to false,
                    "suspended" to false,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                profileRef.set(profilePayload).await()
            } else {
                profileRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "age" to age,
                        "gender" to gender,
                        "lookingFor" to lookingFor,
                        "bio" to cleanBio,
                        "interests" to interests.take(12),
                        "intention" to intention,
                        "languages" to languages.take(8),
                        "city" to cleanCity,
                        "approxLat" to approxLat,
                        "approxLng" to approxLng,
                        "hasLocation" to hasLocation,
                        "showDistance" to showDistance,
                        "showOnlineStatus" to showOnlineStatus,
                        "showAge" to showAge,
                        "showCity" to showCity,
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(fields: Map<String, Any>): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "publicProfiles/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            val sanitized = fields.toMutableMap()
            sanitized.remove("userId")
            sanitized.remove("verified")
            sanitized.remove("suspended")
            sanitized.remove("createdAt")
            sanitized["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("publicProfiles").document(currentUid).update(sanitized).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAccountPreferences(fields: Map<String, Any>): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            val sanitized = fields.toMutableMap()
            sanitized.remove("userId")
            sanitized.remove("accountStatus")
            sanitized.remove("createdAt")
            sanitized["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("users").document(currentUid).update(sanitized).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun touchLastActive(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "publicProfiles/$uid"
        return try {
            db.collection("publicProfiles").document(uid)
                .update(
                    mapOf(
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best-effort presence update
            Result.success(Unit)
        }
    }

    // ─── Likes, Passes, Matches & Favorites ───

    /**
     * Records a LIKE or PASS. If LIKE and the target already liked the current user,
     * atomically checks and creates the mutual Match document.
     * Returns true if a mutual match was created.
     */
    suspend fun sendSwipe(
        myProfile: PublicProfile,
        targetUid: String,
        action: LikeAction,
    ): Result<Boolean> {
        val uid = auth.currentUser?.uid
        val likeId = buildLikeId(uid ?: "unauth", targetUid)
        val path = "likes/$likeId"
        return try {
            val currentUid = requireUserId()
            require(targetUid.isNotBlank() && targetUid != currentUid) { "Invalid target user." }

            val docRef = db.collection("likes").document(buildLikeId(currentUid, targetUid))
            val existing = docRef.get().await()
            val cleanName = myProfile.displayName.ifBlank { "Member" }.take(40)
            val photoUrl = myProfile.photoUrls.firstOrNull()?.take(500)
            val city = myProfile.city.take(60)
            val safeAge = myProfile.age.coerceIn(18L, 120L).toInt()

            if (!existing.exists()) {
                val payload = mapOf(
                    "fromUid" to currentUid,
                    "toUid" to targetUid,
                    "action" to action.wireValue,
                    "fromDisplayName" to cleanName,
                    "fromPhotoUrl" to photoUrl,
                    "fromAge" to safeAge,
                    "fromCity" to city.ifBlank { null },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val payload = mapOf(
                    "action" to action.wireValue,
                    "fromDisplayName" to cleanName,
                    "fromPhotoUrl" to photoUrl,
                    "fromAge" to safeAge,
                    "fromCity" to city.ifBlank { null },
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.update(payload).await()
            }

            if (action == LikeAction.LIKE) {
                val reverseDoc = db.collection("likes")
                    .document(buildLikeId(targetUid, currentUid))
                    .get()
                    .await()
                if (reverseDoc.exists() && reverseDoc.getString("action") == LikeAction.LIKE.wireValue) {
                    val matchId = buildPairId(currentUid, targetUid)
                    val matchRef = db.collection("matches").document(matchId)
                    val matchSnap = matchRef.get().await()
                    if (!matchSnap.exists()) {
                        val (userA, userB) = if (currentUid < targetUid) currentUid to targetUid else targetUid to currentUid
                        matchRef.set(
                            mapOf(
                                "memberUids" to listOf(userA, userB),
                                "userAId" to userA,
                                "userBId" to userB,
                                "status" to MatchStatus.ACTIVE.wireValue,
                                "lastMessageText" to "",
                                "lastMessageSenderId" to "",
                                "unreadCountA" to 0,
                                "unreadCountB" to 0,
                                "typingA" to false,
                                "typingB" to false,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        ).await()
                    }
                    return Result.success(true)
                }
            }
            Result.success(false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun undoPass(targetUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "likes/${buildLikeId(uid ?: "unauth", targetUid)}"
        return try {
            val currentUid = requireUserId()
            db.collection("likes").document(buildLikeId(currentUid, targetUid)).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(profile: PublicProfile, isCurrentlyFavorite: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauth"}/favorites/${profile.userId}"
        return try {
            val currentUid = requireUserId()
            val ref = db.collection("users").document(currentUid)
                .collection("favorites").document(profile.userId)
            if (isCurrentlyFavorite) {
                ref.delete().await()
            } else {
                val payload = mapOf(
                    "targetUid" to profile.userId,
                    "displayName" to profile.displayName.ifBlank { "Member" }.take(40),
                    "photoUrl" to profile.photoUrls.firstOrNull()?.take(500),
                    "age" to profile.age.coerceIn(18L, 120L).toInt(),
                    "city" to profile.city.take(60).ifBlank { null },
                    "createdAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun unmatch(matchId: String): Result<Unit> {
        val path = "matches/$matchId"
        return try {
            requireUserId()
            db.collection("matches").document(matchId)
                .update(
                    mapOf(
                        "status" to MatchStatus.UNMATCHED.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp(),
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

    // ─── Messaging ───

    suspend fun sendMessage(
        match: MatchRecord,
        text: String,
        type: MessageType = MessageType.TEXT,
    ): Result<Unit> {
        val path = "matches/${match.id}/messages"
        return try {
            val currentUid = requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty()) { "Message cannot be empty." }
            require(match.status == MatchStatus.ACTIVE.wireValue) { "Conversation is no longer active." }

            val msgRef = db.collection("matches").document(match.id)
                .collection("messages").document()
            msgRef.set(
                mapOf(
                    "matchId" to match.id,
                    "senderId" to currentUid,
                    "memberUids" to match.memberUids,
                    "type" to type.wireValue,
                    "text" to cleanText,
                    "deliveryStatus" to "SENT",
                    "deleted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            val isSenderA = currentUid == match.userAId
            val matchUpdate = mutableMapOf<String, Any>(
                "lastMessageText" to cleanText.take(300),
                "lastMessageSenderId" to currentUid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isSenderA) {
                matchUpdate["unreadCountB"] = FieldValue.increment(1L)
                matchUpdate["typingA"] = false
            } else {
                matchUpdate["unreadCountA"] = FieldValue.increment(1L)
                matchUpdate["typingB"] = false
            }
            db.collection("matches").document(match.id).update(matchUpdate).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendPhotoMessage(
        match: MatchRecord,
        imageUrl: String,
        caption: String = "",
    ): Result<Unit> {
        val path = "matches/${match.id}/messages"
        return try {
            val currentUid = requireUserId()
            val cleanUrl = imageUrl.trim()
            require(cleanUrl.startsWith("https://") && cleanUrl.length in 10..500) {
                "Please enter a valid HTTPS image URL (max 500 characters)."
            }
            require(match.status == MatchStatus.ACTIVE.wireValue) { "Conversation is no longer active." }
            val cleanCaption = caption.trim().take(280).ifBlank { "Shared a photo" }

            val msgRef = db.collection("matches").document(match.id)
                .collection("messages").document()
            msgRef.set(
                mapOf(
                    "matchId" to match.id,
                    "senderId" to currentUid,
                    "memberUids" to match.memberUids,
                    "type" to MessageType.PHOTO.wireValue,
                    "text" to cleanCaption,
                    "mediaUrl" to cleanUrl,
                    "deliveryStatus" to "SENT",
                    "deleted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            val isSenderA = currentUid == match.userAId
            val matchUpdate = mutableMapOf<String, Any>(
                "lastMessageText" to "Photo: $cleanCaption".take(300),
                "lastMessageSenderId" to currentUid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isSenderA) {
                matchUpdate["unreadCountB"] = FieldValue.increment(1L)
                matchUpdate["typingA"] = false
            } else {
                matchUpdate["unreadCountA"] = FieldValue.increment(1L)
                matchUpdate["typingB"] = false
            }
            db.collection("matches").document(match.id).update(matchUpdate).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markConversationRead(match: MatchRecord, messages: List<ChatMessage>): Result<Unit> {
        val path = "matches/${match.id}"
        return try {
            val currentUid = requireUserId()
            val isUserA = currentUid == match.userAId
            val currentUnread = if (isUserA) match.unreadCountA else match.unreadCountB
            if (currentUnread > 0L) {
                val field = if (isUserA) "unreadCountA" else "unreadCountB"
                db.collection("matches").document(match.id)
                    .update(mapOf(field to 0, "updatedAt" to FieldValue.serverTimestamp()))
                    .await()
            }
            val unreadFromPeer = messages.filter {
                it.senderId != currentUid && it.deliveryStatus != "READ" && it.id.isNotBlank()
            }
            for (msg in unreadFromPeer.take(20)) {
                db.collection("matches").document(match.id)
                    .collection("messages").document(msg.id)
                    .update(
                        mapOf(
                            "deliveryStatus" to "READ",
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setTyping(match: MatchRecord, isTyping: Boolean): Result<Unit> {
        val path = "matches/${match.id}"
        return try {
            val currentUid = requireUserId()
            val field = if (currentUid == match.userAId) "typingA" else "typingB"
            db.collection("matches").document(match.id)
                .update(mapOf(field to isTyping, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun deleteMessage(matchId: String, messageId: String): Result<Unit> {
        val path = "matches/$matchId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("matches").document(matchId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "deleted" to true,
                        "text" to "",
                        "updatedAt" to FieldValue.serverTimestamp(),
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

    // ─── Safety, Block & Report ───

    suspend fun blockUser(blockedUid: String, reason: String = "Blocked by user"): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauth"}/blocks/$blockedUid"
        return try {
            val currentUid = requireUserId()
            db.collection("users").document(currentUid)
                .collection("blocks").document(blockedUid)
                .set(
                    mapOf(
                        "blockedUid" to blockedUid,
                        "reason" to reason.take(200),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockedUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauth"}/blocks/$blockedUid"
        return try {
            val currentUid = requireUserId()
            db.collection("users").document(currentUid)
                .collection("blocks").document(blockedUid)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        targetUid: String,
        targetType: ReportTargetType,
        targetRefId: String,
        reason: ReportReason,
        details: String,
    ): Result<Unit> {
        val path = "reports"
        return try {
            val currentUid = requireUserId()
            val ref = db.collection("reports").document()
            val payload = mapOf(
                "reporterId" to currentUid,
                "targetUid" to targetUid,
                "targetType" to targetType.wireValue,
                "targetRefId" to targetRefId.take(200).ifBlank { null },
                "reason" to reason.wireValue,
                "details" to details.trim().take(500),
                "status" to ReportStatus.OPEN.wireValue,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ─── Admin Moderation ───

    suspend fun updateReportStatus(
        reportId: String,
        status: ReportStatus,
        note: String,
    ): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            val payload = mapOf(
                "status" to status.wireValue,
                "moderatorNote" to note.trim().take(500).ifBlank { null },
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("reports").document(reportId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserSuspended(targetUid: String, suspended: Boolean): Result<Unit> {
        val path = "publicProfiles/$targetUid"
        return try {
            requireUserId()
            db.collection("publicProfiles").document(targetUid)
                .update(
                    mapOf(
                        "suspended" to suspended,
                        "discoverable" to !suspended,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            db.collection("users").document(targetUid)
                .update(
                    mapOf(
                        "accountStatus" to if (suspended) "SUSPENDED" else "ACTIVE",
                        "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun setProfileVerified(targetUid: String, verified: Boolean): Result<Unit> {
        val path = "publicProfiles/$targetUid"
        return try {
            requireUserId()
            db.collection("publicProfiles").document(targetUid)
                .update(
                    mapOf(
                        "verified" to verified,
                        "updatedAt" to FieldValue.serverTimestamp(),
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

    // ─── Account Deletion (Play Policy Mandatory) ───

    suspend fun deleteAccountData(): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauth"}"
        return try {
            val currentUid = requireUserId()
            // Remove subcollections (favorites, blocks)
            val favs = db.collection("users").document(currentUid).collection("favorites").get().await()
            favs.documents.forEach { it.reference.delete().await() }
            val blocks = db.collection("users").document(currentUid).collection("blocks").get().await()
            blocks.documents.forEach { it.reference.delete().await() }
            // Remove outgoing likes
            val likes = db.collection("likes").whereEqualTo("fromUid", currentUid).get().await()
            likes.documents.forEach { it.reference.delete().await() }
            // Delete public profile & private user account doc
            db.collection("publicProfiles").document(currentUid).delete().await()
            db.collection("users").document(currentUid).delete().await()
            // Delete Firebase Auth account if recent login permits
            try {
                auth.currentUser?.delete()?.await()
            } catch (_: Exception) {
                // If re-auth is required for Auth user deletion, data is already removed.
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
