# Thor Player

Reproductor de música para el **AYN Thor** (doble pantalla) que reproduce y descarga desde una nube por **WebDAV**.

- **Pantalla superior:** sin reproducir nada muestra un carrusel con las canciones guardadas en el dispositivo (portada grande con borde azul en la elegida, reloj y batería). Al reproducir muestra portada, título y letra sincronizada (archivos `.lrc`).
- **Pantalla inferior:** playlists (☰), biblioteca, ajustes, descarga, minutos de la canción, repetir 1 / aleatorio, ±10 segundos, anterior, pausa y siguiente.
- **Si solo hay una pantalla:** los controles aparecen debajo.
- **Segundo plano:** la música sigue sonando con la pantalla apagada o con la app cerrada (notificación de reproducción).
- **Botones físicos:** L1 anterior · R1 siguiente · A pausa · X descargar · L2 −10 s · R2 +10 s · Y repetir/aleatorio. En el inicio, la cruceta ◀ ▶ mueve el carrusel y A reproduce.

> Este proyecto se escribió sin poder compilarlo ni probarlo en un dispositivo. Es posible que la primera compilación pida pequeños ajustes.

## Obtener el APK

### Opción A: Android Studio
1. Abre la carpeta `ThorPlayer` con Android Studio (instala el SDK si lo pide).
2. Espera a que termine la sincronización de Gradle.
3. Menú **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. El archivo queda en `app/build/outputs/apk/debug/app-debug.apk`.

### Opción B: GitHub (sin instalar nada)
1. Crea un repositorio en GitHub y sube todo el contenido de esta carpeta.
2. Ve a la pestaña **Actions** y ejecuta **Compilar APK** (también corre solo al subir cambios).
3. Cuando termine, descarga `ThorPlayer-APK` desde la sección **Artifacts**.

### Opción C: terminal
Con Java 17 y el SDK de Android instalados (`ANDROID_HOME` definido):

```
./gradlew assembleDebug
```

Instala el APK en el Thor (permite instalar apps de origen desconocido) o con `adb install app-debug.apk`.

## Conectar tu nube

Abre **Ajustes** (icono de controles, arriba a la derecha en la pantalla inferior) y escribe:

- **URL** de la carpeta de música por WebDAV.
- **Usuario** y **contraseña**.

Ejemplos de URL:

| Servicio | URL |
| --- | --- |
| Nextcloud / ownCloud | `https://tu-servidor/remote.php/dav/files/USUARIO/Musica/` |
| Box | `https://dav.box.com/dav/Musica/` |
| Koofr | `https://app.koofr.net/dav/Koofr/Musica/` |
| Synology / NAS | `https://tu-nas:5006/Musica/` |

Los proveedores cambian estas direcciones con el tiempo; confirma la tuya en la ayuda de tu servicio.

## Uso

- Toca el nombre de la nube (arriba a la izquierda, pantalla inferior) para abrir la **biblioteca**.
- Toca una carpeta para entrar y una canción para reproducirla (se pone en cola el resto de la carpeta).
- **Mantén pulsada** una canción, o usa el botón de descarga, para guardarla en el dispositivo.
- Las descargas se ven en **Descargadas (sin conexión)**, al inicio de la biblioteca.
- Para la letra, pon junto a la canción un archivo con el mismo nombre y extensión `.lrc` (por ejemplo `cancion.mp3` y `cancion.lrc`).
- La portada se toma de la imagen incrustada en el archivo de audio.

## Playlists, Importar y SoundCloud

- **Playlists:** toca ☰ en la pantalla inferior o entra a Ajustes → Administrar playlists. Crea listas, agrega la canción actual y reprodúcelas. Mantén pulsada una playlist para eliminarla, o una canción dentro de ella para quitarla.
- **Agregar canciones:** en la biblioteca, mantén pulsada una canción → Agregar a playlist.
- **Importar:** Ajustes → Importar. Elige canciones (y sus `.lrc`) del almacenamiento interno; se copian a la app y salen en el carrusel y en "En el dispositivo".
- **SoundCloud:** usa la API oficial. Necesitas registrar tu app en SoundCloud y escribir el Client ID y el Client Secret en Ajustes. Pega el enlace de una canción o playlist y pulsa "Reproducir enlace". Las playlists se guardan solas. Descargar solo funciona en canciones que el artista permite descargar.

## Ajustes

- **Apariencia:** 5 colores de acento y 3 fondos (Oscuro, AMOLED, Carbón).
- **Audio:** ecualizador de 5 bandas con presets y refuerzo de volumen.

## Limitaciones conocidas

- El refuerzo de volumen sube la ganancia; no es una normalización real (ReplayGain).
- Abrir los controles en la segunda pantalla usa el lanzamiento por pantalla de Android y no se ha probado en el Thor real. Si no funciona, la app muestra los controles integrados en la pantalla principal.
- La conexión HTTP sin cifrar está permitida para servidores locales; usa HTTPS siempre que puedas.
- El APK generado es de depuración (firmado con la clave de depuración), suficiente para instalarlo directamente.
