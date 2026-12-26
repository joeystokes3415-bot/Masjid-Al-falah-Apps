package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AudioPlaybackState
import com.example.data.LocalPrefsState
import com.example.data.QuranAyah
import com.example.data.QuranSurahDetail
import com.example.data.QuranSurahSummary
import com.example.data.RamadhanCountdown
import com.example.data.UiState
import com.example.ui.components.EmeraldTopHeader
import com.example.ui.components.EmptyStateView
import com.example.ui.components.RamadhanCountdownCard
import com.example.ui.theme.AmiriFamily
import com.example.ui.theme.EmeraldAccentMint
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranRamadhanScreen(
    ramadhanCountdown: RamadhanCountdown,
    localPrefs: LocalPrefsState,
    surahListState: UiState<List<QuranSurahSummary>>,
    activeSurahState: UiState<QuranSurahDetail>,
    audioState: AudioPlaybackState,
    onSelectSurah: (Int) -> Unit,
    onReloadCatalog: () -> Unit,
    onPlayAyah: (QuranSurahDetail, Int) -> Unit,
    onToggleAudio: () -> Unit,
    onNextAyah: () -> Unit,
    onPreviousAyah: () -> Unit,
    onStopAudio: () -> Unit,
    onSaveBookmark: (QuranSurahDetail, Int) -> Unit,
    onBack: () -> Unit
) {
    var showSurahPicker by remember { mutableStateOf(false) }

    val activeSurah = (activeSurahState as? UiState.Success)?.data
    val surahCount = (surahListState as? UiState.Success)?.data?.size ?: 114

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            EmeraldTopHeader(
                title = "AL-Qur'an & Ramadhan",
                subtitle = "114 Surah · Terjemahan ID & Audio Murottal",
                onBackClick = onBack,
                actions = {
                    IconButton(
                        onClick = { showSurahPicker = true },
                        modifier = Modifier.testTag("open_surah_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MenuBook,
                            contentDescription = "Pilih Surah",
                            tint = GoldLight
                        )
                    }
                }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 14.dp,
                        bottom = 112.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Top solid Emerald Hitung Mundur Ramadhan Card (matching mockup Screen 5!)
                    item {
                        RamadhanCountdownCard(countdown = ramadhanCountdown)
                    }

                    // Al-Qur'an Digital Header & Surah Switcher Card
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.MenuBook,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = "Al-Qur'an Digital",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = "$surahCount Surah · Terjemahan Indonesia",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    TextButton(
                                        onClick = { showSurahPicker = true },
                                        modifier = Modifier.testTag("change_surah_button")
                                    ) {
                                        Icon(
                                            Icons.Filled.SwapHoriz,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Pilih Surah")
                                    }
                                }

                                // Quick resume bookmark & offline indicator row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                onSelectSurah(localPrefs.bookmarkSurahNumber)
                                            }
                                            .testTag("resume_bookmark_chip")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Bookmark,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Lanjut: QS. ${localPrefs.bookmarkSurahName} : ${localPrefs.bookmarkAyahNumber}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (activeSurah?.isOfflineFallback == true) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = GoldAccent.copy(alpha = 0.16f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CloudOff,
                                                    contentDescription = "Mode offline",
                                                    tint = GoldAccent,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "Offline",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = GoldAccent
                                                )
                                            }
                                        }
                                    }
                                }

                                // Quick shortcuts for common Surahs
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        1 to "Al-Fatihah",
                                        112 to "Al-Ikhlas",
                                        113 to "Al-Falaq",
                                        114 to "An-Nas"
                                    ).forEach { (num, label) ->
                                        val isActive = activeSurah?.summary?.number == num
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (isActive) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { onSelectSurah(num) }
                                                .testTag("quick_surah_$num")
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                                color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Active Surah Content
                    when (val state = activeSurahState) {
                        is UiState.Loading -> {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                        Text(
                                            text = "Memuat ayat, terjemahan, & audio...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        is UiState.Error -> {
                            item {
                                EmptyStateView(
                                    icon = Icons.Outlined.CloudOff,
                                    title = "Gagal memuat Surah",
                                    subtitle = state.message,
                                    actionLabel = "Pilih Surah Lain",
                                    onAction = { showSurahPicker = true }
                                )
                            }
                        }
                        is UiState.Success -> {
                            val surah = state.data
                            item(key = "surah_header_${surah.summary.number}") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "QS. ${surah.summary.englishName} (${surah.summary.indonesianMeaning})",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = surah.summary.nameArabic,
                                            fontFamily = AmiriFamily,
                                            fontSize = 26.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${surah.summary.revelationType} · ${surah.summary.numberOfAyahs} Ayat · Qari: Mishary Rashid Alafasy",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        if (surah.summary.number != 1 && surah.summary.number != 9) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant
                                            )
                                            Text(
                                                text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                                                fontFamily = AmiriFamily,
                                                fontSize = 24.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Center,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    textDirection = TextDirection.Rtl
                                                )
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Button(
                                            onClick = { onPlayAyah(surah, 1) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("play_surah_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.VolumeUp,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Putar Murottal dari Ayat 1")
                                        }
                                    }
                                }
                            }

                            items(surah.ayahs, key = { "${surah.summary.number}_${it.numberInSurah}" }) { ayah ->
                                val isPlayingThis = audioState.currentSurahNumber == surah.summary.number &&
                                    audioState.currentAyahNumber == ayah.numberInSurah &&
                                    (audioState.isPlaying || audioState.isPreparing)
                                val isBookmarked = localPrefs.bookmarkSurahNumber == surah.summary.number &&
                                    localPrefs.bookmarkAyahNumber == ayah.numberInSurah

                                AyahCard(
                                    ayah = ayah,
                                    isPlaying = isPlayingThis,
                                    isPreparing = isPlayingThis && audioState.isPreparing,
                                    isBookmarked = isBookmarked,
                                    onPlayClick = {
                                        if (isPlayingThis) onToggleAudio()
                                        else onPlayAyah(surah, ayah.numberInSurah)
                                    },
                                    onBookmarkClick = { onSaveBookmark(surah, ayah.numberInSurah) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Floating Audio Murottal Player Bar (matching mockup Screen 5!)
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (!audioState.errorMessage.isNullOrBlank()) {
                    Text(
                        text = audioState.errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(EmeraldPrimary)
                                .clickable { onToggleAudio() }
                                .testTag("quran_audio_play_pause_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (audioState.isPreparing) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (audioState.isPlaying) "Jeda murottal" else "Putar murottal",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (audioState.currentSurahNumber > 0) {
                                    "QS. ${audioState.currentSurahName} · Ayat ${audioState.currentAyahNumber}"
                                } else {
                                    "Audio Murottal"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = audioState.reciterName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onPreviousAyah,
                            enabled = audioState.currentSurahNumber > 0
                        ) {
                            Icon(Icons.Filled.SkipPrevious, contentDescription = "Ayat sebelumnya")
                        }
                        IconButton(
                            onClick = onNextAyah,
                            enabled = audioState.currentSurahNumber > 0
                        ) {
                            Icon(Icons.Filled.SkipNext, contentDescription = "Ayat berikutnya")
                        }
                        IconButton(
                            onClick = {
                                val targetSurah = activeSurah
                                if (targetSurah != null) {
                                    val ayahNo = if (audioState.currentSurahNumber == targetSurah.summary.number &&
                                        audioState.currentAyahNumber > 0
                                    ) audioState.currentAyahNumber else 1
                                    onSaveBookmark(targetSurah, ayahNo)
                                }
                            },
                            enabled = activeSurah != null,
                            modifier = Modifier.testTag("quran_audio_bookmark_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BookmarkBorder,
                                contentDescription = "Simpan penanda",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (audioState.isPlaying || audioState.isPreparing) {
                            IconButton(onClick = onStopAudio) {
                                Icon(Icons.Filled.Close, contentDescription = "Hentikan audio")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSurahPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var searchQuery by remember { mutableStateOf("") }
        val allSurahs = (surahListState as? UiState.Success)?.data ?: emptyList()
        val filtered = remember(allSurahs, searchQuery) {
            if (searchQuery.isBlank()) allSurahs
            else allSurahs.filter {
                it.englishName.contains(searchQuery, ignoreCase = true) ||
                    it.indonesianMeaning.contains(searchQuery, ignoreCase = true) ||
                    it.number.toString() == searchQuery.trim()
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showSurahPicker = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daftar Surah Al-Qur'an",
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (allSurahs.size < 114) {
                        TextButton(onClick = onReloadCatalog) {
                            Text("Muat 114 Surah")
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari nama atau nomor surah (1-114)...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("surah_search_input")
                )

                when (surahListState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> {
                        EmptyStateView(
                            icon = Icons.Outlined.CloudOff,
                            title = "Daftar surah tidak tersedia",
                            subtitle = surahListState.message
                        )
                    }
                    is UiState.Success -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(420.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filtered, key = { it.number }) { summary ->
                                val selected = activeSurah?.summary?.number == summary.number
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSelectSurah(summary.number)
                                            showSurahPicker = false
                                        }
                                        .testTag("surah_item_${summary.number}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(
                                        if (selected) 1.5.dp else 0.75.dp,
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = EmeraldPrimary,
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = summary.number.toString(),
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                            Column {
                                                Text(
                                                    text = summary.englishName,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                                )
                                                Text(
                                                    text = "${summary.indonesianMeaning} · ${summary.revelationType} · ${summary.numberOfAyahs} ayat",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Text(
                                            text = summary.nameArabic,
                                            fontFamily = AmiriFamily,
                                            fontSize = 20.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AyahCard(
    ayah: QuranAyah,
    isPlaying: Boolean,
    isPreparing: Boolean,
    isBookmarked: Boolean,
    onPlayClick: () -> Unit,
    onBookmarkClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (isPlaying) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isPlaying) 1.5.dp else 1.dp,
            color = if (isPlaying) EmeraldAccentMint else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isPlaying) EmeraldPrimary else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = ayah.numberInSurah.toString(),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (isPlaying) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBookmarkClick,
                        modifier = Modifier.testTag("bookmark_ayah_${ayah.numberInSurah}")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Hapus penanda" else "Tandai ayat",
                            tint = if (isBookmarked) GoldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onPlayClick,
                        modifier = Modifier.testTag("play_ayah_${ayah.numberInSurah}")
                    ) {
                        if (isPreparing) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Jeda ayat ${ayah.numberInSurah}" else "Putar ayat ${ayah.numberInSurah}",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Right-to-left Arabic text using bundled Amiri font
            Text(
                text = ayah.arabicText,
                fontFamily = AmiriFamily,
                fontSize = 25.sp,
                lineHeight = 46.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.bodyLarge.copy(
                    textDirection = TextDirection.Rtl
                ),
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Indonesian Translation
            Text(
                text = ayah.translationId,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
