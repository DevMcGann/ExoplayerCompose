package com.gsoft.exoplayercompose.ui.player

sealed class PlayerError {
    data class LoadError(val message: String, val url: String) : PlayerError()
    data class PlaybackError(val message: String) : PlayerError()
    data class NetworkError(val message: String) : PlayerError()
    data class UnknownError(val message: String) : PlayerError()
    
    fun getDisplayMessage(): String {
        return when (this) {
            is LoadError -> "Error al cargar el video: $message"
            is PlaybackError -> "Error durante la reproducción: $message"
            is NetworkError -> "Error de conexión: $message"
            is UnknownError -> "Error desconocido: $message"
        }
    }
}

