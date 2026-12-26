package com.example.data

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

enum class UserRole(val key: String, val displayName: String) {
    JAMAAH("jamaah", "Jama'ah"),
    DKM("dkm", "Pengurus DKM");

    companion object {
        fun fromKey(raw: String?): UserRole =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: JAMAAH
    }
}

val JAMAAH_LABELS = listOf(
    "Jama'ah",
    "Remaja Masjid",
    "Ustadz",
    "Donatur"
)

val ALL_USER_LABELS = listOf(
    "DKM",
    "Ustadz",
    "Remaja Masjid",
    "Donatur",
    "Jama'ah"
)

val THREAD_CATEGORIES = listOf(
    "Umum",
    "Kajian",
    "Kegiatan",
    "Ramadhan",
    "Pengumuman"
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val displayName: String = "",
    val role: String = "jamaah",
    val label: String = "Jama'ah",
    val bio: String = "",
    val avatarBase64: String? = null,
    val banned: Boolean = false,
    val banReason: String = "",
    val postCount: Long = 0L,
    val shareLocation: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val addressText: String = "",
    val locationUpdatedAt: Timestamp? = null,
    val verified: Boolean = false,
    val online: Boolean = false,
    val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isDkmUser: Boolean get() = role == UserRole.DKM.key

    fun isCurrentlyOnline(nowMs: Long = System.currentTimeMillis(), maxIdleMs: Long = 15 * 60 * 1000L): Boolean {
        if (!online) return false
        val seenMs = lastSeenAt?.toDate()?.time ?: return online
        return (nowMs - seenMs) <= maxIdleMs
    }
}

@Keep
@IgnoreExtraProperties
data class DkmInvite(
    @DocumentId val id: String = "",
    val emailLower: String = "",
    val displayNote: String = "",
    val addedBy: String = "",
    @ServerTimestamp val addedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val type: String = "thread",
    val title: String = "",
    val message: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorRole: String = "jamaah",
    val threadId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ThreadPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorName: String = "",
    val authorRole: String = "jamaah",
    val authorLabel: String = "Jama'ah",
    val category: String = "Umum",
    val description: String = "",
    val mediaType: String = "none",
    val mediaBase64: String? = null,
    val mediaLocalUri: String? = null,
    val videoDurationSec: Long = 0L,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ThreadComment(
    @DocumentId val id: String = "",
    val threadId: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorName: String = "",
    val authorRole: String = "jamaah",
    val authorLabel: String = "Jama'ah",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MosqueConfig(
    @DocumentId val id: String = "",
    val mosqueName: String = "Masjid Al-Falah Pertani",
    val address: String = LocalPrefsState.DEFAULT_MOSQUE_ADDRESS,
    val dailyAnnouncement: String = "Selamat datang di aplikasi resmi Masjid Al-Falah Pertani. Mari makmurkan sholat berjamaah dan jaga ukhuwah.",
    val ramadhanTargetEpochMs: Long = 1771372800000L, // Updated dynamically by PrayerCalculator default if past
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PrayerTimeItem(
    val id: String,
    val name: String,
    val arabicName: String,
    val hour: Int,
    val minute: Int,
    val isNext: Boolean = false,
    val isPassed: Boolean = false,
    val reminderCapable: Boolean = true
) {
    val formattedTime: String
        get() = String.format("%02d:%02d", hour, minute)
}

data class RamadhanCountdown(
    val isRamadhanActive: Boolean,
    val targetLabel: String,
    val subLabel: String,
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long,
    val ramadhanYearHijri: Int
)

data class QiblaState(
    val qiblaBearingDeg: Double = 295.15,
    val deviceAzimuthDeg: Float = 0f,
    val distanceKm: Double = 7916.0,
    val isAligned: Boolean = false,
    val hasCompassSensor: Boolean = true,
    val needsCalibration: Boolean = false,
    val latitude: Double = LocalPrefsState.DEFAULT_LAT,
    val longitude: Double = LocalPrefsState.DEFAULT_LON,
    val locationLabel: String = LocalPrefsState.DEFAULT_LOCATION_LABEL
)

data class QuranSurahSummary(
    val number: Int,
    val nameArabic: String,
    val englishName: String,
    val indonesianMeaning: String,
    val numberOfAyahs: Int,
    val revelationType: String
)

data class QuranAyah(
    val numberInSurah: Int,
    val globalNumber: Int,
    val arabicText: String,
    val translationId: String,
    val audioUrl: String
)

data class QuranSurahDetail(
    val summary: QuranSurahSummary,
    val ayahs: List<QuranAyah>,
    val isOfflineFallback: Boolean = false
)

data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val isPreparing: Boolean = false,
    val currentSurahNumber: Int = 0,
    val currentSurahName: String = "",
    val currentAyahNumber: Int = 0,
    val reciterName: String = "Mishary Rashid Alafasy",
    val errorMessage: String? = null
)
