# Pantalla de TV y salas privadas

Los [receptores instalables de Android TV y LG](../app/tv/README.md) comparten el visor en `app/tv/web`. El sitio y el receptor Cast conservan sus URL. El [estado de Google Play](../README.md#estado-del-proyecto) se registra por separado para el móvil y Android TV. La interfaz y la marca de los receptores instalados se actualizan al distribuir otro paquete. Hosting sirve las voces y la música. El cambio de CORS de `firebase.json` para audio público está pendiente de despliegue.

Desde Android 0.1.15, Anfitrión muestra `fabringo-55657.web.app` para escribirlo en la barra de direcciones. Si el navegador de la TV lo interpreta como búsqueda, escribe `https://fabringo-55657.web.app`.

Para retirar esa dirección sin redirigir en una futura migración, sirve el nuevo dominio desde otro sitio de Hosting, actualiza el visor en Android y cambia la URL del receptor en Google Cast. Verifica la vinculación y el audio antes de desactivar el sitio anterior. Añadir un dominio al mismo sitio mantendría ambos nombres activos. Las versiones antiguas seguirán mostrando la dirección anterior.

El proyecto de Firebase `fabringo-55657` usa Authentication anónimo, la instancia predeterminada de Realtime Database y [Firebase Hosting](https://fabringo-55657.web.app). El visor público puede generar una invitación. La raíz, las listas de salas y todas las rutas no autorizadas permanecen cerradas. La app móvil solo inicializa Firebase al intentar vincular una pantalla.

## Protocolo de pantalla v1

1. Al abrir el visor, el navegador obtiene o reutiliza una identidad anónima. La descarga de música y los permisos de audio son independientes del QR. Crea `tv1/{code}` con su UID en `display` y la marca de tiempo del servidor en `created`. El nuevo código de ocho caracteres (dos grupos de cuatro) usa un alfabeto de 32 símbolos y aleatoriedad del navegador. Las reglas también admiten las salas anteriores de 16 caracteres. El QR contiene `FABRINGO-TV:` seguido del código.
2. Durante cinco minutos, otro UID autenticado puede escribir exclusivamente su propio UID una sola vez en `host`, sin poder leer previamente la sala. La TV y el anfitrión son los únicos lectores del nodo exacto. No se permite buscar por prefijo ni listar `tv1`. Trata el QR como una invitación privada. Quien lo vea antes de completar la vinculación puede ocupar el puesto de anfitrión. Mientras nadie lo reclame, el visor elimina el código cada cinco minutos y genera otro automáticamente. Al desvincular también genera uno nuevo.
3. Solo el anfitrión escribe `state`. Cada actualización incluye una revisión consecutiva desde 1, hora del servidor, historial de números en pares de dos dígitos, patrón, filtro, preferencias de sonido y evento. El móvil decide las bolas y los resultados. Desde Android 0.1.16, únicamente durante one, two, three, more o winner, el campo opcional card contiene los 25 valores validados en pares de dígitos, equivalentes al contenido del QR. No se transmiten imágenes. El visor calcula las marcas con el historial y el patrón. Al cerrar o repetir el escaneo, el móvil reemplaza state sin card.
4. El visor solo puede confirmar en `ack` la revisión actual. Para una locución espera a que termine el audio. Si el navegador bloquea el sonido, muestra **Activar sonido** y confirma la presentación visual sin bloquear al anfitrión. El evento `check` activa la ilustración de escaneo en cuanto llega. Abrir o cancelar el escáner conserva el canto. Un resultado válido lo corta para reproducir la locución de la cartilla de inmediato. Si falta la cartilla o no es válida, se muestran Fabri y el resultado sin cuadrícula. El anfitrión espera la confirmación antes de permitir otro canto y vuelve al audio local si se pierde la sesión. El estado inicial usa `sync` para recuperar el tablero sin repetir la última locución.
5. Al terminar una partida vinculada, Android envía `waiting` sin bolas, conserva la sala y vuelve a configurar Anfitrión. La próxima partida envía `sync` con el patrón nuevo, sin reiniciar la revisión. Salir de Anfitrión desconecta la TV. La conexión se puede cancelar desde cualquiera de los dos dispositivos. Ambos registran `onDisconnect` para eliminar la sala. Una desconexión puede tardar en detectarse. El visor cierra la sala tras 30 minutos sin actividad. Las reglas comprueban la creación, el último evento del anfitrión y la última marca de actividad del visor (`activeAt`). Solo el visor vinculado puede escribir esa marca con la hora del servidor. La vinculación, la activación manual del sonido y el final de los anuncios o efectos registran actividad. La música de fondo no renueva el plazo. Una sala vencida no admite más actualizaciones. Android no aplica un temporizador de inactividad. Si se pierde la conexión, retoma el audio local y en primer plano repite desde el inicio el anuncio pendiente. La expiración sola no borra registros huérfanos ni cuentas de Authentication. Para volver a conectar se usa un código nuevo.

El prototipo anterior `rooms.rules.json` presupone un servicio de altas de confianza y queda solo como prueba aislada. No se despliega. El enlace de TV v1 usa operaciones condicionadas por las reglas de Firebase, sin Cloud Functions. No hay límite de creación de invitaciones por usuario ni App Check implementado. Antes de una distribución masiva, revisar protección contra abuso, cuotas, limpieza de registros huérfanos y la política pública de privacidad.

## Receptor de Google Cast

El receptor personalizado de Fabringo está publicado en Google Cast con el ID `36755870` y la URL [https://fabringo-55657.web.app/cast/](https://fabringo-55657.web.app/cast/). Ambas variantes de Android usan el mismo ID en `FabringoCast.kt`. Para un navegador se abre [la página principal](https://fabringo-55657.web.app/) y se vincula por QR o código. En Cast el móvil y el receptor deben estar en la misma red local y el enlace es automático.

La compilación web genera también `dist/cast/index.html` con el SDK CAF v3 servido por Google. El receptor usa el canal `urn:x-cast:com.cajami.fabringo.pair` para responder al primer emisor que solicita el enlace. La respuesta contiene la invitación temporal y se dirige únicamente a ese emisor. Android la reclama mediante el mismo flujo de Firebase del visor manual. El QR y los botones del navegador permanecen ocultos en Cast.

Durante el arranque Android puede repetir la solicitud de enlace. El receptor reenvía la misma invitación al mismo emisor hasta que se reclama. La compilación crea un MP4 H.264 Baseline de 480 × 448, 20 fps y 1,35 segundos con el audio del ánfora en AAC-LC. El video y el visor web comparten las trayectorias de las bolas. El receptor silencia el video cuando el anfitrión apaga el efecto. El receptor precarga la próxima mezcla al terminar el canto y muestra una imagen fija del ánfora antes y después del video. Al arrancar, la imagen fija cubre el video hasta que el receptor informa del primer fotograma y pasa al siguiente ciclo de dibujo. La cobertura dura como máximo 200 ms desde el inicio de reproducción si el receptor carece de esa señal o la retrasa. Al comenzar la reproducción envía `mixStarted` con la revisión al móvil por el canal Cast. Android ignora avisos de otros giros, arranca su animación al recibir el aviso y espera la confirmación final antes de sacar la bola. Si el aviso inicial se pierde, el móvil espera como máximo 1,8 segundos para iniciar el giro local. Una pérdida del enlace libera esa espera.

El visor reutiliza las casillas mientras se conserva el patrón y el filtro. La música se descarga cuando se necesita. Cast reutiliza un único elemento de reproducción para la mezcla, los cantos y los resultados. El visor actualiza el número y el tablero o la ilustración del resultado de cartilla y deja pasar un fotograma antes de cambiar la fuente del reproductor a la voz. Si el receptor suspende los fotogramas, la espera se limita a 500 ms. Carga las pistas M4A (AAC-LC, 48 kHz) directamente por HTTPS. El ajuste que silencia la mezcla se restablece al iniciar una voz. Solo crea el contexto Web Audio si la música de fondo está activa. El navegador reproduce los cantos y resultados en Ogg Vorbis y el ánfora en WAV.

### Verificación con Fabri

Desde Android 0.1.17, **Verificar** admite códigos QR y cartillas impresas. Ambos lectores usan el mismo resultado y el mismo campo `card`. En papel, el móvil ignora el centro y lo codifica como `00`. No se envían fotografías. **Escanear otra** conserva el último lector y permite cambiarlo sin salir de la cámara. La vinculación de TV conserva su QR exclusivo.

El visor web y el receptor comparten [la vista del resultado](../app/tv/web/notice.js) y [sus estilos](../app/tv/web/style.css). Las ilustraciones transparentes de Fabri, generadas con IA, se guardan como [pendiente](../app/tv/web/fabri-miss.webp) y [ganadora](../app/tv/web/fabri-win.webp). La cartilla se dibuja aparte y conserva las posiciones originales. El centro libre muestra una estrella y un centro numérico se comprueba como cualquier otro número.

La cuadrícula y la miniatura del tablero usan la misma definición del patrón. Sobre la cartilla verde, el borde dorado señala la figura y el fondo amarillo indica los números pendientes de esa figura. En cartón lleno se omite el borde individual. Si faltan entre uno y cuatro números aparecen sus bolitas. Desde cinco se muestra el total y «¡Seguimos jugando!». Al ganar, la cartilla cambia a dorado, conserva la figura y aparece confeti.

Para comprobar la compatibilidad, escanea una cartilla con el patrón X, cierra la revisión y verifica que vuelva el tablero. Prueba también con un anfitrión anterior a 0.1.16. Debe aparecer la mascota con el resultado sin mostrar una cartilla ficticia. Ambas variantes se comprobaron en Chromecast físico. Las pruebas con emuladores cubren además el acceso a la sala, los eventos permitidos y la reproducción del resultado.

### Volumen de las voces en TV y Chromecast

La compilación genera las 300 locuciones de números y cinco avisos de resultado a partir de los originales de Android. FFmpeg aplica una ganancia de entrada de 6 dB con limitador a 192 kHz y genera las versiones Ogg y AAC a 48 kHz en paralelo. Mide el pico real de cada audio decodificado y reduce la ganancia de salida si supera −1,1 dBTP. Las copias procesadas se reutilizan desde `work/tv-voices`. El audio del ánfora y los archivos del teléfono se conservan.

Durante cada voz la música baja a la mitad del nivel elegido, con un máximo del 12 %. Al terminar recupera gradualmente el ajuste del anfitrión. La victoria conserva el silencio de fondo. Para probar un cambio, inicia una nueva sesión de Cast o recarga la página y compara las cuatro voces con y sin música.

El ajuste se publicó en Hosting después de enviar Android 0.1.16 (17). Los siguientes valores son medias de sonoridad integrada por pista, medidas con FFmpeg antes y después de la conversión. Se incluyeron las dos versiones de cada grabación.

| Grupo | Archivos | Antes | Después | Pico real máximo final |
| --- | ---: | ---: | ---: | ---: |
| Números de las cuatro voces | 600 | −14,75 LUFS | −11,90 LUFS | −1,1 dBTP |
| Avisos de cartilla y victoria | 10 | −16,60 LUFS | −12,38 LUFS | −1,3 dBTP |

Todas las pistas conservaron su duración a centésimas de segundo. El [proceso de conversión](../app/tv/web/cast-media.mjs) usa Vorbis de calidad 7 para web y AAC-LC de 128 kb/s para los números y 192 kb/s para los resultados en Cast. Para repetir una medición desde la raíz tras compilar, cambia la ruta por la pista que quieras comprobar.

```powershell
ffmpeg -hide_banner -nostats -i app/tv/web/dist/cast/calls/jorge/05.m4a -af ebur128=peak=true:framelog=verbose -f null -
```

Las pruebas con TV web y Cast simulado comprobaron que las voces terminan y la música recupera el volumen. Tras publicar se cotejaron el reproductor y una muestra de audios del servidor con los archivos locales.

Con Android 0.1.16 publicado, el autor informó que TV y Chromecast funcionan bien. Observó mejor rendimiento en televisores con Cast integrado que en sus Chromecast HDMI antiguos. No se ha determinado la causa. Para cerrar la prueba de audio en cada equipo, comparar las dos repeticiones del número y las transiciones entre ánfora, canto y resultados con y sin música. En el receptor que mostró un cuadro negro, comprobar también el inicio de varios giros consecutivos.

Para el diagnóstico, la variante de pruebas registra localmente en `adb logcat -s FabringoPlayback` métricas del reproductor enviadas por el canal Cast. Incluyen tiempos de inicio y duración en milisegundos, esperas, errores y fotogramas totales y descartados si están disponibles. No incluyen códigos de sala ni datos de cartillas. Un valor de −1 indica que falta la medición. El código de error 5 indica que el clip no comenzó en cuatro segundos y el 6 que el reproductor rechazó el inicio.

La prueba de navegador simula la interfaz del SDK de Cast con CPU ralentizada, comprueba la entrega a un único emisor, la mezcla y la visibilidad del número y su marca en el tablero antes de cargar cada voz, con y sin música. Comprueba también la ilustración antes de la voz y la reproducción completa para uno, dos, tres o más números pendientes y para el ganador. Para validar el dispositivo real, selecciona un receptor compatible desde Android, comprueba el sonido exclusivo con y sin música, inicia una segunda partida sin vincular de nuevo y desconecta desde el móvil. Verifica que regrese el sonido local.

## Configuración local

- La app Android de pruebas registrada es `com.cajami.fabringo.debug`. Descarga su archivo desde la consola de Firebase y guárdalo en `app/mobile/android/src/debug/google-services.json`. El paquete de producción `com.cajami.fabringo` está registrado por separado. Descarga su configuración en `app/mobile/android/src/release/google-services.json` antes de compilar la entrega firmada. Gradle comprueba que estén presentes los datos de la app y de Realtime Database. Ambos archivos quedan fuera de Git.
- Guarda el objeto de configuración de la aplicación web en `work/firebase-config.local.json` incluyendo `projectId`, `appId`, `apiKey` y `databaseURL`. No uses cuentas de servicio en los clientes. El visor compilado contiene necesariamente los identificadores de cliente de Firebase. No se incluyen en Git. El control de acceso reside en Authentication y las reglas.
- Herramientas de prueba en Windows: Node.js 24, JDK 21, Firebase CLI 14.19.1, FFmpeg 8.1 con libx264 y AAC en PATH, Chrome instalado para la prueba H.264 y Chromium de Playwright 1.52. Desde la raíz usa PowerShell con Java 21 en PATH.

```powershell
npm.cmd ci --prefix firebase --ignore-scripts
npm.cmd ci --prefix app/tv/web --ignore-scripts
firebase.cmd emulators:exec --only database --project demo-fabringo "node --test --test-concurrency=1 firebase/rooms.test.mjs firebase/tv.test.mjs"
npm.cmd --prefix app/tv/web run build:demo
firebase.cmd emulators:exec --only database,auth,hosting --project demo-fabringo "node --test --test-force-exit app/tv/web/tv.test.mjs"
```

Los casos negativos de permisos producen avisos `permission_denied`. Para una prueba real, la variable `TV_SMOKE=live` cambia la prueba del navegador al sitio publicado. Usa una sala nueva y dos identidades de prueba. Ejecuta el archivo desde la raíz.

## Publicación

Hosting sirve el visor, el receptor Cast y sus recursos. Los [PDF de cartillas y su índice](../cartillas/README.md#estado-y-archivos) se descargan desde [GitHub Releases](https://github.com/Cajami/fabringo/releases/tag/cartillas-v1). El catálogo maestro permanece en el repositorio. La compilación web no incluye estos archivos.

Los audios siguen en Firebase Hosting. El visor usa OGG y Cast usa M4A para los cantos. Cada pantalla solicita los números de la voz elegida a medida que salen. La última comprobación de los archivos de audio mostró `Cache-Control: max-age=3600`. Como mejora pendiente, evaluar nombres de archivo versionados y una caché más larga. No se ha cambiado el alojamiento de los audios.

Genera una compilación de producción antes del despliegue. La compilación de prueba usa la misma carpeta `app/tv/web/dist`. Para un cambio del visor o del receptor, publica solo Hosting. El audio se copia del proyecto Android móvil. El logo y el icono de pestaña proceden de [Fabringo TV](../app/tv/brand/). La compilación añade una versión a sus URL según el contenido de cada imagen para renovar la caché del navegador y de Cast.

```powershell
npm.cmd --prefix app/tv/web run build
if ($LASTEXITCODE -eq 0) {
    # Mientras LG esté en pausa, excluir la cabecera de audio pendiente.
    $config = Get-Content firebase.json -Raw | ConvertFrom-Json
    $config.hosting.headers = @($config.hosting.headers | Where-Object { $_.headers.key -notcontains 'Access-Control-Allow-Origin' })
    $tempConfig = "firebase.$([guid]::NewGuid()).json"
    try {
        $config | ConvertTo-Json -Depth 12 | Set-Content $tempConfig -Encoding utf8 -ErrorAction Stop
        firebase.cmd deploy --config $tempConfig --only hosting --project fabringo-55657
    } finally {
        Remove-Item -LiteralPath $tempConfig -ErrorAction SilentlyContinue
    }
}
```

El despliegue del logo de Fabringo TV conservó las cabeceras de producción. El comando anterior mantiene esa configuración durante la [pausa de LG](../app/tv/README.md#lg-webos). Desplegar directamente con el `firebase.json` del repositorio también habilitaría CORS para OGG y WAV.

Tras desplegar, termina la transmisión y vuelve a iniciarla para cargar la nueva versión del receptor. Si se mantienen el ID, la URL y el protocolo, un cambio visual del receptor se distribuye desde Hosting sin recompilar Android. Si también cambian las reglas de `firebase/database.rules.json`, pruébalas en el emulador antes de desplegarlas con `firebase.cmd deploy --only database --project fabringo-55657`.

[Reglas de Realtime Database](https://firebase.google.com/docs/database/security/core-syntax) · [Pruebas con emuladores](https://firebase.google.com/docs/emulator-suite/connect_rtdb) · [Gestión de conexiones](https://firebase.google.com/docs/database/web/offline-capabilities)
