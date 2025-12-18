package com.gsoft.exoplayercompose.util

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector

object VideoQualityConfig {
    
    /**
     * Configura el TrackSelector según la calidad de red
     * - WiFi no medido: Permite todas las calidades, prefiere alta
     * - WiFi medido (hotspot): Limita a 720p para ahorrar datos
     * - 5G/4G: Permite hasta 1080p, prefiere 720p-1080p
     * - 3G: Permite hasta 720p, prefiere 480p-720p
     * - 2G/Sin conexión: Solo 360p o menos
     */
    @OptIn(UnstableApi::class)
    fun configureTrackSelector(
        trackSelector: DefaultTrackSelector,
        networkInfo: NetworkInfo
    ) {
        val parameters = trackSelector.parameters.buildUpon()
        
        when (networkInfo.quality) {
            NetworkQuality.WIFI -> {
                if (networkInfo.isMetered) {
                    // WiFi medido (hotspot móvil): Tratar como conexión limitada
                    // Limitar calidad para ahorrar datos
                    parameters.setMaxVideoSize(1280, 720) // Máximo 720p
                        .setMinVideoSize(854, 480) // Prefiere 480p
                } else {
                    // WiFi no medido: Permite todas las calidades, prefiere alta
                    parameters.setMaxVideoSizeSd() // Sin límite práctico (SD es muy alto)
                        .setMinVideoSize(1280, 720) // Prefiere 720p o superior
                }
            }
            NetworkQuality.MOBILE_5G,
            NetworkQuality.MOBILE_4G -> {
                // 4G/5G: Permite hasta 1080p, prefiere 720p
                // Siempre es metered, así que ser conservador pero permitir buena calidad
                parameters.setMaxVideoSize(1920, 1080) // Máximo 1080p
                    .setMinVideoSize(1280, 720) // Prefiere 720p
            }
            NetworkQuality.MOBILE_3G -> {
                // 3G: Permite hasta 720p, prefiere 480p
                parameters.setMaxVideoSize(1280, 720) // Máximo 720p
                    .setMinVideoSize(854, 480) // Prefiere 480p
            }
            NetworkQuality.MOBILE_2G,
            NetworkQuality.UNKNOWN -> {
                // 2G/Unknown: Solo 480p o menos
                parameters.setMaxVideoSize(854, 480) // Máximo 480p
                    .setMinVideoSize(640, 360) // Prefiere 360p
            }
            NetworkQuality.NO_CONNECTION -> {
                // Sin conexión: No debería llegar aquí, pero por seguridad
                parameters.setMaxVideoSize(640, 360) // Máximo 360p
            }
        }
        
        // Habilita adaptación de bitrate automática
        parameters.setTunnelingEnabled(false)
        trackSelector.parameters = parameters.build()
    }
    
    /**
     * Obtiene el nombre legible de la calidad de red
     */
    fun getNetworkQualityName(quality: NetworkQuality): String {
        return when (quality) {
            NetworkQuality.WIFI -> "WiFi"
            NetworkQuality.MOBILE_5G -> "5G"
            NetworkQuality.MOBILE_4G -> "4G"
            NetworkQuality.MOBILE_3G -> "3G"
            NetworkQuality.MOBILE_2G -> "2G"
            NetworkQuality.UNKNOWN -> "Desconocido"
            NetworkQuality.NO_CONNECTION -> "Sin conexión"
        }
    }
}

