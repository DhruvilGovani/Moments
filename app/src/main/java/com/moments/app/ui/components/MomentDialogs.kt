package com.moments.app.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.moments.app.data.AlbumEntity
import com.moments.app.data.AlbumWithMoments
import com.moments.app.data.MomentEntity
import com.moments.app.ui.theme.MomentsPalette
import kotlinx.coroutines.launch

@Composable
fun LightboxDialog(
    albumTitle: String,
    moments: List<MomentEntity>,
    initialIndex: Int,
    onDismiss: () -> Unit,
    onSaveEdit: (MomentEntity, String, String, String, String) -> Unit
) {
    if (moments.isEmpty()) return
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, moments.lastIndex),
        pageCount = { moments.size }
    )
    val scope = rememberCoroutineScope()
    val currentMoment = moments[pagerState.currentPage]

    var editedTitle by remember(currentMoment.id) { mutableStateOf(currentMoment.title) }
    var editedDate by remember(currentMoment.id) { mutableStateOf(currentMoment.dateLabel) }
    var editedTime by remember(currentMoment.id) { mutableStateOf(currentMoment.timeLabel) }
    var editedStory by remember(currentMoment.id) { mutableStateOf(currentMoment.story) }

    LaunchedEffect(currentMoment.id) {
        editedTitle = currentMoment.title
        editedDate = currentMoment.dateLabel
        editedTime = currentMoment.timeLabel
        editedStory = currentMoment.story
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF2101512))
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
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
                            text = "Branch ${String.format("%02d", pagerState.currentPage + 1)} / ${String.format("%02d", moments.size)} • ${albumTitle.limitTitle(25)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFB5BEB8)
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f))
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                // Swipeable Photo Pager
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = moments[page].imageUri,
                                contentDescription = moments[page].title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        }
                    }

                    if (moments.size > 1) {
                        IconButton(
                            onClick = {
                                val prev = (pagerState.currentPage - 1 + moments.size) % moments.size
                                scope.launch { pagerState.animateScrollToPage(prev) }
                            },
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f))
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous", tint = Color.White)
                        }

                        IconButton(
                            onClick = {
                                val next = (pagerState.currentPage + 1) % moments.size
                                scope.launch { pagerState.animateScrollToPage(next) }
                            },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f))
                        ) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next", tint = Color.White)
                        }
                    }
                }

                // Bottom Inline Story & Date/Time Editor
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = editedDate,
                            onValueChange = { editedDate = it },
                            label = { Text("Date (dd/mm)", color = MomentsPalette.GoldLeaf) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editedTime,
                            onValueChange = { editedTime = it },
                            label = { Text("Time", color = MomentsPalette.GoldLeaf) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = editedTitle,
                        onValueChange = { editedTitle = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.headlineSmall.copy(
                            color = Color.White,
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = editedStory,
                        onValueChange = { editedStory = it },
                        maxLines = 2,
                        placeholder = { Text("Write a reflection for this branch...", color = Color.Gray) },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = Color(0xFFD6D3CD),
                            fontStyle = FontStyle.Italic,
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onSaveEdit(currentMoment, editedTitle, editedDate, editedTime, editedStory) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MomentsPalette.GoldLeaf,
                            contentColor = MomentsPalette.NightBg
                        ),
                        shape = CircleShape
                    ) {
                        Text("Save Note")
                    }
                }
            }
        }
    }

    if (showCropDialog && effectiveCover != null) {
        CoverCropDialog(
            imageUri = effectiveCover,
            initialBiasX = album.coverBiasX,
            initialBiasY = album.coverBiasY,
            initialScale = album.coverScale,
            onSave = { bx, by, sc ->
                onUpdateCoverCrop(album.copy(coverUri = selectedCover), bx, by, sc)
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

                // Exact Herbarium 0.85f aspect ratio preview frame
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
                    AsyncImage(
                        model = imageUri,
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

@Composable
fun AddMomentDialog(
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
                Text("Sprout New Branch", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                Text("Add Moments", style = MaterialTheme.typography.headlineSmall)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(88.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .clickable {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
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
                                0 -> "Pick photos from device *"
                                1 -> "1 photo selected"
                                else -> "${selectedUris.size} photos selected"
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

    if (showCropDialog && effectiveCover != null) {
        CoverCropDialog(
            imageUri = effectiveCover,
            initialBiasX = album.coverBiasX,
            initialBiasY = album.coverBiasY,
            initialScale = album.coverScale,
            onSave = { bx, by, sc ->
                onUpdateCoverCrop(album.copy(coverUri = selectedCover), bx, by, sc)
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

                // Exact Herbarium 0.85f aspect ratio preview frame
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
                    AsyncImage(
                        model = imageUri,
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

@Composable
fun NewAlbumDialog(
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
                Text("Plant New Vine", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                Text("New Album", style = MaterialTheme.typography.headlineSmall)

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
                            multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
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
                            text = if (selectedUris.isNotEmpty()) "${selectedUris.size} photos ready to weave" else "Select multiple photos",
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

    if (showCropDialog && effectiveCover != null) {
        CoverCropDialog(
            imageUri = effectiveCover,
            initialBiasX = album.coverBiasX,
            initialBiasY = album.coverBiasY,
            initialScale = album.coverScale,
            onSave = { bx, by, sc ->
                onUpdateCoverCrop(album.copy(coverUri = selectedCover), bx, by, sc)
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

                // Exact Herbarium 0.85f aspect ratio preview frame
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
                    AsyncImage(
                        model = imageUri,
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

@Composable
fun SettingsDialog(
    isNightGarden: Boolean,
    showHiddenBoxes: Boolean,
    hideSystemNavBar: Boolean,
    hideAllMomentTitles: Boolean,
    onToggleNightGarden: () -> Unit,
    onToggleShowHiddenBoxes: () -> Unit,
    onToggleHideSystemNavBar: () -> Unit,
    onToggleHideAllMomentTitles: () -> Unit,
    onDismiss: () -> Unit
) {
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "MOMENTS SETTINGS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text("Garden Preferences", style = MaterialTheme.typography.headlineSmall)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isNightGarden) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Column {
                            Text("Night Garden Mode", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (isNightGarden) "Moody forest dark theme" else "Warm archival paper",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = isNightGarden,
                        onCheckedChange = { onToggleNightGarden() }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (showHiddenBoxes) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Column {
                            Text("Show Hidden & Edit Boxes", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Reveal hidden texts & show top-right hide icons",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = showHiddenBoxes,
                        onCheckedChange = { onToggleShowHiddenBoxes() }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Column {
                            Text("Hide Android Nav Bar", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Immersive edge-to-edge browsing",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = hideSystemNavBar,
                        onCheckedChange = { onToggleHideSystemNavBar() }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Title,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Column {
                            Text("Hide Moment Titles", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Show only dates (dd/mm) on timeline",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = hideAllMomentTitles,
                        onCheckedChange = { onToggleHideAllMomentTitles() }
                    )
                }

                Text(
                    text = "Moments v1.0 • Open-source botanical creeper album viewer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(onClick = onDismiss, shape = CircleShape) {
                        Text("Done")
                    }
                }
            }
        }
    }

    if (showCropDialog && effectiveCover != null) {
        CoverCropDialog(
            imageUri = effectiveCover,
            initialBiasX = album.coverBiasX,
            initialBiasY = album.coverBiasY,
            initialScale = album.coverScale,
            onSave = { bx, by, sc ->
                onUpdateCoverCrop(album.copy(coverUri = selectedCover), bx, by, sc)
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

                // Exact Herbarium 0.85f aspect ratio preview frame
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
                    AsyncImage(
                        model = imageUri,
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

    if (showCropDialog && effectiveCover != null) {
        CoverCropDialog(
            imageUri = effectiveCover,
            initialBiasX = album.coverBiasX,
            initialBiasY = album.coverBiasY,
            initialScale = album.coverScale,
            onSave = { bx, by, sc ->
                onUpdateCoverCrop(album.copy(coverUri = selectedCover), bx, by, sc)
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

                // Exact Herbarium 0.85f aspect ratio preview frame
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
                    AsyncImage(
                        model = imageUri,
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

@Composable
fun EditAlbumDialog(
    albumWithMoments: AlbumWithMoments,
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
    var showCropDialog by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val effectiveCover = selectedCover ?: albumWithMoments.moments.firstOrNull()?.imageUri

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedCover = uri.toString()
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
                    text = "EDIT HERBARIUM ALBUM",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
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

                // Cover Page Picker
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
                        val isCover = (selectedCover ?: albumWithMoments.moments.firstOrNull()?.imageUri) == moment.imageUri
                        AsyncImage(
                            model = moment.imageUri,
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
                                .clickable { selectedCover = moment.imageUri }
                        )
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
                                    onSave(
                                        album.copy(
                                            title = title.trim(),
                                            location = location.trim().ifEmpty { "Personal Journal" },
                                            season = season.trim().ifEmpty { "2026" },
                                            subtitle = subtitle.trim(),
                                            coverUri = selectedCover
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
            initialBiasX = album.coverBiasX,
            initialBiasY = album.coverBiasY,
            initialScale = album.coverScale,
            onSave = { bx, by, sc ->
                onUpdateCoverCrop(album.copy(coverUri = selectedCover), bx, by, sc)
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

                // Exact Herbarium 0.85f aspect ratio preview frame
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
                    AsyncImage(
                        model = imageUri,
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
