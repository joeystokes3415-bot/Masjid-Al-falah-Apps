package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.THREAD_CATEGORIES
import com.example.data.ThreadComment
import com.example.data.ThreadPost
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.Base64MediaImage
import com.example.ui.components.EmeraldTopHeader
import com.example.ui.components.EmptyStateView
import com.example.ui.components.NotificationBellButton
import com.example.ui.components.OnlineStatusChip
import com.example.ui.components.RoleBadgeChip
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.components.VideoPreviewDialog
import com.example.ui.components.VideoThumbnailOverlay
import com.example.ui.components.ZoomableImageDialog
import com.example.ui.components.formatFullDateTimeId
import com.example.ui.components.formatRelativeTimeId
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun ThreadsScreen(
    currentUser: UserProfile,
    threadsState: UiState<List<ThreadPost>>,
    isBusy: Boolean,
    observeLikeState: (String) -> Flow<Boolean>,
    observeComments: (String) -> Flow<UiState<List<ThreadComment>>>,
    observeAuthorProfile: (String) -> StateFlow<UserProfile?> = { MutableStateFlow(null) },
    onCreateThread: (category: String, description: String, media: com.example.data.EncodedMedia?, pinned: Boolean, onDone: () -> Unit) -> Unit,
    onPublishStarterPosts: () -> Unit,
    onToggleLike: (threadId: String, currentlyLiked: Boolean) -> Unit,
    onAddComment: (threadId: String, text: String, onDone: () -> Unit) -> Unit,
    onDeleteComment: (threadId: String, commentId: String) -> Unit,
    onDeleteThread: (threadId: String) -> Unit,
    onTogglePin: (threadId: String, currentPinned: Boolean) -> Unit,
    unreadNotificationsCount: Int = 0,
    onOpenNotifications: () -> Unit = {}
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf("Semua") }
    var showCreateSheet by remember { mutableStateOf(false) }
    var activeCommentThread by remember { mutableStateOf<ThreadPost?>(null) }
    var activeVideoThread by remember { mutableStateOf<ThreadPost?>(null) }
    var zoomedImageThread by remember { mutableStateOf<ThreadPost?>(null) }
    var threadPendingDelete by remember { mutableStateOf<ThreadPost?>(null) }
    var viewedProfile by remember { mutableStateOf<UserProfile?>(null) }

    val categories = remember { listOf("Semua") + THREAD_CATEGORIES }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Exact Emerald Top Header matching mockup Screen 2 + Notification Bell
        EmeraldTopHeader(
            title = "Threads Jamaah · Kegiatan Masjid",
            subtitle = "Diskusi, kajian, dan kabar Masjid Al-Falah Pertani",
            actions = {
                NotificationBellButton(
                    unreadCount = unreadNotificationsCount,
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("threads_notif_button")
                )
            }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
            ) {
                // Category Pill Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.surface,
                            border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { selectedCategory = cat }
                                .testTag("thread_filter_${cat.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Full-width Emerald CTA matching mockup Screen 2
                if (!currentUser.banned) {
                    Button(
                        onClick = { showCreateSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 10.dp)
                            .height(48.dp)
                            .testTag("create_thread_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Bagikan Kegiatan Jamaah",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                when (threadsState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> {
                        EmptyStateView(
                            icon = Icons.Outlined.Forum,
                            title = "Gagal memuat Threads",
                            subtitle = threadsState.message
                        )
                    }
                    is UiState.Success -> {
                        val filtered = remember(threadsState.data, selectedCategory) {
                            if (selectedCategory == "Semua") threadsState.data
                            else threadsState.data.filter { it.category == selectedCategory }
                        }

                        if (filtered.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = 16.dp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    EmptyStateView(
                                        icon = Icons.Outlined.Forum,
                                        title = if (selectedCategory == "Semua") "Belum ada Threads" else "Belum ada topik $selectedCategory",
                                        subtitle = "Bagikan info kajian, dokumentasi kegiatan, atau sapa jama'ah Masjid Al-Falah Pertani lainnya.",
                                        actionLabel = if (!currentUser.banned) "Buat Thread Pertama" else null,
                                        onAction = { showCreateSheet = true }
                                    )
                                    if (currentUser.isDkmUser && threadsState.data.isEmpty()) {
                                        OutlinedButton(
                                            onClick = onPublishStarterPosts,
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("publish_starter_threads_button")
                                        ) {
                                            Icon(
                                                Icons.Filled.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("Publikasikan Pengumuman Awal DKM")
                                        }
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(filtered, key = { it.id }) { post ->
                                    val isLiked by observeLikeState(post.id)
                                        .collectAsStateWithLifecycle(initialValue = false)
                                    val liveAuthor by observeAuthorProfile(post.authorId)
                                        .collectAsStateWithLifecycle()

                                    ThreadCard(
                                        post = post,
                                        liveAuthor = liveAuthor,
                                        isLiked = isLiked,
                                        canDelete = currentUser.isDkmUser || post.authorId == currentUser.userId,
                                        canPin = currentUser.isDkmUser,
                                        interactionsDisabled = currentUser.banned,
                                        onLike = { onToggleLike(post.id, isLiked) },
                                        onOpenComments = { activeCommentThread = post },
                                        onShare = {
                                            val handle = liveAuthor?.username ?: post.authorUsername
                                            val shareText = "${liveAuthor?.displayName ?: post.authorName} (@$handle) · ${post.category}\n\n${post.description}\n\n— Masjid Al-Falah Pertani Jakarta"
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Bagikan Thread Jama'ah"))
                                        },
                                        onOpenVideo = { activeVideoThread = post },
                                        onOpenImage = { zoomedImageThread = post },
                                        onDelete = { threadPendingDelete = post },
                                        onTogglePin = { onTogglePin(post.id, post.pinned) },
                                        onAuthorTap = {
                                            viewedProfile = liveAuthor ?: UserProfile(
                                                userId = post.authorId,
                                                username = post.authorUsername,
                                                displayName = post.authorName,
                                                role = post.authorRole,
                                                label = post.authorLabel,
                                                bio = "Anggota komunitas Masjid Al-Falah Pertani"
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        CreateThreadSheet(
            currentUser = currentUser,
            isBusy = isBusy,
            onDismiss = { showCreateSheet = false },
            onSubmit = { category, description, media, pinned ->
                onCreateThread(category, description, media, pinned) {
                    showCreateSheet = false
                }
            }
        )
    }

    activeCommentThread?.let { thread ->
        ThreadCommentsSheet(
            thread = thread,
            currentUser = currentUser,
            commentsFlow = remember(thread.id) { observeComments(thread.id) },
            observeAuthorProfile = observeAuthorProfile,
            onDismiss = { activeCommentThread = null },
            onSendComment = { text, onDone ->
                onAddComment(thread.id, text, onDone)
            },
            onDeleteComment = { commentId ->
                onDeleteComment(thread.id, commentId)
            }
        )
    }

    activeVideoThread?.let { thread ->
        VideoPreviewDialog(
            videoUriString = thread.mediaLocalUri,
            thumbnailBase64 = thread.mediaBase64,
            onDismiss = { activeVideoThread = null }
        )
    }

    zoomedImageThread?.let { thread ->
        ZoomableImageDialog(
            title = "${thread.authorName} · ${thread.category}",
            base64 = thread.mediaBase64,
            onDismiss = { zoomedImageThread = null }
        )
    }

    threadPendingDelete?.let { thread ->
        AlertDialog(
            onDismissRequest = { threadPendingDelete = null },
            title = { Text("Hapus Thread?") },
            text = { Text("Thread ini akan dihapus secara permanen dari forum jama'ah.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteThread(thread.id)
                        threadPendingDelete = null
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { threadPendingDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }

    viewedProfile?.let { mini ->
        val onlineNow = mini.isCurrentlyOnline()
        val lastSeenText = if (!onlineNow && mini.lastSeenAt != null) formatRelativeTimeId(mini.lastSeenAt) else null
        AlertDialog(
            onDismissRequest = { viewedProfile = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    UserAvatar(
                        displayName = mini.displayName,
                        avatarBase64 = mini.avatarBase64,
                        isDkm = mini.isDkmUser,
                        size = 48.dp,
                        showPresence = true,
                        isOnline = onlineNow,
                        label = mini.label,
                        avatarSeed = mini.userId
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(mini.displayName, style = MaterialTheme.typography.titleMedium)
                            if (mini.verified) {
                                VerifiedBadgeIcon(size = 17.dp)
                            }
                        }
                        Text(
                            "@${mini.username}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RoleBadgeChip(label = mini.label, isDkm = mini.isDkmUser)
                        OnlineStatusChip(isOnline = onlineNow, lastSeenText = lastSeenText)
                    }
                    Text(
                        text = mini.bio.ifBlank { "Anggota Masjid Al-Falah Pertani." },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewedProfile = null }) {
                    Text("Tutup")
                }
            }
        )
    }
}

@Composable
fun ThreadCard(
    post: ThreadPost,
    liveAuthor: UserProfile? = null,
    isLiked: Boolean,
    canDelete: Boolean,
    canPin: Boolean,
    interactionsDisabled: Boolean,
    onLike: () -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit,
    onOpenVideo: () -> Unit,
    onOpenImage: () -> Unit = {},
    onDelete: () -> Unit,
    onTogglePin: () -> Unit,
    onAuthorTap: () -> Unit
) {
    val heartColor by animateColorAsState(
        targetValue = if (isLiked) DangerRed else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "like_tint"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        border = BorderStroke(
            width = if (post.pinned) 1.5.dp else 1.dp,
            color = if (post.pinned) GoldAccent.copy(alpha = 0.7f)
            else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (post.pinned) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Disematkan oleh DKM",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldAccent
                    )
                }
            }

            // Author header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onAuthorTap),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val authorIsOnline = liveAuthor?.isCurrentlyOnline() == true
                    val authorIsVerified = liveAuthor?.verified == true
                    val authorDisplayName = liveAuthor?.displayName?.ifBlank { post.authorName } ?: post.authorName
                    val authorHandle = liveAuthor?.username?.ifBlank { post.authorUsername } ?: post.authorUsername
                    val authorIsDkm = (liveAuthor?.isDkmUser) ?: (post.authorRole == "dkm")
                    val authorLabel = liveAuthor?.label?.ifBlank { post.authorLabel } ?: post.authorLabel

                    UserAvatar(
                        displayName = authorDisplayName,
                        avatarBase64 = liveAuthor?.avatarBase64,
                        isDkm = authorIsDkm,
                        size = 44.dp,
                        showPresence = true,
                        isOnline = authorIsOnline,
                        label = authorLabel,
                        avatarSeed = post.authorId
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        RoleBadgeChip(
                            label = authorLabel,
                            isDkm = authorIsDkm
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = authorDisplayName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (authorIsVerified) {
                                VerifiedBadgeIcon(size = 15.dp)
                            }
                        }
                        Text(
                            text = "@$authorHandle · ${formatRelativeTimeId(post.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatFullDateTimeId(post.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (canPin || canDelete) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (canPin) {
                            IconButton(onClick = onTogglePin) {
                                Icon(
                                    imageVector = if (post.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = if (post.pinned) "Lepas sematkan" else "Sematkan thread",
                                    tint = if (post.pinned) GoldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        if (canDelete) {
                            IconButton(onClick = onDelete) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Hapus thread",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Category Pill
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            ) {
                Text(
                    text = post.category,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            // Description body
            Text(
                text = post.description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Optional photo / video media (tap photo to zoom in/out!)
            when (post.mediaType) {
                "image" -> {
                    if (!post.mediaBase64.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onOpenImage)
                                .testTag("thread_image_zoom_${post.id}")
                        ) {
                            Base64MediaImage(
                                base64 = post.mediaBase64,
                                contentDescription = stringResource(R.string.cd_thread_media),
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Black.copy(alpha = 0.56f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ZoomIn,
                                        contentDescription = "Perbesar foto",
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Zoom",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
                "video" -> {
                    VideoThumbnailOverlay(
                        base64 = post.mediaBase64,
                        durationSec = post.videoDurationSec,
                        modifier = Modifier.clickable(onClick = onOpenVideo)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Interactive Like, Comment, & Share bar matching mockup
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !interactionsDisabled, onClick = onLike)
                            .padding(horizontal = 10.dp)
                            .testTag("like_button_${post.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (isLiked) "Batal suka" else "Suka",
                            tint = heartColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "${post.likesCount.coerceAtLeast(0L)} Suka",
                            style = MaterialTheme.typography.labelLarge,
                            color = heartColor
                        )
                    }

                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenComments)
                            .padding(horizontal = 10.dp)
                            .testTag("comment_button_${post.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Komentar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = "${post.commentsCount.coerceAtLeast(0L)} Balasan",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("share_button_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Bagikan thread",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
