# Pantalla de TV y salas privadas

El proyecto de Firebase `fabringo-55657` usa Authentication anónimo, la instancia predeterminada de Realtime Database y [Firebase Hosting](https://fabringo-55657.web.app). El visor público puede generar una invitación. La raíz, las listas de salas y todas las rutas no autorizadas permanecen cerradas. La app móvil solo inicializa Firebase al intentar vincular una pantalla.

## Protocolo de pantalla v1

1. Al abrir el visor, el navegador obtiene o reutiliza una identidad anónima. La descarga de música y los permisos de audio son independientes del QR. Crea `tv1/{code}` con su UID en `display` y la marca de tiempo del servidor en `created`. El nuevo código de ocho caracteres (dos grupos de cuatro) usa un alfabeto de 32 símbolos y aleatoriedad del navegador. Las reglas también admiten las salas anteriores de 16 caracteres. El QR contiene `FABRINGO-TV:` seguido del código.
2. Durante cinco minutos, otro UID autenticado puede escribir exclusivamente su propio UID una sola vez en `host`, sin poder leer previamente la sala. La TV y el anfitrión son los únicos lectores del nodo exacto. No se permite buscar por prefijo ni listar `tv1`. Trata el QR como una invitación privada. Quien lo vea antes de completar la vinculación puede ocupar el puesto de anfitrión. Mientras nadie lo reclame, el visor elimina el código cada cinco minutos y genera otro automáticamente. Al desvincular también genera uno nuevo.
3. Solo el anfitrión escribe `state`. Cada actualización incluye una revisión consecutiva desde 1, hora del servidor, historial de números en pares de dos dígitos, patrón, filtro, preferencias de sonido y evento. Los datos de cartillas, sus QR y el vídeo de la cámara no se transfieren. El móvil decide las bolas y los resultados. El visor recibe la clasificación del resultado, sin reconstruir la cartilla.
4. El visor solo puede confirmar en `ack` la revisión actual. Para una locución espera a que termine el audio. Si el navegador bloquea el sonido, muestra **Activar sonido** y confirma la presentación visual sin bloquear al anfitrión. El evento `check` activa la ilustración de escaneo en cuanto llega. Abrir o cancelar el escáner conserva el canto. Un resultado válido lo corta para reproducir la locución de la cartilla de inmediato. Los resultados usan dibujos locales sin datos de la cartilla. El anfitrión espera la confirmación antes de permitir otro canto y vuelve al audio local si se pierde la sesión. El estado inicial usa `sync` para recuperar el tablero sin repetir la última locución.
5. Al terminar una partida vinculada, Android envía `waiting` sin bolas, conserva la sala y vuelve a configurar Anfitrión. La próxima partida envía `sync` con el patrón nuevo, sin reiniciar la revisión. Salir de Anfitrión desconecta la TV. La conexión se puede cancelar desde cualquiera de los dos dispositivos. Ambos registran `onDisconnect` para eliminar la sala. Una desconexión puede tardar en detectarse. El visor cierra la sala tras 30 minutos sin actividad. Las reglas comprueban la creación, el último evento del anfitrión y la última marca de actividad del visor (`activeAt`). Solo el visor vinculado puede escribir esa marca con la hora del servidor. La vinculación, la activación manual del sonido y el final de los anuncios o efectos registran actividad. La música de fondo no renueva el plazo. Una sala vencida no admite más actualizaciones. Android no aplica un temporizador de inactividad. Si se pierde la conexión, retoma el audio local y en primer plano repite desde el inicio el anuncio pendiente. La expiración sola no borra registros huérfanos ni cuentas de Authentication. Para volver a conectar se usa un código nuevo.

El prototipo anterior `rooms.rules.json` presupone un servicio de altas de confianza y queda solo como prueba aislada. No se despliega. El enlace de TV v1 usa operaciones condicionadas por las reglas de Firebase, sin Cloud Functions. No hay límite de creación de invitaciones por usuario ni App Check implementado. Antes de una distribución masiva, revisar protección contra abuso, cuotas, limpieza de registros huérfanos y la política pública de privacidad.

## Receptor de Google Cast

El receptor personalizado de Fabringo está publicado en Google Cast con el ID `36755870` y la URL [https://fabringo-55657.web.app/cast/](https://fabringo-55657.web.app/cast/). Ambas variantes de Android usan el mismo ID en `FabringoCast.kt`. Para un navegador se abre [la página principal](https://fabringo-55657.web.app/) y se vincula por QR o código. En Cast el móvil y el receptor deben estar en la misma red local y el enlace es automático.

La compilación web genera también `dist/cast/index.html` con el SDK CAF v3 servido por Google. El receptor usa el canal `urn:x-cast:com.cajami.fabringo.pair` para responder al primer emisor que solicita el enlace. La respuesta contiene la invitación temporal y se dirige únicamente a ese emisor. Android la reclama mediante el mismo flujo de Firebase del visor manual. El QR y los botones del navegador permanecen ocultos en Cast.

Durante el arranque Android puede repetir la solicitud de enlace. El receptor reenvía la misma invitación al mismo emisor hasta que se reclama. La compilación crea un MP4 H.264 Baseline de 480 × 448, 20 fps y 1,35 segundos con el audio del ánfora en AAC-LC. El video y el visor web comparten las trayectorias de las bolas. El receptor silencia el video cuando el anfitrión apaga el efecto. El receptor precarga la próxima mezcla al terminar el canto y muestra una imagen fija del ánfora antes y después del video. Al arrancar, la imagen fija cubre el video hasta que el receptor informa del primer fotograma y pasa al siguiente ciclo de dibujo. La cobertura dura como máximo 200 ms desde el inicio de reproducción si el receptor carece de esa señal o la retrasa. Al comenzar la reproducción envía `mixStarted` con la revisión al móvil por el canal Cast. Android ignora avisos de otros giros, arranca su animación al recibir el aviso y espera la confirmación final antes de sacar la bola. Si el aviso inicial se pierde, el móvil espera como máximo 1,8 segundos para iniciar el giro local. Una pérdida del enlace libera esa espera.

El visor reutiliza las casillas mientras se conserva el patrón y el filtro. La música se descarga cuando se necesita. Cast reutiliza un único elemento de reproducción para la mezcla, los cantos y los resultados. El visor actualiza el número y el tablero o la ilustración del resultado de cartilla y deja pasar un fotograma antes de cambiar la fuente del reproductor a la voz. Si el receptor suspende los fotogramas, la espera se limita a 500 ms. Carga las pistas M4A (AAC-LC, 48 kHz) directamente por HTTPS. El ajuste que silencia la mezcla se restablece al iniciar una voz. Solo crea el contexto Web Audio si la música de fondo está activa. El navegador normal conserva los archivos Ogg y WAV. Los 305 archivos M4A se generan en la compilación y se reutilizan desde la caché local ignorada de `work/cast-aac` cuando las fuentes no cambian.

Para el diagnóstico, la variante de pruebas registra localmente en `adb logcat -s FabringoPlayback` métricas del reproductor enviadas por el canal Cast. Incluyen tiempos de inicio y duración en milisegundos, esperas, errores y fotogramas totales y descartados si están disponibles. No incluyen códigos de sala ni datos de cartillas. Un valor de −1 indica que falta la medición. El código de error 5 indica que el clip no comenzó en cuatro segundos y el 6 que el reproductor rechazó el inicio.

La prueba de navegador simula la interfaz del SDK de Cast con CPU ralentizada, comprueba la entrega a un único emisor, la mezcla y la visibilidad del número y su marca en el tablero antes de cargar cada voz, con y sin música. Comprueba también la ilustración antes de la voz y la reproducción completa para uno, dos, tres o más números pendientes y para el ganador. Para validar el dispositivo real, selecciona un receptor compatible desde Android, comprueba el sonido exclusivo con y sin música, inicia una segunda partida sin vincular de nuevo y desconecta desde el móvil. Verifica que regrese el sonido local.

## Configuración local

- La app Android de pruebas registrada es `com.cajami.fabringo.debug`. Descarga su archivo desde la consola de Firebase y guárdalo en `app/mobile/android/src/debug/google-services.json`. El paquete de producción `com.cajami.fabringo` está registrado por separado. Descarga su configuración en `app/mobile/android/src/release/google-services.json` antes de compilar la entrega firmada. Gradle comprueba que estén presentes los datos de la app y de Realtime Database. Ambos archivos quedan fuera de Git.
- Guarda el objeto de configuración de la aplicación web en `work/firebase-config.local.json` incluyendo `projectId`, `appId`, `apiKey` y `databaseURL`. No uses cuentas de servicio en los clientes. El visor compilado contiene necesariamente los identificadores de cliente de Firebase. No se incluyen en Git. El control de acceso reside en Authentication y las reglas.
- Herramientas de prueba en Windows: Node.js 24, JDK 21, Firebase CLI 14.19.1, FFmpeg 8.1 con libx264 y AAC en PATH, Chrome instalado para la prueba H.264 y Chromium de Playwright 1.52. Desde la raíz usa PowerShell con Java 21 en PATH.

```powershell
npm.cmd ci --prefix firebase --ignore-scripts
npm.cmd ci --prefix app/web --ignore-scripts
firebase.cmd emulators:exec --only database --project demo-fabringo "node --test --test-concurrency=1 firebase/rooms.test.mjs firebase/tv.test.mjs"
npm.cmd --prefix app/web run build:demo
firebase.cmd emulators:exec --only database,auth,hosting --project demo-fabringo "node --test --test-force-exit app/web/tv.test.mjs"
```

Los casos negativos de permisos producen avisos `permission_denied`. Para una prueba real, la variable `TV_SMOKE=live` cambia la prueba del navegador al sitio publicado. Usa una sala nueva y dos identidades de prueba. Ejecuta el archivo desde la raíz.

## Publicación

Genera una compilación de producción antes del despliegue. La compilación de prueba usa la misma carpeta `app/web/dist`. Para un cambio del visor o del receptor, publica solo Hosting. El audio y el logo se copian desde el proyecto Android.

```powershell
npm.cmd --prefix app/web run build
if ($LASTEXITCODE -eq 0) {
    firebase.cmd deploy --only hosting --project fabringo-55657
}
```

Tras desplegar, termina la transmisión y vuelve a iniciarla para cargar la nueva versión del receptor. Si se mantienen el ID, la URL y el protocolo, un cambio visual del receptor se distribuye desde Hosting sin recompilar Android. Si también cambian las reglas de `firebase/database.rules.json`, pruébalas en el emulador antes de desplegarlas con `firebase.cmd deploy --only database --project fabringo-55657`.

[Reglas de Realtime Database](https://firebase.google.com/docs/database/security/core-syntax) · [Pruebas con emuladores](https://firebase.google.com/docs/emulator-suite/connect_rtdb) · [Gestión de conexiones](https://firebase.google.com/docs/database/web/offline-capabilities)
