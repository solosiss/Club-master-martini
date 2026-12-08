package com.example.mastermartini.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.example.mastermartini.data.remote.VideoAccess

/** Reproduce el video de una lección desde el backend (con la sesión); se pausa al salir de la app y se libera al salir de la pantalla. */
@Composable
fun VideoPlayer(leccionId: Long, onError: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val player = remember(leccionId) {
        val http = DefaultHttpDataSource.Factory().setDefaultRequestProperties(VideoAccess.headers())
        ExoPlayer.Builder(context).setMediaSourceFactory(DefaultMediaSourceFactory(http)).build().apply {
            addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) = onError()
            })
            setMediaItem(MediaItem.fromUri(VideoAccess.videoUrl(leccionId)))
            prepare()
            playWhenReady = true
        }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(player, lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) player.pause() }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            player.release()
        }
    }
    AndroidView(factory = { PlayerView(it).apply { this.player = player } }, modifier = modifier)
}
