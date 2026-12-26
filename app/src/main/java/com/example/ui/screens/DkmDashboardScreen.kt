package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ALL_USER_LABELS
import com.example.data.DkmInvite
import com.example.data.LocalPrefsState
import com.example.data.MosqueConfig
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.prayer.LocationAddressHelper
import com.example.ui.components.CreatorFooter
import com.example.ui.components.EmeraldTopHeader
import com.example.ui.components.EmptyStateView
import com.example.ui.components.OnlineStatusChip
import com.example.ui.components.RoleBadgeChip
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.components.formatRelativeTimeId
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftContainer
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SanctuaryEmerald
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VerifiedBlue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val BOOTSTRAP_ADMIN_EMAIL = "joeystokes3415@gmail.com"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DkmDashboardScreen(
    currentUser: UserProfile,
    usersState: UiState<List<UserProfile>>,
    dkmInvitesState: UiState<List<DkmInvite>>,
    nearbyUsersState: UiState<List<UserProfile>>,
    totalThreadsCount: Int,
    mosqueConfig: MosqueConfig,
    isBusy: Boolean,
    onSetBanStatus: (targetUserId: String, banned: Boolean, reason: String) -> Unit,
    onUpdateRoleAndLabel: (targetUserId: String, role: UserRole, label: String) -> Unit,
    onToggleVerified: (targetUserId: String, verified: Boolean) -> Unit,
    onSaveMosqueConfig: (name: String, address: String, announcement: String, ramadhanEpochMs: Long, onDone: () -> Unit) -> Unit,
    onAddDkmInvite: (email: String, note: String, onDone: () -> Unit) -> Unit,
    onRemoveDkmInvite: (emailLower: String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("Semua") }
    var userToBan by remember { mutableStateOf<UserProfile?>(null) }
    var userToEditRole by remember { mutableStateOf<UserProfile?>(null) }
    var showConfigDialog by remember { mutableStateOf(false) }
    var showAddDkmDialog by remember { mutableStateOf(false) }

    val usersList = (usersState as? UiState.Success)?.data ?: emptyList()
    val invitesList = (dkmInvitesState as? UiState.Success)?.data ?: emptyList()
    val nearbyList = (nearbyUsersState as? UiState.Success)?.data ?: emptyList()
    val totalUsers = usersList.size
    val bannedCount = usersList.count { it.banned }
    val activeCount = usersList.count { !it.banned }
    val onlineCount = usersList.count { it.isCurrentlyOnline() }
    val verifiedCount = usersList.count { it.verified }

    val filteredUsers = remember(usersList, searchQuery, statusFilter) {
        usersList.filter { u ->
            val matchQuery = searchQuery.isBlank() ||
                u.displayName.contains(searchQuery, ignoreCase = true) ||
                u.username.contains(searchQuery, ignoreCase = true) ||
                u.label.contains(searchQuery, ignoreCase = true)
            val matchFilter = when (statusFilter) {
                "Online" -> u.isCurrentlyOnline()
                "Centang Biru" -> u.verified
                "Aktif" -> !u.banned
                "Diblokir" -> u.banned
                "DKM" -> u.isDkmUser
                else -> true
            }
            matchQuery && matchFilter
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Exact Emerald Top Header matching mockup Screen 3
        EmeraldTopHeader(
            title = "Dashboard DKM (Admin Only)",
            subtitle = "Pantau jama'ah, moderasi, & pengaturan masjid",
            leadingIcon = Icons.Filled.Star,
            onBackClick = onBack
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 2x2 KPI Summary Grid matching mockup Screen 3 colors
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DkmMetricCard(
                                label = "Total Threads:",
                                value = totalThreadsCount.toString(),
                                valueColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            DkmMetricCard(
                                label = "Aktif:",
                                value = activeCount.toString(),
                                valueColor = EmeraldPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DkmMetricCard(
                                label = "Online:",
                                value = onlineCount.toString(),
                                valueColor = SuccessGreen,
                                modifier = Modifier.weight(1f)
                            )
                            DkmMetricCard(
                                label = "Centang Biru:",
                                value = verifiedCount.toString(),
                                valueColor = VerifiedBlue,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DkmMetricCard(
                                label = "Total Jama'ah:",
                                value = totalUsers.toString(),
                                valueColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            DkmMetricCard(
                                label = "Banned:",
                                value = bannedCount.toString(),
                                valueColor = DangerRed,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Public Mosque Location Card (no private user GPS tracking)
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EmeraldSoftContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mosqueConfig.mosqueName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = mosqueConfig.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Pengumuman & Target Ramadhan Config Shortcut
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showConfigDialog = true }
                            .testTag("edit_mosque_config_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Campaign,
                                    contentDescription = null,
                                    tint = EmeraldPrimary
                                )
                                Column {
                                    Text(
                                        "Pengaturan Masjid & Target Ramadhan",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "Target 1 Ramadhan: ${formatDateShort(mosqueConfig.ramadhanTargetEpochMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                Icons.Filled.ChevronRight,
                                contentDescription = "Ubah",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Tambah Pengurus DKM Baru via Email (without removing existing DKM)
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pengurus DKM via Email",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "Tambahkan email DKM baru tanpa menghapus DKM yang sudah ada.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { showAddDkmDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldPrimary,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("open_add_dkm_invite_button")
                                ) {
                                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Tambah")
                                }
                            }

                            if (invitesList.isEmpty()) {
                                Text(
                                    text = "Belum ada undangan email DKM tambahan. Admin utama tetap aktif.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    invitesList.forEach { invite ->
                                        val isBootstrap = invite.emailLower.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = invite.emailLower,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                                    )
                                                    if (invite.displayNote.isNotBlank() || isBootstrap) {
                                                        Text(
                                                            text = if (isBootstrap) "Admin Utama DKM (Dilindungi)" else invite.displayNote,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                if (!isBootstrap) {
                                                    IconButton(
                                                        onClick = { onRemoveDkmInvite(invite.emailLower) },
                                                        modifier = Modifier.testTag("remove_dkm_invite_${invite.emailLower}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.DeleteOutline,
                                                            contentDescription = "Hapus undangan ${invite.emailLower}",
                                                            tint = DangerRed
                                                        )
                                                    }
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Filled.Shield,
                                                        contentDescription = "Admin utama dilindungi",
                                                        tint = EmeraldPrimary,
                                                        modifier = Modifier
                                                            .padding(end = 8.dp)
                                                            .size(18.dp)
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

                // Opt-in Nearby Registered Jama'ah Tracker with Full Street Address
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Lacak Jama'ah Sekitar (Opt-In)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "Menampilkan jama'ah terdaftar yang mengaktifkan 'Bagikan Lokasi Sekitar' di Profil.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            when (nearbyUsersState) {
                                is UiState.Loading -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                    }
                                }
                                is UiState.Error -> {
                                    Text(
                                        text = nearbyUsersState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DangerRed
                                    )
                                }
                                is UiState.Success -> {
                                    if (nearbyList.isEmpty()) {
                                        Text(
                                            text = "Belum ada jama'ah yang mengaktifkan berbagi lokasi saat ini.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        nearbyList.forEach { member ->
                                            val lat = member.latitude ?: LocalPrefsState.DEFAULT_LAT
                                            val lon = member.longitude ?: LocalPrefsState.DEFAULT_LON
                                            val distKm = LocationAddressHelper.calculateDistanceKm(
                                                LocalPrefsState.DEFAULT_LAT,
                                                LocalPrefsState.DEFAULT_LON,
                                                lat,
                                                lon
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                            ) {
                                                                Text(
                                                                    text = member.displayName,
                                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                                                )
                                                                RoleBadgeChip(label = member.label, isDkm = member.isDkmUser)
                                                            }
                                                            Text(
                                                                text = "@${member.username} · ${LocationAddressHelper.formatDistanceId(distKm)}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = EmeraldPrimary
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = member.addressText.ifBlank {
                                                            String.format(Locale.US, "Koordinat %.5f, %.5f", lat, lon)
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = String.format(Locale.US, "%.5f, %.5f", lat, lon),
                                                            fontFamily = JetBrainsMonoFamily,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        OutlinedButton(
                                                            onClick = {
                                                                val geoUri = Uri.parse(
                                                                    "geo:$lat,$lon?q=$lat,$lon(${Uri.encode(member.displayName)})"
                                                                )
                                                                context.startActivity(Intent(Intent.ACTION_VIEW, geoUri))
                                                            },
                                                            shape = RoundedCornerShape(10.dp),
                                                            modifier = Modifier.height(48.dp)
                                                        ) {
                                                            Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.width(6.dp))
                                                            Text("Buka Maps")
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
                }

                // Search & Filters
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Manajemen Akun Jama'ah",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Cari nama, @username, atau label...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dkm_search_users_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Semua", "Online", "Centang Biru", "Aktif", "Diblokir", "DKM").forEach { filter ->
                                FilterChip(
                                    selected = statusFilter == filter,
                                    onClick = { statusFilter = filter },
                                    label = { Text(filter) }
                                )
                            }
                        }
                    }
                }

                when (usersState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    is UiState.Error -> {
                        item {
                            EmptyStateView(
                                icon = Icons.Filled.Shield,
                                title = "Tidak dapat memuat daftar jama'ah",
                                subtitle = usersState.message
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (filteredUsers.isEmpty()) {
                            item {
                                EmptyStateView(
                                    icon = Icons.Filled.Groups,
                                    title = "Tidak ada jama'ah ditemukan",
                                    subtitle = "Coba ubah kata kunci pencarian atau filter status."
                                )
                            }
                        } else {
                            items(filteredUsers, key = { it.userId }) { member ->
                                DkmMemberCard(
                                    member = member,
                                    isSelf = member.userId == currentUser.userId,
                                    isBusy = isBusy,
                                    onEditRole = { userToEditRole = member },
                                    onToggleVerified = { onToggleVerified(member.userId, !member.verified) },
                                    onToggleBan = {
                                        if (member.banned) {
                                            onSetBanStatus(member.userId, false, "")
                                        } else {
                                            userToBan = member
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // Bottom Proteksi DKM Aktif Confirmation Banner (matching mockup Screen 3!)
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Proteksi DKM Aktif · Akses Terverifikasi",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                item {
                    CreatorFooter()
                }
            }
        }
    }

    // Ban Reason Dialog
    userToBan?.let { target ->
        var reason by remember(target.userId) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { userToBan = null },
            title = { Text("Blokir @${target.username}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Pengguna tidak akan dapat membuat Thread, memberi suka, atau berkomentar sampai blokir dicabut oleh DKM.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it.take(240) },
                        label = { Text("Alasan Pemblokiran") },
                        placeholder = { Text("Contoh: Melanggar adab diskusi jama'ah") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ban_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetBanStatus(
                            target.userId,
                            true,
                            reason.ifBlank { "Melanggar ketentuan komunitas Masjid Al-Falah Pertani." }
                        )
                        userToBan = null
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_ban_button")
                ) {
                    Text("Blokir (Ban)")
                }
            },
            dismissButton = {
                TextButton(onClick = { userToBan = null }) { Text("Batal") }
            }
        )
    }

    // Role & Label Edit Dialog
    userToEditRole?.let { target ->
        var selectedRole by remember(target.userId) { mutableStateOf(UserRole.fromKey(target.role)) }
        var selectedLabel by remember(target.userId) { mutableStateOf(target.label) }
        AlertDialog(
            onDismissRequest = { userToEditRole = null },
            title = { Text("Atur Peran & Label") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${target.displayName} (@${target.username})",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedRole == UserRole.JAMAAH,
                            onClick = {
                                selectedRole = UserRole.JAMAAH
                                if (selectedLabel == "DKM") selectedLabel = "Jama'ah"
                            },
                            label = { Text("Jama'ah") }
                        )
                        FilterChip(
                            selected = selectedRole == UserRole.DKM,
                            onClick = {
                                selectedRole = UserRole.DKM
                                selectedLabel = "DKM"
                            },
                            label = { Text("Pengurus DKM") }
                        )
                    }
                    Text("Pilih Label Badge:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ALL_USER_LABELS.forEach { label ->
                            val selected = selectedLabel == label
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 0.75.dp,
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.clickable { selectedLabel = label }
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                    RoleBadgeChip(label = label, isDkm = label == "DKM")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateRoleAndLabel(target.userId, selectedRole, selectedLabel)
                        userToEditRole = null
                    },
                    enabled = !isBusy
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { userToEditRole = null }) { Text("Batal") }
            }
        )
    }

    // Mosque Config Dialog
    if (showConfigDialog) {
        var name by remember { mutableStateOf(mosqueConfig.mosqueName) }
        var address by remember { mutableStateOf(mosqueConfig.address) }
        var announcement by remember { mutableStateOf(mosqueConfig.dailyAnnouncement) }
        var targetEpoch by remember { mutableStateOf(mosqueConfig.ramadhanTargetEpochMs) }

        AlertDialog(
            onDismissRequest = { showConfigDialog = false },
            title = { Text("Info Masjid & Ramadhan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(80) },
                        label = { Text("Nama Masjid") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it.take(200) },
                        label = { Text("Alamat") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = announcement,
                        onValueChange = { announcement = it.take(400) },
                        label = { Text("Pengumuman Harian DKM") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Penyesuaian Tanggal 1 Ramadhan: ${formatDateShort(targetEpoch)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { targetEpoch -= 86_400_000L },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) { Text("-1 Hari") }
                        OutlinedButton(
                            onClick = { targetEpoch += 86_400_000L },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) { Text("+1 Hari") }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveMosqueConfig(name, address, announcement, targetEpoch) {
                            showConfigDialog = false
                        }
                    },
                    enabled = !isBusy
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showConfigDialog = false }) { Text("Batal") }
            }
        )
    }

    // Add New DKM by Email Dialog (preserves existing DKM)
    if (showAddDkmDialog) {
        var emailInput by remember { mutableStateOf("") }
        var noteInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDkmDialog = false },
            title = { Text("Tambah Pengurus DKM") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Masukkan alamat email Google calon pengurus DKM. Akun DKM yang sudah ada tetap aktif dan tidak dihapus.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it.trim().take(120) },
                        label = { Text("Email Google Calon DKM") },
                        placeholder = { Text("contoh@gmail.com") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dkm_invite_email_input")
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it.take(80) },
                        label = { Text("Catatan / Jabatan (Opsional)") },
                        placeholder = { Text("Contoh: Sekretaris DKM") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dkm_invite_note_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddDkmInvite(emailInput, noteInput) {
                            showAddDkmDialog = false
                        }
                    },
                    enabled = !isBusy && emailInput.contains("@") && emailInput.contains("."),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_add_dkm_invite_button")
                ) {
                    Text("Tambahkan DKM")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDkmDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun DkmMetricCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                color = valueColor
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DkmMemberCard(
    member: UserProfile,
    isSelf: Boolean,
    isBusy: Boolean,
    onEditRole: () -> Unit,
    onToggleVerified: () -> Unit,
    onToggleBan: () -> Unit
) {
    val onlineNow = member.isCurrentlyOnline()
    val lastSeenText = if (!onlineNow && member.lastSeenAt != null) formatRelativeTimeId(member.lastSeenAt) else null

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (member.banned) DangerRed.copy(alpha = 0.55f)
            else if (member.verified) VerifiedBlue.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UserAvatar(
                        displayName = member.displayName,
                        avatarBase64 = member.avatarBase64,
                        isDkm = member.isDkmUser,
                        size = 44.dp,
                        showPresence = true,
                        isOnline = onlineNow,
                        label = member.label,
                        avatarSeed = member.userId
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = member.displayName + if (isSelf) " (Anda)" else "",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            if (member.verified) {
                                VerifiedBadgeIcon(size = 16.dp)
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            RoleBadgeChip(label = member.label, isDkm = member.isDkmUser)
                            OnlineStatusChip(isOnline = onlineNow, lastSeenText = lastSeenText)
                        }
                        Text(
                            text = "@${member.username} · ${member.postCount} thread",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (member.banned) DangerRed.copy(alpha = 0.14f)
                    else SanctuaryEmerald.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = if (member.banned) "Diblokir" else "Aktif",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (member.banned) DangerRed else EmeraldPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (member.banned && member.banReason.isNotBlank()) {
                Text(
                    text = "Alasan: ${member.banReason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DangerRed
                )
            }

            // DKM-only Blue Checkmark (Centang Biru) Toggle — available for BOTH Jama'ah and DKM (including self)
            OutlinedButton(
                onClick = onToggleVerified,
                enabled = !isBusy,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (member.verified) VerifiedBlue.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("verify_toggle_${member.userId}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = null,
                    tint = if (member.verified) VerifiedBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (member.verified) "Centang Biru Aktif · Ketuk untuk Cabut" else "Beri Centang Biru (Khusus DKM)",
                    color = if (member.verified) VerifiedBlue else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            if (!isSelf) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onEditRole,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("edit_role_${member.userId}")
                    ) {
                        Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Label / Peran", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = onToggleBan,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (member.banned) EmeraldPrimary else DangerRed,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ban_toggle_${member.userId}")
                    ) {
                        Icon(
                            if (member.banned) Icons.Filled.CheckCircle else Icons.Filled.Block,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (member.banned) "Cabut Ban" else "Ban Akun",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

private fun formatDateShort(epochMs: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
    return sdf.format(Date(epochMs))
}
