package com.example.ui.components

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MediaUtils
import com.example.data.RamadhanCountdown
import com.example.ui.theme.BadgeDkmBg
import com.example.ui.theme.BadgeDkmFg
import com.example.ui.theme.BadgeDonaturBg
import com.example.ui.theme.BadgeDonaturFg
import com.example.ui.theme.BadgeJamaahBg
import com.example.ui.theme.BadgeJamaahFg
import com.example.ui.theme.BadgeRemajaBg
import com.example.ui.theme.BadgeRemajaFg
import com.example.ui.theme.BadgeUstadzBg
import com.example.ui.theme.BadgeUstadzFg
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldHeader
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OfflineSlate
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VerifiedBlue
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun EmeraldTopHeader(
    title: String,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    onBackClick: (() -> Unit)? = null,
    backgroundColor: Color = EmeraldHeader,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = backgroundColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onBackClick != null) {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color.White
                        )
                    }
                } else if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = GoldLight,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            color = Color.White.copy(alpha = 0.80f),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
    }
}

@Composable
fun RoleBadgeChip(
    label: String,
    isDkm: Boolean = false,
    modifier: Modifier = Modifier
) {
    val (bgColor, fgColor) = when {
        isDkm || label.equals("DKM", ignoreCase = true) -> BadgeDkmBg to BadgeDkmFg
        label.contains("Ustadz", ignoreCase = true) -> BadgeUstadzBg to BadgeUstadzFg
        label.contains("Remaja", ignoreCase = true) -> BadgeRemajaBg to BadgeRemajaFg
        label.contains("Donatur", ignoreCase = true) -> BadgeDonaturBg to BadgeDonaturFg
        else -> BadgeJamaahBg to BadgeJamaahFg
    }
    Surface(
        modifier = modifier,
        color = bgColor,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(0.75.dp, fgColor.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (isDkm || label.equals("DKM", ignoreCase = true)) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(11.dp)
                )
            } else if (label.contains("Ustadz", ignoreCase = true)) {
                Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(11.dp)
                )
            }
            Text(
                text = if (isDkm && label == "DKM") "Pengurus DKM" else label,
                color = fgColor,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VerifiedBadgeIcon(
    size: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = Icons.Filled.Verified,
        contentDescription = "Akun terverifikasi centang biru",
        tint = VerifiedBlue,
        modifier = modifier.size(size)
    )
}

@Composable
fun OnlineStatusChip(
    isOnline: Boolean,
    lastSeenText: String? = null,
    modifier: Modifier = Modifier
) {
    val dotColor = if (isOnline) SuccessGreen else OfflineSlate
    val label = when {
        isOnline -> "Online"
        !lastSeenText.isNullOrBlank() -> "Offline · $lastSeenText"
        else -> "Offline"
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = dotColor.copy(alpha = 0.14f),
        border = BorderStroke(0.75.dp, dotColor.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                color = if (isOnline) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun resolveDefaultAvatarRes(
    displayName: String,
    label: String = "",
    isDkm: Boolean = false,
    seedKey: String = ""
): Int {
    val nameLower = displayName.lowercase(Locale.ROOT)
    val labelLower = label.lowercase(Locale.ROOT)

    val femaleKeywords = listOf(
        "siti", "aisyah", "fatimah", "dewi", "nur", "rina", "putri", "laila",
        "zahra", "salma", "khadijah", "maryam", "hana", "hanna", "ani", "ayu",
        "fitri", "indah", "nisa", "ratna", "sri", "tia", "wulan", "yuni", "jenna",
        "ibunda", "ibu", "ummi", "bunda"
    )
    if (femaleKeywords.any { nameLower.contains(it) }) {
        return R.drawable.img_avatar_jamaah_hijab
    }
    if (labelLower.contains("ustadz") || labelLower.contains("imam") || nameLower.contains("ustadz") || nameLower.contains("h. ")) {
        return R.drawable.img_avatar_ustadz
    }
    if (labelLower.contains("remaja")) {
        return R.drawable.img_avatar_remaja
    }

    val pool = listOf(
        R.drawable.img_avatar_jamaah_pria,
        R.drawable.img_avatar_jamaah_hijab,
        R.drawable.img_avatar_ustadz,
        R.drawable.img_avatar_remaja
    )
    val seed = seedKey.ifBlank { displayName }
    if (isDkm && abs(seed.hashCode()) % 2 == 0) {
        return R.drawable.img_avatar_ustadz
    }
    return pool[abs(seed.hashCode()) % pool.size]
}

@Composable
fun UserAvatar(
    displayName: String,
    avatarBase64: String?,
    isDkm: Boolean = false,
    size: Dp = 42.dp,
    showPresence: Boolean = false,
    isOnline: Boolean = false,
    label: String = "",
    avatarSeed: String = "",
    modifier: Modifier = Modifier
) {
    val bitmap = remember(avatarBase64) { MediaUtils.decodeBase64Bitmap(avatarBase64) }
    val ringColor = if (isDkm) GoldAccent else MaterialTheme.colorScheme.outline
    val avatarRes = remember(displayName, label, isDkm, avatarSeed) {
        resolveDefaultAvatarRes(displayName = displayName, label = label, isDkm = isDkm, seedKey = avatarSeed)
    }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(id = avatarRes)
    } else {
        null
    }

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(if (isDkm) EmeraldPrimary else MaterialTheme.colorScheme.primaryContainer)
                .border(1.5.dp, ringColor.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.cd_user_avatar),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                AsyncImage(
                    model = avatarRes,
                    contentDescription = stringResource(R.string.cd_user_avatar),
                    placeholder = previewPainter,
                    error = previewPainter,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }
        if (showPresence) {
            val dotSize = if (size >= 56.dp) 14.dp else 11.dp
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(1.8.dp)
                    .clip(CircleShape)
                    .background(if (isOnline) SuccessGreen else OfflineSlate)
            )
        }
    }
}

@Composable
fun Base64MediaImage(
    base64: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val bitmap = remember(base64) { MediaUtils.decodeBase64Bitmap(base64) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    }
}

@Composable
fun RamadhanCountdownCard(
    countdown: RamadhanCountdown,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = EmeraldPrimary,
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(EmeraldHeader, EmeraldPrimary, EmeraldDeep)
                    )
                )
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (countdown.isRamadhanActive) countdown.targetLabel
                    else "Hitung Mundur Ramadhan ${countdown.ramadhanYearHijri} H",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = Color.White.copy(alpha = 0.92f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!countdown.isRamadhanActive) {
                        RamadhanDigitColumn(countdown.days.toString().padStart(2, '0'), "Hari")
                        VerticalCountdownDivider()
                    }
                    RamadhanDigitColumn(countdown.hours.toString().padStart(2, '0'), "Jam")
                    VerticalCountdownDivider()
                    RamadhanDigitColumn(countdown.minutes.toString().padStart(2, '0'), "Menit")
                    VerticalCountdownDivider()
                    RamadhanDigitColumn(countdown.seconds.toString().padStart(2, '0'), "Detik")
                }

                Text(
                    text = countdown.subLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldLight.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun RamadhanDigitColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.78f)
        )
    }
}

@Composable
private fun VerticalCountdownDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(34.dp)
            .background(Color.White.copy(alpha = 0.25f))
    )
}

@Composable
fun VideoThumbnailOverlay(
    base64: String?,
    durationSec: Long,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A1F17)),
        contentAlignment = Alignment.Center
    ) {
        if (!base64.isNullOrBlank()) {
            Base64MediaImage(
                base64 = base64,
                contentDescription = stringResource(R.string.cd_thread_media),
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f))
        )
        Surface(
            shape = CircleShape,
            color = GoldLight.copy(alpha = 0.94f),
            modifier = Modifier.size(52.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Putar video",
                    tint = EmeraldDeep,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color.Black.copy(alpha = 0.72f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
        ) {
            Text(
                text = "VIDEO · ${MediaUtils.formatDuration(durationSec)}",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun VideoPreviewDialog(
    videoUriString: String?,
    thumbnailBase64: String?,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup video", tint = Color.White)
            }

            if (!videoUriString.isNullOrBlank()) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val controller = MediaController(ctx)
                            controller.setAnchorView(this)
                            setMediaController(controller)
                            setVideoURI(Uri.parse(videoUriString))
                            setOnPreparedListener { mp ->
                                mp.isLooping = false
                                start()
                            }
                            setOnErrorListener { _, _, _ -> true }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(14.dp))
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!thumbnailBase64.isNullOrBlank()) {
                        Base64MediaImage(
                            base64 = thumbnailBase64,
                            contentDescription = "Pratinjau video",
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 10f)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    Text(
                        text = "Video tersimpan di perangkat pengunggah. Hubungkan Firebase Storage untuk streaming lintas perangkat.",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector = Icons.Outlined.Forum,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(4.dp))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

fun formatRelativeTimeId(timestamp: Timestamp?): String {
    if (timestamp == null) return "Baru saja"
    val diffSec = ((System.currentTimeMillis() - timestamp.toDate().time) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Baru saja"
        diffSec < 3600L -> "${diffSec / 60L} mnt lalu"
        diffSec < 86_400L -> "${diffSec / 3600L} jam lalu"
        diffSec < 604_800L -> "${diffSec / 86_400L} hari lalu"
        else -> "${diffSec / 604_800L} mgg lalu"
    }
}

fun formatFullDateTimeId(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    val sdf = SimpleDateFormat("EEE, dd MMM yyyy · HH:mm 'WIB'", Locale("id", "ID"))
    return sdf.format(date)
}

@Composable
fun CreatorFooter(
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Text(
        text = "Made with ❤️ by jennaschultz",
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
        color = textColor,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    )
}

@Composable
fun NotificationBellButton(
    unreadCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Box(modifier = modifier) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = if (unreadCount > 0) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsNone,
                contentDescription = if (unreadCount > 0) "$unreadCount notifikasi belum dibaca" else "Notifikasi",
                tint = if (unreadCount > 0) GoldLight else tint
            )
        }
        if (unreadCount > 0) {
            Surface(
                shape = CircleShape,
                color = com.example.ui.theme.DangerRed,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .size(18.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun ZoomableImageDialog(
    title: String,
    base64: String? = null,
    drawableRes: Int? = null,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val bitmap = remember(base64) { if (base64 != null) MediaUtils.decodeBase64Bitmap(base64) else null }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
        ) {
            // Zoomable image area with pinch + double-tap
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(0.6f, 4.0f)
                            scale = newScale
                            offset = if (newScale > 1f) {
                                offset + pan
                            } else {
                                Offset.Zero
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.5f
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                val imgMod = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )

                when {
                    drawableRes != null -> Image(
                        painter = painterResource(id = drawableRes),
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = imgMod
                    )
                    bitmap != null -> Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = imgMod
                    )
                }
            }

            // Top bar with title & close button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Tutup gambar",
                        tint = Color.White
                    )
                }
            }

            // Bottom Zoom Out / Reset / Zoom In Controls
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF142B22).copy(alpha = 0.92f),
                border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.35f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    IconButton(
                        onClick = {
                            scale = (scale - 0.35f).coerceIn(0.6f, 4.0f)
                            if (scale <= 1f) offset = Offset.Zero
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ZoomOut,
                            contentDescription = "Perkecil gambar",
                            tint = Color.White
                        )
                    }
                    TextButton(
                        onClick = {
                            scale = 1f
                            offset = Offset.Zero
                        }
                    ) {
                        Text(
                            text = "${(scale * 100).toInt()}%",
                            color = GoldLight,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = { scale = (scale + 0.35f).coerceIn(0.6f, 4.0f) }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ZoomIn,
                            contentDescription = "Perbesar gambar",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

