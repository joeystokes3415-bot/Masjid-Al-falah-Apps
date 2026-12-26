package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.isCurrentUserBootstrapAdmin
import com.example.data.JAMAAH_LABELS
import com.example.data.UserRole
import com.example.ui.components.RoleBadgeChip
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UsernameSetupScreen(
    isBusy: Boolean,
    onSubmit: (username: String, displayName: String, role: UserRole, label: String, bio: String, onError: (String) -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    val authUser = Firebase.auth.currentUser
    val isBootstrapAdmin = remember { isCurrentUserBootstrapAdmin() }
    val suggestedName = authUser?.displayName.orEmpty()
    val suggestedUser = remember(suggestedName) {
        suggestedName.lowercase()
            .replace(Regex("[^a-z0-9]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(18)
            .ifBlank { "jamaah_falah" }
    }

    var username by remember { mutableStateOf(suggestedUser) }
    var displayName by remember { mutableStateOf(suggestedName.ifBlank { "" }) }
    var selectedRole by remember { mutableStateOf(if (isBootstrapAdmin) UserRole.DKM else UserRole.JAMAAH) }
    var selectedLabel by remember { mutableStateOf(if (isBootstrapAdmin) "DKM" else "Jama'ah") }
    var bio by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Masjid Al-Falah Pertani",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(onClick = onSignOut) {
                    Text("Ganti Akun")
                }
            }

            Text(
                text = stringResource(R.string.setup_title),
                style = MaterialTheme.typography.displayMedium
            )
            Text(
                text = stringResource(R.string.setup_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Preview Identity Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Badge,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = displayName.ifBlank { "Nama Jama'ah" },
                                style = MaterialTheme.typography.titleSmall
                            )
                            RoleBadgeChip(
                                label = if (selectedRole == UserRole.DKM) "DKM" else selectedLabel,
                                isDkm = selectedRole == UserRole.DKM
                            )
                        }
                        Text(
                            text = "@${username.trim().removePrefix("@").ifBlank { "username" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Role selector: Jama'ah vs DKM
            Text(
                text = "Pilih Peran Login",
                style = MaterialTheme.typography.titleSmall
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RoleSelectCard(
                    title = "Jama'ah",
                    subtitle = "Threads & ibadah",
                    icon = Icons.Outlined.Groups,
                    selected = selectedRole == UserRole.JAMAAH,
                    onClick = {
                        selectedRole = UserRole.JAMAAH
                        if (selectedLabel == "DKM") selectedLabel = "Jama'ah"
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("role_jamaah_card")
                )
                RoleSelectCard(
                    title = "DKM",
                    subtitle = if (isBootstrapAdmin) "Admin terverifikasi" else "Perlu verifikasi DKM",
                    icon = Icons.Filled.Shield,
                    selected = selectedRole == UserRole.DKM,
                    onClick = {
                        if (isBootstrapAdmin) {
                            selectedRole = UserRole.DKM
                            selectedLabel = "DKM"
                            errorText = null
                        } else {
                            errorText = "Akses DKM diberikan oleh Pengurus DKM melalui Dashboard setelah Anda masuk sebagai Jama'ah."
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("role_dkm_card")
                )
            }

            if (!isBootstrapAdmin) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Untuk keamanan, akun baru masuk sebagai Jama'ah terlebih dahulu. Pengurus DKM dapat menaikkan peran & label Anda kapan saja melalui Dashboard DKM.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            OutlinedTextField(
                value = username,
                onValueChange = {
                    username = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '.' }.take(24)
                    errorText = null
                },
                label = { Text("Username") },
                placeholder = { Text("mis. ahmad_pertani") },
                leadingIcon = { Icon(Icons.Filled.AlternateEmail, contentDescription = null) },
                supportingText = { Text("3–24 karakter, huruf/angka/titik/garis bawah.") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("username_input")
            )

            OutlinedTextField(
                value = displayName,
                onValueChange = {
                    displayName = it.take(60)
                    errorText = null
                },
                label = { Text("Nama Lengkap") },
                placeholder = { Text("Nama yang tampil di Threads") },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("display_name_input")
            )

            if (selectedRole == UserRole.JAMAAH) {
                Text(
                    text = "Pilih Label Jama'ah",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    JAMAAH_LABELS.forEach { label ->
                        val isSelected = selectedLabel == label
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 0.75.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.clickable { selectedLabel = label }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RoleBadgeChip(label = label)
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.take(240) },
                label = { Text("Bio Singkat (Opsional)") },
                placeholder = { Text("Contoh: Jama'ah RT 03 Pertani") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bio_input")
            )

            if (!errorText.isNullOrBlank()) {
                Text(
                    text = errorText!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    errorText = null
                    onSubmit(username, displayName, selectedRole, selectedLabel, bio) { msg ->
                        errorText = msg
                    }
                },
                enabled = !isBusy && username.length >= 3 && displayName.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("complete_profile_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (selectedRole == UserRole.DKM) "Masuk ke Dashboard DKM" else "Simpan & Masuk",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun RoleSelectCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
