package com.gsoft.exoplayercompose.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import androidx.core.content.getSystemService
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class NetworkMonitor(private val context: Context) {
    
    private val connectivityManager: ConnectivityManager?
        get() = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    fun getCurrentNetworkInfo(): NetworkInfo {
        val cm = connectivityManager ?: return NetworkInfo(
            quality = NetworkQuality.NO_CONNECTION,
            isConnected = false,
            isMetered = false
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = cm.activeNetwork ?: return NetworkInfo(
                quality = NetworkQuality.NO_CONNECTION,
                isConnected = false,
                isMetered = false
            )
            
            val capabilities = cm.getNetworkCapabilities(network)
                ?: return NetworkInfo(
                    quality = NetworkQuality.NO_CONNECTION,
                    isConnected = false,
                    isMetered = false
                )

            val isConnected = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            
            if (!isConnected) {
                return NetworkInfo(
                    quality = NetworkQuality.NO_CONNECTION,
                    isConnected = false,
                    isMetered = false
                )
            }

            // Detectar si es WiFi o móvil
            val isWifi = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            val isCellular = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
            val isEthernet = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            
            val isMetered = cm.isActiveNetworkMetered

            val quality = when {
                isWifi || isEthernet -> NetworkQuality.WIFI
                isCellular -> {
                    // Detectar generación de red móvil basado en ancho de banda
                    // Android no proporciona una capacidad directa para 5G
                    // así que lo inferimos por el ancho de banda disponible
                    val downlinkKbps = capabilities.linkDownstreamBandwidthKbps
                    when {
                        downlinkKbps >= 20000 -> NetworkQuality.MOBILE_5G // > 20 Mbps (típico de 5G)
                        downlinkKbps >= 10000 -> NetworkQuality.MOBILE_4G // > 10 Mbps (4G/LTE)
                        downlinkKbps >= 1000 -> NetworkQuality.MOBILE_3G  // > 1 Mbps (3G/HSPA)
                        else -> NetworkQuality.MOBILE_2G // <= 1 Mbps (2G/EDGE)
                    }
                }
                else -> NetworkQuality.UNKNOWN
            }

            return NetworkInfo(
                quality = quality,
                isConnected = isConnected,
                isMetered = isMetered
            )
        } else {
            // API nivel anterior a M (23)
            @Suppress("DEPRECATION")
            val activeNetworkInfo = cm.activeNetworkInfo
            val isConnected = activeNetworkInfo?.isConnected == true
            
            if (!isConnected) {
                return NetworkInfo(
                    quality = NetworkQuality.NO_CONNECTION,
                    isConnected = false,
                    isMetered = false
                )
            }

            @Suppress("DEPRECATION")
            val type = activeNetworkInfo?.type
            val isWifi = type == ConnectivityManager.TYPE_WIFI
            val isMetered = !isWifi // En versiones antiguas, asumimos que móvil es metered

            val quality = when {
                isWifi -> NetworkQuality.WIFI
                else -> NetworkQuality.MOBILE_4G // Asumimos 4G en versiones antiguas
            }

            return NetworkInfo(
                quality = quality,
                isConnected = isConnected,
                isMetered = isMetered
            )
        }
    }

    fun observeNetworkQuality(): Flow<NetworkInfo> = callbackFlow {
        val cm = connectivityManager ?: run {
            trySend(getCurrentNetworkInfo())
            awaitClose()
            return@callbackFlow
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(getCurrentNetworkInfo())
            }

            override fun onLost(network: Network) {
                trySend(getCurrentNetworkInfo())
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                trySend(getCurrentNetworkInfo())
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            cm.registerDefaultNetworkCallback(callback)
        } else {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            @Suppress("DEPRECATION")
            cm.registerNetworkCallback(request, callback)
        }

        // Enviar estado inicial
        trySend(getCurrentNetworkInfo())

        awaitClose {
            cm.unregisterNetworkCallback(callback)
        }
    }
}

