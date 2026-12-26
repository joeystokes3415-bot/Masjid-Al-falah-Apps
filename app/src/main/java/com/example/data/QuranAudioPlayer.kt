package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class QuranAudioPlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var currentQueue: List<QuranAyah> = emptyList()
    private var currentIndex: Int = -1
    private var currentSurahNumber: Int = 0
    private var currentSurahName: String = ""

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    fun playSurahFromAyah(
        surah: QuranSurahDetail,
        startAyahNumber: Int,
        volume: Float = 1f
    ) {
        currentQueue = surah.ayahs
        currentSurahNumber = surah.summary.number
        currentSurahName = surah.summary.englishName
        val idx = currentQueue.indexOfFirst { it.numberInSurah == startAyahNumber }.coerceAtLeast(0)
        playAtIndex(idx, volume)
    }

    private fun playAtIndex(index: Int, volume: Float = 1f) {
        if (index !in currentQueue.indices) {
            stop()
            return
        }
        val ayah = currentQueue[index]
        currentIndex = index
        releasePlayerOnly()

        _state.value = AudioPlaybackState(
            isPlaying = false,
            isPreparing = true,
            currentSurahNumber = currentSurahNumber,
            currentSurahName = currentSurahName,
            currentAyahNumber = ayah.numberInSurah,
            errorMessage = null
        )

        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                setDataSource(ayah.audioUrl)
                setOnPreparedListener { mp ->
                    mp.start()
                    _state.value = _state.value.copy(
                        isPlaying = true,
                        isPreparing = false,
                        errorMessage = null
                    )
                }
                setOnCompletionListener {
                    val next = currentIndex + 1
                    if (next in currentQueue.indices) {
                        playAtIndex(next, volume)
                    } else {
                        _state.value = _state.value.copy(
                            isPlaying = false,
                            isPreparing = false
                        )
                    }
                }
                setOnErrorListener { _, _, _ ->
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        isPreparing = false,
                        errorMessage = "Gagal memutar audio. Periksa koneksi internet."
                    )
                    true
                }
                prepareAsync()
            }
        } catch (_: Exception) {
            _state.value = _state.value.copy(
                isPlaying = false,
                isPreparing = false,
                errorMessage = "Audio tidak dapat diputar saat ini."
            )
        }
    }

    fun togglePlayPause(surah: QuranSurahDetail? = null, volume: Float = 1f) {
        val mp = mediaPlayer
        val st = _state.value
        if (mp != null && (surah == null || st.currentSurahNumber == surah.summary.number) && !st.isPreparing) {
            try {
                if (mp.isPlaying) {
                    mp.pause()
                    _state.value = st.copy(isPlaying = false)
                } else {
                    mp.setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                    mp.start()
                    _state.value = st.copy(isPlaying = true)
                }
                return
            } catch (_: Exception) {
            }
        }
        if (surah != null) {
            playSurahFromAyah(surah, 1, volume)
        }
    }

    fun nextAyah(volume: Float = 1f) {
        if (currentIndex + 1 in currentQueue.indices) {
            playAtIndex(currentIndex + 1, volume)
        }
    }

    fun previousAyah(volume: Float = 1f) {
        if (currentIndex - 1 in currentQueue.indices) {
            playAtIndex(currentIndex - 1, volume)
        }
    }

    fun playTestAdzanChime(volume: Float) {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setVolume(volume.coerceIn(0.1f, 1f), volume.coerceIn(0.1f, 1f))
                setDataSource(context, uri)
                setOnPreparedListener { it.start() }
                setOnCompletionListener { it.release() }
                prepareAsync()
            }
            player.hashCode()
        } catch (_: Exception) {
        }
    }

    fun stop() {
        releasePlayerOnly()
        _state.value = AudioPlaybackState()
    }

    private fun releasePlayerOnly() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.reset()
                it.release()
            }
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    fun release() {
        releasePlayerOnly()
    }
}
