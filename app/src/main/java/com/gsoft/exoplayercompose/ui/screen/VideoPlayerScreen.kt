package com.gsoft.exoplayercompose.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gsoft.exoplayercompose.ui.player.PlayerScreen
import com.gsoft.exoplayercompose.ui.playlist.VideoPlaylist
import androidx.compose.ui.platform.LocalContext
import com.gsoft.exoplayercompose.di.NetworkMonitorEntryPoint
import com.gsoft.exoplayercompose.ui.viewmodel.VideoPlayerError
import com.gsoft.exoplayercompose.ui.viewmodel.VideoPlayerViewModel
import com.gsoft.exoplayercompose.ui.viewmodel.VideoPlayerUiState
import com.gsoft.exoplayercompose.util.NetworkMonitor
import dagger.hilt.EntryPoints
import dagger.hilt.android.components.ActivityComponent

@Composable
fun VideoPlayerScreen(
    viewModel: VideoPlayerViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val networkMonitor = remember {
        EntryPoints.get(context.applicationContext, NetworkMonitorEntryPoint::class.java)
            .networkMonitor()
    }
    
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedIndex by viewModel.selectedIndex.collectAsStateWithLifecycle()
    val selectedVideoUrl by viewModel.selectedVideoUrl.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        when (val state = uiState) {
            is VideoPlayerUiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is VideoPlayerUiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = state.error.getDisplayMessage(),
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = { viewModel.loadVideos() }) {
                            Text("Reintentar")
                        }
                    }
                }
            }
            is VideoPlayerUiState.Empty -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No hay videos disponibles")
                }
            }
            is VideoPlayerUiState.Success -> {
                val currentVideoUrl = selectedVideoUrl
                
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val maxHeight = constraints.maxHeight
                    val maxWidth = constraints.maxWidth
                    
                    // Calcular altura objetivo (60% de la pantalla)
                    val targetHeight = maxHeight * 0.6f
                    // Calcular ancho basado en aspect ratio 16:9
                    val calculatedWidth = (targetHeight * 16f / 9f).toInt()
                    
                    // Usar el menor entre el ancho disponible y el calculado para mantener aspect ratio
                    val playerWidth = minOf(maxWidth, calculatedWidth)
                    val playerHeight = (playerWidth * 9f / 16f).toInt()
                    
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (currentVideoUrl != null) {
                            // Reproductor en la parte superior - ocupa hasta 60% manteniendo aspect ratio
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(with(LocalDensity.current) { playerHeight.toDp() }),
                                contentAlignment = Alignment.Center
                            ) {
                                var playerError by remember { mutableStateOf<com.gsoft.exoplayercompose.ui.player.PlayerError?>(null) }
                                
                                PlayerScreen(
                                    videoUrl = currentVideoUrl,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f),
                                    onError = { error ->
                                        playerError = error
                                    },
                                    networkMonitor = networkMonitor
                                )
                                
                                // Mostrar error del player si existe
                                playerError?.let { error ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.8f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(16.dp),
                                            modifier = Modifier.padding(16.dp)
                                        ) {
                                            Text(
                                                text = error.getDisplayMessage(),
                                                color = Color.White,
                                                textAlign = TextAlign.Center
                                            )
                                            Button(onClick = {
                                                playerError = null
                                                // Forzar recarga del video
                                                viewModel.selectVideo(selectedIndex)
                                            }) {
                                                Text("Reintentar")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Lista de reproducción debajo - ocupa el espacio restante
                        VideoPlaylist(
                            videos = state.videos,
                            selectedIndex = selectedIndex,
                            onVideoSelected = { index ->
                                android.util.Log.d("VideoPlayerScreen", "Video seleccionado: $index")
                                viewModel.selectVideo(index)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }
            }
        }
    }
}

