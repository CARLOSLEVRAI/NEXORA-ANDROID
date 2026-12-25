package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class Gender(val wireValue: String, val label: String) {
    MAN("MAN", "Man"),
    WOMAN("WOMAN", "Woman");

    companion object {
        fun fromWire(raw: String?): Gender = entries.firstOrNull { it.wireValue == raw } ?: MAN
    }
}

enum class LookingFor(val wireValue: String, val label: String) {
    MEN("MEN", "Men"),
    WOMEN("WOMEN", "Women"),
    BOTH("BOTH", "Both");

    companion object {
        fun fromWire(raw: String?): LookingFor = entries.firstOrNull { it.wireValue == raw } ?: BOTH
    }
}

enum class Intention(val wireValue: String, val label: String) {
    RELATIONSHIP("RELATIONSHIP", "Long-term"),
    DATING("DATING", "Dating"),
    FRIENDS("FRIENDS", "Friends"),
    CASUAL("CASUAL", "Casual"),
    UNSURE("UNSURE", "Still figuring out");

    companion object {
        fun fromWire(raw: String?): Intention = entries.firstOrNull { it.wireValue == raw } ?: DATING
    }
}

enum class LikeAction(val wireValue: String) {
    LIKE("LIKE"),
    PASS("PASS");

    companion object {
        fun fromWire(raw: String?): LikeAction = entries.firstOrNull { it.wireValue == raw } ?: PASS
    }
}

enum class MatchStatus(val wireValue: String) {
    ACTIVE("ACTIVE"),
    UNMATCHED("UNMATCHED");

    companion object {
        fun fromWire(raw: String?): MatchStatus = entries.firstOrNull { it.wireValue == raw } ?: ACTIVE
    }
}

enum class MessageType(val wireValue: String) {
    TEXT("TEXT"),
    PHOTO("PHOTO"),
    VOICE("VOICE");

    companion object {
        fun fromWire(raw: String?): MessageType = entries.firstOrNull { it.wireValue == raw } ?: TEXT
    }
}

enum class DeliveryStatus(val wireValue: String) {
    SENT("SENT"),
    READ("READ");

    companion object {
        fun fromWire(raw: String?): DeliveryStatus = entries.firstOrNull { it.wireValue == raw } ?: SENT
    }
}

enum class ReportTargetType(val wireValue: String, val label: String) {
    PROFILE("PROFILE", "Profile"),
    MESSAGE("MESSAGE", "Message"),
    IMAGE("IMAGE", "Image");

    companion object {
        fun fromWire(raw: String?): ReportTargetType = entries.firstOrNull { it.wireValue == raw } ?: PROFILE
    }
}

enum class ReportReason(val wireValue: String, val label: String) {
    SPAM("SPAM", "Spam or scam"),
    HARASSMENT("HARASSMENT", "Harassment or hate"),
    MINOR_CONCERN("MINOR_CONCERN", "Suspected minor (<18)"),
    FAKE_ACCOUNT("FAKE_ACCOUNT", "Fake or impersonation"),
    INAPPROPRIATE_MEDIA("INAPPROPRIATE_MEDIA", "Inappropriate image"),
    NON_CONSENSUAL("NON_CONSENSUAL", "Non-consensual content"),
    OTHER("OTHER", "Other safety concern");

    companion object {
        fun fromWire(raw: String?): ReportReason = entries.firstOrNull { it.wireValue == raw } ?: OTHER
    }
}

enum class ReportStatus(val wireValue: String, val label: String) {
    OPEN("OPEN", "Open"),
    REVIEWED("REVIEWED", "Reviewed"),
    ACTION_TAKEN("ACTION_TAKEN", "Action Taken"),
    DISMISSED("DISMISSED", "Dismissed");

    companion object {
        fun fromWire(raw: String?): ReportStatus = entries.firstOrNull { it.wireValue == raw } ?: OPEN
    }
}

enum class DiscoverMode(val label: String) {
    ALL("Nearby"),
    ONLINE("Online"),
    RECENT("Recent"),
    NEW("New"),
}

data class DiscoveryFilters(
    val query: String = "",
    val minAge: Int = 18,
    val maxAge: Int = 65,
    val maxDistanceKm: Int = 100,
    val genderFilter: LookingFor = LookingFor.BOTH,
    val selectedInterest: String? = null,
    val mode: DiscoverMode = DiscoverMode.ALL,
)

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val ageVerified: Boolean = false,
    val birthYear: Long = 1995L,
    val termsAccepted: Boolean = false,
    val privacyAccepted: Boolean = false,
    val notifyMessages: Boolean = true,
    val notifyMatches: Boolean = true,
    val notifyLikes: Boolean = true,
    val notifySecurity: Boolean = true,
    val readReceiptsEnabled: Boolean = true,
    val darkThemeEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val accountStatus: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val age: Long = 18L,
    val gender: String = "MAN",
    val lookingFor: String = "BOTH",
    val bio: String = "",
    val interests: List<String> = emptyList(),
    val intention: String = "DATING",
    val languages: List<String> = emptyList(),
    val city: String = "",
    val approxLat: Double = 0.0,
    val approxLng: Double = 0.0,
    val hasLocation: Boolean = false,
    val showDistance: Boolean = true,
    val showOnlineStatus: Boolean = true,
    val showAge: Boolean = true,
    val showCity: Boolean = true,
    val discoverable: Boolean = true,
    val photoUrls: List<String> = emptyList(),
    val verified: Boolean = false,
    val suspended: Boolean = false,
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LikeRecord(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val action: String = "LIKE",
    val fromDisplayName: String = "",
    val fromPhotoUrl: String = "",
    val fromAge: Long = 18L,
    val fromCity: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FavoriteRecord(
    @DocumentId val id: String = "",
    val targetUid: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val age: Long = 18L,
    val city: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BlockRecord(
    @DocumentId val id: String = "",
    val blockedUid: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MatchRecord(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val userAId: String = "",
    val userBId: String = "",
    val status: String = "ACTIVE",
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    val lastMessageAt: Timestamp? = null,
    val unreadCountA: Long = 0L,
    val unreadCountB: Long = 0L,
    val typingA: Boolean = false,
    val typingB: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val matchId: String = "",
    val senderId: String = "",
    val memberUids: List<String> = emptyList(),
    val type: String = "TEXT",
    val text: String = "",
    val mediaUrl: String = "",
    val voiceDurationSec: Long = 0L,
    val deliveryStatus: String = "SENT",
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ReportRecord(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetUid: String = "",
    val targetType: String = "PROFILE",
    val targetRefId: String = "",
    val reason: String = "SPAM",
    val details: String = "",
    val status: String = "OPEN",
    val moderatorNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

object NexoraConstants {
    val INTEREST_OPTIONS = listOf(
        "Coffee", "Travel", "Music", "Fitness", "Art", "Cooking",
        "Hiking", "Movies", "Tech", "Photography", "Reading", "Nightlife",
    )
    val LANGUAGE_OPTIONS = listOf(
        "English", "Spanish", "French", "Arabic", "German", "Italian",
        "Portuguese", "Japanese",
    )
    const val ADMIN_EMAIL = "topupdz16@gmail.com"
}

fun buildPairId(uid1: String, uid2: String): String =
    if (uid1 < uid2) "${uid1}_${uid2}" else "${uid2}_${uid1}"

fun buildLikeId(fromUid: String, toUid: String): String = "${fromUid}_${toUid}"
