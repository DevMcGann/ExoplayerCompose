package com.gsoft.exoplayercompose.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gsoft.exoplayercompose.util.NetworkInfo

@Composable
fun NetworkQualityIndicator(
    networkInfo: NetworkInfo,
    modifier: Modifier = Modifier
) {
    val (text, backgroundColor) = when {
        networkInfo.quality == com.gsoft.exoplayercompose.util.NetworkQuality.WIFI && networkInfo.isMetered -> {
            "WiFi (Límite)" to Color(0xFFFF9800) // Naranja para WiFi medido
        }
        networkInfo.quality == com.gsoft.exoplayercompose.util.NetworkQuality.WIFI -> {
            "WiFi" to Color(0xFF4CAF50) // Verde para WiFi normal
        }
        networkInfo.quality == com.gsoft.exoplayercompose.util.NetworkQuality.MOBILE_5G -> {
            "5G" to Color(0xFF2196F3) // Azul
        }
        networkInfo.quality == com.gsoft.exoplayercompose.util.NetworkQuality.MOBILE_4G -> {
            "4G" to Color(0xFF2196F3) // Azul
        }
        networkInfo.quality == com.gsoft.exoplayercompose.util.NetworkQuality.MOBILE_3G -> {
            "3G" to Color(0xFFFF9800) // Naranja
        }
        networkInfo.quality == com.gsoft.exoplayercompose.util.NetworkQuality.MOBILE_2G -> {
            "2G" to Color(0xFFF44336) // Rojo
        }
        networkInfo.quality == com.gsoft.exoplayercompose.util.NetworkQuality.UNKNOWN -> {
            "?" to Color(0xFF9E9E9E) // Gris
        }
        else -> {
            "Sin conexión" to Color(0xFFF44336) // Rojo
        }
    }

    Box(
        modifier = modifier
            .background(backgroundColor.copy(alpha = 0.8f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

