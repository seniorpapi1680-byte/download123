# YouTube Feed Manager

Aplicación Android nativa en **Kotlin**, **Jetpack Compose** y **Material 3** optimizada para **Samsung Galaxy A15 (Android 14, ARM64-v8a)** en orientación vertical, con interfaz en español y tema oscuro.

## Características implementadas
- **Pantalla principal oscura** con fondo negro, tarjetas gris oscuro, botones grandes, bordes redondeados, barra inferior de navegación, indicador de cantidad de videos guardados, selector de categorías, buscador por nombre y ordenación por fecha.
- **Pestañas `TODOS` y `SOLO SHORTS`**:
  - Reconoce enlaces con formato `youtube.com/shorts/` (y variantes compatibles).
  - Permite clasificación manual cuando el formato no es inequívoco o deseas ajustarlo.
- **Recepción desde Android Sharesheet (`ACTION_SEND`)**:
  - Permite compartir un enlace desde YouTube hacia **YouTube Feed Manager**.
  - Guarda URL, categoría, fecha de incorporación y consulta el endpoint público oficial **oEmbed** de YouTube para título y miniatura cuando están disponibles.
- **Administrador de archivos locales (`Movies/YouTube Feed/`)**:
  - Subcarpetas gestionadas: `Movies/YouTube Feed/Videos/` y `Movies/YouTube Feed/Shorts/`.
  - Importación múltiple mediante **Storage Access Framework** (`OpenMultipleDocuments`) y copia mediante **MediaStore**.
  - Visualización de nombre, tamaño y duración.
  - Reproducción local con **Media3 ExoPlayer**.
  - Eliminación de archivos seleccionados, vaciado por subcarpeta y botón **Borrar todo** con confirmación previa restringido exclusivamente a los archivos administrados por la aplicación.
- **Botón Actualizar**:
  - Actualiza título y miniatura disponibles vía oEmbed para los enlaces guardados.

## Limitaciones y políticas de YouTube
- No existe una API pública para recuperar automáticamente el feed personalizado de YouTube de un usuario sin autenticación privada/restringida.
- No realiza scraping, no extrae flujos de video/audio (`streams`) y no elude restricciones de descarga ni solicita credenciales de YouTube/Google.

## Compilación en Android Studio o CLI
1. Abre la carpeta del proyecto en **Android Studio** (con JDK 17 y Android SDK 34).
2. Espera a que Gradle sincronice las dependencias.
3. Ejecuta `./gradlew assembleDebug` (o **Build > Build Bundle(s) / APK(s) > Build APK(s)**).
4. El APK resultante se genera en:
   `app/build/outputs/apk/debug/YouTubeFeedManager.apk`

## Instalación en Samsung Galaxy A15 (Android 14)
1. Transfiere `YouTubeFeedManager.apk` a tu Galaxy A15 por cable USB o descarga directa.
2. En el teléfono, abre **Ajustes > Seguridad y privacidad > Instalar apps desconocidas**, selecciona tu navegador o **Mis Archivos** y habilita **Permitir desde esta fuente**.
3. Toca `YouTubeFeedManager.apk` en **Mis Archivos** y pulsa **Instalar**.
