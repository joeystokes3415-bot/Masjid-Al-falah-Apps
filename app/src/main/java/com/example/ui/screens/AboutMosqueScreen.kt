package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LocalPrefsState
import com.example.data.MosqueConfig
import com.example.ui.components.CreatorFooter
import com.example.ui.components.EmeraldTopHeader
import com.example.ui.components.ZoomableImageDialog
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldLight

private data class AboutPhotoItem(
    val resId: Int,
    val title: String,
    val caption: String
)

@Composable
fun AboutMosqueScreen(
    mosqueConfig: MosqueConfig,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var zoomedPhoto by remember { mutableStateOf<AboutPhotoItem?>(null) }

    val photos = remember {
        listOf(
            AboutPhotoItem(
                resId = R.drawable.img_about_tampak_depan,
                title = "Tampak Depan Masjid Jami' Al-Falah",
                caption = "Bagian depan masjid dengan kubah biru khas, papan nama Masjid Jami' Al-Falah, serta halaman teduh."
            ),
            AboutPhotoItem(
                resId = R.drawable.img_about_ruang_utama,
                title = "Ruang Sholat Utama & Mimbar",
                caption = "Ruang ibadah utama berkarpet hijau lembut, dilengkapi mimbar kayu, mihrab berkaligrafi biru, dan sekat jama'ah."
            ),
            AboutPhotoItem(
                resId = R.drawable.img_about_pintu_utama,
                title = "Pintu Utama & Jendela Kaca Lengkung",
                caption = "Akses masuk menuju ruang utama dengan desain lengkung kayu dan kaca yang terang serta sejuk."
            ),
            AboutPhotoItem(
                resId = R.drawable.img_about_selasar_parkir,
                title = "Selasar Depan & Area Parkir Jama'ah",
                caption = "Selasar beratap luas untuk aktivitas jama'ah, peneduhan saat hujan, serta area parkir kendaraan."
            )
        )
    }

    val displayAddress = mosqueConfig.address.takeIf {
        it.isNotBlank() &&
            !it.equals("Jl. Pertani, Duren Tiga, Jakarta Selatan", ignoreCase = true) &&
            !it.equals("Pertani, Jakarta Selatan", ignoreCase = true)
    } ?: LocalPrefsState.DEFAULT_MOSQUE_ADDRESS

    val shareAction = {
        val text = "${mosqueConfig.mosqueName}\nAlamat: $displayAddress\nMaps: ${LocalPrefsState.DEFAULT_MAPS_URL}\nInfo: ${LocalPrefsState.DEFAULT_PLACE_URL}\n\nMari makmurkan sholat berjama'ah di Masjid Al-Falah Pertani Jakarta Selatan."
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Info Masjid"))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        EmeraldTopHeader(
            title = "Tentang Masjid Al-Falah",
            subtitle = "Profil, alamat & galeri foto resmi",
            onBackClick = onBack,
            actions = {
                IconButton(onClick = shareAction) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Bagikan alamat masjid",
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Profile Card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = EmeraldPrimary,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.NightsStay,
                                            contentDescription = null,
                                            tint = GoldLight,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = mosqueConfig.mosqueName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "Masjid Jami' Lingkungan Pertani",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Text(
                                text = "Masjid Al-Falah Pertani merupakan pusat ibadah, kajian keislaman, dan kegiatan sosial warga di kawasan Duren Tiga, Jakarta Selatan. Aplikasi portal digital ini hadir untuk memudahkan jadwal sholat, pengingat adzan, arah kiblat, Al-Qur'an digital, serta mempererat ukhuwah jama'ah.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Alamat Lengkap",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = displayAddress,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Koordinat: ${LocalPrefsState.DEFAULT_LAT}, ${LocalPrefsState.DEFAULT_LON}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val mapsUri = Uri.parse(LocalPrefsState.DEFAULT_MAPS_URL)
                                        val mapsIntent = Intent(Intent.ACTION_VIEW, mapsUri)
                                        val opened = runCatching {
                                            context.startActivity(mapsIntent)
                                        }.isSuccess
                                        if (!opened) {
                                            val fallbackUri = Uri.parse(
                                                "geo:${LocalPrefsState.DEFAULT_LAT},${LocalPrefsState.DEFAULT_LON}?q=${LocalPrefsState.DEFAULT_LAT},${LocalPrefsState.DEFAULT_LON}(${Uri.encode("Masjid Al Falah")})"
                                            )
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, fallbackUri))
                                            }.onFailure {
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, Uri.parse(LocalPrefsState.DEFAULT_PLACE_URL))
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldPrimary,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("open_mosque_maps_button")
                                ) {
                                    Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Buka Maps")
                                }
                                OutlinedButton(
                                    onClick = shareAction,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Bagikan")
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Galeri Foto Masjid (Ketuk untuk Zoom)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                // All 4 real uploaded photos with clear titles & tap-to-zoom!
                items(photos, key = { it.resId }) { item ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { zoomedPhoto = item }
                            .testTag("about_photo_${item.title.lowercase().take(12).replace(' ', '_')}")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 10f)
                                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                            ) {
                                Image(
                                    painter = painterResource(id = item.resId),
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Black.copy(alpha = 0.58f),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ZoomIn,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Zoom",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = item.caption,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    CreatorFooter()
                }
            }
        }
    }

    zoomedPhoto?.let { photo ->
        ZoomableImageDialog(
            title = photo.title,
            drawableRes = photo.resId,
            onDismiss = { zoomedPhoto = null }
        )
    }
}
