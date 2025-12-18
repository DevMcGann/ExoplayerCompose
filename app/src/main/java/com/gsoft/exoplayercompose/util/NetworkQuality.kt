package com.gsoft.exoplayercompose.util

enum class NetworkQuality {
    WIFI,
    MOBILE_5G,
    MOBILE_4G,
    MOBILE_3G,
    MOBILE_2G,
    UNKNOWN,
    NO_CONNECTION
}

data class NetworkInfo(
    val quality: NetworkQuality,
    val isConnected: Boolean,
    val isMetered: Boolean
)

