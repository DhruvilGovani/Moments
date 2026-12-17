package com.moments.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.moments.app.data.AlbumWithMoments
import com.moments.app.data.CloudinaryUploader
import com.moments.app.ui.theme.MomentsPalette

fun String.limitTitle(maxChars: Int = 25): String {
    val trimmed = this.trim()
    return if (trimmed.length <= maxChars) trimmed else trimmed.take(maxChars - 3).trimEnd() + "..."
}

@Composable
fun AlbumsScreen(
    albums: List<AlbumWithMoments>,
    activeAlbumId: String?,
    isNightGarden: Boolean,
    onSelectAlbum: (String) -> Unit,
    onEditAlbum: (AlbumWithMoments) -> Unit,
    onJoinShared: () -> Unit,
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

    val sharedAlbums = remember(albums) { albums.filter { it.album.isShared } }
    val personalAlbums = remember(albums) { albums.filter { !it.album.isShared } }

    Surface(
        color = bgColor,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            GardenAtmosphereOverlay(
                isNightGarden = isNightGarden,
                modifier = Modifier.fillMaxSize()
            )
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
                            .shadow(4.dp, CircleShape)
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
                            text = "YOUR HERBARIUM",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "All Albums",
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .shadow(4.dp, CircleShape)
                            .clip(CircleShape)
                            .background(micaBrush)
                            .border(1.dp, micaBorder, CircleShape)
                    ) {
                        IconButton(onClick = onNewAlbum, modifier = Modifier.fillMaxSize()) {
                            Icon(Icons.Rounded.Add, contentDescription = "New Album", tint = budColor)
                        }
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Section 1: Shared Albums (on top)
                    item(span = { GridItemSpan(2) }, key = "header-shared") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.People,
                                    contentDescription = null,
                                    tint = budColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "SHARED VINES",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }

                            OutlinedButton(
                                onClick = onJoinShared,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Join Code", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    if (sharedAlbums.isEmpty()) {
                        item(span = { GridItemSpan(2) }, key = "empty-shared") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable(onClick = onJoinShared)
                                    .padding(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Join a friend's album with a 6-character code, or tap Edit on any personal album to share it.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        items(sharedAlbums, key = { it.album.id }) { item ->
                            HerbariumAlbumCard(
                                item = item,
                                isSelected = item.album.id == activeAlbumId,
                                budColor = budColor,
                                onClick = { onSelectAlbum(item.album.id) },
                                onEditClick = { onEditAlbum(item) }
                            )
                        }
                    }

                    // Section 2: Personal Albums (below)
                    item(span = { GridItemSpan(2) }, key = "header-personal") {
                        Text(
                            text = "PERSONAL VINES",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    if (personalAlbums.isEmpty()) {
                        item(span = { GridItemSpan(2) }, key = "empty-personal") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Eco,
                                    contentDescription = null,
                                    tint = budColor,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No personal albums yet",
                                    style = MaterialTheme.typography.headlineSmall,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(onClick = onNewAlbum, shape = CircleShape) {
                                    Text("Plant First Album")
                                }
                            }
                        }
                    } else {
                        items(personalAlbums, key = { it.album.id }) { item ->
                            HerbariumAlbumCard(
                                item = item,
                                isSelected = item.album.id == activeAlbumId,
                                budColor = budColor,
                                onClick = { onSelectAlbum(item.album.id) },
                                onEditClick = { onEditAlbum(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HerbariumAlbumCard(
    item: AlbumWithMoments,
    isSelected: Boolean,
    budColor: Color,
    onClick: () -> Unit,
    onEditClick: () -> Unit
) {
    val context = LocalContext.current
    val rawCoverUri = item.album.coverUri ?: item.moments.firstOrNull()?.imageUri
    val coverUri = rawCoverUri?.let { CloudinaryUploader.thumbnailUrl(it, 640) }
    val tilt = if (item.album.id.hashCode() % 2 == 0) -0.9f else 0.9f
    val imageModel = remember(coverUri) {
        ImageRequest.Builder(context)
            .data(coverUri)
            .size(640)
            .precision(Precision.INEXACT)
            .build()
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .rotate(tilt)
            .border(
                width = if (isSelected) 1.6.dp else 1.dp,
                color = if (isSelected) budColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                shape = RoundedCornerShape(18.dp)
            )
            .bounceClick(onClick = onClick)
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

                // 6-char share code pill if shared
                val code = item.album.shareCode
                if (item.album.isShared && !code.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = budColor,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = code,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Black,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Active",
                        tint = budColor,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(18.dp)
                    )
                }

                // Edit album button
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.56f))
                        .clickable(onClick = onEditClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit album",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = item.album.title.limitTitle(25),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
