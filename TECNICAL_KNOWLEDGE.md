# Conocimientos Técnicos - Streaming de Video

Este documento contiene información sobre tecnologías relacionadas con streaming de video que pueden ser útiles para entrevistas técnicas.

---

## DRM (Digital Rights Management)

### ¿Qué es DRM?

DRM (Digital Rights Management) es un sistema de protección de contenido digital que controla el uso, modificación y distribución de material protegido por derechos de autor. Se utiliza principalmente para proteger contenido multimedia como películas, series de TV y música.

**¿Para qué se usa?**
- Streaming de video protegido (Netflix, Hulu, Disney+, etc.)
- Películas y series premium
- Contenido con restricciones geográficas o temporales

### Tipos de DRM en Android

#### 1. Widevine (Google)
- Es el más utilizado en Android
- Tres niveles de seguridad:
  - **L1**: Hardware (más seguro, requerido para 4K)
  - **L2**: Software (menos seguro pero más compatible)
  - **L3**: Software (menos seguro, mayor compatibilidad de dispositivos)

#### 2. PlayReady (Microsoft)
- Menos común en Android
- Usado principalmente por algunos servicios empresariales

#### 3. FairPlay (Apple)
- Solo funciona en iOS/tvOS
- No está disponible en Android

### Flujo de DRM

```
1. Video encriptado (M3U8/DASH) con información de DRM
   ↓
2. ExoPlayer detecta que requiere DRM
   ↓
3. Solicita licencia al servidor de licencias
   ↓
4. Servidor valida (usuario, dispositivo, etc.)
   ↓
5. Licencia se almacena en el dispositivo (protegida)
   ↓
6. ExoPlayer desencripta y reproduce el video
```

### Componentes en Media3/ExoPlayer

#### HttpMediaDrmCallback
Maneja la solicitud de licencia a través de HTTP.

```kotlin
val drmCallback = HttpMediaDrmCallback(
    defaultLicenseUrl,
    httpDataSourceFactory
)
```

#### DefaultDrmSessionManager
Gestiona las sesiones DRM y maneja las licencias (obtener, renovar, liberar).

```kotlin
val drmSessionManager = DefaultDrmSessionManager.Builder()
    .setUuidAndExoMediaDrmProvider(C.WIDEVINE_UUID, FrameworkMediaDrm.DEFAULT_PROVIDER)
    .setKeyRequestParameters(mapOf("custom-header" to "value"))
    .build(drmCallback)
```

#### FrameworkMediaCrypto / ExoMediaCrypto
Interfaz con el sistema de DRM del dispositivo.

### Información DRM en el Manifiesto

El video protegido generalmente viene en el manifest (M3U8/DASH) con información como:

```json
{
  "drm": {
    "scheme": "widevine",
    "licenseUrl": "https://license-server.com/license",
    "headers": {
      "Authorization": "Bearer token"
    }
  }
}
```

### Implementación Básica

```kotlin
// 1. Crear HttpMediaDrmCallback para manejar licencias
val drmCallback = HttpMediaDrmCallback(
    defaultLicenseUrl,
    httpDataSourceFactory
)

// 2. Crear DrmSessionManager
val drmSessionManager = DefaultDrmSessionManager.Builder()
    .setUuidAndExoMediaDrmProvider(C.WIDEVINE_UUID, FrameworkMediaDrm.DEFAULT_PROVIDER)
    .setKeyRequestParameters(mapOf("custom-header" to "value"))
    .build(drmCallback)

// 3. Crear ExoPlayer con DRM
val player = ExoPlayer.Builder(context)
    .setDrmSessionManagerProvider { drmSessionManager }
    .build()
```

### Consideraciones Importantes

1. **Autenticación**: Las licencias generalmente requieren tokens o autenticación
2. **Niveles de seguridad**: L1 necesario para 4K/HDR
3. **Offline playback**: Las licencias pueden tener expiración
4. **Performance**: DRM puede añadir latencia al inicio de la reproducción
5. **Testing**: Requiere dispositivos reales (emuladores pueden no soportar)

---

## DownloadManager (Descarga de Videos)

### Conceptos Clave

#### DownloadService
Servicio en background que maneja la descarga de contenido. Permite:
- Gestión de múltiples descargas
- Progreso y estado de descargas
- Persistencia entre reinicios de la app

#### Descarga vs. Cache
- **Cache**: Almacenamiento temporal automático (ExoPlayer lo hace automáticamente)
- **Descarga**: Almacenamiento persistente y controlado (requiere DownloadService)

### Componentes Principales

#### 1. DownloadService
Servicio que maneja descargas en background.

```kotlin
class VideoDownloadService : DownloadService(
    NOTIFICATION_ID,
    DEFAULT_FOREGROUND_NOTIFICATION_UPDATE_INTERVAL,
    CHANNEL_ID,
    R.string.download_notification_channel_name
) {
    override fun getDownloadManager(): DownloadManager {
        // Retorna el DownloadManager
    }
    
    override fun getForegroundNotification(): Notification {
        // Notificación mientras descarga
    }
}
```

#### 2. DownloadManager
Gestiona las descargas de contenido.

```kotlin
val downloadManager = DownloadManager(
    context,
    databaseProvider,
    downloadCache,
    dataSourceFactory,
    executorService
)
```

#### 3. DownloadRequest
Define qué descargar.

```kotlin
val downloadRequest = DownloadRequest.Builder(
    contentId,
    contentUri
)
    .setMimeType(MimeTypes.APPLICATION_M3U8) // HLS
    .setCustomCacheKey("video_123")
    .setData(byteArrayOf()) // Metadata opcional
    .build()
```

### Flujo de Descarga

```
1. Usuario selecciona "Descargar"
   ↓
2. Crear DownloadRequest con URL del video
   ↓
3. DownloadManager.enqueue(downloadRequest)
   ↓
4. DownloadService inicia descarga en background
   ↓
5. Descarga se guarda en cache interno/externo
   ↓
6. Video disponible offline para reproducir
```

### Tipos de Descarga

#### Progressive Download (MP4)
- Descarga directa del archivo
- Más simple de implementar
- No funciona bien con HLS

#### Adaptive Download (HLS/DASH)
- Descarga múltiples calidades/segmentos
- Permite elegir calidad antes de descargar
- Más complejo pero más flexible

### Implementación Básica

#### 1. Configurar DownloadManager
```kotlin
val downloadCache = SimpleCache(
    File(context.cacheDir, "downloads"),
    NoOpCacheEvictor(),
    databaseProvider
)

val downloadManager = DownloadManager(
    context,
    databaseProvider,
    downloadCache,
    DefaultHttpDataSource.Factory(),
    Executors.newFixedThreadPool(6)
)
```

#### 2. Iniciar Descarga
```kotlin
fun downloadVideo(videoUrl: String, videoId: String) {
    val downloadRequest = DownloadRequest.Builder(
        videoId,
        Uri.parse(videoUrl)
    )
        .setMimeType(MimeTypes.APPLICATION_M3U8)
        .build()
    
    downloadManager.addDownload(downloadRequest)
}
```

#### 3. Observar Progreso
```kotlin
val downloadTracker = DownloadTracker(context, downloadManager, downloadCache)

downloadTracker.addListener(object : DownloadTracker.Listener {
    override fun onDownloadsChanged() {
        val downloadState = downloadTracker.getDownloadState(videoId)
        when (downloadState?.state) {
            Download.STATE_DOWNLOADING -> {
                val percent = downloadState.downloadPercentage
                // Actualizar UI con progreso
            }
            Download.STATE_COMPLETED -> {
                // Descarga completada
            }
            Download.STATE_FAILED -> {
                // Error en descarga
            }
        }
    }
})
```

#### 4. Reproducir Video Descargado
```kotlin
fun playDownloadedVideo(videoId: String) {
    val downloadState = downloadTracker.getDownloadState(videoId)
    if (downloadState?.isDownloaded == true) {
        // Usar la URL local del cache
        val localUri = downloadCache.getContentUri(videoId)
        player.setMediaItem(MediaItem.fromUri(localUri))
        player.prepare()
    }
}
```

### Consideraciones Importantes

1. **Storage**: 
   - Permisos necesarios (`WRITE_EXTERNAL_STORAGE`)
   - Los videos ocupan mucho espacio
   - Implementar limpieza de descargas viejas

2. **DRM y Descargas**:
   - Si el video tiene DRM, las licencias también deben descargarse
   - Las licencias pueden expirar
   - Puede haber restricciones para reproducción offline

3. **Calidad**:
   - Elegir calidad antes de descargar
   - Permitir al usuario elegir (SD/HD/4K)
   - Considerar tamaño de descarga

4. **Background**:
   - Usar DownloadService para descargas en background
   - Notificaciones de progreso
   - Mantener descargas activas si el usuario cierra la app

5. **Red**:
   - Solo descargar en WiFi (para ahorrar datos)
   - Pausar si se pierde conexión
   - Reanudar cuando vuelva la conexión

6. **Estados de Descarga**:
   - `QUEUED`: En cola
   - `DOWNLOADING`: Descargando
   - `STOPPED`: Detenido
   - `FAILED`: Falló
   - `COMPLETED`: Completado

### WorkManager vs DownloadService

#### ¿Se puede usar WorkManager?

**Sí, técnicamente es posible**, pero **no es recomendado** para descargas de video. Aquí las diferencias:

| Aspecto | DownloadService (Media3) | WorkManager |
|---------|--------------------------|-------------|
| **Diseñado para** | Contenido multimedia | Tareas genéricas en background |
| **Integración ExoPlayer** | ✅ Nativa | ❌ No |
| **Manejo HLS/DASH** | ✅ Automático | ❌ Manual (complejo) |
| **Streaming adaptativo** | ✅ Optimizado | ❌ No optimizado |
| **Progreso en tiempo real** | ✅ Fácil | ⚠️ Más complejo |
| **Cache integrado** | ✅ Sí | ❌ No |
| **Restricciones de red/batería** | ⚠️ Básico | ✅ Avanzado |

#### ¿Cuándo usar cada uno?

**Usa DownloadService (Media3) si:**
- Descargas videos para reproducir con ExoPlayer ✅
- Trabajas con HLS/DASH ✅
- Necesitas integración directa con el reproductor ✅
- Quieres manejo automático de segmentos ✅

**Usa WorkManager si:**
- Descargas archivos simples (PDFs, imágenes) ✅
- No necesitas integración con ExoPlayer ✅
- Descargas muy simples (un solo archivo MP4) ✅
- Ya usas WorkManager para otras tareas ✅

#### Ejemplo con WorkManager

Si decidieras usar WorkManager para descargas simples:

```kotlin
class VideoDownloadWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val videoUrl = inputData.getString(KEY_VIDEO_URL) ?: return Result.failure()
        
        return try {
            // Descargar usando HttpURLConnection
            val url = URL(videoUrl)
            val connection = url.openConnection() as HttpURLConnection
            connection.connect()
            
            val file = File(applicationContext.filesDir, "video.mp4")
            connection.inputStream.use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
```

**Limitaciones:**
- ❌ No maneja HLS/DASH automáticamente
- ❌ No tiene integración con ExoPlayer
- ❌ Progreso más complicado
- ❌ No maneja cache de ExoPlayer

#### Combinación Híbrida

Puedes usar **ambos** para diferentes propósitos:
- **WorkManager**: Para tareas relacionadas (limpieza, sincronización)
- **DownloadService**: Para descargas de video

```kotlin
// WorkManager para limpiar descargas viejas
class CleanupDownloadsWorker : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        // Limpiar videos descargados hace más de 30 días
        return Result.success()
    }
}

// DownloadService para descargar videos (Media3)
// (mejor opción para videos)
```

### Ventajas y Desventajas

#### Ventajas
- ✅ Mejor experiencia offline
- ✅ Ahorro de datos (pre-descargar en WiFi)
- ✅ Reproducción más fluida (sin buffering)
- ✅ Mejor control del contenido

#### Desventajas
- ❌ Uso significativo de almacenamiento
- ❌ Mayor complejidad (gestión de estados, errores, storage)
- ❌ Posibles restricciones legales/licencias
- ❌ Sincronización entre dispositivos

---

## Offline en Apps de Streaming - Casos de Uso Completos

### Más Allá de la Descarga de Videos

En empresas de streaming de video, el soporte offline va mucho más allá de simplemente descargar videos. Aquí están todos los casos que típicamente se necesitan manejar:

### 1. Descarga de Videos (Ya Cubierto)

Como vimos anteriormente con DownloadService/DownloadManager.

### 2. Sincronización de Metadata

**Problema**: Los videos descargados necesitan metadata (título, descripción, duración, thumbnails, etc.)

**Solución**:
```kotlin
// Descargar metadata junto con el video
data class OfflineVideoMetadata(
    val id: String,
    val title: String,
    val description: String,
    val duration: Long,
    val thumbnailUrl: String,
    val downloadDate: Long,
    val expiryDate: Long? // Si el contenido expira
)

// Guardar en base de datos local (Room)
@Entity
data class OfflineVideo(
    @PrimaryKey val id: String,
    val title: String,
    val thumbnailPath: String, // Path local del thumbnail
    val videoPath: String,
    val downloadedAt: Long,
    val expiresAt: Long?
)
```

### 3. Listas de Reproducción Offline

**Problema**: El usuario quiere descargar listas completas de reproducción para verlas offline.

**Solución**:
- Descargar todos los videos de una lista
- Mantener el orden de la lista
- Gestionar qué videos están disponibles offline
- Sincronizar cuando vuelva la conexión

```kotlin
// Gestión de listas offline
fun downloadPlaylist(playlistId: String, videos: List<VideoItem>) {
    videos.forEach { video ->
        downloadManager.enqueue(
            DownloadRequest.Builder(video.id, video.media.url)
                .setCustomCacheKey("playlist_${playlistId}_${video.id}")
                .build()
        )
    }
}
```

### 4. Cache Inteligente y Prefetching

**Problema**: Predecir qué contenido el usuario querrá ver y precargarlo.

**Tipos de Prefetch**:
- **Prefetch automático**: Basado en algoritmos (videos relacionados, siguientes en lista)
- **Prefetch manual**: Usuario marca para descargar después
- **Cache adaptativo**: ExoPlayer cache automático mientras reproduce

```kotlin
// Prefetch del siguiente video en la lista
fun prefetchNextVideo(currentIndex: Int, playlist: List<VideoItem>) {
    if (currentIndex < playlist.size - 1) {
        val nextVideo = playlist[currentIndex + 1]
        // Prefetch solo metadata y thumbnail primero
        // Descargar video completo si hay buen WiFi
    }
}
```

### 5. Modo Offline de la App

**Problema**: La app debe funcionar completamente sin conexión.

**Consideraciones**:
- UI diferente cuando no hay conexión
- Mostrar solo contenido disponible offline
- Deshabilitar funciones que requieren internet
- Mensajes claros al usuario

```kotlin
// Detectar modo offline
fun isOfflineMode(): Boolean {
    val networkInfo = networkMonitor.getCurrentNetworkInfo()
    return !networkInfo.isConnected
}

// Filtrar contenido disponible
fun getAvailableOfflineVideos(): List<OfflineVideo> {
    return offlineVideoDao.getAll()
        .filter { it.expiresAt == null || it.expiresAt > System.currentTimeMillis() }
}
```

### 6. Sincronización entre Dispositivos

**Problema**: Usuario quiere ver progreso/descargas sincronizadas en múltiples dispositivos.

**Solución**:
- Sincronizar estado de reproducción (última posición vista)
- Sincronizar listas de favoritos/descargas
- Sincronizar preferencias de usuario
- Usar backend/API para sincronizar

```kotlin
// Sincronizar progreso cuando vuelve conexión
fun syncWatchProgress() {
    val offlineProgress = localDatabase.getWatchProgress()
    if (isOnline()) {
        apiService.syncProgress(offlineProgress)
    }
}
```

### 7. Gestión de Almacenamiento

**Problema**: Los videos ocupan mucho espacio, necesitas gestionarlo inteligentemente.

**Estrategias**:
- **Límites de almacenamiento**: Máximo X GB de descargas
- **Limpieza automática**: Eliminar videos no vistos en X días
- **Compresión**: Reducir calidad para ahorrar espacio
- **Selección de calidad**: Permitir elegir antes de descargar

```kotlin
// Limpiar descargas viejas automáticamente
fun cleanupOldDownloads() {
    val thirtyDaysAgo = System.currentTimeMillis() - (30 * 24 * 60 * 60 * 1000L)
    val oldDownloads = offlineVideoDao.getDownloadsBefore(thirtyDaysAgo)
    
    oldDownloads.forEach { video ->
        // Eliminar archivo
        File(video.videoPath).delete()
        // Eliminar de base de datos
        offlineVideoDao.delete(video)
        // Limpiar cache de ExoPlayer
        downloadCache.removeResource(video.id)
    }
}
```

### 8. DRM y Licencias Offline

**Problema**: Videos con DRM necesitan licencias que pueden expirar.

**Consideraciones**:
- Descargar licencias junto con el video
- Gestionar renovación de licencias
- Verificar expiración de licencias
- Manejar casos donde la licencia expiró

```kotlin
// Verificar si la licencia sigue válida
fun isLicenseValid(videoId: String): Boolean {
    val license = drmLicenseDao.get(videoId)
    return license?.expiresAt?.let { it > System.currentTimeMillis() } ?: false
}

// Renovar licencia cuando vuelve conexión
fun renewExpiredLicenses() {
    val expiredLicenses = drmLicenseDao.getExpired()
    expiredLicenses.forEach { license ->
        drmSessionManager.acquireLicense(license.videoId)
    }
}
```

### 9. Sincronización de Progreso de Reproducción

**Problema**: Guardar dónde se quedó el usuario viendo un video (incluso offline).

**Solución**:
- Guardar posición de reproducción localmente
- Sincronizar con backend cuando vuelva conexión
- Restaurar posición cuando se abre el video

```kotlin
// Guardar progreso
fun savePlaybackPosition(videoId: String, position: Long) {
    playbackProgressDao.insert(
        PlaybackProgress(videoId, position, System.currentTimeMillis())
    )
}

// Restaurar progreso
fun getPlaybackPosition(videoId: String): Long {
    return playbackProgressDao.get(videoId)?.position ?: 0L
}

player.seekTo(getPlaybackPosition(currentVideoId))
```

### 10. Gestión de Expiración de Contenido

**Problema**: Algunos contenidos tienen fecha de expiración (licencias, contenido promocional, etc.)

**Solución**:
- Guardar fecha de expiración con cada descarga
- Validar antes de reproducir
- Limpiar contenido expirado automáticamente
- Notificar al usuario antes de expirar

```kotlin
// Verificar si el contenido expiró
fun isContentExpired(videoId: String): Boolean {
    val video = offlineVideoDao.get(videoId)
    return video?.expiresAt?.let { it < System.currentTimeMillis() } ?: false
}

// Limpiar contenido expirado
fun cleanupExpiredContent() {
    val expired = offlineVideoDao.getExpired()
    expired.forEach { video ->
        deleteOfflineVideo(video.id)
    }
}
```

### 11. Descarga Selectiva (Audio/Video/Segmentos)

**Problema**: Algunos usuarios solo quieren audio, o solo ciertas partes del video.

**Solución**:
- Permitir descargar solo audio (para podcasts/música)
- Descargar solo cierta calidad
- Descargar solo segmentos específicos (para trailers/preview)

```kotlin
// Descargar solo audio
fun downloadAudioOnly(videoId: String) {
    val downloadRequest = DownloadRequest.Builder(videoId, videoUrl)
        .addStream(AdaptationSet(AUDIO))
        .setMimeType(MimeTypes.AUDIO_MP4)
        .build()
    downloadManager.enqueue(downloadRequest)
}
```

### 12. Gestión de Calidad Offline

**Problema**: Elegir calidad antes de descargar y permitir cambiar después.

**Solución**:
- Mostrar opciones de calidad antes de descargar
- Calcular tamaño estimado
- Permitir re-descargar en diferente calidad
- Convertir/transcodificar si es necesario

```kotlin
data class QualityOption(
    val quality: String, // "SD", "HD", "4K"
    val resolution: String, // "480p", "720p", "1080p"
    val estimatedSize: Long, // En bytes
    val downloadTime: Long // Estimado en minutos
)

fun showQualityOptions(video: VideoItem) {
    val options = listOf(
        QualityOption("SD", "480p", estimateSize(480), estimateTime(480)),
        QualityOption("HD", "720p", estimateSize(720), estimateTime(720)),
        QualityOption("Full HD", "1080p", estimateSize(1080), estimateTime(1080))
    )
    // Mostrar al usuario para elegir
}
```

### 13. Sincronización de Favoritos/Listas

**Problema**: Listas de favoritos, "Ver después", etc. deben sincronizarse.

**Solución**:
- Guardar localmente cuando offline
- Sincronizar cuando vuelve conexión
- Manejar conflictos (mismo item modificado en dos dispositivos)

```kotlin
// Guardar favorito offline
fun addToFavoritesOffline(videoId: String) {
    favoriteDao.insert(Favorite(videoId, System.currentTimeMillis(), synced = false))
}

// Sincronizar cuando vuelve conexión
fun syncFavorites() {
    val unsyncedFavorites = favoriteDao.getUnsynced()
    if (isOnline()) {
        unsyncedFavorites.forEach { favorite ->
            apiService.addToFavorites(favorite.videoId)
            favoriteDao.markAsSynced(favorite.videoId)
        }
    }
}
```

### 14. Notificaciones y Alertas Offline

**Problema**: Informar al usuario sobre estado de descargas, expiraciones, etc.

**Tipos de notificaciones**:
- Progreso de descarga
- Descarga completada
- Contenido por expirar (24h antes)
- Contenido expirado
- Error en descarga

```kotlin
fun showDownloadCompleteNotification(videoTitle: String) {
    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setContentTitle("Descarga completada")
        .setContentText("$videoTitle está listo para ver offline")
        .setSmallIcon(R.drawable.ic_download_complete)
        .build()
    
    notificationManager.notify(notificationId, notification)
}
```

### 15. Gestión de Espacio y Límites

**Problema**: Controlar cuánto espacio usa la app.

**Funcionalidades**:
- Mostrar espacio usado/disponible
- Permitir configurar límite máximo
- Sugerir limpieza cuando está lleno
- Optimización automática (reducir calidad de descargas viejas)

```kotlin
fun getStorageInfo(): StorageInfo {
    val totalSpace = File(context.filesDir).totalSpace
    val usedSpace = offlineVideoDao.getTotalSize()
    val availableSpace = totalSpace - usedSpace
    
    return StorageInfo(
        totalSpace = totalSpace,
        usedSpace = usedSpace,
        availableSpace = availableSpace,
        percentageUsed = (usedSpace.toFloat() / totalSpace * 100).toInt()
    )
}
```

### 16. Modo "Ahorro de Datos" Offline

**Problema**: Prevenir descargas cuando no hay WiFi, incluso si está disponible offline.

**Solución**:
- Verificar tipo de conexión antes de descargar
- Mostrar advertencia si intenta descargar en datos móviles
- Permitir configuración "Solo WiFi para descargas"

```kotlin
fun canDownload(video: VideoItem): Boolean {
    val networkInfo = networkMonitor.getCurrentNetworkInfo()
    
    if (networkInfo.isMetered && !allowMobileDownloads) {
        showWarning("Las descargas solo están permitidas en WiFi")
        return false
    }
    
    return true
}
```

### Arquitectura Típica para Offline Completo

```
┌─────────────────────────────────────┐
│         UI Layer (Compose)          │
└─────────────────────────────────────┘
                ↓
┌─────────────────────────────────────┐
│      ViewModel / Use Cases          │
│  - OfflineVideoViewModel            │
│  - SyncManager                      │
│  - StorageManager                   │
└─────────────────────────────────────┘
                ↓
┌─────────────────────────────────────┐
│      Repository Layer               │
│  - OfflineVideoRepository           │
│  - PlaybackProgressRepository       │
│  - FavoriteRepository               │
└─────────────────────────────────────┘
                ↓
┌─────────────────────────────────────┐
│      Data Sources                   │
│  - Room Database (local)            │
│  - DownloadService (Media3)         │
│  - SharedPreferences (settings)     │
│  - API Service (sync)               │
└─────────────────────────────────────┘
```

### Resumen de Casos Offline Completos

1. ✅ **Descarga de videos** (DownloadService)
2. ✅ **Metadata sincronizada** (Base de datos local)
3. ✅ **Listas de reproducción offline**
4. ✅ **Cache inteligente y prefetch**
5. ✅ **Modo offline completo de la app**
6. ✅ **Sincronización entre dispositivos**
7. ✅ **Gestión de almacenamiento**
8. ✅ **DRM y licencias offline**
9. ✅ **Progreso de reproducción**
10. ✅ **Expiración de contenido**
11. ✅ **Descarga selectiva** (audio/video)
12. ✅ **Gestión de calidad**
13. ✅ **Favoritos/listas sincronizadas**
14. ✅ **Notificaciones y alertas**
15. ✅ **Límites de espacio**
16. ✅ **Modo ahorro de datos**

### Preguntas Típicas en Entrevistas

**"¿Cómo implementarías soporte offline completo?"**

Respuesta esperada:
- Descarga de contenido (DownloadService)
- Base de datos local para metadata
- Sincronización cuando vuelve conexión
- Gestión de almacenamiento y expiración
- Manejo de DRM si aplica
- UI adaptada para modo offline

**"¿Cómo manejarías sincronización entre dispositivos?"**

Respuesta esperada:
- Guardar estado localmente cuando offline
- Usar API/backend para sincronizar
- Manejar conflictos (última actualización gana, o merge)
- Sincronizar progreso, favoritos, listas

**"¿Qué harías si el usuario se queda sin espacio?"**

Respuesta esperada:
- Verificar espacio antes de descargar
- Mostrar advertencia y sugerir limpieza
- Implementar limpieza automática (contenido viejo/no visto)
- Permitir elegir calidad más baja

---

## HLS/DASH (Protocolos de Streaming Adaptativo)

### ¿Qué es el Streaming Adaptativo?

Es una técnica donde el contenido se divide en segmentos pequeños y el cliente selecciona automáticamente la calidad adecuada según el ancho de banda disponible. Si la conexión mejora, sube la calidad; si empeora, baja la calidad.

### HLS (HTTP Live Streaming)

**Desarrollado por:** Apple

#### Características
- Basado en HTTP
- Usa archivos **M3U8** (playlist)
- Segmentos en formato MPEG-TS o fMP4
- Soporte nativo en iOS/macOS
- Ampliamente soportado en Android y web

#### Cómo Funciona

```
video.m3u8 (playlist master)
├── playlist-1080p.m3u8 (calidad 1080p)
│   ├── segment-001.ts
│   ├── segment-002.ts
│   └── segment-003.ts
├── playlist-720p.m3u8 (calidad 720p)
│   ├── segment-001.ts
│   └── segment-002.ts
└── playlist-480p.m3u8 (calidad 480p)
    ├── segment-001.ts
    └── segment-002.ts
```

#### Estructura M3U8
```m3u8
#EXTM3U
#EXT-X-STREAM-INF:BANDWIDTH=5000000,RESOLUTION=1920x1080
playlist-1080p.m3u8
#EXT-X-STREAM-INF:BANDWIDTH=2500000,RESOLUTION=1280x720
playlist-720p.m3u8
#EXT-X-STREAM-INF:BANDWIDTH=1000000,RESOLUTION=854x480
playlist-480p.m3u8
```

### DASH (Dynamic Adaptive Streaming over HTTP)

**Desarrollado por:** MPEG (estándar internacional)

#### Características
- Basado en HTTP
- Usa archivos **MPD** (Media Presentation Description - XML)
- Segmentos en formato ISO Base Media (fMP4, WebM, etc.)
- Más flexible y configurable
- Estándar abierto internacional

#### Cómo Funciona

```
manifest.mpd (Media Presentation Description)
├── AdaptationSet (video)
│   ├── Representation (1080p)
│   │   ├── segment-001.m4s
│   │   └── segment-002.m4s
│   ├── Representation (720p)
│   │   ├── segment-001.m4s
│   │   └── segment-002.m4s
│   └── Representation (480p)
│       ├── segment-001.m4s
│       └── segment-002.m4s
└── AdaptationSet (audio)
    └── Representation
        └── segment-001.m4s
```

#### Estructura MPD
```xml
<MPD>
  <Period>
    <AdaptationSet>
      <Representation id="1080p" bandwidth="5000000" width="1920" height="1080">
        <BaseURL>video-1080p/</BaseURL>
        <SegmentTemplate media="segment-$Number$.m4s"/>
      </Representation>
      <Representation id="720p" bandwidth="2500000" width="1280" height="720">
        <BaseURL>video-720p/</BaseURL>
        <SegmentTemplate media="segment-$Number$.m4s"/>
      </Representation>
    </AdaptationSet>
  </Period>
</MPD>
```

### Diferencias Principales

| Aspecto | HLS | DASH |
|---------|-----|------|
| **Desarrollador** | Apple | MPEG (estándar abierto) |
| **Formato playlist** | M3U8 (texto) | MPD (XML) |
| **Formato segmentos** | TS o fMP4 | fMP4, WebM, etc. |
| **Soporte nativo iOS** | ✅ Sí | ❌ No (requiere librería) |
| **Soporte nativo Android** | ⚠️ Parcial | ✅ Sí (MediaPlayer/ExoPlayer) |
| **Audio/Video separados** | ⚠️ Limitado | ✅ Sí (mejor) |
| **Subtítulos integrados** | ✅ Sí | ✅ Sí (más flexible) |
| **DRM** | Widevine, FairPlay | Widevine, PlayReady |
| **Tamaño segmentos** | Típicamente 6-10s | Variable |

### Ventajas de Cada Uno

#### HLS
- ✅ Amplio soporte (iOS, Android, web)
- ✅ Simple de implementar
- ✅ Funciona muy bien con CDN
- ✅ Estándar de facto para muchos servicios

#### DASH
- ✅ Más flexible (múltiples codecs, separación audio/video)
- ✅ Estándar abierto internacional
- ✅ Mejor para casos complejos
- ✅ Separación de audio/video reduce ancho de banda

### ¿Cuándo Usar Cada Uno?

#### Usa HLS si:
- Priorizas iOS/macOS
- Quieres simplicidad
- Necesitas compatibilidad amplia
- El contenido es principalmente video

#### Usa DASH si:
- Priorizas Android/web
- Necesitas máxima flexibilidad
- Quieres separar audio/video
- Requieres múltiples codecs
- Necesitas cumplir estándares internacionales

### En ExoPlayer

ExoPlayer soporta ambos protocolos automáticamente:

```kotlin
// HLS
val hlsUrl = "https://example.com/playlist.m3u8"
player.setMediaItem(MediaItem.fromUri(hlsUrl))

// DASH (igual sintaxis, ExoPlayer detecta automáticamente)
val dashUrl = "https://example.com/manifest.mpd"
player.setMediaItem(MediaItem.fromUri(dashUrl))
```

### Detección Automática

ExoPlayer detecta automáticamente el tipo según:
- La extensión del archivo (`.m3u8` = HLS, `.mpd` = DASH)
- El MIME type (`application/x-mpegurl` = HLS, `application/dash+xml` = DASH)
- El contenido del archivo

### Conceptos Importantes

#### Segmentación
Ambos protocolos dividen el video en segmentos pequeños (típicamente 2-10 segundos):
- Permite adaptación rápida
- Reduce latencia
- Facilita el cache

#### Bandwidth Switching
El cliente mide el ancho de banda disponible y selecciona automáticamente la calidad adecuada.

#### Multiple Bitrates
El servidor proporciona varias versiones del mismo contenido a diferentes calidades.

### Ejemplo Práctico

```kotlin
// Ambos se usan igual en ExoPlayer
val mediaItem = MediaItem.fromUri(videoUrl)

// ExoPlayer detecta automáticamente si es HLS o DASH
player.setMediaItem(mediaItem)
player.prepare()

// La adaptación de calidad es automática
// Si la conexión mejora, sube la calidad
// Si empeora, baja la calidad
```

### Identificación en el Proyecto

En el feed de Sardius, los videos usan HLS:

```json
"media": {
  "mimeType": "application/x-mpegurl",  // <- Esto es HLS
  "url": "https://...playlist.m3u8"
}
```

---

## Resumen para Entrevistas

### DRM
- Sistema de protección de contenido digital
- Widevine es el más común en Android
- Requiere servidor de licencias
- Media3/ExoPlayer soporta DRM a través de `DrmSessionManager`

### DownloadManager
- Permite descargar videos para reproducción offline
- Media3 proporciona `DownloadService` y `DownloadManager`
- Requiere gestión de storage, estados y errores
- Considerar calidad, WiFi y manejo de errores

### HLS/DASH
- Protocolos de streaming adaptativo sobre HTTP
- HLS: Apple, M3U8, amplio soporte
- DASH: Estándar abierto, MPD, más flexible
- ExoPlayer soporta ambos automáticamente
- Ambos dividen contenido en segmentos para adaptación automática de calidad

