package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AppNotification
import com.example.data.AppPreferences
import com.example.data.AudioPlaybackState
import com.example.data.DkmInvite
import com.example.data.EncodedMedia
import com.example.data.LocalPrefsState
import com.example.data.MasjidRepository
import com.example.data.MediaUtils
import com.example.data.MosqueConfig
import com.example.data.PrayerTimeItem
import com.example.data.QiblaState
import com.example.data.QuranAudioPlayer
import com.example.data.QuranRepository
import com.example.data.QuranSurahDetail
import com.example.data.QuranSurahSummary
import com.example.data.RamadhanCountdown
import com.example.data.ThreadComment
import com.example.data.ThreadPost
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.friendlyFirestoreMessage
import com.example.prayer.AdzanAlarmHelper
import com.example.prayer.LocationAddressHelper
import com.example.prayer.PrayerCalculator
import com.example.prayer.QiblaSensorManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.abs

@OptIn(ExperimentalCoroutinesApi::class)
class MasjidViewModel(
    private val appContext: Context,
    private val currentUserId: String,
    private val repository: MasjidRepository,
    private val preferences: AppPreferences,
    private val sensorManager: QiblaSensorManager,
    private val quranRepository: QuranRepository = QuranRepository(),
    private val quranAudioPlayer: QuranAudioPlayer = QuranAudioPlayer(appContext)
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // Al-Qur'an Digital states
    private val _surahListState = MutableStateFlow<UiState<List<QuranSurahSummary>>>(UiState.Loading)
    val surahListState: StateFlow<UiState<List<QuranSurahSummary>>> = _surahListState.asStateFlow()

    private val _activeSurahState = MutableStateFlow<UiState<QuranSurahDetail>>(UiState.Loading)
    val activeSurahState: StateFlow<UiState<QuranSurahDetail>> = _activeSurahState.asStateFlow()

    val audioState: StateFlow<AudioPlaybackState> = quranAudioPlayer.state

    val localPrefs: StateFlow<LocalPrefsState> = preferences.prefsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = LocalPrefsState()
        )

    private val nowTicker: StateFlow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000L)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = System.currentTimeMillis()
    )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeCurrentUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(friendlyFirestoreMessage(error, "Gagal memuat profil.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val mosqueConfig: StateFlow<MosqueConfig> =
        repository.observeMosqueConfig()
            .map { it ?: MosqueConfig(ramadhanTargetEpochMs = PrayerCalculator.defaultNextRamadhanTargetEpochMs()) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(MosqueConfig(ramadhanTargetEpochMs = PrayerCalculator.defaultNextRamadhanTargetEpochMs()))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = MosqueConfig(ramadhanTargetEpochMs = PrayerCalculator.defaultNextRamadhanTargetEpochMs())
            )

    val threadsState: StateFlow<UiState<List<ThreadPost>>> =
        repository.observeThreads()
            .map<List<ThreadPost>, UiState<List<ThreadPost>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(friendlyFirestoreMessage(error, "Gagal memuat Threads jama'ah.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val allUsersState: StateFlow<UiState<List<UserProfile>>> = profileState
        .flatMapLatest { state ->
            val profile = (state as? UiState.Success)?.data
            if (profile?.isDkmUser == true) {
                repository.observeAllUsersForDkm()
                    .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        emit(UiState.Error(friendlyFirestoreMessage(error, "Gagal memuat daftar jama'ah.")))
                    }
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications()
            .map<List<AppNotification>, UiState<List<AppNotification>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(friendlyFirestoreMessage(error, "Gagal memuat notifikasi.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val unreadNotificationsCount: StateFlow<Int> = combine(notificationsState, localPrefs) { nState, prefs ->
        val list = (nState as? UiState.Success)?.data ?: return@combine 0
        list.count { (it.createdAt?.toDate()?.time ?: 0L) > prefs.lastReadNotifEpochMs }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = 0
    )

    val nearbyUsersState: StateFlow<UiState<List<UserProfile>>> =
        repository.observeNearbyUsers()
            .map<List<UserProfile>, UiState<List<UserProfile>>> { users ->
                val sorted = users.sortedBy { u ->
                    val lat = u.latitude ?: LocalPrefsState.DEFAULT_LAT
                    val lon = u.longitude ?: LocalPrefsState.DEFAULT_LON
                    LocationAddressHelper.calculateDistanceKm(
                        LocalPrefsState.DEFAULT_LAT,
                        LocalPrefsState.DEFAULT_LON,
                        lat,
                        lon
                    )
                }
                UiState.Success(sorted)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(friendlyFirestoreMessage(error, "Gagal memuat lokasi jama'ah sekitar.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val dkmInvitesState: StateFlow<UiState<List<DkmInvite>>> = profileState
        .flatMapLatest { state ->
            val profile = (state as? UiState.Success)?.data
            if (profile?.isDkmUser == true) {
                repository.observeDkmInvites()
                    .map<List<DkmInvite>, UiState<List<DkmInvite>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        emit(UiState.Error(friendlyFirestoreMessage(error, "Gagal memuat daftar undangan DKM.")))
                    }
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(emptyList())
        )

    val prayerSchedule: StateFlow<List<PrayerTimeItem>> = combine(localPrefs, nowTicker) { prefs, nowMs ->
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        PrayerCalculator.calculateDailySchedule(prefs.latitude, prefs.longitude, cal)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = PrayerCalculator.calculateDailySchedule(
            LocalPrefsState.DEFAULT_LAT,
            LocalPrefsState.DEFAULT_LON
        )
    )

    val nextPrayerCountdown: StateFlow<Pair<PrayerTimeItem, String>> = combine(prayerSchedule, nowTicker) { list, nowMs ->
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        PrayerCalculator.calculateNextPrayerCountdown(list, cal)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = PrayerCalculator.calculateNextPrayerCountdown(
            PrayerCalculator.calculateDailySchedule(
                LocalPrefsState.DEFAULT_LAT,
                LocalPrefsState.DEFAULT_LON
            )
        )
    )

    val ramadhanCountdown: StateFlow<RamadhanCountdown> = combine(mosqueConfig, prayerSchedule, nowTicker) { config, schedule, nowMs ->
        PrayerCalculator.calculateRamadhanCountdown(
            configuredTargetMs = config.ramadhanTargetEpochMs,
            schedule = schedule,
            nowMs = nowMs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = PrayerCalculator.calculateRamadhanCountdown(
            configuredTargetMs = null,
            schedule = emptyList()
        )
    )

    val qiblaState: StateFlow<QiblaState> = combine(sensorManager.compassFlow, localPrefs) { compass, prefs ->
        val bearing = PrayerCalculator.calculateQiblaBearing(prefs.latitude, prefs.longitude)
        val distance = PrayerCalculator.calculateDistanceToKaabaKm(prefs.latitude, prefs.longitude)
        var diff = abs((compass.azimuthDeg - bearing.toFloat()))
        if (diff > 180f) diff = 360f - diff
        QiblaState(
            qiblaBearingDeg = bearing,
            deviceAzimuthDeg = compass.azimuthDeg,
            distanceKm = distance,
            isAligned = compass.hasSensor && diff <= 5f,
            hasCompassSensor = compass.hasSensor,
            needsCalibration = compass.needsCalibration,
            latitude = prefs.latitude,
            longitude = prefs.longitude,
            locationLabel = prefs.locationLabel
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = QiblaState()
    )

    init {
        viewModelScope.launch {
            localPrefs.collect { prefs ->
                val schedule = PrayerCalculator.calculateDailySchedule(prefs.latitude, prefs.longitude)
                AdzanAlarmHelper.syncAlarms(appContext, schedule, prefs.adzanEnabledMap)
            }
        }
        viewModelScope.launch {
            var checkedUid: String? = null
            profileState.collect { state ->
                val profile = (state as? UiState.Success)?.data
                if (profile != null && !profile.isDkmUser && !profile.banned && checkedUid != profile.userId) {
                    checkedUid = profile.userId
                    val promoted = repository.promoteSelfIfInvitedDkm(profile).getOrNull() ?: false
                    if (promoted) {
                        _messages.tryEmit("Selamat! Akun Anda telah aktif sebagai Pengurus DKM.")
                    }
                }
            }
        }
        loadQuranCatalog()
        loadSurah(1)
    }

    // --- Al-Qur'an Digital Functions ---
    fun loadQuranCatalog() {
        viewModelScope.launch {
            _surahListState.value = UiState.Loading
            val res = quranRepository.getSurahList()
            res.fold(
                onSuccess = { _surahListState.value = UiState.Success(it) },
                onFailure = { _surahListState.value = UiState.Success(quranRepository.fallbackSurahList()) }
            )
        }
    }

    fun loadSurah(surahNumber: Int) {
        viewModelScope.launch {
            // Immediately show offline fallback if available while refreshing from API
            quranRepository.fallbackDetail(surahNumber)?.let {
                _activeSurahState.value = UiState.Success(it)
            } ?: run {
                _activeSurahState.value = UiState.Loading
            }
            val res = quranRepository.getSurahDetail(surahNumber)
            res.fold(
                onSuccess = { _activeSurahState.value = UiState.Success(it) },
                onFailure = {
                    val fb = quranRepository.fallbackDetail(surahNumber)
                    if (fb != null) {
                        _activeSurahState.value = UiState.Success(fb)
                    } else {
                        _activeSurahState.value = UiState.Error(
                            "Tidak dapat memuat Surah $surahNumber. Periksa koneksi internet Anda."
                        )
                    }
                }
            )
        }
    }

    fun playSurahAyah(surah: QuranSurahDetail, ayahNumber: Int) {
        quranAudioPlayer.playSurahFromAyah(surah, ayahNumber, localPrefs.value.adzanVolume.coerceAtLeast(0.5f))
    }

    fun toggleQuranAudio() {
        val currentSurah = (_activeSurahState.value as? UiState.Success)?.data
        quranAudioPlayer.togglePlayPause(currentSurah, localPrefs.value.adzanVolume.coerceAtLeast(0.5f))
    }

    fun nextQuranAyah() {
        quranAudioPlayer.nextAyah(localPrefs.value.adzanVolume.coerceAtLeast(0.5f))
    }

    fun previousQuranAyah() {
        quranAudioPlayer.previousAyah(localPrefs.value.adzanVolume.coerceAtLeast(0.5f))
    }

    fun stopQuranAudio() {
        quranAudioPlayer.stop()
    }

    fun saveQuranBookmark(surah: QuranSurahDetail, ayahNumber: Int) {
        viewModelScope.launch {
            preferences.setQuranBookmark(surah.summary.number, surah.summary.englishName, ayahNumber)
            _messages.tryEmit("Penanda disimpan: QS. ${surah.summary.englishName} ayat $ayahNumber")
        }
    }

    // --- Muadzin & Adzan Controls ---
    fun setMuadzin(name: String) {
        viewModelScope.launch {
            preferences.setMuadzin(name)
            _messages.tryEmit("Muadzin diubah ke $name.")
        }
    }

    fun setAdzanVolume(volume: Float) {
        viewModelScope.launch {
            preferences.setAdzanVolume(volume)
        }
    }

    fun sendTestAdzanNotification() {
        val next = nextPrayerCountdown.value.first
        quranAudioPlayer.playTestAdzanChime(localPrefs.value.adzanVolume)
        AdzanAlarmHelper.showAdzanNotification(
            context = appContext,
            prayerName = next.name,
            prayerTime = next.formattedTime,
            isTest = true
        )
        _messages.tryEmit("Tes suara & notifikasi adzan (${localPrefs.value.muadzinName}).")
    }

    // --- Firestore Community / Auth / DKM Functions ---
    private val authorProfileCache = mutableMapOf<String, StateFlow<UserProfile?>>()

    fun observeAuthorProfile(userId: String): StateFlow<UserProfile?> {
        if (userId.isBlank()) return MutableStateFlow(null)
        return authorProfileCache.getOrPut(userId) {
            repository.observeUserProfile(userId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(null)
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(10_000L),
                    initialValue = null
                )
        }
    }

    fun observeLikeState(threadId: String): Flow<Boolean> =
        repository.observeUserLikeState(threadId, currentUserId)

    fun observeComments(threadId: String): Flow<UiState<List<ThreadComment>>> =
        repository.observeComments(threadId)
            .map<List<ThreadComment>, UiState<List<ThreadComment>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(friendlyFirestoreMessage(error, "Gagal memuat komentar.")))
            }

    fun createUserProfile(
        username: String,
        displayName: String,
        requestedRole: UserRole,
        selectedLabel: String,
        bio: String,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createUserProfile(
                usernameRaw = username,
                displayNameRaw = displayName,
                requestedRole = requestedRole,
                selectedLabel = selectedLabel,
                bioRaw = bio
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _messages.tryEmit("Selamat datang, @${it.username}!")
                    onSuccess()
                },
                onFailure = {
                    val msg = it.message ?: friendlyFirestoreMessage(it, "Gagal menyimpan profil.")
                    onError(msg)
                }
            )
        }
    }

    fun updateProfile(
        profile: UserProfile,
        newUsername: String,
        displayName: String,
        bio: String,
        label: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateOwnProfile(
                displayName = displayName,
                bio = bio,
                label = label,
                role = profile.role,
                currentUsernameLower = profile.usernameLower.ifBlank { profile.username.lowercase() },
                newUsernameRaw = newUsername
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _messages.tryEmit("Profil & username berhasil diperbarui.")
                    onDone()
                },
                onFailure = {
                    _messages.tryEmit(it.message ?: friendlyFirestoreMessage(it, "Gagal memperbarui profil."))
                }
            )
        }
    }

    fun setPresenceOnline(online: Boolean) {
        viewModelScope.launch {
            repository.updatePresence(online)
        }
    }

    suspend fun setPresenceOfflineNow() {
        repository.updatePresence(false)
    }

    fun setUserVerified(targetUserId: String, verified: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.setUserVerified(targetUserId, verified)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _messages.tryEmit(
                        if (verified) "Centang biru berhasil diberikan."
                        else "Centang biru dicabut."
                    )
                },
                onFailure = {
                    _messages.tryEmit(it.message ?: friendlyFirestoreMessage(it, "Gagal memperbarui status centang biru."))
                }
            )
        }
    }

    fun updateAvatarFromUri(profile: UserProfile, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val encoded = MediaUtils.compressAvatarToBase64(appContext, uri)
            if (encoded == null) {
                _isBusy.value = false
                _messages.tryEmit("Gagal memproses foto profil.")
                return@launch
            }
            val result = repository.updateOwnProfile(
                displayName = profile.displayName,
                bio = profile.bio,
                label = profile.label,
                role = profile.role,
                avatarBase64 = encoded,
                updateAvatar = true
            )
            _isBusy.value = false
            result.fold(
                onSuccess = { _messages.tryEmit("Foto profil diperbarui.") },
                onFailure = { _messages.tryEmit(friendlyFirestoreMessage(it, "Gagal mengunggah foto profil.")) }
            )
        }
    }

    fun createThread(
        author: UserProfile,
        category: String,
        description: String,
        media: EncodedMedia?,
        pinned: Boolean,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createThread(author, category, description, media, pinned)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _messages.tryEmit("Thread berhasil dipublikasikan.")
                    onDone()
                },
                onFailure = {
                    _messages.tryEmit(it.message ?: friendlyFirestoreMessage(it, "Gagal mengirim thread."))
                }
            )
        }
    }

    fun publishStarterMosquePosts(author: UserProfile) {
        if (!author.isDkmUser) return
        viewModelScope.launch {
            _isBusy.value = true
            val kajianImg = MediaUtils.compressDrawableToBase64(appContext, R.drawable.img_thread_kajian, 640)
            val courtyardImg = MediaUtils.compressDrawableToBase64(appContext, R.drawable.img_thread_gotongroyong, 640)

            val r1 = repository.createThread(
                author = author,
                category = "Pengumuman",
                description = "Alhamdulillah kajian rutin Ba'da Ashar di Masjid Al-Falah Pertani dihadiri puluhan jama'ah. Mari lanjutkan bersama pada kajian Ba'da Maghrib pekan depan.",
                media = kajianImg?.let { EncodedMedia("image", it) },
                pinned = true
            )
            val r2 = repository.createThread(
                author = author,
                category = "Kegiatan",
                description = "Kerja bakti pembersihan serambi dan tempat wudhu Masjid Al-Falah Pertani berlangsung lancar bersama remaja masjid dan jama'ah.",
                media = courtyardImg?.let { EncodedMedia("image", it) },
                pinned = false
            )
            _isBusy.value = false
            if (r1.isSuccess && r2.isSuccess) {
                _messages.tryEmit("Pengumuman awal masjid berhasil dipublikasikan.")
            } else {
                _messages.tryEmit("Sebagian pengumuman gagal dipublikasikan.")
            }
        }
    }

    fun toggleLike(threadId: String, currentlyLiked: Boolean) {
        viewModelScope.launch {
            val result = repository.toggleLike(threadId, currentlyLiked)
            result.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it, "Gagal menyukai postingan."))
            }
        }
    }

    fun addComment(threadId: String, author: UserProfile, text: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val result = repository.addComment(threadId, author, text)
            result.fold(
                onSuccess = { onDone() },
                onFailure = {
                    _messages.tryEmit(it.message ?: friendlyFirestoreMessage(it, "Gagal mengirim komentar."))
                }
            )
        }
    }

    fun deleteComment(threadId: String, commentId: String) {
        viewModelScope.launch {
            val result = repository.deleteComment(threadId, commentId)
            result.fold(
                onSuccess = { _messages.tryEmit("Komentar dihapus.") },
                onFailure = { _messages.tryEmit(friendlyFirestoreMessage(it, "Gagal menghapus komentar.")) }
            )
        }
    }

    fun deleteThread(threadId: String) {
        viewModelScope.launch {
            val result = repository.deleteThread(threadId)
            result.fold(
                onSuccess = { _messages.tryEmit("Thread berhasil dihapus.") },
                onFailure = { _messages.tryEmit(friendlyFirestoreMessage(it, "Gagal menghapus thread.")) }
            )
        }
    }

    fun togglePinThread(threadId: String, currentPinned: Boolean) {
        viewModelScope.launch {
            val result = repository.togglePinThread(threadId, !currentPinned)
            result.fold(
                onSuccess = {
                    _messages.tryEmit(if (!currentPinned) "Thread disematkan di atas." else "Sematkan dilepas.")
                },
                onFailure = {
                    _messages.tryEmit(friendlyFirestoreMessage(it, "Gagal mengubah pin thread."))
                }
            )
        }
    }

    fun setUserBanStatus(targetUserId: String, banned: Boolean, reason: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.setUserBanStatus(targetUserId, banned, reason)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _messages.tryEmit(
                        if (banned) "Akun jama'ah berhasil diblokir (banned)."
                        else "Blokir akun jama'ah berhasil dicabut."
                    )
                },
                onFailure = {
                    _messages.tryEmit(friendlyFirestoreMessage(it, "Gagal memperbarui status banned."))
                }
            )
        }
    }

    fun updateUserRoleAndLabel(targetUserId: String, role: UserRole, label: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateUserRoleAndLabel(targetUserId, role, label)
            _isBusy.value = false
            result.fold(
                onSuccess = { _messages.tryEmit("Peran & label jama'ah berhasil diperbarui.") },
                onFailure = { _messages.tryEmit(friendlyFirestoreMessage(it, "Gagal memperbarui label jama'ah.")) }
            )
        }
    }

    fun saveMosqueConfig(
        mosqueName: String,
        address: String,
        dailyAnnouncement: String,
        ramadhanTargetEpochMs: Long,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveMosqueConfig(
                mosqueName = mosqueName,
                address = address,
                dailyAnnouncement = dailyAnnouncement,
                ramadhanTargetEpochMs = ramadhanTargetEpochMs
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _messages.tryEmit("Informasi masjid & countdown Ramadhan diperbarui.")
                    onDone()
                },
                onFailure = { _messages.tryEmit(friendlyFirestoreMessage(it, "Gagal menyimpan pengaturan masjid.")) }
            )
        }
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch { preferences.setDarkMode(enabled) }
    }

    fun toggleAdzanReminder(prayerId: String, enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAdzanEnabled(prayerId, enabled)
            val label = prayerId.replaceFirstChar { it.uppercase() }
            _messages.tryEmit(
                if (enabled) "Pengingat adzan $label diaktifkan."
                else "Pengingat adzan $label dinonaktifkan."
            )
        }
    }

    fun updateLocationFromGps() {
        val loc = sensorManager.getLastKnownLocation()
        if (loc == null) {
            _messages.tryEmit("Sinyal GPS belum tersedia. Menggunakan lokasi Masjid Al-Falah Pertani.")
            return
        }
        viewModelScope.launch {
            val label = String.format("GPS (%.4f, %.4f)", loc.latitude, loc.longitude)
            preferences.setLocation(loc.latitude, loc.longitude, label, usingGps = true)
            _messages.tryEmit("Lokasi diperbarui dari GPS perangkat.")
        }
    }

    fun resetDefaultLocation() {
        viewModelScope.launch {
            preferences.resetDefaultLocation()
            _messages.tryEmit("Lokasi dikembalikan ke Pertani, Jakarta Selatan.")
        }
    }

    fun markNotificationsRead() {
        viewModelScope.launch {
            preferences.setLastReadNotifEpochMs(System.currentTimeMillis())
        }
    }

    fun sendKajianNotification(
        author: UserProfile,
        title: String,
        message: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.sendKajianNotification(author, title, message)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    AdzanAlarmHelper.showAdzanNotification(
                        context = appContext,
                        prayerName = title.trim().ifBlank { "Info Kajian" },
                        prayerTime = "Masjid Al-Falah",
                        isTest = true
                    )
                    _messages.tryEmit("Notifikasi kajian berhasil dikirim ke semua jama'ah.")
                    onDone()
                },
                onFailure = {
                    _messages.tryEmit(it.message ?: friendlyFirestoreMessage(it, "Gagal mengirim notifikasi kajian."))
                }
            )
        }
    }

    fun addDkmInviteByEmail(email: String, note: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addDkmInviteByEmail(email, note)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _messages.tryEmit("Email DKM baru ditambahkan. DKM lama tetap aktif.")
                    onDone()
                },
                onFailure = {
                    _messages.tryEmit(it.message ?: friendlyFirestoreMessage(it, "Gagal menambahkan email DKM."))
                }
            )
        }
    }

    fun removeDkmInvite(emailLower: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.removeDkmInvite(emailLower)
            _isBusy.value = false
            result.fold(
                onSuccess = { _messages.tryEmit("Undangan DKM dihapus.") },
                onFailure = { _messages.tryEmit(it.message ?: friendlyFirestoreMessage(it, "Gagal menghapus undangan DKM.")) }
            )
        }
    }

    fun toggleShareMyLocation(enabled: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            if (!enabled) {
                val res = repository.updateMyLocationSharing(shareLocation = false)
                _isBusy.value = false
                res.fold(
                    onSuccess = { _messages.tryEmit("Berbagi lokasi dinonaktifkan.") },
                    onFailure = { _messages.tryEmit(friendlyFirestoreMessage(it, "Gagal menonaktifkan lokasi.")) }
                )
                return@launch
            }
            val loc = sensorManager.getLastKnownLocation()
            val lat = loc?.latitude ?: LocalPrefsState.DEFAULT_LAT
            val lon = loc?.longitude ?: LocalPrefsState.DEFAULT_LON
            val streetAddress = LocationAddressHelper.resolveFullStreetAddress(appContext, lat, lon)
            val res = repository.updateMyLocationSharing(
                shareLocation = true,
                latitude = lat,
                longitude = lon,
                addressText = streetAddress
            )
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    val suffix = if (loc == null) " (koordinat sekitar masjid)" else ""
                    _messages.tryEmit("Lokasi Anda dibagikan ke komunitas$suffix.")
                },
                onFailure = { _messages.tryEmit(friendlyFirestoreMessage(it, "Gagal membagikan lokasi.")) }
            )
        }
    }

    fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }

    override fun onCleared() {
        super.onCleared()
        quranAudioPlayer.release()
    }
}
