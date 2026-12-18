package com.moments.app.ui.components

import android.net.Uri
import android.view.LayoutInflater
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.moments.app.R

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "$mins:${String.format("%02d", secs)}"
}

/**
 * Hardware-accelerated Media3 ExoPlayer backed by TextureView so rounded corners,
 * card rotation, and LazyColumn clipping work cleanly without SurfaceView holes.
 */
@Composable
fun MomentVideoPlayer(
    uri: String,
    isPlaying: Boolean,
    showControls: Boolean,
    isMuted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(uri)))
            repeatMode = Player.REPEAT_MODE_ONE
            volume = if (isMuted) 0f else 1f
            prepare()
        }
    }

    LaunchedEffect(isPlaying) {
        player.playWhenReady = isPlaying
    }

    LaunchedEffect(isMuted) {
        player.volume = if (isMuted) 0f else 1f
    }

    DisposableEffect(player) {
        onDispose {
            player.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            (LayoutInflater.from(ctx).inflate(R.layout.moment_texture_player, null) as PlayerView).apply {
                this.player = player
                this.useController = showControls
            }
        },
        update = { view ->
            if (view.player !== player) view.player = player
            view.useController = showControls
        },
        modifier = modifier
    )
}
