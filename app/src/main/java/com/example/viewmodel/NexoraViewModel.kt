package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreException
import com.example.data.location.ApproxLocationHelper
import com.example.data.model.BlockRecord
import com.example.data.model.DiscoverMode
import com.example.data.model.DiscoveryFilters
import com.example.data.model.FavoriteRecord
import com.example.data.model.LikeAction
import com.example.data.model.LikeRecord
import com.example.data.model.LookingFor
import com.example.data.model.MatchRecord
import com.example.data.model.NexoraConstants
import com.example.data.model.PublicProfile
import com.example.data.model.ReportReason
import com.example.data.model.ReportRecord
import com.example.data.model.ReportStatus
import com.example.data.model.ReportTargetType
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.data.repository.NexoraRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DiscoveryCardItem(
    val profile: PublicProfile,
    val distanceKm: Double?,
    val isOnline: Boolean,
    val isNew: Boolean,
    val isFavorite: Boolean,
    val mySwipeAction: LikeAction?,
)

data class MatchDisplayItem(
    val match: MatchRecord,
    val peerUid: String,
    val peerProfile: PublicProfile?,
    val unreadCount: Int,
)

class NexoraViewModel(
    val repository: NexoraRepository,
    val currentUserId: String,
    val userEmail: String,
    val isEmailVerified: Boolean,
) : ViewModel() {

    val isAdmin: Boolean =
        userEmail.equals(NexoraConstants.ADMIN_EMAIL, ignoreCase = true) && isEmailVerified

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _matchPopup = MutableStateFlow<PublicProfile?>(null)
    val matchPopup: StateFlow<PublicProfile?> = _matchPopup.asStateFlow()

    private val _filters = MutableStateFlow(DiscoveryFilters())
    val filters: StateFlow<DiscoveryFilters> = _filters.asStateFlow()

    private val _lastPassedProfile = MutableStateFlow<PublicProfile?>(null)
    val lastPassedProfile: StateFlow<PublicProfile?> = _lastPassedProfile.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _peerProfilesCache = MutableStateFlow<Map<String, PublicProfile>>(emptyMap())
    val peerProfilesCache: StateFlow<Map<String, PublicProfile>> = _peerProfilesCache.asStateFlow()

    private fun <T> safeState(
        flow: kotlinx.coroutines.flow.Flow<T>,
        fallbackMsg: String,
    ): StateFlow<UiState<T>> = flow
        .map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val fsError = error.unwrapFirestoreException()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            emit(UiState.Error(root.message ?: fallbackMsg))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val userAccountState: StateFlow<UiState<UserAccount?>> =
        safeState(repository.observeUserAccount(currentUserId), "Failed to load account settings")

    val myProfileState: StateFlow<UiState<PublicProfile?>> =
        safeState(repository.observeMyPublicProfile(currentUserId), "Failed to load your profile")

    val discoverRawState: StateFlow<UiState<List<PublicProfile>>> =
        safeState(repository.observeDiscoverableProfiles(currentUserId), "Failed to load nearby profiles")

    val outgoingLikesState: StateFlow<UiState<List<LikeRecord>>> =
        safeState(repository.observeOutgoingLikes(currentUserId), "Failed to load outgoing likes")

    val incomingLikesState: StateFlow<UiState<List<LikeRecord>>> =
        safeState(repository.observeIncomingLikes(currentUserId), "Failed to load incoming likes")

    val favoritesState: StateFlow<UiState<List<FavoriteRecord>>> =
        safeState(repository.observeFavorites(currentUserId), "Failed to load favorites")

    val blocksState: StateFlow<UiState<List<BlockRecord>>> =
        safeState(repository.observeBlocks(currentUserId), "Failed to load blocked accounts")

    val matchesRawState: StateFlow<UiState<List<MatchRecord>>> =
        safeState(repository.observeMatches(currentUserId), "Failed to load matches")

    val adminReportsState: StateFlow<UiState<List<ReportRecord>>> = if (isAdmin) {
        safeState(repository.observeAdminReports(currentUserId), "Failed to load moderation queue")
    } else {
        MutableStateFlow<UiState<List<ReportRecord>>>(UiState.Success(emptyList())).asStateFlow()
    }

    val discoverCardsState: StateFlow<UiState<List<DiscoveryCardItem>>> = combine(
        discoverRawState,
        myProfileState,
        outgoingLikesState,
        favoritesState,
        blocksState,
        filters,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val rawState = values[0] as UiState<List<PublicProfile>>
        @Suppress("UNCHECKED_CAST")
        val myState = values[1] as UiState<PublicProfile?>
        @Suppress("UNCHECKED_CAST")
        val likesState = values[2] as UiState<List<LikeRecord>>
        @Suppress("UNCHECKED_CAST")
        val favState = values[3] as UiState<List<FavoriteRecord>>
        @Suppress("UNCHECKED_CAST")
        val blockState = values[4] as UiState<List<BlockRecord>>
        val activeFilters = values[5] as DiscoveryFilters

        when (rawState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> rawState
            is UiState.Success -> {
                val me = (myState as? UiState.Success)?.data
                val likedMap = ((likesState as? UiState.Success)?.data ?: emptyList())
                    .associate { it.toUid to LikeAction.fromWire(it.action) }
                val favSet = ((favState as? UiState.Success)?.data ?: emptyList())
                    .map { it.targetUid }.toSet()
                val blockedSet = ((blockState as? UiState.Success)?.data ?: emptyList())
                    .map { it.blockedUid }.toSet()

                val nowMs = System.currentTimeMillis()
                val cards = rawState.data
                    .asSequence()
                    .filter { it.userId !in blockedSet }
                    .filter { it.age.toInt() in activeFilters.minAge..activeFilters.maxAge }
                    .filter {
                        when (activeFilters.genderFilter) {
                            LookingFor.MEN -> it.gender == "MAN"
                            LookingFor.WOMEN -> it.gender == "WOMAN"
                            LookingFor.BOTH -> true
                        }
                    }
                    .filter {
                        val interest = activeFilters.selectedInterest
                        interest.isNullOrBlank() || it.interests.any { tag -> tag.equals(interest, true) }
                    }
                    .filter {
                        val q = activeFilters.query.trim()
                        q.isEmpty() ||
                            it.displayName.contains(q, true) ||
                            it.city.contains(q, true) ||
                            it.bio.contains(q, true) ||
                            it.interests.any { tag -> tag.contains(q, true) }
                    }
                    .map { p ->
                        val distance = if (
                            me != null && me.hasLocation && p.hasLocation && p.showDistance
                        ) {
                            ApproxLocationHelper.approxDistanceKm(
                                me.approxLat, me.approxLng,
                                p.approxLat, p.approxLng,
                            )
                        } else null
                        val lastActiveMs = p.lastActiveAt?.toDate()?.time ?: 0L
                        val createdMs = p.createdAt?.toDate()?.time ?: 0L
                        val isOnline = p.showOnlineStatus && (nowMs - lastActiveMs) in 0..900_000L
                        val isNew = (nowMs - createdMs) in 0..604_800_000L
                        DiscoveryCardItem(
                            profile = p,
                            distanceKm = distance,
                            isOnline = isOnline,
                            isNew = isNew,
                            isFavorite = p.userId in favSet,
                            mySwipeAction = likedMap[p.userId],
                        )
                    }
                    .filter { card ->
                        card.distanceKm == null || card.distanceKm <= activeFilters.maxDistanceKm.toDouble()
                    }
                    .filter { card ->
                        when (activeFilters.mode) {
                            DiscoverMode.ALL -> true
                            DiscoverMode.ONLINE -> card.isOnline
                            DiscoverMode.RECENT -> {
                                val lastActiveMs = card.profile.lastActiveAt?.toDate()?.time ?: 0L
                                (nowMs - lastActiveMs) in 0..86_400_000L
                            }
                            DiscoverMode.NEW -> card.isNew
                        }
                    }
                    .sortedWith(
                        compareBy<DiscoveryCardItem> { it.distanceKm ?: Double.MAX_VALUE }
                            .thenByDescending { it.isOnline }
                            .thenByDescending { it.profile.lastActiveAt?.toDate()?.time ?: 0L }
                    )
                    .toList()

                UiState.Success(cards)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val matchDisplayState: StateFlow<UiState<List<MatchDisplayItem>>> = combine(
        matchesRawState,
        discoverRawState,
        peerProfilesCache,
        blocksState,
    ) { mState, dState, cache, bState ->
        when (mState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> mState
            is UiState.Success -> {
                val blockedSet = ((bState as? UiState.Success)?.data ?: emptyList())
                    .map { it.blockedUid }.toSet()
                val discoverMap = ((dState as? UiState.Success)?.data ?: emptyList())
                    .associateBy { it.userId }
                val list = mState.data.mapNotNull { match ->
                    val peerUid = match.memberUids.firstOrNull { it != currentUserId } ?: return@mapNotNull null
                    if (peerUid in blockedSet) return@mapNotNull null
                    val peer = discoverMap[peerUid] ?: cache[peerUid]
                    if (peer == null) {
                        ensurePeerLoaded(peerUid)
                    }
                    val unread = if (currentUserId == match.userAId) match.unreadCountA else match.unreadCountB
                    MatchDisplayItem(
                        match = match,
                        peerUid = peerUid,
                        peerProfile = peer,
                        unreadCount = unread.toInt(),
                    )
                }
                UiState.Success(list)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    init {
        viewModelScope.launch {
            repository.touchLastActive()
        }
    }

    private fun ensurePeerLoaded(peerUid: String) {
        if (_peerProfilesCache.value.containsKey(peerUid)) return
        viewModelScope.launch {
            val loaded = repository.getPublicProfile(peerUid)
            if (loaded != null) {
                _peerProfilesCache.value = _peerProfilesCache.value + (peerUid to loaded)
            }
        }
    }

    fun updateFilters(transform: (DiscoveryFilters) -> DiscoveryFilters) {
        _filters.value = transform(_filters.value)
    }

    fun resetFilters() {
        _filters.value = DiscoveryFilters()
    }

    fun refreshPresence() {
        viewModelScope.launch {
            _isRefreshing.value = true
            repository.touchLastActive()
            _isRefreshing.value = false
            _events.tryEmit("Nearby zone refreshed")
        }
    }

    fun dismissMatchPopup() {
        _matchPopup.value = null
    }

    fun emitMessage(msg: String) {
        _events.tryEmit(msg)
    }

    fun completeOnboarding(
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
        onDone: (Boolean, String?) -> Unit,
    ) {
        viewModelScope.launch {
            val result = repository.completeOnboarding(
                displayName = displayName,
                birthYear = birthYear,
                gender = gender,
                lookingFor = lookingFor,
                bio = bio,
                city = city,
                intention = intention,
                interests = interests,
                languages = languages,
                approxLat = approxLat,
                approxLng = approxLng,
                hasLocation = hasLocation,
                showDistance = showDistance,
                showOnlineStatus = showOnlineStatus,
                showAge = showAge,
                showCity = showCity,
                photoUrl = photoUrl,
            )
            result.fold(
                onSuccess = {
                    _events.tryEmit("Welcome to Nexora!")
                    onDone(true, null)
                },
                onFailure = { onDone(false, it.message ?: "Failed to save profile") },
            )
        }
    }

    fun updateProfile(fields: Map<String, Any>, successMsg: String = "Profile updated") {
        viewModelScope.launch {
            repository.updateProfileFields(fields).fold(
                onSuccess = { _events.tryEmit(successMsg) },
                onFailure = { _events.tryEmit(it.message ?: "Could not update profile") },
            )
        }
    }

    fun updatePreferences(fields: Map<String, Any>) {
        viewModelScope.launch {
            repository.updateAccountPreferences(fields).onFailure {
                _events.tryEmit(it.message ?: "Could not save setting")
            }
        }
    }

    fun likeOrPass(target: PublicProfile, action: LikeAction) {
        val me = (myProfileState.value as? UiState.Success)?.data ?: run {
            _events.tryEmit("Please complete your profile first.")
            return
        }
        viewModelScope.launch {
            repository.sendSwipe(me, target.userId, action).fold(
                onSuccess = { matched ->
                    if (action == LikeAction.PASS) {
                        _lastPassedProfile.value = target
                        _events.tryEmit("Passed on ${target.displayName}")
                    } else if (matched) {
                        _matchPopup.value = target
                        _events.tryEmit("It's a match with ${target.displayName}!")
                    } else {
                        _events.tryEmit("Liked ${target.displayName}")
                    }
                },
                onFailure = { _events.tryEmit(it.message ?: "Action failed") },
            )
        }
    }

    fun likeBackByUid(targetUid: String, fallbackProfile: PublicProfile? = null) {
        val me = (myProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.sendSwipe(me, targetUid, LikeAction.LIKE).fold(
                onSuccess = { matched ->
                    if (matched) {
                        val peer = fallbackProfile ?: repository.getPublicProfile(targetUid)
                        if (peer != null) _matchPopup.value = peer
                        _events.tryEmit("Mutual match created!")
                    } else {
                        _events.tryEmit("Like sent")
                    }
                },
                onFailure = { _events.tryEmit(it.message ?: "Could not send like") },
            )
        }
    }

    fun passByUid(targetUid: String) {
        val me = (myProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.sendSwipe(me, targetUid, LikeAction.PASS).onFailure {
                _events.tryEmit(it.message ?: "Could not pass")
            }
        }
    }

    fun undoLastPass() {
        val target = _lastPassedProfile.value ?: return
        viewModelScope.launch {
            repository.undoPass(target.userId).fold(
                onSuccess = {
                    _lastPassedProfile.value = null
                    _events.tryEmit("Restored ${target.displayName}")
                },
                onFailure = { _events.tryEmit(it.message ?: "Could not undo pass") },
            )
        }
    }

    fun toggleFavorite(profile: PublicProfile, isFavorite: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(profile, isFavorite).fold(
                onSuccess = {
                    _events.tryEmit(if (isFavorite) "Removed from favorites" else "Added to favorites")
                },
                onFailure = { _events.tryEmit(it.message ?: "Could not update favorite") },
            )
        }
    }

    fun unmatch(matchId: String) {
        viewModelScope.launch {
            repository.unmatch(matchId).fold(
                onSuccess = { _events.tryEmit("Unmatched successfully") },
                onFailure = { _events.tryEmit(it.message ?: "Could not unmatch") },
            )
        }
    }

    fun blockUser(targetUid: String, reason: String = "Blocked by user") {
        viewModelScope.launch {
            repository.blockUser(targetUid, reason).fold(
                onSuccess = { _events.tryEmit("Account blocked") },
                onFailure = { _events.tryEmit(it.message ?: "Could not block account") },
            )
        }
    }

    fun unblockUser(targetUid: String) {
        viewModelScope.launch {
            repository.unblockUser(targetUid).fold(
                onSuccess = { _events.tryEmit("Account unblocked") },
                onFailure = { _events.tryEmit(it.message ?: "Could not unblock account") },
            )
        }
    }

    fun submitReport(
        targetUid: String,
        targetType: ReportTargetType,
        targetRefId: String,
        reason: ReportReason,
        details: String,
    ) {
        viewModelScope.launch {
            repository.submitReport(targetUid, targetType, targetRefId, reason, details).fold(
                onSuccess = { _events.tryEmit("Report submitted for safety review") },
                onFailure = { _events.tryEmit(it.message ?: "Could not submit report") },
            )
        }
    }

    fun adminUpdateReport(reportId: String, status: ReportStatus, note: String) {
        viewModelScope.launch {
            repository.updateReportStatus(reportId, status, note).fold(
                onSuccess = { _events.tryEmit("Report updated to ${status.label}") },
                onFailure = { _events.tryEmit(it.message ?: "Failed to update report") },
            )
        }
    }

    fun adminSetSuspended(targetUid: String, suspended: Boolean) {
        viewModelScope.launch {
            repository.setUserSuspended(targetUid, suspended).fold(
                onSuccess = { _events.tryEmit(if (suspended) "Account suspended" else "Account reinstated") },
                onFailure = { _events.tryEmit(it.message ?: "Moderation action failed") },
            )
        }
    }

    fun adminSetVerified(targetUid: String, verified: Boolean) {
        viewModelScope.launch {
            repository.setProfileVerified(targetUid, verified).fold(
                onSuccess = { _events.tryEmit(if (verified) "Profile verified" else "Badge removed") },
                onFailure = { _events.tryEmit(it.message ?: "Verification update failed") },
            )
        }
    }

    fun deleteAccount(onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            repository.deleteAccountData().fold(
                onSuccess = { onComplete(true, null) },
                onFailure = { onComplete(false, it.message ?: "Could not delete account data") },
            )
        }
    }
}
