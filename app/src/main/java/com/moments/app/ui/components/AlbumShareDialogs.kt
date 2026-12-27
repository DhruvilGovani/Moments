package com.moments.app.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.moments.app.data.AlbumArchiveManager
import com.moments.app.data.AlbumWithMoments
import com.moments.app.data.ArchivePreview

@Composable
fun ExportAlbumDialog(
    albumWithMoments: AlbumWithMoments,
    isBusy: Boolean,
    onBeforeLaunchPicker: () -> Unit,
    onShareArchive: () -> Unit,
    onSaveArchiveToUri: (Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val album = albumWithMoments.album
    var estimatedBytes by remember(album.id) { mutableLongStateOf(0L) }
    var isEstimating by remember(album.id) { mutableStateOf(true) }

    val videoCount = remember(albumWithMoments.moments) {
        albumWithMoments.moments.count { it.isVideo }
    }
    val isLarge = estimatedBytes >= AlbumArchiveManager.LARGE_EXPORT_THRESHOLD_BYTES

    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            onSaveArchiveToUri(uri)
        }
    }

    LaunchedEffect(album.id, albumWithMoments.moments.size, album.coverUri) {
        isEstimating = true
        estimatedBytes = AlbumArchiveManager.estimateExportBytes(context, albumWithMoments)
        isEstimating = false
    }

    Dialog(onDismissRequest = { if (!isBusy) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "EXPORT ALBUM (.MOMENTS)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )

                Text(
                    text = album.title.limitTitle(25),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                val itemSummary = buildString {
                    append("${albumWithMoments.moments.size} item")
                    if (albumWithMoments.moments.size != 1) append("s")
                    if (videoCount > 0) {
                        append(" ($videoCount video")
                        if (videoCount != 1) append("s")
                        append(")")
                    }
                    append(" • ")
                    append(if (isEstimating) "checking size..." else "about ${AlbumArchiveManager.formatBytes(estimatedBytes)}")
                }
                Text(
                    text = itemSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (album.isPrivate) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "This album is Private. The exported .moments file isn't PIN-locked on its own, so only share it with someone you trust. When they import it, they can choose to keep it Private.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (!isEstimating && isLarge) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Heads up: this file is over 100 MB (full quality). It might take a little longer to send on WhatsApp or Telegram.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (isBusy) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Packing your album...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onShareArchive,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share via App")
                        }

                        OutlinedButton(
                            onClick = {
                                onBeforeLaunchPicker()
                                saveLauncher.launch(AlbumArchiveManager.buildSafeFileName(album.title))
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SaveAlt,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save to Files")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isBusy
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
fun ImportAlbumDialog(
    archiveUri: Uri,
    enablePrivateAlbums: Boolean,
    isBusy: Boolean,
    onConfirmImport: (importAsPrivate: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var preview by remember(archiveUri) { mutableStateOf<ArchivePreview?>(null) }
    var isLoadingPreview by remember(archiveUri) { mutableStateOf(true) }
    var importAsPrivate by remember(archiveUri) { mutableStateOf(false) }

    LaunchedEffect(archiveUri) {
        isLoadingPreview = true
        val loaded = AlbumArchiveManager.peekManifest(context, archiveUri)
        preview = loaded
        if (loaded != null) {
            importAsPrivate = loaded.sourceWasPrivate
        }
        isLoadingPreview = false
    }

    Dialog(onDismissRequest = { if (!isBusy) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "IMPORT ALBUM (.MOMENTS)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )

                when {
                    isLoadingPreview -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Reading album file...")
                        }
                    }

                    preview == null -> {
                        Text(
                            text = "Couldn't read this file. Make sure it's a valid .moments album file.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    else -> {
                        val info = preview!!
                        Text(
                            text = info.albumTitle.limitTitle(25),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        val summary = buildString {
                            append("${info.location} • ${info.season}\n")
                            append("${info.momentCount} item")
                            if (info.momentCount != 1) append("s")
                            if (info.videoCount > 0) {
                                append(" (${info.videoCount} video")
                                if (info.videoCount != 1) append("s")
                                append(")")
                            }
                        }
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (info.sourceWasPrivate || enablePrivateAlbums) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (info.sourceWasPrivate) {
                                        "The sender marked this as Private. Where should we save it?"
                                    } else {
                                        "Save as:"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!importAsPrivate) {
                                        Button(
                                            onClick = { importAsPrivate = false },
                                            shape = CircleShape,
                                            modifier = Modifier.weight(1f),
                                            enabled = !isBusy
                                        ) {
                                            Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Normal")
                                        }
                                        OutlinedButton(
                                            onClick = { importAsPrivate = true },
                                            shape = CircleShape,
                                            modifier = Modifier.weight(1f),
                                            enabled = !isBusy
                                        ) {
                                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Private")
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { importAsPrivate = false },
                                            shape = CircleShape,
                                            modifier = Modifier.weight(1f),
                                            enabled = !isBusy
                                        ) {
                                            Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Normal")
                                        }
                                        Button(
                                            onClick = { importAsPrivate = true },
                                            shape = CircleShape,
                                            modifier = Modifier.weight(1f),
                                            enabled = !isBusy
                                        ) {
                                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Private")
                                        }
                                    }
                                }
                            }
                        }

                        if (isBusy) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Importing photos & videos...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isBusy
                    ) {
                        Text("Cancel")
                    }
                    if (preview != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = { onConfirmImport(importAsPrivate) },
                            shape = CircleShape,
                            enabled = !isBusy
                        ) {
                            Text("Import")
                        }
                    }
                }
            }
        }
    }
}
