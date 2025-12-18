package com.gsoft.exoplayercompose.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.compose.PlayerSurface
import androidx.media3.ui.compose.SURFACE_TYPE_SURFACE_VIEW
import com.gsoft.exoplayercompose.util.NetworkMonitor
import com.gsoft.exoplayercompose.util.NetworkQuality
import com.gsoft.exoplayercompose.util.VideoQualityConfig
import java.io.IOException

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun PlayerScreen(
    videoUrl: String,
    modifier: Modifier = Modifier,
    onError: ((PlayerError) -> Unit)? = null,
    networkMonitor: NetworkMonitor? = null,
) {
    val context = LocalContext.current

    // 1) Player "vive" mientras esta pantalla vive con TrackSelector adaptativo
    val trackSelector = remember {
        DefaultTrackSelector(context)
    }
    
    val player = remember {
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .build()
    }
    
    // Observar calidad de red y configurar calidad de video
    val networkMonitorInstance = networkMonitor ?: remember { NetworkMonitor(context) }
    val networkInfo by networkMonitorInstance.observeNetworkQuality()
        .collectAsState(initial = networkMonitorInstance.getCurrentNetworkInfo())
    
    // Configurar calidad según conexión
    LaunchedEffect(networkInfo.quality, networkInfo.isMetered) {
        VideoQualityConfig.configureTrackSelector(trackSelector, networkInfo)
        android.util.Log.d("PlayerScreen", "Calidad de red: ${networkInfo.quality}, Metered: ${networkInfo.isMetered}")
    }

    // 3) Observar el estado del player manualmente
    var isPlaying by remember { mutableStateOf(player.isPlaying) }
    var playbackState by remember { mutableStateOf(player.playbackState) }
    var playerError by remember { mutableStateOf<PlayerError?>(null) }

    // Actualizar cuando cambia la URL del video
    LaunchedEffect(videoUrl) {
        playerError = null
        try {
            player.stop()
            player.clearMediaItems()
            player.setMediaItem(MediaItem.fromUri(videoUrl))
            player.prepare()
            player.playWhenReady = true
        } catch (e: Exception) {
            android.util.Log.e("PlayerScreen", "Error al cargar video URL", e)
            val error = PlayerError.LoadError(
                message = e.message ?: "Error al cargar el video",
                url = videoUrl
            )
            playerError = error
            onError?.invoke(error)
        }
    }

    // 2) Liberación correcta
    DisposableEffect(Unit) {
        onDispose { player.release() }
    }
    
    // Actualizar estado cuando cambia el player
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
            
            override fun onPlaybackStateChanged(state: Int) {
                playbackState = state
            }
            
            override fun onPlayerError(error: PlaybackException) {
                android.util.Log.e("PlayerScreen", "Error del player", error)
                val playerErr = when {
                    error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
                    error.cause is IOException -> {
                        PlayerError.NetworkError(error.message ?: "Error de conexión")
                    }
                    error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE ||
                    error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
                    error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
                    error.errorCode == PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED ||
                    error.errorCode == PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED -> {
                        PlayerError.LoadError(error.message ?: "Error al cargar el video", videoUrl)
                    }
                    error.errorCode == PlaybackException.ERROR_CODE_TIMEOUT ||
                    error.errorCode == PlaybackException.ERROR_CODE_REMOTE_ERROR -> {
                        PlayerError.PlaybackError(error.message ?: "Error durante la reproducción")
                    }
                    else -> {
                        PlayerError.UnknownError(error.message ?: "Error desconocido")
                    }
                }
                playerError = playerErr
                onError?.invoke(playerErr)
            }
        }
        
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
        }
    }
    
    val showControls = playbackState != Player.STATE_IDLE && playbackState != Player.STATE_BUFFERING

    Box(modifier = modifier.fillMaxSize()) {

        // 4) Superficie de video Compose-native
        PlayerSurface(
            player = player,
            surfaceType = SURFACE_TYPE_SURFACE_VIEW,
            modifier = Modifier.fillMaxSize(),
        )

        // 5) Shutter mientras prepara / no hay frame listo
        if (playbackState == Player.STATE_BUFFERING || playbackState == Player.STATE_IDLE) {
            Box(Modifier.fillMaxSize().background(Color.Black))
        }
        
        // Indicador de calidad de red en la esquina superior
        NetworkQualityIndicator(
            networkInfo = networkInfo,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        )

        // 6) Controles 100% Compose (ej: Play/Pause)
        if (showControls) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                IconButton(
                    onClick = {
                        if (player.isPlaying) {
                            player.pause()
                        } else {
                            player.play()
                        }
                    },
                    enabled = playbackState != Player.STATE_IDLE
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

