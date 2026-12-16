package com.moments.app.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.moments.app.data.AlbumWithMoments
import com.moments.app.data.MomentEntity
import com.moments.app.ui.components.AddMomentDialog
import com.moments.app.ui.components.CreeperVineSegment
import com.moments.app.ui.components.LightboxDialog
import com.moments.app.ui.components.NewAlbumDialog
import com.moments.app.ui.components.SettingsDialog
import com.moments.app.ui.theme.CaveatHand
import com.moments.app.ui.theme.MomentsPalette
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import kotlinx.coroutines.launch

@Composable
fun MomentsScreen(
    uiState: MomentsUiState,
    onSelectAlbum: (String) -> Unit,
    onToggleNightGarden: () -> Unit,
    onAddMoment: (String, String, String, Uri?) -> Unit,
    onCreateAlbum: (String, String, String, List<Uri>) -> Unit,
    onUpdateMoment: (MomentEntity, String, String) -> Unit
) {
    val activeAlbum = uiState.activeAlbum
    val listState = rememberLazyListState()
    val hazeState = remember { HazeState() }
    val scope = rememberCoroutineScope()

    val momentCount = activeAlbum?.moments?.size ?: 0
    val liveVineProgress by remember(momentCount) {
        derivedStateOf {
            if (momentCount <= 0) return@derivedStateOf 0f
            val firstIdx = listState.firstVisibleItemIndex
            val offsetPx = listState.firstVisibleItemScrollOffset
            val currentMomentPos = (firstIdx - 1) + (offsetPx / 520f) + 1.15f
            (currentMomentPos / momentCount.toFloat()).coerceIn(0.04f, 1f)
        }
    }

    var lightboxStartIndex by remember { mutableStateOf<Int?>(null) }
    var showAddMenu by remember { mutableStateOf(false) }
    var showAddMomentDialog by remember { mutableStateOf(false) }
    var showNewAlbumDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val vineColor = if (uiState.isNightGarden) MomentsPalette.Sage else MomentsPalette.Forest
    val leafColor = if (uiState.isNightGarden) MomentsPalette.DeepMoss else MomentsPalette.Moss
    val budColor = if (uiState.isNightGarden) MomentsPalette.GoldLeaf else MomentsPalette.Terracotta
    val bgColor = MaterialTheme.colorScheme.background
    val glassBg = if (uiState.isNightGarden) MomentsPalette.NightGlass else MomentsPalette.PaperGlass

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        if (activeAlbum == null) {
            EmptyGardenState(
                budColor = budColor,
                title = "Your garden is empty",
                subtitle = "Tap + in the top right to plant your first album.",
                buttonLabel = "Plant First Album",
                onAction = { showNewAlbumDialog = true }
            )
        } else if (activeAlbum.moments.isEmpty()) {
            EmptyGardenState(
                budColor = budColor,
                title = activeAlbum.album.title,
                subtitle = "This vine has no photos yet. Add your first moment.",
                buttonLabel = "Add First Photo",
                onAction = { showAddMomentDialog = true }
            )
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    top = statusTop + 56.dp,
                    bottom = navBottom + 96.dp,
                    start = 12.dp,
                    end = 12.dp
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .haze(state = hazeState)
            ) {
                // Hero Seed Header
                item(key = "hero-${activeAlbum.album.id}") {
                    AlbumHeroHeader(album = activeAlbum, budColor = budColor)
                }

                // Alternating Creeper Vine Nodes
                itemsIndexed(
                    items = activeAlbum.moments,
                    key = { _, moment -> moment.id }
                ) { idx, moment ->
                    val photoOnRight = idx % 2 == 0
                    val segStart = idx.toFloat() / activeAlbum.moments.size.toFloat()
                    val segEnd = (idx + 1).toFloat() / activeAlbum.moments.size.toFloat()
                    val segmentProgress = ((liveVineProgress - segStart) / (segEnd - segStart)).coerceIn(0f, 1f)
                    CreeperTimelineRow(
                        index = idx,
                        moment = moment,
                        photoOnRight = photoOnRight,
                        segmentProgress = segmentProgress,
                        isLast = idx == activeAlbum.moments.lastIndex,
                        vineColor = vineColor,
                        leafColor = leafColor,
                        budColor = budColor,
                        bgColor = bgColor,
                        onPhotoClick = { lightboxStartIndex = idx }
                    )
                }

                // Rewind to Root Footer
                item(key = "footer") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 20.dp, bottom = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    scope.launch { listState.animateScrollToItem(0) }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFlorist,
                                    contentDescription = "Rewind to root",
                                    tint = budColor
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "End of branch • Rewind to root",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = CaveatHand),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Top-Right Corner: Cute Plus (+) beside Settings Button
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 10.dp, end = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .hazeChild(
                            state = hazeState,
                            style = HazeStyle(
                                backgroundColor = glassBg,
                                tint = HazeTint(glassBg),
                                blurRadius = 18.dp
                            )
                        )
                        .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), CircleShape)
                ) {
                    IconButton(
                        onClick = { showAddMenu = true },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add album or photo",
                            tint = budColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = showAddMenu,
                    onDismissRequest = { showAddMenu = false }
                ) {
                    if (activeAlbum != null) {
                        DropdownMenuItem(
                            text = { Text("Add Moment") },
                            leadingIcon = { Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null) },
                            onClick = {
                                showAddMenu = false
                                showAddMomentDialog = true
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("New Album") },
                        leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null) },
                        onClick = {
                            showAddMenu = false
                            showNewAlbumDialog = true
                        }
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .hazeChild(
                        state = hazeState,
                        style = HazeStyle(
                            backgroundColor = glassBg,
                            tint = HazeTint(glassBg),
                            blurRadius = 18.dp
                        )
                    )
                    .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), CircleShape)
            ) {
                IconButton(
                    onClick = { showSettingsDialog = true },
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Bottom-most Floating Botanical Navigation Pill (Album Switcher + Theme)
        FloatingBottomNavPill(
            albums = uiState.albums,
            activeAlbumId = activeAlbum?.album?.id,
            isNightGarden = uiState.isNightGarden,
            hazeState = hazeState,
            glassBg = glassBg,
            onSelectAlbum = { id ->
                onSelectAlbum(id)
                scope.launch { listState.animateScrollToItem(0) }
            },
            onToggleTheme = onToggleNightGarden,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        )
    }

    // Lightbox
    lightboxStartIndex?.let { startIdx ->
        if (activeAlbum != null) {
            LightboxDialog(
                albumTitle = activeAlbum.album.title,
                moments = activeAlbum.moments,
                initialIndex = startIdx,
                onDismiss = { lightboxStartIndex = null },
                onSaveEdit = onUpdateMoment
            )
        }
    }

    // Add Moment Dialog
    if (showAddMomentDialog) {
        AddMomentDialog(
            onDismiss = { showAddMomentDialog = false },
            onConfirm = { title, meta, story, uri ->
                onAddMoment(title, meta, story, uri)
                showAddMomentDialog = false
            }
        )
    }

    // New Album Dialog
    if (showNewAlbumDialog) {
        NewAlbumDialog(
            onDismiss = { showNewAlbumDialog = false },
            onConfirm = { title, loc, season, uris ->
                onCreateAlbum(title, loc, season, uris)
                showNewAlbumDialog = false
            }
        )
    }

    // Settings Dialog
    if (showSettingsDialog) {
        SettingsDialog(
            isNightGarden = uiState.isNightGarden,
            onToggleNightGarden = onToggleNightGarden,
            onDismiss = { showSettingsDialog = false }
        )
    }
}

@Composable
private fun EmptyGardenState(
    budColor: Color,
    title: String,
    subtitle: String,
    buttonLabel: String,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Spa,
            contentDescription = null,
            tint = budColor,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(onClick = onAction, shape = CircleShape) {
            Text(buttonLabel)
        }
    }
}

@Composable
private fun FloatingBottomNavPill(
    albums: List<AlbumWithMoments>,
    activeAlbumId: String?,
    isNightGarden: Boolean,
    hazeState: HazeState,
    glassBg: Color,
    onSelectAlbum: (String) -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = glassBg,
                    tint = HazeTint(glassBg),
                    blurRadius = 18.dp
                )
            )
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), CircleShape)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Spa,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(albums, key = { it.album.id }) { item ->
                    val selected = item.album.id == activeAlbumId
                    Surface(
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        modifier = Modifier.clickable { onSelectAlbum(item.album.id) }
                    ) {
                        Text(
                            text = item.album.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            IconButton(onClick = onToggleTheme, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = if (isNightGarden) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "Toggle theme",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AlbumHeroHeader(album: AlbumWithMoments, budColor: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = budColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "${album.album.location} • ${album.album.season}".uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = album.album.title,
            style = MaterialTheme.typography.displaySmall,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = album.album.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Scroll down to grow the vine",
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = CaveatHand),
            color = budColor
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(budColor)
        )
    }
}

@Composable
private fun CreeperTimelineRow(
    index: Int,
    moment: MomentEntity,
    photoOnRight: Boolean,
    segmentProgress: Float,
    isLast: Boolean,
    vineColor: Color,
    leafColor: Color,
    budColor: Color,
    bgColor: Color,
    onPhotoClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = if (photoOnRight) Alignment.CenterEnd else Alignment.Center
        ) {
            if (photoOnRight) {
                MomentLabelBlock(
                    index = index,
                    moment = moment,
                    alignEnd = true
                )
            } else {
                PhotoPrintCard(
                    moment = moment,
                    tiltDeg = -1.4f,
                    onClick = onPhotoClick
                )
            }
        }

        CreeperVineSegment(
            photoOnRight = photoOnRight,
            segmentProgress = segmentProgress,
            vineColor = vineColor,
            leafColor = leafColor,
            budColor = budColor,
            bgColor = bgColor,
            isLast = isLast,
            modifier = Modifier
                .width(46.dp)
                .height(210.dp)
        )

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = if (photoOnRight) Alignment.Center else Alignment.CenterStart
        ) {
            if (photoOnRight) {
                PhotoPrintCard(
                    moment = moment,
                    tiltDeg = 1.4f,
                    onClick = onPhotoClick
                )
            } else {
                MomentLabelBlock(
                    index = index,
                    moment = moment,
                    alignEnd = false
                )
            }
        }
    }
}

@Composable
private fun MomentLabelBlock(
    index: Int,
    moment: MomentEntity,
    alignEnd: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
    ) {
        Text(
            text = "LEAF ${String.format("%02d", index + 1)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = moment.meta,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = moment.title,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PhotoPrintCard(
    moment: MomentEntity,
    tiltDeg: Float,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .rotate(tiltDeg)
            .shadow(8.dp, RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            AsyncImage(
                model = moment.imageUri,
                contentDescription = moment.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = moment.meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.OpenInFull,
                    contentDescription = "Inspect",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}
