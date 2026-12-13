# Optimización Center — Android nativo

Proyecto Android inicial con Kotlin + WebView y la API oficial de Shizuku.

## Requisitos
- Android Studio reciente
- JDK 17
- Android SDK Platform 35
- Shizuku instalado en el dispositivo

## Abrir y compilar
1. Descarga/clona este repositorio.
2. En Android Studio, abre la carpeta `android/`.
3. Espera la sincronización de Gradle.
4. Ejecuta la variante `debug` en un dispositivo Android.

## Conexión Shizuku
La app comprueba si el servicio está activo, solicita autorización de la app y muestra el estado. No ejecuta comandos de shell ni modifica ajustes del sistema.

## Panel web local
Antes de compilar, copia `center/index.html` a `app/src/main/assets/center/index.html` (crea la carpeta si hace falta). Mantén ambas copias sincronizadas al editar el panel.

## Siguiente fase
Añadir métricas verificables (FPS/frametime, memoria y sensores) mediante APIs compatibles con el dispositivo. No se muestran valores simulados.
