package com.gsoft.exoplayercompose.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gsoft.exoplayercompose.data.model.VideoItem
import com.gsoft.exoplayercompose.data.repository.VideoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.HttpURLConnection
import java.net.UnknownHostException
import javax.inject.Inject
import javax.inject.Named
import retrofit2.HttpException

@HiltViewModel
class VideoPlayerViewModel @Inject constructor(
    private val repository: VideoRepository,
    @Named("feedUrl") private val feedUrl: String
) : ViewModel() {

    private val _uiState = MutableStateFlow<VideoPlayerUiState>(VideoPlayerUiState.Loading)
    val uiState: StateFlow<VideoPlayerUiState> = _uiState.asStateFlow()

    private val _selectedIndex = MutableStateFlow(0)
    val selectedIndex: StateFlow<Int> = _selectedIndex.asStateFlow()

    // URL del video seleccionado como StateFlow reactivo
    val selectedVideoUrl: StateFlow<String?> = combine(_uiState, _selectedIndex) { state, index ->
        if (state is VideoPlayerUiState.Success && index < state.videos.size) {
            state.videos[index].media.url
        } else {
            null
        }
    }.stateIn(
        scope = viewModelScope,
        started = kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    init {
        loadVideos()
    }

    fun loadVideos() {
        viewModelScope.launch {
            _uiState.value = VideoPlayerUiState.Loading
            try {
                val videos = repository.getVideos(feedUrl)
                android.util.Log.d("VideoPlayerViewModel", "Videos recibidos: ${videos.size}")
                if (videos.isEmpty()) {
                    android.util.Log.d("VideoPlayerViewModel", "Lista de videos vacía")
                    _uiState.value = VideoPlayerUiState.Empty
                } else {
                    android.util.Log.d("VideoPlayerViewModel", "Videos cargados exitosamente: ${videos.size}")
                    _selectedIndex.value = 0
                    _uiState.value = VideoPlayerUiState.Success(videos)
                }
            } catch (e: HttpException) {
                android.util.Log.e("VideoPlayerViewModel", "Error HTTP al cargar videos", e)
                val error = VideoPlayerError.ApiError(
                    message = e.message() ?: "Error del servidor",
                    code = e.code()
                )
                _uiState.value = VideoPlayerUiState.Error(error)
            } catch (e: IOException) {
                android.util.Log.e("VideoPlayerViewModel", "Error de red al cargar videos", e)
                val error = if (e is UnknownHostException) {
                    VideoPlayerError.NetworkError("No se pudo conectar al servidor. Verifica tu conexión a internet.")
                } else {
                    VideoPlayerError.NetworkError(e.message ?: "Error de conexión")
                }
                _uiState.value = VideoPlayerUiState.Error(error)
            } catch (e: IllegalStateException) {
                android.util.Log.e("VideoPlayerViewModel", "Error de parseo al cargar videos", e)
                val error = VideoPlayerError.ParseError(e.message ?: "Error al procesar los datos")
                _uiState.value = VideoPlayerUiState.Error(error)
            } catch (e: Exception) {
                android.util.Log.e("VideoPlayerViewModel", "Error desconocido al cargar videos", e)
                val error = VideoPlayerError.UnknownError(e.message ?: "Error desconocido")
                _uiState.value = VideoPlayerUiState.Error(error)
            }
        }
    }

    fun selectVideo(index: Int) {
        if (index >= 0) {
            val state = _uiState.value
            if (state is VideoPlayerUiState.Success && index < state.videos.size) {
                _selectedIndex.value = index
            }
        }
    }
}

sealed class VideoPlayerUiState {
    object Loading : VideoPlayerUiState()
    data class Success(val videos: List<VideoItem>) : VideoPlayerUiState()
    data class Error(val error: VideoPlayerError) : VideoPlayerUiState()
    object Empty : VideoPlayerUiState()
}

