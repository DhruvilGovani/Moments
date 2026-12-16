package com.moments.app.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.LocationOn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.moments.app.data.AlbumWithMoments
import com.moments.app.data.MomentEntity
import com.moments.app.ui.components.AddMomentDialog
import com.moments.app.ui.components.AlbumsScreen
import com.moments.app.ui.components.CreeperVineSegment
import com.moments.app.ui.components.LightboxDialog
import com.moments.app.ui.components.NewAlbumDialog
import com.moments.app.ui.components.SettingsDialog
import com.moments.app.ui.components.limitTitle
import com.moments.app.ui.theme.CaveatHand
import com.moments.app.ui.theme.MomentsPalette
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val CROPPED_ASPECT_RATIO = 1.48f

@Composable
fun MomentsScreen(
    uiState: MomentsUiState,
    onSelectAlbum: (String) -> Unit,
    onToggleNightGarden: () -> Unit,
    onAddMoment: (String, String, String, String, Uri?) -> Unit,
    onCreateAlbum: (String, String, String, List<Uri>) -> Unit,
    onUpdateMoment: (MomentEntity, String, String, String, String) -> Unit
) {
    val activeAlbum = uiState.activeAlbum
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val momentCount = activeAlbum?.moments?.size ?: 0

    // Determine single photo closest to the live scrubber tip and overall vine growth progress
    val scrubberState by remember(momentCount) {
        derivedStateOf {
            if (momentCount <= 0) return@derivedStateOf 0 to 0f

            val layoutInfo = listState.layoutInfo
            val visibleMoments = layoutInfo.visibleItemsInfo.filter { it.index in 1..momentCount }

            val focusedIdx = when {
                !listState.canScrollForward && momentCount > 0 -> momentCount - 1
                listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 40 -> 0
                visibleMoments.isNotEmpty() -> {
                    val targetY = layoutInfo.viewportStartOffset +
                        (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset) * 0.40f
                    val closest = visibleMoments.minByOrNull { item ->
                        abs((item.offset + item.size / 2f) - targetY)
                    }
                    ((closest?.index ?: 1) - 1).coerceIn(0, momentCount - 1)
                }
                else -> 0
            }

            val progress = ((focusedIdx + 0.55f) / momentCount.toFloat()).coerceIn(0.05f, 1f)
            focusedIdx to progress
        }
    }

    val focusedIndex = scrubberState.first
    val liveVineProgress = scrubberState.second

    var showMoreAlbumsScreen by remember { mutableStateOf(false) }
    var lightboxStartIndex by remember { mutableStateOf<Int?>(null) }
    var showAddMenu by remember { mutableStateOf(false) }
    var showAddMomentDialog by remember { mutableStateOf(false) }
    var showNewAlbumDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val vineColor = if (uiState.isNightGarden) MomentsPalette.Sage else MomentsPalette.Forest
    val leafColor = if (uiState.isNightGarden) MomentsPalette.DeepMoss else MomentsPalette.Moss
    val budColor = if (uiState.isNightGarden) MomentsPalette.GoldLeaf else MomentsPalette.Terracotta
    val bgColor = MaterialTheme.colorScheme.background

    val micaBrush = if (uiState.isNightGarden) {
        Brush.verticalGradient(listOf(MomentsPalette.NightMicaAccent, MomentsPalette.NightMica))
    } else {
        Brush.verticalGradient(listOf(MomentsPalette.PaperMicaAccent, MomentsPalette.PaperMica))
    }
    val micaBorder = if (uiState.isNightGarden) MomentsPalette.NightMicaBorder else MomentsPalette.PaperMicaBorder

    if (showMoreAlbumsScreen) {
        BackHandler { showMoreAlbumsScreen = false }
        AlbumsScreen(
            albums = uiState.albums,
            activeAlbumId = activeAlbum?.album?.id,
            isNightGarden = uiState.isNightGarden,
            onSelectAlbum = { id ->
                onSelectAlbum(id)
                showMoreAlbumsScreen = false
                scope.launch { listState.scrollToItem(0) }
            },
            onBack = { showMoreAlbumsScreen = false },
            onNewAlbum = { showNewAlbumDialog = true }
        )
    } else {
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        Surface(
            color = bgColor,
            contentColor = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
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
                        title = activeAlbum.album.title.limitTitle(25),
                        subtitle = "This vine has no photos yet. Add your first moment.",
                        buttonLabel = "Add First Photo",
                        onAction = { showAddMomentDialog = true }
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            top = statusTop + 44.dp,
                            bottom = navBottom + 88.dp,
                            start = 10.dp,
                            end = 10.dp
                        ),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Compact Hero Seed Header
                        item(key = "hero-${activeAlbum.album.id}") {
                            AlbumHeroHeader(album = activeAlbum, budColor = budColor)
                        }

                        // Compact Alternating Creeper Vine Nodes
                        itemsIndexed(
                            items = activeAlbum.moments,
                            key = { _, moment -> moment.id }
                        ) { idx, moment ->
                            val photoOnRight = idx % 2 == 0
                            val segStart = idx.toFloat() / activeAlbum.moments.size.toFloat()
                            val segEnd = (idx + 1).toFloat() / activeAlbum.moments.size.toFloat()
                            val segmentProgress = when {
                                idx < focusedIndex -> 1f
                                idx == focusedIndex -> 0.55f
                                else -> ((liveVineProgress - segStart) / (segEnd - segStart)).coerceIn(0f, 1f)
                            }
                            CreeperTimelineRow(
                                index = idx,
                                moment = moment,
                                photoOnRight = photoOnRight,
                                isFocusedByScrubber = idx == focusedIndex,
                                segmentProgress = segmentProgress,
                                isLast = idx == activeAlbum.moments.lastIndex,
                                vineColor = vineColor,
                                leafColor = leafColor,
                                budColor = budColor,
                                bgColor = bgColor,
                                onPhotoClick = { lightboxStartIndex = idx }
                            )
                        }

                        // Compact Rewind to Root Footer
                        item(key = "footer") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp, bottom = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 4.dp,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clickable {
                                            scope.launch { listState.animateScrollToItem(0) }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFlorist,
                                            contentDescription = "Rewind to root",
                                            tint = budColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "End of branch • Rewind to root",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = CaveatHand),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Top-Left Corner: Dark Mode (Moon/Sun) Mica Button
                MicaCircleButton(
                    micaBrush = micaBrush,
                    micaBorder = micaBorder,
                    onClick = onToggleNightGarden,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(top = 8.dp, start = 12.dp)
                ) {
                    Icon(
                        imageVector = if (uiState.isNightGarden) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Toggle dark mode",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Top-Right Corner: Cute Plus (+) beside Settings Button
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 8.dp, end = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        MicaCircleButton(
                            micaBrush = micaBrush,
                            micaBorder = micaBorder,
                            onClick = { showAddMenu = true }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add album or photo",
                                tint = budColor,
                                modifier = Modifier.size(19.dp)
                            )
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

                    MicaCircleButton(
                        micaBrush = micaBrush,
                        micaBorder = micaBorder,
                        onClick = { showSettingsDialog = true }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Bottom-most Windows 11 Mica Navigation Pill (Plant Logo + Current Title + More)
                MicaBottomNavPill(
                    currentAlbumTitle = activeAlbum?.album?.title?.limitTitle(25) ?: "Moments",
                    micaBrush = micaBrush,
                    micaBorder = micaBorder,
                    onMoreClick = { showMoreAlbumsScreen = true },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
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
            onConfirm = { title, dateOverride, timeOverride, story, uri ->
                onAddMoment(title, dateOverride, timeOverride, story, uri)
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
                showMoreAlbumsScreen = false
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
private fun MicaCircleButton(
    micaBrush: Brush,
    micaBorder: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .size(36.dp)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(micaBrush)
            .border(1.dp, micaBorder, CircleShape)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.fillMaxSize()
        ) {
            content()
        }
    }
}

@Composable
private fun MicaBottomNavPill(
    currentAlbumTitle: String,
    micaBrush: Brush,
    micaBorder: Color,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(10.dp, CircleShape)
            .clip(CircleShape)
            .background(micaBrush)
            .border(1.dp, micaBorder, CircleShape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // 1. Leftmost: Plant Logo
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Spa,
                contentDescription = "Moments",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(17.dp)
            )
        }

        // 2. Center: Current Album Title (25-char limit)
        Text(
            text = currentAlbumTitle.limitTitle(25),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        )

        // 3. Rightmost: More Button (Opens All Albums Herbarium)
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onMoreClick)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "More",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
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
            text = title.limitTitle(25),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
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
private fun AlbumHeroHeader(album: AlbumWithMoments, budColor: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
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
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "${album.album.location} • ${album.album.season}".uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = album.album.title.limitTitle(25),
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 28.sp),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .size(10.dp)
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
    isFocusedByScrubber: Boolean,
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
            .height(IntrinsicSize.Min)
            .padding(vertical = 2.dp),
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
                    tiltDeg = -1.2f,
                    isUncropped = isFocusedByScrubber,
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
                .width(34.dp)
                .fillMaxHeight()
        )

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = if (photoOnRight) Alignment.Center else Alignment.CenterStart
        ) {
            if (photoOnRight) {
                PhotoPrintCard(
                    moment = moment,
                    tiltDeg = 1.2f,
                    isUncropped = isFocusedByScrubber,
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
            .padding(horizontal = 4.dp),
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
    ) {
        Text(
            text = "LEAF ${String.format("%02d", index + 1)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "${moment.title.limitTitle(25)} • ${moment.dateLabel}",
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 18.sp, lineHeight = 22.sp),
            color = MaterialTheme.colorScheme.onBackground,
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
    isUncropped: Boolean,
    onClick: () -> Unit
) {
    val targetRatio = if (isUncropped) moment.aspectRatio.coerceIn(0.48f, 2.1f) else CROPPED_ASPECT_RATIO
    val animatedRatio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "uncropRatio"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .rotate(if (isUncropped) 0f else tiltDeg)
            .shadow(if (isUncropped) 10.dp else 6.dp, RoundedCornerShape(14.dp))
            .border(
                width = if (isUncropped) 1.4.dp else 1.dp,
                color = if (isUncropped) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                shape = RoundedCornerShape(14.dp)
            )
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.75f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(6.dp)) {
            AsyncImage(
                model = moment.imageUri,
                contentDescription = moment.title.limitTitle(25),
                contentScale = if (isUncropped) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(animatedRatio)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = moment.timeLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}
