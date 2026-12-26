package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.PrayerTimeItem
import com.example.data.QiblaState
import com.example.prayer.PrayerCalculator
import com.example.ui.components.EmeraldTopHeader
import com.example.ui.theme.EmeraldAccentMint
import com.example.ui.theme.EmeraldNightBottom
import com.example.ui.theme.EmeraldNightTop
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun QiblaScreen(
    qiblaState: QiblaState,
    prayerSchedule: List<PrayerTimeItem>,
    usingGps: Boolean,
    onRequestGps: () -> Unit,
    onResetDefault: () -> Unit,
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) onRequestGps()
        else onMessage("Izin lokasi ditolak. Menggunakan koordinat Masjid Al-Falah Pertani.")
    }

    LaunchedEffect(qiblaState.isAligned) {
        if (qiblaState.isAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val rawDiff = ((qiblaState.qiblaBearingDeg.toFloat() - qiblaState.deviceAzimuthDeg + 540f) % 360f) - 180f
    val absDiff = abs(rawDiff)
    val animatedRotation by animateFloatAsState(
        targetValue = -qiblaState.deviceAzimuthDeg,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 260f),
        label = "compass_rot"
    )

    val imsakTime = remember(prayerSchedule) { prayerSchedule.firstOrNull { it.id == "imsak" }?.formattedTime ?: "04:12" }
    val maghribTime = remember(prayerSchedule) { prayerSchedule.firstOrNull { it.id == "maghrib" }?.formattedTime ?: "18:02" }
    val indonesianDate = remember { PrayerCalculator.formatIndonesianDate() }
    val sunnahNote = remember {
        val dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val (hDay, _, _) = PrayerCalculator.calculateHijriDate()
        when {
            dow == Calendar.MONDAY || dow == Calendar.THURSDAY -> "Puasa Sunnah Senin-Kamis"
            hDay in 13..15 -> "Puasa Ayyamul Bidh"
            else -> "Jadwal Imsakiyah Hari Ini"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(EmeraldNightTop, Color(0xFF06251B), EmeraldNightBottom)
                )
            )
    ) {
        EmeraldTopHeader(
            title = "Arah Kiblat & Jadwal Puasa",
            onBackClick = onBack,
            backgroundColor = Color(0xFF0B3728),
            actions = {
                IconButton(
                    onClick = {
                        val hasFine = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val hasCoarse = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasFine || hasCoarse) onRequestGps()
                        else locationLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    modifier = Modifier.testTag("qibla_gps_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = "Perbarui GPS",
                        tint = GoldLight
                    )
                }
            }
        )

        Box(
            modifier = Modifier
                .fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Detailed Golden-Ringed Compass Rose with Centered 3D Kaaba (matching mockup!)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .aspectRatio(1f)
                        .semantics { contentDescription = "Kompas arah kiblat" },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = size.minDimension / 2f - 10.dp.toPx()

                        // Subtle emerald radial glow behind compass
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    EmeraldAccentMint.copy(alpha = if (qiblaState.isAligned) 0.35f else 0.14f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = radius + 12.dp.toPx()
                            ),
                            radius = radius + 12.dp.toPx(),
                            center = center
                        )

                        // Compass interior
                        drawCircle(
                            color = Color(0xFF0A261C),
                            radius = radius,
                            center = center
                        )
                        // Gold outer bezel
                        drawCircle(
                            color = GoldAccent,
                            radius = radius,
                            center = center,
                            style = Stroke(width = 3.dp.toPx())
                        )
                        drawCircle(
                            color = GoldLight.copy(alpha = 0.3f),
                            radius = radius - 14.dp.toPx(),
                            center = center,
                            style = Stroke(width = 1.dp.toPx())
                        )

                        // Rotating dial ticks & cardinal needles
                        rotate(degrees = animatedRotation, pivot = center) {
                            for (deg in 0 until 360 step 5) {
                                val isMajor = deg % 30 == 0
                                val isCardinal = deg % 90 == 0
                                val rad = Math.toRadians((deg - 90).toDouble())
                                val inner = radius - when {
                                    isCardinal -> 18.dp.toPx()
                                    isMajor -> 12.dp.toPx()
                                    else -> 7.dp.toPx()
                                }
                                val outer = radius - 3.dp.toPx()
                                drawLine(
                                    color = when {
                                        deg == 0 -> EmeraldAccentMint
                                        isMajor -> GoldLight
                                        else -> GoldAccent.copy(alpha = 0.45f)
                                    },
                                    start = Offset(
                                        center.x + (inner * cos(rad)).toFloat(),
                                        center.y + (inner * sin(rad)).toFloat()
                                    ),
                                    end = Offset(
                                        center.x + (outer * cos(rad)).toFloat(),
                                        center.y + (outer * sin(rad)).toFloat()
                                    ),
                                    strokeWidth = if (isCardinal) 3.dp.toPx() else if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }

                            // 4-point compass rose star
                            val starOuter = radius * 0.72f
                            val starInner = radius * 0.24f
                            for (i in 0 until 4) {
                                rotate(degrees = i * 90f, pivot = center) {
                                    val pLeft = Path().apply {
                                        moveTo(center.x, center.y - starOuter)
                                        lineTo(center.x - starInner * 0.55f, center.y)
                                        lineTo(center.x, center.y)
                                        close()
                                    }
                                    val pRight = Path().apply {
                                        moveTo(center.x, center.y - starOuter)
                                        lineTo(center.x + starInner * 0.55f, center.y)
                                        lineTo(center.x, center.y)
                                        close()
                                    }
                                    drawPath(pLeft, color = GoldAccent.copy(alpha = 0.65f))
                                    drawPath(pRight, color = EmeraldPrimary.copy(alpha = 0.85f))
                                }
                            }

                            // Qibla directional gold pointer
                            rotate(degrees = qiblaState.qiblaBearingDeg.toFloat(), pivot = center) {
                                val tipY = center.y - radius + 20.dp.toPx()
                                val arrow = Path().apply {
                                    moveTo(center.x, tipY)
                                    lineTo(center.x - 9.dp.toPx(), tipY + 18.dp.toPx())
                                    lineTo(center.x + 9.dp.toPx(), tipY + 18.dp.toPx())
                                    close()
                                }
                                drawPath(arrow, color = if (qiblaState.isAligned) EmeraldAccentMint else GoldLight)
                            }
                        }

                        // Centered 3D Kaaba cube emblem
                        val kaabaW = 46.dp.toPx()
                        val kaabaH = 50.dp.toPx()
                        val left = center.x - kaabaW / 2f
                        val top = center.y - kaabaH / 2f
                        drawRect(
                            color = Color(0xFF141816),
                            topLeft = Offset(left, top),
                            size = Size(kaabaW, kaabaH)
                        )
                        drawRect(
                            color = Color(0xFF222825),
                            topLeft = Offset(left, top),
                            size = Size(kaabaW * 0.5f, kaabaH)
                        )
                        drawRect(
                            color = GoldAccent,
                            topLeft = Offset(left, top),
                            size = Size(kaabaW, kaabaH),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                        // Kiswah gold embroidered band
                        drawRect(
                            color = GoldLight,
                            topLeft = Offset(left, top + 12.dp.toPx()),
                            size = Size(kaabaW, 6.dp.toPx())
                        )
                        // Kaaba door
                        drawRect(
                            color = GoldAccent.copy(alpha = 0.9f),
                            topLeft = Offset(center.x + 4.dp.toPx(), top + 28.dp.toPx()),
                            size = Size(9.dp.toPx(), 16.dp.toPx())
                        )

                        // Top fixed indicator arrow
                        val topTri = Path().apply {
                            moveTo(center.x, 0f)
                            lineTo(center.x - 7.dp.toPx(), 12.dp.toPx())
                            lineTo(center.x + 7.dp.toPx(), 12.dp.toPx())
                            close()
                        }
                        drawPath(topTri, color = EmeraldAccentMint)
                    }

                    // Cardinal letters N / S / W / E
                    Text("N", color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopCenter).padding(top = 0.dp))
                    Text("S", color = Color.White.copy(alpha = 0.7f), fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 0.dp))
                    Text("W", color = Color.White.copy(alpha = 0.7f), fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterStart).padding(start = 2.dp))
                    Text("E", color = Color.White.copy(alpha = 0.7f), fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 2.dp))
                }

                // Large crisp degree readout
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format(Locale.US, "%.2f°", qiblaState.qiblaBearingDeg),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 40.sp,
                        color = EmeraldAccentMint
                    )
                    Text(
                        text = "BARAT LAUT",
                        color = Color.White.copy(alpha = 0.88f),
                        style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 1.5.sp)
                    )
                }

                // Alignment badge pill (matching mockup!)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (qiblaState.isAligned) EmeraldPrimary else Color(0xFF0E3528),
                    border = BorderStroke(
                        1.dp,
                        if (qiblaState.isAligned) EmeraldAccentMint else GoldAccent.copy(alpha = 0.55f)
                    )
                ) {
                    Text(
                        text = when {
                            !qiblaState.hasCompassSensor -> "SUDUT KIBLAT ${String.format("%.1f°", qiblaState.qiblaBearingDeg)} DARI UTARA"
                            qiblaState.isAligned -> "TEPAT MENGARAH KE KIBLAT!"
                            rawDiff > 0 -> "PUTAR KANAN ${String.format("%.0f°", absDiff)}"
                            else -> "PUTAR KIRI ${String.format("%.0f°", absDiff)}"
                        },
                        color = if (qiblaState.isAligned) Color.White else GoldLight,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp)
                    )
                }

                // Coordinates line
                val latDir = if (qiblaState.latitude < 0) "LS" else "LU"
                val lonDir = if (qiblaState.longitude >= 0) "BT" else "BB"
                Text(
                    text = String.format(
                        Locale.US,
                        "%.4f° %s, %.4f° %s · Jarak %.0f km",
                        abs(qiblaState.latitude), latDir,
                        abs(qiblaState.longitude), lonDir,
                        qiblaState.distanceKm
                    ),
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.bodySmall
                )

                if (usingGps) {
                    OutlinedButton(
                        onClick = onResetDefault,
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Kembali ke Koordinat Pertani")
                    }
                }

                Spacer(Modifier.height(2.dp))

                // Bottom crisp White Imsakiyah & Puasa Sunnah Card (matching mockup!)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.NightsStay,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Imsakiyah & Puasa Sunnah",
                                color = Color(0xFF12231C),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Text(
                            text = "$indonesianDate · $sunnahNote",
                            color = Color(0xFF5A6E65),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Imsak", color = Color(0xFF5A6E65), style = MaterialTheme.typography.bodySmall)
                                Text(
                                    imsakTime,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = Color(0xFF12231C)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(34.dp)
                                    .background(Color(0xFFDDE3DF))
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Maghrib", color = Color(0xFF5A6E65), style = MaterialTheme.typography.bodySmall)
                                Text(
                                    maghribTime,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = EmeraldPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
