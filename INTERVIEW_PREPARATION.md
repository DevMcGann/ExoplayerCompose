# Preparación para Entrevista - Defensa del Challenge

Este documento cubre los puntos clave que debes saber para defender tu challenge técnico de video streaming en una entrevista.

---

## 1. Decisiones Arquitectónicas y Trade-offs

### ¿Por qué AndroidView en lugar de PlayerSurface?

**Respuesta esperada:**

"Usé AndroidView porque en ese momento trabajé con una versión de Media3 que aún no tenía soporte completo de composables nativos (o era inestable). AndroidView es la forma tradicional y estable de integrar vistas nativas de Android en Compose, y ExoPlayer funciona perfectamente con esta aproximación."

**Trade-offs:**
- ✅ **Ventajas**: Estable, bien documentado, control total del player
- ⚠️ **Desventajas**: Más código boilerplate, menos "Compose-native"

**Si preguntan sobre PlayerSurface:**

"Ahora que Media3 tiene soporte nativo de Compose con PlayerSurface, sería mejor usar ese enfoque porque es más integrado con el sistema de recomposición de Compose y reduce la cantidad de código necesario."

### Arquitectura MVVM

**¿Por qué MVVM?**

"Elegí MVVM porque:
- Separa claramente la lógica de negocio (ViewModel) de la UI (Compose)
- Facilita el testing (ViewModel se puede testear sin UI)
- Hace el código más mantenible y escalable
- Sigue las guías oficiales de Android Architecture"

**Alternativas consideradas:**

"Podría haber usado MVI (Model-View-Intent) para un control más estricto del estado, pero MVVM es más simple y suficiente para este caso de uso. También consideré Clean Architecture con casos de uso, pero sería over-engineering para un challenge de esta escala."

### Dagger Hilt

**¿Por qué Hilt y no Koin o inyección manual?**

"Hilt es la solución oficial de Google para Dependency Injection. Proporciona:
- Integración nativa con Android (Application, Activity, ViewModel)
- Generación de código en tiempo de compilación (más eficiente)
- Mejor soporte para testing
- Escalabilidad si el proyecto crece"

**Trade-offs:**
- ✅ Ventajas: Oficial, escalable, bueno para testing
- ⚠️ Desventajas: Curva de aprendizaje, más configuración inicial

---

## 2. Gestión del Ciclo de Vida del Player

### ¿Cómo manejaste el ciclo de vida de ExoPlayer?

**Puntos clave:**

1. **Creación del Player:**
```kotlin
val player = remember {
    ExoPlayer.Builder(context).build()
}
```

2. **Liberación de recursos:**
```kotlin
DisposableEffect(Unit) {
    onDispose {
        player.release() // CRÍTICO para evitar memory leaks
    }
}
```

3. **Pausar/reanudar con el ciclo de vida:**
```kotlin
LifecycleEventObserver { _, event ->
    when (event) {
        Lifecycle.Event.ON_PAUSE -> player.pause()
        Lifecycle.Event.ON_RESUME -> if (shouldPlay) player.play()
        Lifecycle.Event.ON_DESTROY -> player.release()
    }
}
```

**Por qué es importante:**
- ExoPlayer consume recursos significativos (memoria, CPU, batería)
- Si no se libera correctamente, puede causar memory leaks
- El player debe pausarse cuando la app va al background para ahorrar batería

---

## 3. Integración ExoPlayer con Compose (AndroidView)

### ¿Cómo integraste ExoPlayer en Compose?

**Implementación típica:**

```kotlin
AndroidView(
    factory = { context ->
        PlayerView(context).apply {
            player = exoPlayer
            useController = true // O controles personalizados
        }
    },
    update = { playerView ->
        // Actualizar si es necesario cuando cambia el estado
    },
    modifier = modifier
)
```

**Consideraciones:**
- `factory` se llama una vez para crear la vista
- `update` se puede usar para actualizar la vista cuando cambia el estado
- El player debe ser el mismo entre recomposiciones (usar `remember`)

### Estados y Recomposition

**¿Cómo evitaste recrear el player en cada recomposición?**

"Usé `remember` para mantener la instancia del player entre recomposiciones. Solo se recrea cuando el Composable se compone inicialmente, no en cada recomposición."

**¿Cómo actualizaste la URL del video?**

"Usé `LaunchedEffect(videoUrl)` para detectar cambios en la URL y actualizar el MediaItem del player. Esto asegura que solo se actualice cuando realmente cambia la URL, no en cada recomposición."

---

## 4. Manejo de Estados

### Estados del Reproductor

**¿Qué estados manejaste?**

1. **Estados del Player (ExoPlayer):**
   - `STATE_IDLE`: Inicial
   - `STATE_BUFFERING`: Cargando
   - `STATE_READY`: Listo para reproducir
   - `STATE_ENDED`: Terminó

2. **Estados de la UI:**
   - Loading
   - Error
   - Success
   - Empty

**¿Cómo sincronizaste estados entre Player y UI?**

"Usé listeners del Player para actualizar el estado en Compose. Por ejemplo, `onPlaybackStateChanged` actualiza el estado de buffering, y `onIsPlayingChanged` actualiza si está reproduciéndose o pausado."

```kotlin
player.addListener(object : Player.Listener {
    override fun onPlaybackStateChanged(state: Int) {
        // Actualizar estado en Compose
    }
})
```

---

## 5. Performance y Optimización

### ¿Qué optimizaciones implementaste?

**1. Gestión de memoria:**
- Liberación correcta del player
- No mantener referencias innecesarias
- Uso de `remember` para evitar recreaciones

**2. Gestión de red:**
- Detección de tipo de conexión
- Configuración de calidad según conexión
- Manejo de errores de red

**3. UI Performance:**
- LazyColumn para listas grandes
- Coil para carga eficiente de imágenes
- Evitar recomposiciones innecesarias

**4. Player Performance:**
- Configuración de buffer size apropiado
- Selección de tracks según conexión
- Pausar cuando no es visible

### ¿Cómo mediste el rendimiento?

"Usé Android Profiler para monitorear:
- Uso de memoria
- Uso de CPU
- Consumo de batería
- Tráfico de red"

---

## 6. Manejo de Errores

### ¿Qué tipos de errores manejaste?

**1. Errores de Red:**
- Timeout
- Sin conexión
- Conexión lenta

**2. Errores del Player:**
- Error al cargar el video
- Formato no soportado
- Error durante reproducción

**3. Errores del API:**
- Respuesta inválida
- Servidor no disponible
- Datos mal formateados

**¿Cómo los manejaste?**

"Implementé sealed classes para diferentes tipos de errores, lo que permite manejo exhaustivo y type-safe. Cada tipo de error tiene un mensaje apropiado y una acción de recuperación."

---

## 7. Testing

### ¿Qué estrategia de testing usarías?

**1. Unit Tests:**
- ViewModel (lógica de negocio)
- Repository (transformación de datos)
- Utilidades

**2. Integration Tests:**
- Flujo completo de carga de videos
- Cambio de video
- Manejo de errores

**3. UI Tests:**
- Interacción con controles
- Navegación
- Estados visuales

**Ejemplo de test del ViewModel:**

```kotlin
@Test
fun `when loadVideos is called, should update uiState to Success`() = runTest {
    // Given
    val videos = listOf(video1, video2)
    whenever(repository.getVideos(any())).thenReturn(videos)
    
    // When
    viewModel.loadVideos()
    
    // Then
    assertEquals(VideoPlayerUiState.Success(videos), viewModel.uiState.value)
}
```

---

## 8. Escalabilidad y Mantenibilidad

### ¿Cómo harías el código más escalable?

**1. Modularización:**
- Separar features en módulos
- Módulo de data, domain, presentation
- Módulo compartido para utilidades

**2. Clean Architecture:**
- Casos de uso para lógica de negocio
- Repositories con interfaces
- Dependency Inversion

**3. Feature Flags:**
- Permitir habilitar/deshabilitar features
- A/B testing
- Rollouts graduales

### ¿Qué mejoraría si tuvieras más tiempo?

**Respuesta modelo:**

"Si tuviera más tiempo, implementaría:

1. **Testing completo**: Unit tests para ViewModel, integration tests para flujos completos
2. **Offline support**: Descarga de videos con DownloadService
3. **Picture-in-Picture (PiP)**: Para continuar viendo mientras se navega
4. **Autoplay siguiente**: Reproducir automáticamente el siguiente video
5. **Búsqueda/filtrado**: En la lista de videos
6. **Pull-to-refresh**: Para actualizar la lista
7. **Error recovery mejorado**: Reintentos automáticos con backoff exponencial
8. **Analytics**: Tracking de eventos del usuario
9. **Accesibilidad**: Soporte completo para TalkBack
10. **Localización**: Soporte para múltiples idiomas"

---

## 9. Preguntas Técnicas Comunes

### "¿Qué dificultades enfrentaste?"

**Respuestas posibles:**

1. **Integración AndroidView con Compose:**
   "Inicialmente tuve problemas con el ciclo de vida del PlayerView dentro de AndroidView. Lo resolví usando `DisposableEffect` para manejar correctamente la liberación de recursos."

2. **Manejo de estados:**
   "Sincronizar el estado del Player con el estado de Compose fue un desafío. Usé listeners del player y StateFlow para mantenerlos sincronizados."

3. **Manejo de errores:**
   "Diferenciar entre diferentes tipos de errores (red, player, API) fue importante. Implementé sealed classes para un manejo type-safe."

### "¿Cómo manejaste el cambio de orientación?"

"Configuré el player para mantener el estado durante los cambios de configuración usando `android:configChanges="orientation"` o guardando el estado en el ViewModel (que sobrevive a cambios de configuración)."

### "¿Qué pasaría si el usuario tiene conexión lenta?"

"Implementé detección de calidad de conexión y ajuste automático de la calidad del video. También muestro indicadores de buffering y mensajes apropiados cuando la conexión es lenta."

### "¿Cómo evitarías memory leaks?"

"Usé `DisposableEffect` para liberar el player cuando el Composable se descompone. También me aseguré de remover todos los listeners del player. Finalmente, evité mantener referencias a Context/Activity directamente, usando solo cuando es necesario."

---

## 10. Conocimiento Profundo de ExoPlayer

### Conceptos Clave que Debes Saber

**1. MediaItem:**
- Representa un ítem de media a reproducir
- Puede ser una URL, URI, o configuración compleja

**2. TrackSelector:**
- Selecciona qué tracks reproducir (video, audio, subtítulos)
- `DefaultTrackSelector` para selección automática

**3. LoadControl:**
- Controla cuándo el player empieza a reproducir
- Controla el tamaño del buffer

**4. Renderers:**
- Renderizan el contenido (VideoRenderer, AudioRenderer, etc.)
- ExoPlayer los crea automáticamente

**5. DataSource:**
- Fuente de datos (HTTP, file, cache, etc.)
- `DefaultHttpDataSource.Factory` para HTTP

### Configuración Avanzada

**¿Qué configuraciones del player usarías para producción?**

```kotlin
val player = ExoPlayer.Builder(context)
    .setTrackSelector(DefaultTrackSelector(context)) // Selección de tracks
    .setLoadControl(
        DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                DEFAULT_MIN_BUFFER_MS,
                DEFAULT_MAX_BUFFER_MS,
                DEFAULT_BUFFER_FOR_PLAYBACK_MS,
                DEFAULT_BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS
            )
            .build()
    )
    .setBandwidthMeter(DefaultBandwidthMeter.Builder(context).build())
    .build()
```

---

## 11. Diferencias: AndroidView vs PlayerSurface

### AndroidView (Lo que usaste)

**Ventajas:**
- ✅ Estable y bien documentado
- ✅ Control total del PlayerView
- ✅ Funciona con todas las versiones de ExoPlayer

**Desventajas:**
- ⚠️ Más código boilerplate
- ⚠️ Menos integrado con Compose
- ⚠️ Requiere manejo manual del ciclo de vida

### PlayerSurface (Media3 Compose)

**Ventajas:**
- ✅ Integración nativa con Compose
- ✅ Menos código
- ✅ Mejor integración con recomposición
- ✅ State holders oficiales (rememberPresentationState, etc.)

**Desventajas:**
- ⚠️ Requiere Media3 más reciente
- ⚠️ Menos control granular
- ⚠️ Algunas APIs aún inestables

**Si preguntan por qué no usaste PlayerSurface:**

"En ese momento trabajé con AndroidView porque era la solución más estable y documentada. Sin embargo, si tuviera que hacerlo ahora, elegiría PlayerSurface porque ofrece mejor integración con Compose y menos código."

---

## 12. Mejores Prácticas que Seguiste

### Código Limpio

- ✅ Nombres descriptivos
- ✅ Funciones pequeñas y enfocadas
- ✅ Separación de responsabilidades
- ✅ Comentarios donde es necesario (no obvios)

### Android Best Practices

- ✅ Gestión correcta del ciclo de vida
- ✅ Liberación de recursos
- ✅ Manejo de errores robusto
- ✅ Consideraciones de performance
- ✅ Accesibilidad básica

### Arquitectura

- ✅ MVVM bien implementado
- ✅ Dependency Injection (Hilt)
- ✅ Repository pattern
- ✅ Separación de capas (data, domain, UI)

---

## 13. Preguntas sobre Tu Implementación Específica

### Preparación

Antes de la entrevista, repasa tu código y piensa en:

1. **¿Por qué elegiste X sobre Y?**
2. **¿Qué problemas encontraste y cómo los resolviste?**
3. **¿Qué cambiarías si tuvieras más tiempo?**
4. **¿Qué optimizaciones hiciste?**
5. **¿Cómo testeaste el código?**

### Respuestas Genéricas Útiles

**Si no recuerdas un detalle específico:**

"Permíteme revisar el código para darte una respuesta precisa, pero mi aproximación general fue [explicar el concepto]."

**Si no implementaste algo:**

"Eso es una excelente mejora que podría implementar. Mi aproximación sería [explicar cómo lo harías]."

---

## 14. Preguntas sobre el Challenge Específico

### "¿Cómo manejaste la lista de videos?"

"Usé LazyColumn de Compose para renderizar la lista eficientemente. Cada item muestra el thumbnail usando Coil y el título. Implementé un indicador visual para el video seleccionado usando un color diferente."

### "¿Cómo manejaste el cambio de video?"

"Cuando el usuario selecciona un video, actualizo el índice seleccionado en el ViewModel. Esto dispara una actualización del StateFlow que contiene la URL del video actual, y el player detecta el cambio con LaunchedEffect y carga el nuevo MediaItem."

### "¿Cómo manejaste los thumbnails?"

"Los thumbnails se cargan usando Coil, que maneja automáticamente el cache y la optimización de imágenes. Extraje la URL del thumbnail del objeto FileItem donde `isDefault` es true."

---

## 15. Preguntas de Diseño/UX

### "¿Consideraste UX en tu implementación?"

"Sí, implementé:
- Estados de carga (CircularProgressIndicator)
- Manejo de errores con mensajes claros
- Indicador visual del video seleccionado
- Controles de play/pause básicos
- Aspect ratio correcto del reproductor"

### "¿Qué mejorías de UX harías?"

"Agregaría:
- Shimmer loading para la lista
- Pull-to-refresh
- Gestos para cambiar de video (swipe)
- Controles más completos (seek bar, volumen)
- Indicador de progreso del video actual
- Modo landscape optimizado"

---

## Resumen: Puntos Clave para la Entrevista

### Debes Poder Explicar:

1. ✅ **Por qué** elegiste cada tecnología/arquitectura
2. ✅ **Cómo** manejaste el ciclo de vida del player
3. ✅ **Qué** problemas encontraste y cómo los resolviste
4. ✅ **Qué** mejorarías con más tiempo
5. ✅ **Cómo** testeaste (o cómo lo testearías)
6. ✅ **Cuáles** son los trade-offs de tus decisiones

### Demuestra Conocimiento de:

1. ✅ ExoPlayer/Media3 (conceptos clave)
2. ✅ Compose (ciclo de vida, recomposición)
3. ✅ MVVM y arquitectura Android
4. ✅ Dependency Injection (Hilt)
5. ✅ Manejo de estados y errores
6. ✅ Performance y optimización
7. ✅ Best practices de Android

### Sé Honesto Sobre:

- ⚠️ Lo que no implementaste (pero explica cómo lo harías)
- ⚠️ Limitaciones de tu solución
- ⚠️ Qué aprenderías o mejoraría con más experiencia

### Muestra Mentalidad de:

- 🎯 **Mejora continua**: Siempre hay cosas que mejorar
- 🎯 **Trade-offs conscientes**: Saber por qué elegiste X sobre Y
- 🎯 **Best practices**: Seguir guías oficiales cuando es posible
- 🎯 **Testing**: Entender la importancia del testing (aunque no lo hayas implementado completamente)

---

## Preguntas Finales para Hacer al Final

Pregunta inteligente demuestra interés:

1. "¿Qué mejoras específicas verían como más valiosas para este proyecto?"
2. "¿Cómo manejan el soporte offline en producción?"
3. "¿Qué stack tecnológico usan para streaming en el equipo?"
4. "¿Cómo estructuran el testing en proyectos de video?"

