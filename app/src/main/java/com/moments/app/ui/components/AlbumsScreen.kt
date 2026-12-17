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
import androidx.compose.foundation.lazy.grid.GridCells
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
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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

                if (albums.isEmpty()) {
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
                            text = "No pressed albums yet",
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Plant your first album to start growing your creeper collection.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(onClick = onNewAlbum, shape = CircleShape) {
                            Text("Plant First Album")
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(albums, key = { it.album.id }) { item ->
                            val isSelected = item.album.id == activeAlbumId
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
    val coverUri = item.album.coverUri ?: item.moments.firstOrNull()?.imageUri
    val tilt = if (item.album.id.hashCode() % 2 == 0) -0.9f else 0.9f
    val imageModel = remember(coverUri) {
        ImageRequest.Builder(context)
            .data(coverUri)
            .size(640)
            .precision(Precision.INEXACT)
            .build()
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
    val checkTint = when {
        isNightGarden -> MomentsPalette.NightBg
        else -> MomentsPalette.PaperBg
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBgColor,
        shadowElevation = if (isSelected) 10.dp else 5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .rotate(tilt)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) titleColor.copy(alpha = 0.25f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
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

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(cardBgColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Active",
                            tint = checkTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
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
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
