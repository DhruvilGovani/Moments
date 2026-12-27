package com.moments.app.ui.components

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import coil.size.Precision
import com.moments.app.data.AlbumEntity
import com.moments.app.data.AlbumWithMoments
import com.moments.app.data.MomentEntity
import com.moments.app.data.PrivateVaultManager
import com.moments.app.data.rememberResolvedMedia
import com.moments.app.ui.theme.MomentsPalette
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun LightboxOverlay(
    albumTitle: String,
    moments: List<MomentEntity>,
    initialIndex: Int,
    onDismiss: () -> Unit,
    onSaveEdit: (MomentEntity, String, String, String, String) -> Unit,
    onDeleteMoment: (MomentEntity) -> Unit
) {
    if (moments.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, moments.lastIndex),
        pageCount = { moments.size }
    )
    val scope = rememberCoroutineScope()
    val safePage = pagerState.currentPage.coerceIn(0, moments.lastIndex)
    val currentMoment = moments[safePage]

    var showEditSheet by remember { mutableStateOf(false) }
    var confirmDelete by remember(currentMoment.id) { mutableStateOf(false) }
    var zoomScale by remember(currentMoment.id) { mutableStateOf(1f) }
    var panX by remember(currentMoment.id) { mutableStateOf(0f) }
    var panY by remember(currentMoment.id) { mutableStateOf(0f) }
    var stageSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF5101512))
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Clean Top Bar (exact 38dp buttons with 8dp spacing, no overlap)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Eco,
                        contentDescription = null,
                        tint = MomentsPalette.Sage,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${String.format(Locale.US, "%02d", safePage + 1)} / ${String.format(Locale.US, "%02d", moments.size)} • ${albumTitle.limitTitle(16)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB5BEB8)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable { showEditSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = "Edit sprout",
                            tint = MomentsPalette.GoldLeaf,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    if (!confirmDelete) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .clickable { confirmDelete = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete sprout",
                                tint = Color(0xFFFF8A80),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.error,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(38.dp)
                                .clip(CircleShape)
                                .clickable {
                                    val deletingLast = moments.size <= 1
                                    onDeleteMoment(currentMoment)
                                    confirmDelete = false
                                    if (deletingLast) onDismiss()
                                }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Delete?", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Swipeable & Zoomable Photo / Video Stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
                    .onSizeChanged { stageSize = it },
                contentAlignment = Alignment.Center
            ) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = zoomScale <= 1.05f,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val pageMoment = moments[page]
                    val isCurrent = page == safePage
                    val resolvedUri = rememberResolvedMedia(pageMoment.imageUri)
                    val isDecrypting = PrivateVaultManager.isVaultUri(pageMoment.imageUri) && resolvedUri == null

                    if (pageMoment.isVideo) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (resolvedUri == null) {
                                if (isDecrypting) {
                                    CircularProgressIndicator(
                                        color = MomentsPalette.Sage,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            } else if (isCurrent) {
                                MomentVideoPlayer(
                                    uri = resolvedUri,
                                    isPlaying = true,
                                    showControls = true,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                val thumbReq = remember(resolvedUri) {
                                    ImageRequest.Builder(context)
                                        .data(resolvedUri)
                                        .videoFrameMillis(1000)
                                        .size(960)
                                        .precision(Precision.INEXACT)
                                        .build()
                                }
                                AsyncImage(
                                    model = thumbReq,
                                    contentDescription = pageMoment.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(page) {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            if (zoomScale > 1.1f) {
                                                zoomScale = 1f
                                                panX = 0f
                                                panY = 0f
                                            } else {
                                                zoomScale = 2.2f
                                            }
                                        }
                                    )
                                }
                                .pointerInput(page, isCurrent) {
                                    if (!isCurrent) return@pointerInput
                                    awaitEachGesture {
                                        do {
                                            val event = awaitPointerEvent()
                                            val pressedCount = event.changes.count { it.pressed }
                                            if (pressedCount > 1 || zoomScale > 1.05f) {
                                                val zoomChange = event.calculateZoom()
                                                val panChange = event.calculatePan()
                                                val nextScale = (zoomScale * zoomChange).coerceIn(1f, 3f)
                                                zoomScale = nextScale
                                                if (nextScale <= 1.05f) {
                                                    panX = 0f
                                                    panY = 0f
                                                } else {
                                                    val maxPanX = if (stageSize.width > 0) (stageSize.width * (nextScale - 1f)) / 2f else 0f
                                                    val maxPanY = if (stageSize.height > 0) (stageSize.height * (nextScale - 1f)) / 2f else 0f
                                                    panX = (panX + panChange.x).coerceIn(-maxPanX, maxPanX)
                                                    panY = (panY + panChange.y).coerceIn(-maxPanY, maxPanY)
                                                }
                                                event.changes.forEach { change ->
                                                    if (change.positionChanged()) change.consume()
                                                }
                                            }
                                        } while (event.changes.any { it.pressed })
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isDecrypting) {
                                CircularProgressIndicator(
                                    color = MomentsPalette.Sage,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(26.dp)
                                )
                            } else {
                                AsyncImage(
                                    model = resolvedUri,
                                    contentDescription = pageMoment.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .graphicsLayer {
                                            if (isCurrent) {
                                                scaleX = zoomScale
                                                scaleY = zoomScale
                                                translationX = panX
                                                translationY = panY
                                            }
                                        }
                                )
                            }
                        }
                    }
                }

                if (moments.size > 1 && zoomScale <= 1.05f && !currentMoment.isVideo) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .clickable {
                                val prev = (safePage - 1 + moments.size) % moments.size
                                scope.launch { pagerState.animateScrollToPage(prev) }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous", tint = Color.White)
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .clickable {
                                val next = (safePage + 1) % moments.size
                                scope.launch { pagerState.animateScrollToPage(next) }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next", tint = Color.White)
                    }
                }
            }

            // Clean Editorial Bottom Info (always above Android nav bar, never cut off)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable { showEditSheet = true }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${currentMoment.dateLabel} • ${currentMoment.timeLabel}".uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MomentsPalette.GoldLeaf
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = currentMoment.title.limitTitle(25),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = currentMoment.story.ifBlank { "Tap to add a memory note..." },
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = if (currentMoment.story.isBlank()) Color(0xFF9AA39E) else Color(0xFFD6D3CD),
                    textAlign = TextAlign.Center,
                    maxLines = 3
                )
            }
        }
    }

    if (showEditSheet) {
        EditMomentDetailsDialog(
            moment = currentMoment,
            onSave = { newTitle, newDate, newTime, newStory ->
                onSaveEdit(currentMoment, newTitle, newDate, newTime, newStory)
                showEditSheet = false
            },
            onDismiss = { showEditSheet = false }
        )
    }
}

@Composable
private fun EditMomentDetailsDialog(
    moment: MomentEntity,
    onSave: (String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(moment.id) { mutableStateOf(moment.title) }
    var dateLabel by remember(moment.id) { mutableStateOf(moment.dateLabel) }
    var timeLabel by remember(moment.id) { mutableStateOf(moment.timeLabel) }
    var story by remember(moment.id) { mutableStateOf(moment.story) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "EDIT SPROUT",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text("Moment Details", style = MaterialTheme.typography.headlineSmall)

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 25) title = it },
                    label = { Text("Title (${title.length}/25)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateLabel,
                        onValueChange = { if (it.length <= 16) dateLabel = it },
                        label = { Text("Date (dd/mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = timeLabel,
                        onValueChange = { if (it.length <= 16) timeLabel = it },
                        label = { Text("Time") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = story,
                    onValueChange = { if (it.length <= 500) story = it },
                    label = { Text("Memory Note") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = { onSave(title, dateLabel, timeLabel, story) },
                        shape = CircleShape
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
fun AddMomentDialog(
    isPrivate: Boolean = false,
    onBeforeLaunchPicker: () -> Unit = {},
    onDismiss: () -> Unit,
    onConfirm: (title: String, dateOverride: String, timeOverride: String, story: String, photoUris: List<Uri>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var dateOverride by remember { mutableStateOf("") }
    var timeOverride by remember { mutableStateOf("") }
    var story by remember { mutableStateOf("") }
    var selectedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) selectedUris = uris
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isPrivate) "ENCRYPTED PRIVATE VAULT" else "Sprout New Branch",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPrivate) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
                )
                Text(if (isPrivate) "Add Private Moments" else "Add Moments", style = MaterialTheme.typography.headlineSmall)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(88.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .clickable {
                            onBeforeLaunchPicker()
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = when (selectedUris.size) {
                                0 -> "Pick photos & videos *"
                                1 -> "1 item selected"
                                else -> "${selectedUris.size} items selected"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 25) title = it },
                    label = { Text("Title (optional for multi-add)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateOverride,
                        onValueChange = { dateOverride = it },
                        label = { Text("Date (dd/mm)") },
                        placeholder = { Text("Auto EXIF") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = timeOverride,
                        onValueChange = { timeOverride = it },
                        label = { Text("Time") },
                        placeholder = { Text("Auto EXIF") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = story,
                    onValueChange = { story = it },
                    label = { Text("Journal Note") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (selectedUris.isNotEmpty()) {
                                onConfirm(title, dateOverride, timeOverride, story, selectedUris)
                            }
                        },
                        enabled = selectedUris.isNotEmpty(),
                        shape = CircleShape
                    ) {
                        Text(if (selectedUris.size > 1) "Sprout ${selectedUris.size}" else "Sprout Branch")
                    }
                }
            }
        }
    }
}

@Composable
fun NewAlbumDialog(
    isPrivate: Boolean = false,
    onBeforeLaunchPicker: () -> Unit = {},
    onDismiss: () -> Unit,
    onConfirm: (title: String, location: String, season: String, photoUris: List<Uri>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var season by remember { mutableStateOf("") }
    var selectedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) selectedUris = uris
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isPrivate) "ENCRYPTED PRIVATE VAULT" else "Plant New Vine",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPrivate) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
                )
                Text(if (isPrivate) "New Private Album" else "New Album", style = MaterialTheme.typography.headlineSmall)

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Album Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Location") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = season,
                        onValueChange = { season = it },
                        label = { Text("Season") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(88.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .clickable {
                            onBeforeLaunchPicker()
                            multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.Collections,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = if (selectedUris.isNotEmpty()) "${selectedUris.size} items ready to weave" else "Select photos & videos",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                onConfirm(title, location, season, selectedUris)
                            }
                        },
                        shape = CircleShape
                    ) {
                        Text("Create Vine")
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    isNightGarden: Boolean,
    showHiddenBoxes: Boolean,
    reverseVineOrder: Boolean,
    hideSystemNavBar: Boolean,
    hideAllMomentTitles: Boolean,
    disableNavPill: Boolean,
    disableAtmosphere: Boolean,
    previewVideosMuted: Boolean,
    autoPlayVideos: Boolean,
    alwaysExpandMedia: Boolean,
    enablePrivateAlbums: Boolean,
    onToggleNightGarden: () -> Unit,
    onToggleShowHiddenBoxes: () -> Unit,
    onToggleReverseVineOrder: () -> Unit,
    onToggleHideSystemNavBar: () -> Unit,
    onToggleHideAllMomentTitles: () -> Unit,
    onToggleDisableNavPill: () -> Unit,
    onToggleDisableAtmosphere: () -> Unit,
    onTogglePreviewVideosMuted: () -> Unit,
    onToggleAutoPlayVideos: () -> Unit,
    onToggleAlwaysExpandMedia: () -> Unit,
    onToggleEnablePrivateAlbums: () -> Unit,
    onOpenAbout: () -> Unit,
    onDismiss: () -> Unit
) {
    var showMoreOptions by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(436.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                AnimatedContent(
                    targetState = showMoreOptions,
                    transitionSpec = {
                        if (targetState) {
                            (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                                (slideOutHorizontally { -it / 4 } + fadeOut())
                        } else {
                            (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                                (slideOutHorizontally { it / 4 } + fadeOut())
                        }
                    },
                    label = "settingsPage",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { inMoreOptions ->
                    if (!inMoreOptions) {
                        Column(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Text(
                                text = "Garden Preferences",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SettingsToggleRow(
                                    icon = if (isNightGarden) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                    iconTint = MaterialTheme.colorScheme.tertiary,
                                    title = "Night Garden Mode",
                                    subtitle = if (isNightGarden) "Moody forest dark theme" else "Warm archival paper",
                                    checked = isNightGarden,
                                    onCheckedChange = onToggleNightGarden
                                )
                                SettingsToggleRow(
                                    icon = if (showHiddenBoxes) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    iconTint = MaterialTheme.colorScheme.secondary,
                                    title = "Show Hidden & Edit Boxes",
                                    subtitle = "Reveal hidden texts & hide icons",
                                    checked = showHiddenBoxes,
                                    onCheckedChange = onToggleShowHiddenBoxes
                                )
                                SettingsToggleRow(
                                    icon = Icons.Rounded.SwapVert,
                                    iconTint = MaterialTheme.colorScheme.secondary,
                                    title = "Reverse Vine Order",
                                    subtitle = if (reverseVineOrder) "Newest first (LEAF 01 at top)" else "Oldest first along the vine",
                                    checked = reverseVineOrder,
                                    onCheckedChange = onToggleReverseVineOrder
                                )
                                SettingsNavRow(
                                    icon = Icons.Rounded.Tune,
                                    iconTint = MaterialTheme.colorScheme.secondary,
                                    title = "More Options",
                                    subtitle = "Display, nav & playback toggles",
                                    onClick = { showMoreOptions = true }
                                )
                                SettingsNavRow(
                                    icon = Icons.Rounded.Info,
                                    iconTint = MaterialTheme.colorScheme.secondary,
                                    title = "App & Developer",
                                    subtitle = "Version, license & credits",
                                    onClick = onOpenAbout
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                        .clickable { showMoreOptions = false },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowBack,
                                        contentDescription = "Back",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = "More Options",
                                    style = MaterialTheme.typography.headlineSmall
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Fullscreen,
                                    iconTint = MaterialTheme.colorScheme.secondary,
                                    title = "Hide Android Nav Bar",
                                    subtitle = "Immersive edge-to-edge browsing",
                                    checked = hideSystemNavBar,
                                    onCheckedChange = onToggleHideSystemNavBar
                                )
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Title,
                                    iconTint = MaterialTheme.colorScheme.secondary,
                                    title = "Hide Moment Titles",
                                    subtitle = "Show only dates (dd/mm) on timeline",
                                    checked = hideAllMomentTitles,
                                    onCheckedChange = onToggleHideAllMomentTitles
                                )
                                SettingsToggleRow(
                                    icon = Icons.Rounded.ViewAgenda,
                                    iconTint = MaterialTheme.colorScheme.secondary,
                                    title = "Disable Nav Pill",
                                    subtitle = "Keep floating Herbarium button only",
                                    checked = disableNavPill,
                                    onCheckedChange = onToggleDisableNavPill
                                )
                                SettingsToggleRow(
                                    icon = Icons.Rounded.AutoAwesome,
                                    iconTint = MaterialTheme.colorScheme.secondary,
                                    title = "Disable Fireflies & Feathers",
                                    subtitle = "Turn off floating particle overlay",
                                    checked = disableAtmosphere,
                                    onCheckedChange = onToggleDisableAtmosphere
                                )
                                SettingsToggleRow(
                                    icon = Icons.Rounded.VolumeOff,
                                    iconTint = MaterialTheme.colorScheme.secondary,
                                    title = "Preview Videos Muted",
                                    subtitle = "Mute vine clips; sound in fullscreen",
                                    checked = previewVideosMuted,
                                    onCheckedChange = onTogglePreviewVideosMuted
                                )
                                SettingsToggleRow(
                                    icon = Icons.Rounded.PlayCircle,
                                    iconTint = MaterialTheme.colorScheme.secondary,
                                    title = "Auto-Play Videos",
                                    subtitle = "Play focused clips on the vine",
                                    checked = autoPlayVideos,
                                    onCheckedChange = onToggleAutoPlayVideos
                                )
                                SettingsToggleRow(
                                    icon = Icons.Rounded.OpenInFull,
                                    iconTint = MaterialTheme.colorScheme.secondary,
                                    title = "Always Expand Media",
                                    subtitle = "Show all items at natural ratio",
                                    checked = alwaysExpandMedia,
                                    onCheckedChange = onToggleAlwaysExpandMedia
                                )
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Lock,
                                    iconTint = MaterialTheme.colorScheme.tertiary,
                                    title = "Enable Private Albums",
                                    subtitle = "Show lock button in Herbarium",
                                    checked = enablePrivateAlbums,
                                    onCheckedChange = onToggleEnablePrivateAlbums
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Moments v1.1 • Open-source botanical creeper album viewer.",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 15.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = onDismiss, shape = CircleShape) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onCheckedChange)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, lineHeight = 18.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 14.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = { onCheckedChange() }
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, lineHeight = 18.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 14.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun EditBoxDialog(
    label: String,
    initialText: String,
    maxLength: Int,
    maxLines: Int,
    isVisible: Boolean,
    onToggleVisibility: () -> Unit,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "EDIT BOX",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(label, style = MaterialTheme.typography.headlineSmall)
                    }
                    IconButton(
                        onClick = {
                            onToggleVisibility()
                            onDismiss()
                        }
                    ) {
                        Icon(
                            imageVector = if (isVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (isVisible) "Hide element" else "Show element",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= maxLength) text = it },
                    maxLines = maxLines,
                    supportingText = { Text("${text.length} / $maxLength") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = {
                            onSave(text.trim())
                            onDismiss()
                        },
                        shape = CircleShape
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
fun EditAlbumDialog(
    albumWithMoments: AlbumWithMoments,
    enablePrivateAlbums: Boolean = false,
    onBeforeLaunchPicker: () -> Unit = {},
    onTogglePrivacy: (AlbumEntity) -> Unit = {},
    onOpenLiveShare: (AlbumEntity) -> Unit = {},
    onExportAlbum: (AlbumEntity) -> Unit = {},
    onSave: (AlbumEntity) -> Unit,
    onPickDeviceCover: (AlbumEntity, Uri) -> Unit,
    onUpdateCoverCrop: (AlbumEntity, Float, Float, Float) -> Unit,
    onDelete: (AlbumEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val album = albumWithMoments.album
    var title by remember(album.id) { mutableStateOf(album.title) }
    var location by remember(album.id) { mutableStateOf(album.location) }
    var season by remember(album.id) { mutableStateOf(album.season) }
    var subtitle by remember(album.id) { mutableStateOf(album.subtitle) }
    var selectedCover by remember(album.id) { mutableStateOf(album.coverUri) }
    var coverBiasX by remember(album.id) { mutableStateOf(album.coverBiasX) }
    var coverBiasY by remember(album.id) { mutableStateOf(album.coverBiasY) }
    var coverScale by remember(album.id) { mutableStateOf(album.coverScale) }
    var pendingPrivateCover by remember(album.id) { mutableStateOf(false) }
    var showCropDialog by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(album.coverUri) {
        if (pendingPrivateCover && PrivateVaultManager.isVaultUri(album.coverUri)) {
            selectedCover = album.coverUri
            coverBiasX = 0f
            coverBiasY = 0f
            coverScale = 1f
            pendingPrivateCover = false
        }
    }

    val effectiveCover = selectedCover ?: albumWithMoments.moments.firstOrNull()?.imageUri

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            if (album.isPrivate) {
                pendingPrivateCover = true
            } else {
                selectedCover = uri.toString()
            }
            onPickDeviceCover(album, uri)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (album.isPrivate) "EDIT PRIVATE ALBUM" else "EDIT HERBARIUM ALBUM",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (album.isPrivate) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 25) title = it },
                    label = { Text("Album Name (${title.length}/25)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = location,
                        onValueChange = { if (it.length <= 25) location = it },
                        label = { Text("Location") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = season,
                        onValueChange = { if (it.length <= 16) season = it },
                        label = { Text("Season") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { if (it.length <= 90) subtitle = it },
                    label = { Text("2-Line Description") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "COVER PAGE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    if (effectiveCover != null) {
                        TextButton(onClick = { showCropDialog = true }) {
                            Icon(Icons.Rounded.Crop, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Adjust Area")
                        }
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .clickable {
                                    onBeforeLaunchPicker()
                                    coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = "Pick cover from device",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    items(albumWithMoments.moments, key = { it.id }) { moment ->
                        val isCover = effectiveCover == moment.imageUri
                        val resolvedThumb = rememberResolvedMedia(moment.imageUri)
                        val thumbContext = LocalContext.current
                        val thumbModel = remember(resolvedThumb, moment.isVideo) {
                            resolvedThumb?.let {
                                ImageRequest.Builder(thumbContext)
                                    .data(it)
                                    .apply { if (moment.isVideo) videoFrameMillis(800) }
                                    .size(200)
                                    .precision(Precision.INEXACT)
                                    .build()
                            }
                        }
                        AsyncImage(
                            model = thumbModel,
                            contentDescription = moment.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (isCover) 2.2.dp else 1.dp,
                                    color = if (isCover) MaterialTheme.colorScheme.tertiary else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    pendingPrivateCover = false
                                    selectedCover = moment.imageUri
                                }
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        onOpenLiveShare(album)
                        onDismiss()
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = if (album.isSharedAlbum) Icons.Rounded.Group else Icons.Rounded.CloudUpload,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (album.isSharedAlbum) "Members & Live Sync" else "Live Sync (Google Drive)")
                }

                OutlinedButton(
                    onClick = {
                        onExportAlbum(album)
                        onDismiss()
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export / Share (.moments)")
                }

                if (enablePrivateAlbums || album.isPrivate) {
                    OutlinedButton(
                        onClick = {
                            onTogglePrivacy(album)
                            onDismiss()
                        },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = if (album.isPrivate) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (album.isPrivate) "Move to Public Herbarium" else "Move to Private Vault")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            if (!confirmDelete) {
                                confirmDelete = true
                            } else {
                                onDelete(album)
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        shape = CircleShape
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (confirmDelete) "Confirm?" else "Delete")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = onDismiss) { Text("Cancel") }
                        Button(
                            onClick = {
                                if (title.isNotBlank()) {
                                    val safeCover = if (album.isPrivate && selectedCover != null && !PrivateVaultManager.isVaultUri(selectedCover)) {
                                        album.coverUri
                                    } else {
                                        selectedCover
                                    }
                                    onSave(
                                        album.copy(
                                            title = title.trim(),
                                            location = location.trim().ifEmpty { "Personal Journal" },
                                            season = season.trim().ifEmpty { "2026" },
                                            subtitle = subtitle.trim(),
                                            coverUri = safeCover,
                                            coverBiasX = coverBiasX,
                                            coverBiasY = coverBiasY,
                                            coverScale = coverScale
                                        )
                                    )
                                    onDismiss()
                                }
                            },
                            shape = CircleShape
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }

    if (showCropDialog && effectiveCover != null) {
        CoverCropDialog(
            imageUri = effectiveCover,
            initialBiasX = coverBiasX,
            initialBiasY = coverBiasY,
            initialScale = coverScale,
            onSave = { bx, by, sc ->
                coverBiasX = bx
                coverBiasY = by
                coverScale = sc
                val safeCover = if (album.isPrivate && selectedCover != null && !PrivateVaultManager.isVaultUri(selectedCover)) {
                    album.coverUri
                } else {
                    selectedCover
                }
                onUpdateCoverCrop(album.copy(coverUri = safeCover), bx, by, sc)
                showCropDialog = false
            },
            onDismiss = { showCropDialog = false }
        )
    }
}

@Composable
fun CoverCropDialog(
    imageUri: String,
    initialBiasX: Float,
    initialBiasY: Float,
    initialScale: Float,
    onSave: (biasX: Float, biasY: Float, scale: Float) -> Unit,
    onDismiss: () -> Unit
) {
    var biasX by remember { mutableStateOf(initialBiasX) }
    var biasY by remember { mutableStateOf(initialBiasY) }
    var scale by remember { mutableStateOf(initialScale.coerceIn(1f, 2.8f)) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "ADJUST COVER AREA",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "Drag & pinch inside the frame",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.74f)
                        .aspectRatio(0.85f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(2.dp, MaterialTheme.colorScheme.tertiary, RoundedCornerShape(14.dp))
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 2.8f)
                                biasX = (biasX - pan.x / 220f).coerceIn(-1f, 1f)
                                biasY = (biasY - pan.y / 220f).coerceIn(-1f, 1f)
                            }
                        }
                ) {
                    val resolvedCropUri = rememberResolvedMedia(imageUri)
                    AsyncImage(
                        model = resolvedCropUri,
                        contentDescription = "Cover crop preview",
                        contentScale = ContentScale.Crop,
                        alignment = BiasAlignment(biasX, biasY),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = {
                            biasX = 0f
                            biasY = 0f
                            scale = 1f
                        }
                    ) {
                        Text("Reset")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = onDismiss) { Text("Cancel") }
                        Button(
                            onClick = { onSave(biasX, biasY, scale) },
                            shape = CircleShape
                        ) {
                            Text("Apply")
                        }
                    }
                }
            }
        }
    }
}
