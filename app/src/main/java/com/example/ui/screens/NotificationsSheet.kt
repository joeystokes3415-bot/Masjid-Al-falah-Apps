package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppNotification
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.formatRelativeTimeId
import com.example.ui.theme.BadgeDkmBg
import com.example.ui.theme.BadgeDkmFg
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    currentUser: UserProfile,
    notificationsState: UiState<List<AppNotification>>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSendKajian: (title: String, message: String, onDone: () -> Unit) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var filterTab by remember { mutableStateOf("Semua") }
    var showKajianDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Notifikasi Masjid",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Info kajian DKM & postingan terbaru jama'ah",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // DKM-only button to broadcast Kajian notification
            if (currentUser.isDkmUser && !currentUser.banned) {
                Button(
                    onClick = { showKajianDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("send_kajian_notif_button")
                ) {
                    Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Kirim Pemberitahuan Kajian (Khusus DKM)")
                }
            }

            // Filter Pills
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Semua", "Kajian", "Postingan").forEach { tab ->
                    val selected = filterTab == tab
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .height(40.dp)
                            .clickable { filterTab = tab }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = tab,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            when (notificationsState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    EmptyStateView(
                        icon = Icons.Filled.NotificationsNone,
                        title = "Gagal memuat notifikasi",
                        subtitle = notificationsState.message
                    )
                }
                is UiState.Success -> {
                    val filtered = remember(notificationsState.data, filterTab) {
                        when (filterTab) {
                            "Kajian" -> notificationsState.data.filter { it.type == "kajian" }
                            "Postingan" -> notificationsState.data.filter { it.type == "thread" }
                            else -> notificationsState.data
                        }
                    }
                    if (filtered.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Filled.NotificationsNone,
                            title = "Belum ada notifikasi",
                            subtitle = "Pemberitahuan kajian dari DKM dan postingan baru jama'ah akan muncul di sini."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filtered, key = { it.id }) { notif ->
                                val isKajian = notif.type == "kajian"
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isKajian) BadgeDkmBg.copy(alpha = 0.35f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isKajian) GoldAccent.copy(alpha = 0.5f)
                                        else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isKajian) GoldAccent.copy(alpha = 0.25f)
                                            else MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isKajian) Icons.Filled.Campaign else Icons.Filled.Forum,
                                                    contentDescription = null,
                                                    tint = if (isKajian) BadgeDkmFg else MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (isKajian) "KAJIAN · DKM" else "POSTINGAN BARU",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (isKajian) BadgeDkmFg else MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = formatRelativeTimeId(notif.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = notif.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = notif.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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

    if (showKajianDialog) {
        var title by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showKajianDialog = false },
            title = { Text("Pemberitahuan Kajian Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Notifikasi ini khusus DKM dan akan tampil di lonceng semua jama'ah.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(100) },
                        label = { Text("Judul Kajian") },
                        placeholder = { Text("Contoh: Kajian Ba'da Maghrib") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kajian_notif_title_input")
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it.take(400) },
                        label = { Text("Jadwal, Pemateri & Tema") },
                        placeholder = { Text("Contoh: Sabtu, 18.30 WIB bersama Ustadz...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kajian_notif_message_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSendKajian(title, message) { showKajianDialog = false }
                    },
                    enabled = !isBusy && title.isNotBlank() && message.isNotBlank(),
                    modifier = Modifier.testTag("confirm_send_kajian_button")
                ) {
                    Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Kirim")
                }
            },
            dismissButton = {
                TextButton(onClick = { showKajianDialog = false }) { Text("Batal") }
            }
        )
    }
}
