package com.moments.app.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moments.app.R
import com.moments.app.data.AlbumWithMoments
import com.moments.app.ui.theme.CaveatHand
import com.moments.app.ui.theme.MomentsPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class BurstParticle(
    val angleRad: Float,
    val speed: Float,
    val radius: Float,
    val isGold: Boolean
)

private data class AppVersionInfo(
    val versionName: String,
    val versionCode: Long
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun AboutScreen(
    albums: List<AlbumWithMoments>,
    isNightGarden: Boolean,
    disableAtmosphere: Boolean = false,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val bgColor = MaterialTheme.colorScheme.background
    val vineColor = if (isNightGarden) MomentsPalette.Sage else MomentsPalette.Forest
    val leafColor = if (isNightGarden) MomentsPalette.DeepMoss else MomentsPalette.Moss
    val budColor = if (isNightGarden) MomentsPalette.GoldLeaf else MomentsPalette.Terracotta
    val micaBrush = if (isNightGarden) {
        Brush.verticalGradient(listOf(MomentsPalette.NightMicaFallback, MomentsPalette.NightMica))
    } else {
        Brush.verticalGradient(listOf(MomentsPalette.PaperMicaFallback, MomentsPalette.PaperMica))
    }
    val micaBorder = if (isNightGarden) {
        MomentsPalette.NightMicaTopBorder
    } else {
        MomentsPalette.PaperMicaTopBorder
    }

    val versionInfo = remember(context) {
        try {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }
            AppVersionInfo(
                versionName = pkgInfo.versionName ?: "1.1",
                versionCode = code
            )
        } catch (_: Exception) {
            AppVersionInfo(versionName = "1.1", versionCode = 1L)
        }
    }

    // Live Garden Stats
    val albumCount = albums.size
    val photoCount = remember(albums) {
        albums.sumOf { item -> item.moments.count { !it.isVideo } }
    }
    val videoCount = remember(albums) {
        albums.sumOf { item -> item.moments.count { it.isVideo } }
    }
    val gardenAgeLabel = remember(albums) {
        val oldest = albums.minOfOrNull { it.album.createdAt }
        if (oldest == null) {
            "Fresh"
        } else {
            val days = ((System.currentTimeMillis() - oldest) / 86_400_000L).coerceAtLeast(0L)
            if (days == 0L) "Day 1" else "${days}d"
        }
    }

    // Shared pulse clock for leading rail bud
    val pulseTransition = rememberInfiniteTransition(label = "aboutBudPulse")
    val sharedPulseScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aboutBudScale"
    )

    // 5× tap Spa logo Easter egg state
    var logoTapCount by remember { mutableIntStateOf(0) }
    var easterEggRevealed by remember { mutableStateOf(false) }
    var copiedVersion by remember { mutableStateOf(false) }
    val burstProgress = remember { Animatable(0f) }
    val burstParticles = remember {
        val rng = Random(2026)
        List(26) { idx ->
            val baseAngle = (idx.toFloat() / 26f) * (Math.PI * 2.0).toFloat()
            BurstParticle(
                angleRad = baseAngle + (rng.nextFloat() - 0.5f) * 0.35f,
                speed = 90f + rng.nextFloat() * 190f,
                radius = 4f + rng.nextFloat() * 5.5f,
                isGold = idx % 3 != 0
            )
        }
    }

    LaunchedEffect(copiedVersion) {
        if (copiedVersion) {
            delay(1800)
            copiedVersion = false
        }
    }

    fun openExternalUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No app available to open link", Toast.LENGTH_SHORT).show()
        }
    }

    fun computeEffectiveProgress(): Float {
        val maxVal = scrollState.maxValue
        val scrollFraction = if (maxVal <= 0) 1f else (scrollState.value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
        return (0.42f + 0.58f * scrollFraction).coerceIn(0f, 1f)
    }

    val totalNodes = 4

    Surface(
        color = bgColor,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!disableAtmosphere) {
                GardenAtmosphereOverlay(
                    isNightGarden = isNightGarden,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Header (no top-right toggle; automatically follows Night Garden mode)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(micaBrush)
                            .border(1.dp, micaBorder, CircleShape)
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.fillMaxSize()) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    }

                    Text(
                        text = "App & Developer",
                        style = MaterialTheme.typography.headlineSmall
                    )

                    Spacer(modifier = Modifier.size(40.dp))
                }

                // Scrollable Left-Aligned Mini Creeper Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(start = 12.dp, end = 16.dp, top = 8.dp, bottom = 28.dp)
                ) {
                    // Seed Hero Row aligned to the left rail
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Top seed stem starting under the emblem
                        Canvas(
                            modifier = Modifier
                                .width(28.dp)
                                .fillMaxHeight()
                        ) {
                            val railX = size.width * 0.5f
                            val seedY = 28.dp.toPx()
                            drawLine(
                                color = vineColor,
                                start = Offset(railX, seedY),
                                end = Offset(railX, size.height),
                                strokeWidth = 5.5f,
                                cap = StrokeCap.Round
                            )
                            drawCircle(
                                color = budColor.copy(alpha = 0.25f),
                                radius = 11.dp.toPx(),
                                center = Offset(railX, seedY)
                            )
                            drawCircle(
                                color = budColor,
                                radius = 5.dp.toPx(),
                                center = Offset(railX, seedY)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(bottom = 18.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Interactive Moments launcher emblem (5× tap Easter egg)
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MomentsPalette.Forest)
                                        .border(
                                            width = if (isNightGarden) 1.dp else 0.dp,
                                            color = if (isNightGarden) Color.White.copy(alpha = 0.14f) else Color.Transparent,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .bounceClick(pressedScale = 0.88f) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val next = logoTapCount + 1
                                            if (next >= 5) {
                                                logoTapCount = 0
                                                easterEggRevealed = true
                                                scope.launch {
                                                    burstProgress.snapTo(0f)
                                                    burstProgress.animateTo(
                                                        targetValue = 1f,
                                                        animationSpec = tween(
                                                            durationMillis = 1600,
                                                            easing = FastOutSlowInEasing
                                                        )
                                                    )
                                                }
                                            } else {
                                                logoTapCount = next
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                        contentDescription = "Moments app icon",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                scaleX = 1.5f
                                                scaleY = 1.5f
                                            }
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Moments",
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontSize = 34.sp,
                                            lineHeight = 36.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )

                                    // Long-press Version Chip (copies diagnostic info)
                                    Surface(
                                        shape = CircleShape,
                                        color = if (copiedVersion) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                        },
                                        shadowElevation = 0.dp,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .border(
                                                width = 1.dp,
                                                color = if (copiedVersion) {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                                },
                                                shape = CircleShape
                                            )
                                            .combinedClickable(
                                                onClick = {},
                                                onLongClick = {
                                                    val info = "Moments v${versionInfo.versionName} (build ${versionInfo.versionCode}) • Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) • ${Build.MANUFACTURER} ${Build.MODEL}"
                                                    clipboardManager.setText(AnnotatedString(info))
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    copiedVersion = true
                                                    Toast.makeText(context, "Version info copied", Toast.LENGTH_SHORT).show()
                                                }
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (copiedVersion) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                            Text(
                                                text = if (copiedVersion) {
                                                    "COPIED BUILD INFO"
                                                } else {
                                                    "V${versionInfo.versionName} • BUILD ${versionInfo.versionCode}"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = if (copiedVersion) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.secondary
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = easterEggRevealed,
                                enter = fadeIn(tween(420)) + expandVertically()
                            ) {
                                Text(
                                    text = "“Planted with quiet curiosity & late-night tea.”",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = CaveatHand,
                                        fontSize = 20.sp,
                                        lineHeight = 23.sp
                                    ),
                                    color = budColor,
                                    modifier = Modifier.padding(top = 10.dp)
                                )
                            }
                        }
                    }

                    // NODE 01 — THE APP
                    AboutCreeperNodeRow(
                        index = 0,
                        totalNodes = totalNodes,
                        progressProvider = ::computeEffectiveProgress,
                        pulseScaleProvider = { sharedPulseScale },
                        vineColor = vineColor,
                        leafColor = leafColor,
                        budColor = budColor,
                        bgColor = bgColor
                    ) {
                        AboutNodeCard(
                            eyebrow = "NODE 01 • THE APP",
                            title = "A Living Album Viewer"
                        ) {
                            Text(
                                text = "Moments turns your local photos and videos into a growing botanical creeper — designed for calm, offline-first browsing.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AboutPillTag(text = "100% Offline")
                                AboutPillTag(text = "Zero Tracking")
                                AboutPillTag(text = "Local Room DB")
                            }
                        }
                    }

                    // NODE 02 — SOLE DEVELOPER
                    AboutCreeperNodeRow(
                        index = 1,
                        totalNodes = totalNodes,
                        progressProvider = ::computeEffectiveProgress,
                        pulseScaleProvider = { sharedPulseScale },
                        vineColor = vineColor,
                        leafColor = leafColor,
                        budColor = budColor,
                        bgColor = bgColor
                    ) {
                        AboutNodeCard(
                            eyebrow = "NODE 02 • SOLE DEVELOPER",
                            title = "Dhruvil Govani"
                        ) {
                            Text(
                                text = "“Built with care for slow, private memories.”",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = CaveatHand,
                                    fontSize = 19.sp,
                                    lineHeight = 22.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AboutLinkChip(
                                    label = "Instagram",
                                    handle = "@pvtt_dhruvil",
                                    accent = budColor,
                                    onClick = { openExternalUrl("https://instagram.com/pvtt_dhruvil") }
                                )
                                AboutLinkChip(
                                    label = "Telegram",
                                    handle = "@DhruvilGovani",
                                    accent = vineColor,
                                    onClick = { openExternalUrl("https://t.me/DhruvilGovani") }
                                )
                                AboutLinkChip(
                                    label = "GitHub",
                                    handle = "DhruvilGovani",
                                    accent = MaterialTheme.colorScheme.onSurface,
                                    onClick = { openExternalUrl("https://github.com/DhruvilGovani") }
                                )
                            }
                        }
                    }

                    // NODE 03 — GARDEN STATS
                    AboutCreeperNodeRow(
                        index = 2,
                        totalNodes = totalNodes,
                        progressProvider = ::computeEffectiveProgress,
                        pulseScaleProvider = { sharedPulseScale },
                        vineColor = vineColor,
                        leafColor = leafColor,
                        budColor = budColor,
                        bgColor = bgColor
                    ) {
                        AboutNodeCard(
                            eyebrow = "NODE 03 • GARDEN STATS",
                            title = "Growing on This Device"
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AboutStatTile(
                                    value = "$albumCount",
                                    label = if (albumCount == 1) "Album" else "Albums",
                                    modifier = Modifier.weight(1f)
                                )
                                AboutStatTile(
                                    value = "$photoCount",
                                    label = if (photoCount == 1) "Photo" else "Photos",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AboutStatTile(
                                    value = "$videoCount",
                                    label = if (videoCount == 1) "Video" else "Videos",
                                    modifier = Modifier.weight(1f)
                                )
                                AboutStatTile(
                                    value = gardenAgeLabel,
                                    label = "Garden Age",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // NODE 04 — OPEN SOURCE
                    AboutCreeperNodeRow(
                        index = 3,
                        totalNodes = totalNodes,
                        progressProvider = ::computeEffectiveProgress,
                        pulseScaleProvider = { sharedPulseScale },
                        vineColor = vineColor,
                        leafColor = leafColor,
                        budColor = budColor,
                        bgColor = bgColor,
                        isLast = true
                    ) {
                        AboutNodeCard(
                            eyebrow = "NODE 04 • OPEN SOURCE",
                            title = "MIT License"
                        ) {
                            Text(
                                text = "Free and open-source software • © 2026 Dhruvil Govani",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            // Moments GitHub Repository Action Card
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.09f))
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { openExternalUrl("https://github.com/DhruvilGovani/Moments") }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Code,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Moments on GitHub",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "github.com/DhruvilGovani/Moments",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ArrowOutward,
                                    contentDescription = "Open repository",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "CULTIVATED WITH",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "Jetpack Compose",
                                    "Material 3",
                                    "Room",
                                    "Coil",
                                    "Media3",
                                    "Haze",
                                    "ExifInterface"
                                ).forEach { lib ->
                                    AboutPillTag(text = lib)
                                }
                            }
                        }
                    }

                    // Root Rewind Footer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), CircleShape)
                                .bounceClick(pressedScale = 0.88f) {
                                    scope.launch { scrollState.animateScrollTo(0) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFlorist,
                                contentDescription = "Back to top",
                                tint = budColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "End of branch • Tap flower to rewind",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = CaveatHand,
                                fontSize = 18.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Easter Egg Firefly / Petal Burst Overlay (drawn purely in Canvas, zero recomposition)
            if (burstProgress.value > 0f && burstProgress.value < 1f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val p = burstProgress.value
                    val alpha = (1f - p).coerceIn(0f, 1f)
                    val origin = Offset(x = 76.dp.toPx(), y = 126.dp.toPx())
                    burstParticles.forEach { particle ->
                        val dist = particle.speed * density * (0.2f + p * 0.95f)
                        val px = origin.x + cos(particle.angleRad) * dist
                        val py = origin.y + sin(particle.angleRad) * dist + p * p * 42f * density
                        val color = if (particle.isGold) {
                            MomentsPalette.GoldLeaf
                        } else {
                            leafColor
                        }
                        drawCircle(
                            color = color.copy(alpha = alpha * 0.35f),
                            radius = particle.radius * 2.1f * (1f - p * 0.3f),
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = color.copy(alpha = alpha),
                            radius = particle.radius * (1f - p * 0.45f),
                            center = Offset(px, py)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutCreeperNodeRow(
    index: Int,
    totalNodes: Int,
    progressProvider: () -> Float,
    pulseScaleProvider: () -> Float,
    vineColor: Color,
    leafColor: Color,
    budColor: Color,
    bgColor: Color,
    isLast: Boolean = false,
    content: @Composable () -> Unit
) {
    val leafPath = remember { Path() }
    val branchPath = remember { Path() }
    val guideStyle = remember {
        Stroke(
            width = 3.5f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f), 0f)
        )
    }
    val activeStyle = remember { Stroke(width = 5.5f, cap = StrokeCap.Round) }
    val branchStyle = remember { Stroke(width = 3.5f, cap = StrokeCap.Round) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Canvas(
            modifier = Modifier
                .width(28.dp)
                .fillMaxHeight()
        ) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val railX = w * 0.5f
            val nodeY = 26.dp.toPx().coerceAtMost(h * 0.5f)
            val endY = h

            val global = progressProvider().coerceIn(0f, 1f)
            val segProgress = ((global * totalNodes) - index).coerceIn(0f, 1f)
            val isLeading = segProgress in 0.05f..0.99f || (isLast && segProgress >= 0.99f)

            // 1. Faint dashed guide stem
            drawLine(
                color = vineColor.copy(alpha = 0.24f),
                start = Offset(railX, 0f),
                end = Offset(railX, endY),
                strokeWidth = guideStyle.width,
                cap = StrokeCap.Round,
                pathEffect = guideStyle.pathEffect
            )

            // 2. Active grown stem
            if (segProgress > 0.005f) {
                drawLine(
                    color = vineColor,
                    start = Offset(railX, 0f),
                    end = Offset(railX, endY * segProgress),
                    strokeWidth = activeStyle.width,
                    cap = StrokeCap.Round
                )
            }

            // 3. Leaf sprout & ringed bullseye node dot once stem reaches nodeY
            val nodeFraction = (nodeY / endY.coerceAtLeast(1f)).coerceIn(0.05f, 0.95f)
            if (segProgress >= nodeFraction) {
                val leafY = nodeY - 12.dp.toPx()
                if (leafY > 4f) {
                    branchPath.reset()
                    branchPath.moveTo(railX, leafY + 4.dp.toPx())
                    branchPath.quadraticTo(
                        railX + 6.dp.toPx(),
                        leafY + 2.dp.toPx(),
                        railX + 10.dp.toPx(),
                        leafY - 2.dp.toPx()
                    )
                    drawPath(path = branchPath, color = vineColor, style = branchStyle)

                    leafPath.reset()
                    leafPath.moveTo(railX + 4.dp.toPx(), leafY + 3.dp.toPx())
                    leafPath.quadraticTo(
                        railX + 11.dp.toPx(),
                        leafY - 9.dp.toPx(),
                        railX + 17.dp.toPx(),
                        leafY - 3.dp.toPx()
                    )
                    leafPath.quadraticTo(
                        railX + 11.dp.toPx(),
                        leafY + 6.dp.toPx(),
                        railX + 4.dp.toPx(),
                        leafY + 3.dp.toPx()
                    )
                    leafPath.close()
                    drawPath(path = leafPath, color = leafColor)
                }

                // Pulsing halo on leading active node
                if (isLeading) {
                    drawCircle(
                        color = budColor.copy(alpha = 0.22f),
                        radius = 10.dp.toPx() * pulseScaleProvider(),
                        center = Offset(railX, nodeY)
                    )
                }

                // Reference-style ringed terracotta/gold bullseye dot
                drawCircle(
                    color = budColor,
                    radius = 6.5.dp.toPx(),
                    center = Offset(railX, nodeY)
                )
                drawCircle(
                    color = bgColor,
                    radius = 3.6.dp.toPx(),
                    center = Offset(railX, nodeY)
                )
                drawCircle(
                    color = budColor,
                    radius = 2.dp.toPx(),
                    center = Offset(railX, nodeY)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 14.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun AboutNodeCard(
    eyebrow: String,
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp, lineHeight = 27.sp),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun AboutPillTag(text: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shadowElevation = 0.dp
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                letterSpacing = 0.4.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun AboutLinkChip(
    label: String,
    handle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shadowElevation = 0.dp,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = 1.dp,
                color = accent.copy(alpha = 0.25f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Column {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.6.sp),
                    color = accent
                )
                Text(
                    text = handle,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Icon(
                imageVector = Icons.Rounded.ArrowOutward,
                contentDescription = "Open $label",
                tint = accent,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun AboutStatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shadowElevation = 0.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, lineHeight = 25.sp),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}
