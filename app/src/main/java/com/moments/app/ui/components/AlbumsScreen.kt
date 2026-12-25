package com.moments.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import coil.size.Precision
import com.moments.app.data.AlbumWithMoments
import com.moments.app.data.rememberResolvedMedia
import com.moments.app.ui.theme.MomentsPalette

fun String.limitTitle(maxChars: Int = 25): String {
    val trimmed = this.trim()
    return if (trimmed.length <= maxChars) trimmed else trimmed.take(maxChars - 3).trimEnd() + "..."
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AlbumsScreen(
    albums: List<AlbumWithMoments>,
    activeAlbumId: String?,
    isNightGarden: Boolean,
    disableAtmosphere: Boolean = false,
    isPrivateMode: Boolean = false,
    enablePrivateAlbums: Boolean = false,
    onSelectAlbum: (String) -> Unit,
    onEditAlbum: (AlbumWithMoments) -> Unit,
    onReorderAlbums: (List<String>) -> Unit = {},
    onOpenPrivateVault: () -> Unit = {},
    onExitPrivateVault: () -> Unit = {},
    onChangePin: () -> Unit = {},
    onBack: () -> Unit,
    onNewAlbum: () -> Unit
) {
    val bgColor = MaterialTheme.colorScheme.background
    val budColor = if (isNightGarden) MomentsPalette.GoldLeaf else MomentsPalette.Terracotta
    val micaBrush = if (isNightGarden) {
        Brush.verticalGradient(listOf(MomentsPalette.NightMicaFallback, MomentsPalette.NightMica))
    } else {
        Brush.verticalGradient(listOf(MomentsPalette.PaperMicaFallback, MomentsPalette.PaperMica))
    }
    val micaBorder = if (isNightGarden) MomentsPalette.NightMicaTopBorder else MomentsPalette.PaperMicaTopBorder

    val haptics = LocalHapticFeedback.current
    val gridState = rememberLazyGridState()
    val orderedAlbums = remember { mutableStateListOf<AlbumWithMoments>() }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    val currentOnReorder by rememberUpdatedState(onReorderAlbums)

    LaunchedEffect(albums, draggingId) {
        if (draggingId == null) {
            orderedAlbums.clear()
            orderedAlbums.addAll(albums)
        }
    }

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
                // Top Herbarium Header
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

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isPrivateMode) "PRIVATE HERBARIUM" else "YOUR HERBARIUM",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPrivateMode) budColor else MaterialTheme.colorScheme.secondary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "All Albums",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            if (isPrivateMode) {
                                Surface(
                                    shape = CircleShape,
                                    color = budColor.copy(alpha = 0.18f),
                                    shadowElevation = 0.dp
                                ) {
                                    Text(
                                        text = "PRIVATE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = budColor,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isPrivateMode) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(micaBrush)
                                    .border(1.dp, micaBorder, CircleShape)
                            ) {
                                IconButton(onClick = onChangePin, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        Icons.Rounded.Password,
                                        contentDescription = "Change PIN",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(micaBrush)
                                .border(1.dp, micaBorder, CircleShape)
                        ) {
                            IconButton(onClick = onNewAlbum, modifier = Modifier.fillMaxSize()) {
                                Icon(Icons.Rounded.Add, contentDescription = "New Album", tint = budColor)
                            }
                        }
                    }
                }

                if (orderedAlbums.isEmpty() && albums.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Eco,
                            contentDescription = null,
                            tint = budColor,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (isPrivateMode) "No private albums yet" else "No pressed albums yet",
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isPrivateMode) {
                                "Imported photos & videos are encrypted inside Moments so you can safely hide or delete the originals."
                            } else {
                                "Plant your first album to start growing your creeper collection."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(onClick = onNewAlbum, shape = CircleShape) {
                            Text(if (isPrivateMode) "Create Private Album" else "Plant First Album")
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = 14.dp,
                            top = 14.dp,
                            bottom = if (enablePrivateAlbums || isPrivateMode) 86.dp else 14.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(orderedAlbums, key = { it.album.id }) { item ->
                            val isSelected = item.album.id == activeAlbumId
                            val isDragging = draggingId == item.album.id

                            Box(
                                modifier = Modifier
                                    .then(if (!isDragging) Modifier.animateItem() else Modifier)
                                    .zIndex(if (isDragging) 1f else 0f)
                                    .graphicsLayer {
                                        if (isDragging) {
                                            translationX = dragOffset.x
                                            translationY = dragOffset.y
                                            scaleX = 1.05f
                                            scaleY = 1.05f
                                            alpha = 0.94f
                                        }
                                    }
                                    .pointerInput(item.album.id) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                draggingId = item.album.id
                                                dragOffset = Offset.Zero
                                            },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                dragOffset += amount

                                                val visible = gridState.layoutInfo.visibleItemsInfo
                                                val currentInfo = visible.firstOrNull { it.key == item.album.id }
                                                    ?: return@detectDragGesturesAfterLongPress

                                                val centerX = currentInfo.offset.x + dragOffset.x + currentInfo.size.width / 2f
                                                val centerY = currentInfo.offset.y + dragOffset.y + currentInfo.size.height / 2f

                                                val targetInfo = visible.firstOrNull { candidate ->
                                                    candidate.key != item.album.id &&
                                                        centerX in candidate.offset.x.toFloat()..(candidate.offset.x + candidate.size.width).toFloat() &&
                                                        centerY in candidate.offset.y.toFloat()..(candidate.offset.y + candidate.size.height).toFloat()
                                                }

                                                if (targetInfo != null) {
                                                    val fromIdx = orderedAlbums.indexOfFirst { it.album.id == item.album.id }
                                                    val toIdx = orderedAlbums.indexOfFirst { it.album.id == targetInfo.key }
                                                    if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
                                                        val moved = orderedAlbums.removeAt(fromIdx)
                                                        orderedAlbums.add(toIdx, moved)
                                                        dragOffset += Offset(
                                                            x = (currentInfo.offset.x - targetInfo.offset.x).toFloat(),
                                                            y = (currentInfo.offset.y - targetInfo.offset.y).toFloat()
                                                        )
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                val newOrder = orderedAlbums.map { it.album.id }
                                                draggingId = null
                                                dragOffset = Offset.Zero
                                                currentOnReorder(newOrder)
                                            },
                                            onDragCancel = {
                                                draggingId = null
                                                dragOffset = Offset.Zero
                                            }
                                        )
                                    }
                            ) {
                                HerbariumAlbumCard(
                                    item = item,
                                    isSelected = isSelected,
                                    isNightGarden = isNightGarden,
                                    budColor = budColor,
                                    onClick = { onSelectAlbum(item.album.id) },
                                    onEditClick = { onEditAlbum(item) }
                                )
                            }
                        }
                    }
                }
            }

            // Floating Lock / Exit Private Vault Button (bottom-right, shadow-free Mica circle)
            if (isPrivateMode || enablePrivateAlbums) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 16.dp, bottom = 16.dp)
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(micaBrush)
                        .border(1.dp, micaBorder, CircleShape)
                        .bounceClick(pressedScale = 0.90f) {
                            if (isPrivateMode) onExitPrivateVault() else onOpenPrivateVault()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPrivateMode) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        contentDescription = if (isPrivateMode) "Lock & exit private herbarium" else "Open private herbarium",
                        tint = budColor,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HerbariumAlbumCard(
    item: AlbumWithMoments,
    isSelected: Boolean,
    isNightGarden: Boolean,
    budColor: Color,
    onClick: () -> Unit,
    onEditClick: () -> Unit
) {
    val context = LocalContext.current
    val firstMoment = item.moments.firstOrNull()
    val coverUri = item.album.coverUri ?: firstMoment?.imageUri
    val resolvedCoverUri = rememberResolvedMedia(coverUri)
    val isCoverVideo = item.album.coverUri == null && (firstMoment?.isVideo == true)
    val tilt = if (item.album.id.hashCode() % 2 == 0) -0.9f else 0.9f
    val imageModel = remember(resolvedCoverUri, isCoverVideo) {
        resolvedCoverUri?.let {
            ImageRequest.Builder(context)
                .data(it)
                .apply { if (isCoverVideo) videoFrameMillis(800) }
                .size(640)
                .precision(Precision.INEXACT)
                .build()
        }
    }

    val cardBgColor = when {
        isSelected && isNightGarden -> MomentsPalette.GoldLeaf
        isSelected -> MomentsPalette.Forest
        else -> MaterialTheme.colorScheme.surface
    }
    val titleColor = when {
        isSelected && isNightGarden -> MomentsPalette.NightBg
        isSelected -> MomentsPalette.PaperBg
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBgColor,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .rotate(tilt)
            .then(
                if (!isSelected) {
                    Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(18.dp)
                    )
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.85f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (coverUri != null) {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = item.album.title.limitTitle(25),
                        contentScale = ContentScale.Crop,
                        alignment = BiasAlignment(item.album.coverBiasX, item.album.coverBiasY),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val s = item.album.coverScale.coerceIn(1f, 2.8f)
                                scaleX = s
                                scaleY = s
                            }
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Eco,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(30.dp)
                    )
                }

                // Edit pencil button (top-right)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.56f))
                        .clickable(onClick = onEditClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit album",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }

                // Moment count badge
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.56f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = "${item.moments.size} ${if (item.moments.size == 1) "leaf" else "leaves"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = item.album.title.limitTitle(25),
                style = MaterialTheme.typography.headlineSmall,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
