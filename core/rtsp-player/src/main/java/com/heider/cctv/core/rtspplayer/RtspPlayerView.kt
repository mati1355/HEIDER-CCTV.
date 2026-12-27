package com.heider.cctv.core.rtspplayer

import android.graphics.Bitmap
import android.view.TextureView
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.rtsp.RtspMediaSource
import kotlinx.coroutines.delay

enum class StreamConnectionState(val label: String, val color: Color) {
    CONNECTING("Conectando...", Color(0xFFF59E0B)),
    CONNECTED("En directo", Color(0xFF22C55E)),
    RECONNECTING("Reconectando...", Color(0xFFFB923C)),
    ERROR("Sin señal", Color(0xFFEF4444))
}

@OptIn(UnstableApi::class)
@Composable
fun RtspPlayerView(
    rtspUrl: String,
    cameraName: String,
    useTcp: Boolean = true,
    muted: Boolean = true,
    enableZoom: Boolean = true,
    onFrameAvailable: ((Bitmap) -> Unit)? = null,
    onConnectionStateChanged: ((StreamConnectionState) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var state by remember(rtspUrl) { mutableStateOf(StreamConnectionState.CONNECTING) }
    var reconnectAttempt by remember(rtspUrl) { mutableIntStateOf(0) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }

    val exoPlayer = remember(rtspUrl, useTcp) {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(500, 2000, 250, 500)
            .build()

        ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .build()
            .apply {
                val mediaSource = RtspMediaSource.Factory()
                    .setForceUseRtpTcp(useTcp)
                    .createMediaSource(MediaItem.fromUri(rtspUrl))
                setMediaSource(mediaSource)
                volume = if (muted) 0f else 1f
                playWhenReady = true
                prepare()
            }
    }

    LaunchedEffect(muted) {
        exoPlayer.volume = if (muted) 0f else 1f
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                state = when (playbackState) {
                    Player.STATE_READY -> {
                        reconnectAttempt = 0
                        StreamConnectionState.CONNECTED
                    }
                    Player.STATE_BUFFERING -> StreamConnectionState.CONNECTING
                    Player.STATE_ENDED -> StreamConnectionState.RECONNECTING
                    else -> state
                }
                onConnectionStateChanged?.invoke(state)
            }

            override fun onPlayerError(error: PlaybackException) {
                state = StreamConnectionState.RECONNECTING
                reconnectAttempt += 1
                onConnectionStateChanged?.invoke(state)
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(state, reconnectAttempt) {
        if (state == StreamConnectionState.RECONNECTING) {
            val waitMs = (reconnectAttempt.coerceAtMost(5) * 2000L).coerceAtLeast(2000L)
            delay(waitMs)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    LaunchedEffect(state, onFrameAvailable) {
        if (onFrameAvailable != null) {
            while (true) {
                delay(1000L)
                if (state == StreamConnectionState.CONNECTED) {
                    textureViewRef?.bitmap?.let { bmp ->
                        onFrameAvailable(bmp)
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .background(Color(0xFF020617))
            .then(
                if (enableZoom) {
                    Modifier.pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 5f)
                            scale = newScale
                            offset = if (newScale > 1f) offset + pan else Offset.Zero
                        }
                    }
                } else Modifier
            )
    ) {
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    exoPlayer.setVideoTextureView(this)
                    textureViewRef = this
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
                .background(Color(0xAA0F172A), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = "$cameraName • ${state.label}",
                color = state.color,
                fontSize = 11.sp
            )
        }
    }
}
