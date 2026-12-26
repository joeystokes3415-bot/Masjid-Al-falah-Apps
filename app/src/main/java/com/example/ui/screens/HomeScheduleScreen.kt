package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.LocalPrefsState
import com.example.data.MUADZIN_OPTIONS
import com.example.data.MosqueConfig
import com.example.data.PrayerTimeItem
import com.example.data.RamadhanCountdown
import com.example.data.UserProfile
import com.example.prayer.PrayerCalculator
import com.example.ui.components.CreatorFooter
import com.example.ui.components.EmeraldTopHeader
import com.example.ui.components.NotificationBellButton
import com.example.ui.components.RamadhanCountdownCard
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldHeader
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.JetBrainsMonoFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScheduleScreen(
    profile: UserProfile?,
    mosqueConfig: MosqueConfig,
    localPrefs: LocalPrefsState,
    prayerSchedule: List<PrayerTimeItem>,
    nextPrayerPair: Pair<PrayerTimeItem, String>,
    ramadhanCountdown: RamadhanCountdown,
    onToggleAdzan: (String, Boolean) -> Unit,
    onTestAdzan: () -> Unit,
    onSelectMuadzin: (String) -> Unit,
    onChangeVolume: (Float) -> Unit,
    onOpenDkmDashboard: () -> Unit,
    onOpenAboutMosque: () -> Unit,
    unreadNotificationsCount: Int,
    onOpenNotifications: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val (nextPrayer, countdownText) = nextPrayerPair
    val currentTimeStr = remember(countdownText) {
        SimpleDateFormat("HH:mm 'WIB'", Locale("id", "ID")).format(Date())
    }
    val activeAlarmsCount = localPrefs.adzanEnabledMap.values.count { it }
    val hijriDate = remember { PrayerCalculator.formatHijriDate() }

    val mainPrayers = remember(prayerSchedule) {
        val ids = listOf("subuh", "dzuhur", "ashar", "maghrib", "isya")
        ids.mapNotNull { id -> prayerSchedule.firstOrNull { it.id == id } }
    }
    val row1 = mainPrayers.take(3)
    val row2 = mainPrayers.drop(3).take(2)
    val imsakItem = remember(prayerSchedule) { prayerSchedule.firstOrNull { it.id == "imsak" } }

    var showMuadzinMenu by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onTestAdzan()
        else onMessage("Izin notifikasi diperlukan untuk pengingat adzan.")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Exact reference Emerald Top Header Bar
        EmeraldTopHeader(
            title = mosqueConfig.mosqueName,
            subtitle = "$currentTimeStr · ${if (activeAlarmsCount > 0) "Auto-Adzan Aktif" else "Adzan Nonaktif"}",
            leadingIcon = Icons.Filled.NightsStay,
            actions = {
                IconButton(
                    onClick = onOpenAboutMosque,
                    modifier = Modifier.testTag("header_about_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = "Tentang Masjid Al-Falah",
                        tint = Color.White
                    )
                }
                if (profile?.isDkmUser == true && !profile.banned) {
                    IconButton(
                        onClick = onOpenDkmDashboard,
                        modifier = Modifier.testTag("header_dkm_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "Buka Dashboard DKM",
                            tint = GoldLight
                        )
                    }
                }
                NotificationBellButton(
                    unreadCount = unreadNotificationsCount,
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("header_notif_button")
                )
            }
        )

        Box(
            modifier = Modifier
                .fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Warm Islamic Welcome Greeting Banner
                item {
                    val userName = profile?.displayName?.takeIf { it.isNotBlank() } ?: "Jama'ah"
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_greeting_card"),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            UserAvatar(
                                displayName = userName,
                                avatarBase64 = profile?.avatarBase64,
                                isDkm = profile?.isDkmUser == true,
                                size = 46.dp,
                                showPresence = true,
                                isOnline = true,
                                label = profile?.label.orEmpty(),
                                avatarSeed = profile?.userId.orEmpty()
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Assalamu'alaikum,",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldPrimary
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = userName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (profile?.verified == true) {
                                        VerifiedBadgeIcon(size = 17.dp)
                                    }
                                }
                                Text(
                                    text = "Selamat datang di Masjid Al-Falah Pertani. Semoga ibadah hari ini berkah.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Hero Countdown Card — Solid Deep Emerald matching mockup
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        shadowElevation = 3.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(EmeraldHeader, EmeraldPrimary, EmeraldDeep)
                                    )
                                )
                                .padding(vertical = 22.dp, horizontal = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Menuju Sholat ${nextPrayer.name} · ${nextPrayer.formattedTime} WIB",
                                color = Color.White.copy(alpha = 0.90f),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = countdownText,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 42.sp,
                                letterSpacing = 1.sp,
                                color = Color.White
                            )
                            Text(
                                text = "$hijriDate · ${localPrefs.locationLabel}",
                                color = GoldLight.copy(alpha = 0.88f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                // 3 + 2 Prayer Card Grid (matching mockup!)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            row1.forEach { prayer ->
                                val enabled = localPrefs.adzanEnabledMap[prayer.id] == true
                                PrayerGridTile(
                                    item = prayer,
                                    reminderEnabled = enabled,
                                    onToggleReminder = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !enabled &&
                                            ContextCompat.checkSelfPermission(
                                                context, Manifest.permission.POST_NOTIFICATIONS
                                            ) != PackageManager.PERMISSION_GRANTED
                                        ) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        onToggleAdzan(prayer.id, !enabled)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            row2.forEach { prayer ->
                                val enabled = localPrefs.adzanEnabledMap[prayer.id] == true
                                PrayerGridTile(
                                    item = prayer,
                                    reminderEnabled = enabled,
                                    onToggleReminder = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !enabled &&
                                            ContextCompat.checkSelfPermission(
                                                context, Manifest.permission.POST_NOTIFICATIONS
                                            ) != PackageManager.PERMISSION_GRANTED
                                        ) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        onToggleAdzan(prayer.id, !enabled)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (imsakItem != null) {
                                val imsakEnabled = localPrefs.adzanEnabledMap["imsak"] == true
                                PrayerGridTile(
                                    item = imsakItem,
                                    reminderEnabled = imsakEnabled,
                                    onToggleReminder = { onToggleAdzan("imsak", !imsakEnabled) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Kontrol Muadzin Card (matching mockup!)
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Kontrol Muadzin:",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Box {
                                        Row(
                                            modifier = Modifier
                                                .clickable { showMuadzinMenu = true }
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = localPrefs.muadzinName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Icon(
                                                imageVector = Icons.Filled.KeyboardArrowDown,
                                                contentDescription = "Pilih muadzin",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = showMuadzinMenu,
                                            onDismissRequest = { showMuadzinMenu = false }
                                        ) {
                                            MUADZIN_OPTIONS.forEach { option ->
                                                DropdownMenuItem(
                                                    text = { Text(option) },
                                                    onClick = {
                                                        onSelectMuadzin(option)
                                                        showMuadzinMenu = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Slider(
                                    value = localPrefs.adzanVolume,
                                    onValueChange = onChangeVolume,
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = EmeraldPrimary,
                                        activeTrackColor = EmeraldPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("adzan_volume_slider")
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.POST_NOTIFICATIONS
                                        ) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onTestAdzan()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("test_adzan_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsNone,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Tes Suara", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Compact Ramadhan Countdown Banner
                item {
                    RamadhanCountdownCard(countdown = ramadhanCountdown)
                }

                // Daily DKM Info
                if (mosqueConfig.dailyAnnouncement.isNotBlank()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Campaign,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Pengumuman DKM",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = mosqueConfig.dailyAnnouncement,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Standar Kemenag RI · Ketuk kartu waktu sholat untuk aktif/nonaktifkan alarm adzan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        )
                        CreatorFooter()
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerGridTile(
    item: PrayerTimeItem,
    reminderEnabled: Boolean,
    onToggleReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isNext = item.isNext
    val bgColor = if (isNext) EmeraldPrimary else MaterialTheme.colorScheme.surface
    val textColor = if (isNext) Color.White else MaterialTheme.colorScheme.onSurface
    val subTextColor = if (isNext) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
    val iconColor = when {
        isNext -> GoldLight
        !reminderEnabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        else -> GoldAccent
    }
    val icon = when (item.id) {
        "subuh", "imsak" -> Icons.Filled.WbTwilight
        "dzuhur" -> Icons.Filled.WbSunny
        else -> if (reminderEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff
    }

    Surface(
        modifier = modifier
            .clickable(onClick = onToggleReminder)
            .testTag("adzan_toggle_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        shadowElevation = if (isNext) 3.dp else 1.dp,
        border = if (isNext) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(22.dp)
            )
            Column {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = subTextColor
                )
                Text(
                    text = item.formattedTime,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = textColor
                )
            }
        }
    }
}
