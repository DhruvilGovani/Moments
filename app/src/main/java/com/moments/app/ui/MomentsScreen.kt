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
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.ui.draw.alpha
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
import com.moments.app.data.AlbumEntity
import com.moments.app.data.AlbumWithMoments
import com.moments.app.data.MomentEntity
import com.moments.app.ui.components.AddMomentDialog
import com.moments.app.ui.components.AlbumsScreen
import com.moments.app.ui.components.CreeperVineSegment
import com.moments.app.ui.components.EditAlbumDialog
import com.moments.app.ui.components.EditBoxDialog
import com.moments.app.ui.components.LightboxDialog
import com.moments.app.ui.components.NewAlbumDialog
import com.moments.app.ui.components.SettingsDialog
import com.moments.app.ui.components.limitTitle
import com.moments.app.ui.theme.CaveatHand
import com.moments.app.ui.theme.MomentsPalette
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val CROPPED_ASPECT_RATIO = 1.48f

private sealed interface ActiveBoxEdit {
    data class Location(val album: AlbumEntity) : ActiveBoxEdit
    data class Season(val album: AlbumEntity) : ActiveBoxEdit
    data class Subtitle(val album: AlbumEntity) : ActiveBoxEdit
    data class MomentTitle(val moment: MomentEntity) : ActiveBoxEdit
}

@Composable
fun MomentsScreen(
    uiState: MomentsUiState,
    onSelectAlbum: (String) -> Unit,
    onToggleNightGarden: () -> Unit,
    onToggleShowHiddenBoxes: () -> Unit,
    onToggleHideSystemNavBar: () -> Unit,
    onAddMoment: (String, String, String, String, Uri?) -> Unit,
    onCreateAlbum: (String, String, String, List<Uri>) -> Unit,
    onUpdateMoment: (MomentEntity, String, String, String, String) -> Unit,
    onUpdateAlbum: (AlbumEntity) -> Unit,
    onDeleteAlbum: (AlbumEntity) -> Unit,
    onSetAlbumCoverFromDevice: (AlbumEntity, Uri) -> Unit,
    onToggleMomentTitleVisibility: (MomentEntity) -> Unit
) {
    val activeAlbum = uiState.activeAlbum
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val momentCount = activeAlbum?.moments?.size ?: 0

    // Continuous scroll-driven scrubber progress & smooth per-item focus weight (0f..1f)
    val scrubberMetrics by remember(momentCount) {
        derivedStateOf {
            if (momentCount <= 0) return@derivedStateOf emptyMap<Int, Pair<Float, Float>>()

            val layoutInfo = listState.layoutInfo
            val viewportHeight = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).coerceAtLeast(1)
            val scrubberY = layoutInfo.viewportStartOffset + viewportHeight * 0.42f

            val visibleByIdx = layoutInfo.visibleItemsInfo
                .filter { it.index in 1..momentCount }
                .associateBy { it.index - 1 }

            val firstVisibleMomentIdx = visibleByIdx.keys.minOrNull() ?: 0
            val lastVisibleMomentIdx = visibleByIdx.keys.maxOrNull() ?: 0

            val map = HashMap<Int, Pair<Float, Float>>(momentCount)
            for (i in 0 until momentCount) {
                val itemInfo = visibleByIdx[i]
                if (itemInfo == null) {
                    val segProgress = when {
                        i < firstVisibleMomentIdx -> 1f
                        i > lastVisibleMomentIdx -> 0f
                        else -> 0f
                    }
                    map[i] = segProgress to 0f
                } else {
                    val itemTop = itemInfo.offset.toFloat()
                    val itemHeight = itemInfo.size.toFloat().coerceAtLeast(1f)
                    val itemCenter = itemTop + itemHeight * 0.5f

                    val segProgress = ((scrubberY - itemTop) / itemHeight).coerceIn(0f, 1f)
                    val dist = abs(itemCenter - scrubberY)
                    val focusWeight = (1f - (dist / (itemHeight * 0.9f))).coerceIn(0f, 1f)

                    map[i] = segProgress to focusWeight
                }
            }
            map
        }
    }

    var showMoreAlbumsScreen by remember { mutableStateOf(false) }
    var editingHerbariumAlbum by remember { mutableStateOf<AlbumWithMoments?>(null) }
    var lightboxStartIndex by remember { mutableStateOf<Int?>(null) }
    var showAddMenu by remember { mutableStateOf(false) }
    var showAddMomentDialog by remember { mutableStateOf(false) }
    var showNewAlbumDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var activeBoxEdit by remember { mutableStateOf<ActiveBoxEdit?>(null) }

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
            onEditAlbum = { albumItem -> editingHerbariumAlbum = albumItem },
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
                            bottom = navBottom + 260.dp,
                            start = 10.dp,
                            end = 10.dp
                        ),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Hero Seed Header with 2-line description + Scroll prompt + editable/hideable boxes
                        item(key = "hero-${activeAlbum.album.id}") {
                            AlbumHeroHeader(
                                album = activeAlbum,
                                budColor = budColor,
                                showHiddenBoxes = uiState.showHiddenBoxes,
                                onTogglePin = {
                                    onUpdateAlbum(activeAlbum.album.copy(showLocationPin = !activeAlbum.album.showLocationPin))
                                },
                                onEditLocation = { activeBoxEdit = ActiveBoxEdit.Location(activeAlbum.album) },
                                onToggleLocation = {
                                    onUpdateAlbum(activeAlbum.album.copy(showLocation = !activeAlbum.album.showLocation))
                                },
                                onEditSeason = { activeBoxEdit = ActiveBoxEdit.Season(activeAlbum.album) },
                                onToggleSeason = {
                                    onUpdateAlbum(activeAlbum.album.copy(showSeason = !activeAlbum.album.showSeason))
                                },
                                onEditSubtitle = { activeBoxEdit = ActiveBoxEdit.Subtitle(activeAlbum.album) },
                                onToggleSubtitle = {
                                    onUpdateAlbum(activeAlbum.album.copy(showSubtitle = !activeAlbum.album.showSubtitle))
                                }
                            )
                        }

                        // Compact Alternating Creeper Vine Nodes
                        itemsIndexed(
                            items = activeAlbum.moments,
                            key = { _, moment -> moment.id }
                        ) { idx, moment ->
                            val photoOnRight = idx % 2 == 0
                            val (segmentProgress, focusWeight) = scrubberMetrics[idx] ?: (0f to 0f)
                            CreeperTimelineRow(
                                index = idx,
                                moment = moment,
                                photoOnRight = photoOnRight,
                                focusWeight = focusWeight,
                                segmentProgress = segmentProgress,
                                isLast = idx == activeAlbum.moments.lastIndex,
                                showHiddenBoxes = uiState.showHiddenBoxes,
                                vineColor = vineColor,
                                leafColor = leafColor,
                                budColor = budColor,
                                bgColor = bgColor,
                                onEditTitle = { activeBoxEdit = ActiveBoxEdit.MomentTitle(moment) },
                                onToggleTitleVisibility = { onToggleMomentTitleVisibility(moment) },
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
                            tint = if (uiState.showHiddenBoxes) budColor else MaterialTheme.colorScheme.onSurface,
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

    // Inline Box Editor Dialog
    when (val editTarget = activeBoxEdit) {
        is ActiveBoxEdit.Location -> EditBoxDialog(
            label = "Location",
            initialText = editTarget.album.location,
            maxLength = 25,
            maxLines = 1,
            isVisible = editTarget.album.showLocation,
            onToggleVisibility = {
                onUpdateAlbum(editTarget.album.copy(showLocation = !editTarget.album.showLocation))
            },
            onSave = { updated ->
                onUpdateAlbum(editTarget.album.copy(location = updated.ifEmpty { "Personal Journal" }))
            },
            onDismiss = { activeBoxEdit = null }
        )
        is ActiveBoxEdit.Season -> EditBoxDialog(
            label = "Season / Year",
            initialText = editTarget.album.season,
            maxLength = 16,
            maxLines = 1,
            isVisible = editTarget.album.showSeason,
            onToggleVisibility = {
                onUpdateAlbum(editTarget.album.copy(showSeason = !editTarget.album.showSeason))
            },
            onSave = { updated ->
                onUpdateAlbum(editTarget.album.copy(season = updated.ifEmpty { "2026" }))
            },
            onDismiss = { activeBoxEdit = null }
        )
        is ActiveBoxEdit.Subtitle -> EditBoxDialog(
            label = "2-Line Description",
            initialText = editTarget.album.subtitle,
            maxLength = 90,
            maxLines = 2,
            isVisible = editTarget.album.showSubtitle,
            onToggleVisibility = {
                onUpdateAlbum(editTarget.album.copy(showSubtitle = !editTarget.album.showSubtitle))
            },
            onSave = { updated ->
                onUpdateAlbum(editTarget.album.copy(subtitle = updated))
            },
            onDismiss = { activeBoxEdit = null }
        )
        is ActiveBoxEdit.MomentTitle -> EditBoxDialog(
            label = "Moment Title",
            initialText = editTarget.moment.title,
            maxLength = 25,
            maxLines = 1,
            isVisible = editTarget.moment.showTitle,
            onToggleVisibility = { onToggleMomentTitleVisibility(editTarget.moment) },
            onSave = { updated ->
                onUpdateMoment(
                    editTarget.moment,
                    updated.ifEmpty { editTarget.moment.title },
                    editTarget.moment.dateLabel,
                    editTarget.moment.timeLabel,
                    editTarget.moment.story
                )
            },
            onDismiss = { activeBoxEdit = null }
        )
        null -> Unit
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
            showHiddenBoxes = uiState.showHiddenBoxes,
            hideSystemNavBar = uiState.hideSystemNavBar,
            onToggleNightGarden = onToggleNightGarden,
            onToggleShowHiddenBoxes = onToggleShowHiddenBoxes,
            onToggleHideSystemNavBar = onToggleHideSystemNavBar,
            onDismiss = { showSettingsDialog = false }
        )
    }

    // Edit Herbarium Album Dialog
    editingHerbariumAlbum?.let { albumItem ->
        EditAlbumDialog(
            albumWithMoments = albumItem,
            onSave = { updated -> onUpdateAlbum(updated) },
            onPickDeviceCover = onSetAlbumCoverFromDevice,
            onDelete = { toDelete -> onDeleteAlbum(toDelete) },
            onDismiss = { editingHerbariumAlbum = null }
        )
    }
}

/**
 * Editable & hideable box wrapper:
 * - In normal mode: renders clean content when [isVisible] is true, and collapses completely when false.
 * - In [showHiddenBoxes] mode: renders a crisp border with a small hide/unhide eye icon in the top-right corner.
 */
@Composable
private fun HideableEditableBox(
    isVisible: Boolean,
    showHiddenBoxes: Boolean,
    onToggleVisibility: () -> Unit,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (!isVisible && !showHiddenBoxes) return

    if (!showHiddenBoxes) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onEditClick)
        ) {
            content()
        }
    } else {
        Box(
            modifier = modifier
                .alpha(if (isVisible) 1f else 0.45f)
                .clip(RoundedCornerShape(8.dp))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = if (isVisible) 0.55f else 0.35f),
                    shape = RoundedCornerShape(8.dp)
                )
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.25f))
                .clickable(onClick = onEditClick)
                .padding(top = 6.dp, bottom = 4.dp, start = 6.dp, end = 22.dp)
        ) {
            content()
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 0.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(onClick = onToggleVisibility),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (isVisible) "Hide element" else "Unhide element",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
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
private fun AlbumHeroHeader(
    album: AlbumWithMoments,
    budColor: Color,
    showHiddenBoxes: Boolean,
    onTogglePin: () -> Unit,
    onEditLocation: () -> Unit,
    onToggleLocation: () -> Unit,
    onEditSeason: () -> Unit,
    onToggleSeason: () -> Unit,
    onEditSubtitle: () -> Unit,
    onToggleSubtitle: () -> Unit
) {
    val entity = album.album
    val showMetaRow = entity.showLocationPin || entity.showLocation || entity.showSeason || showHiddenBoxes

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .animateContentSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showMetaRow) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                HideableEditableBox(
                    isVisible = entity.showLocationPin,
                    showHiddenBoxes = showHiddenBoxes,
                    onToggleVisibility = onTogglePin,
                    onEditClick = onTogglePin
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = "Location pin",
                        tint = budColor,
                        modifier = Modifier.size(13.dp)
                    )
                }

                HideableEditableBox(
                    isVisible = entity.showLocation,
                    showHiddenBoxes = showHiddenBoxes,
                    onToggleVisibility = onToggleLocation,
                    onEditClick = onEditLocation
                ) {
                    Text(
                        text = entity.location.limitTitle(25).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val showDot = (entity.showLocation && entity.showSeason) || showHiddenBoxes
                if (showDot) {
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HideableEditableBox(
                    isVisible = entity.showSeason,
                    showHiddenBoxes = showHiddenBoxes,
                    onToggleVisibility = onToggleSeason,
                    onEditClick = onEditSeason
                ) {
                    Text(
                        text = entity.season.limitTitle(16).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        Text(
            text = entity.title.limitTitle(25),
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 32.sp, lineHeight = 36.sp),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        if (entity.showSubtitle || showHiddenBoxes) {
            Spacer(modifier = Modifier.height(4.dp))
            HideableEditableBox(
                isVisible = entity.showSubtitle,
                showHiddenBoxes = showHiddenBoxes,
                onToggleVisibility = onToggleSubtitle,
                onEditClick = onEditSubtitle
            ) {
                Text(
                    text = entity.subtitle.ifBlank { "Tap to add a 2-line description..." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Scroll down to grow the vine",
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = CaveatHand, fontSize = 18.sp),
            color = budColor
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
    focusWeight: Float,
    segmentProgress: Float,
    isLast: Boolean,
    showHiddenBoxes: Boolean,
    vineColor: Color,
    leafColor: Color,
    budColor: Color,
    bgColor: Color,
    onEditTitle: () -> Unit,
    onToggleTitleVisibility: () -> Unit,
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
                    alignEnd = true,
                    showHiddenBoxes = showHiddenBoxes,
                    onEditTitle = onEditTitle,
                    onToggleTitleVisibility = onToggleTitleVisibility
                )
            } else {
                PhotoPrintCard(
                    moment = moment,
                    tiltDeg = -1.2f,
                    focusWeight = focusWeight,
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
                    focusWeight = focusWeight,
                    onClick = onPhotoClick
                )
            } else {
                MomentLabelBlock(
                    index = index,
                    moment = moment,
                    alignEnd = false,
                    showHiddenBoxes = showHiddenBoxes,
                    onEditTitle = onEditTitle,
                    onToggleTitleVisibility = onToggleTitleVisibility
                )
            }
        }
    }
}

@Composable
private fun MomentLabelBlock(
    index: Int,
    moment: MomentEntity,
    alignEnd: Boolean,
    showHiddenBoxes: Boolean,
    onEditTitle: () -> Unit,
    onToggleTitleVisibility: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .animateContentSize(),
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
    ) {
        Text(
            text = "LEAF ${String.format("%02d", index + 1)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(modifier = Modifier.height(2.dp))

        if (moment.showTitle || showHiddenBoxes) {
            HideableEditableBox(
                isVisible = moment.showTitle,
                showHiddenBoxes = showHiddenBoxes,
                onToggleVisibility = onToggleTitleVisibility,
                onEditClick = onEditTitle
            ) {
                Text(
                    text = "${moment.title.limitTitle(25)} • ${moment.dateLabel}",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 18.sp, lineHeight = 22.sp),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Text(
                text = moment.dateLabel,
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 18.sp, lineHeight = 22.sp),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PhotoPrintCard(
    moment: MomentEntity,
    tiltDeg: Float,
    focusWeight: Float,
    onClick: () -> Unit
) {
    val naturalRatio = moment.aspectRatio.coerceIn(0.48f, 2.1f)
    val blendedRatio = CROPPED_ASPECT_RATIO + (naturalRatio - CROPPED_ASPECT_RATIO) * focusWeight
    val animatedRatio by animateFloatAsState(
        targetValue = blendedRatio,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "uncropRatio"
    )
    val isUncropped = focusWeight > 0.55f

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .rotate(tiltDeg * (1f - focusWeight))
            .shadow((6f + 4f * focusWeight).dp, RoundedCornerShape(14.dp))
            .border(
                width = if (isUncropped) 1.4.dp else 1.dp,
                color = if (isUncropped) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                shape = RoundedCornerShape(14.dp)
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
