package com.gsoft.exoplayercompose.ui.viewmodel

sealed class VideoPlayerError {
    data class NetworkError(val message: String) : VideoPlayerError()
    data class ApiError(val message: String, val code: Int? = null) : VideoPlayerError()
    data class ParseError(val message: String) : VideoPlayerError()
    data class UnknownError(val message: String) : VideoPlayerError()
    
    fun getDisplayMessage(): String {
        return when (this) {
            is NetworkError -> "Error de conexión: $message"
            is ApiError -> "Error del servidor: $message"
            is ParseError -> "Error al procesar los datos: $message"
            is UnknownError -> "Error desconocido: $message"
        }
    }
}

