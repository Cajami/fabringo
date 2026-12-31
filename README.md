# Fabringo

Fabringo es una app Android de bingo de 75 bolas con cartillas de 5 × 5. El Jugador marca sus cartillas y el Anfitrión dirige el sorteo desde el móvil. Puede mostrar el tablero y reproducir el audio en otra pantalla mediante Fabringo TV, un navegador o Google Cast.

## Estado del proyecto

Según Play Console, **ambas aplicaciones tienen cambios en revisión**. Las fechas corresponden a la última actualización indicada por la consola. La publicación de estas versiones aún no está confirmada.

| Aplicación | Paquete | Versión en revisión | Última actualización |
| --- | --- | --- | --- |
| [Fabringo móvil](#entrega-0118-para-google-play) | `com.cajami.fabringo` | 0.1.18 (19) | 30 dic 2026 |
| [Fabringo TV](app/tv/README.md#google-play-tv-100-1) | `com.cajami.fabringotv` | 1.0.0 (1) | 31 dic 2026 |

- **Móvil.** La última publicación confirmada es [0.1.16 (17)](https://play.google.com/store/apps/details?id=com.cajami.fabringo). Se cancelaron los envíos 0.1.14 y 0.1.15. La 0.1.18 incorpora la lectura de cartillas de papel, el escaneo continuo y la vista compacta de 0.1.17, que quedó sin enviar.
- **Fabringo TV.** Primera entrega de producción en el canal **Solo en Android TV**, también para Google TV. El anfitrión controla la partida desde el móvil.
- **[LG webOS](app/tv/README.md#lg-webos).** Publicación en pausa hasta disponer de un televisor LG para validar el IPK de pruebas. La compatibilidad del navegador integrado también está por comprobar.
- **Seguimiento.** Comprobar cada paquete por separado en Play Console antes de preparar otra entrega. Registrar la publicación de cada uno cuando se confirme su disponibilidad en producción.
- **Cartillas para imprimir.** Los [cuatro PDF de las 200 cartillas](cartillas/README.md#estado-y-archivos) y el índice están en [GitHub Releases](https://github.com/Cajami/fabringo/releases/tag/cartillas-v1). En el móvil, **Cartillas Bingo** permite elegir dos o cuatro por hoja A4. Falta comprobar una hoja impresa de cada tamaño.
- **Desarrollo local.** La copia de pruebas `com.cajami.fabringo.debug` conserva la instalación de Google Play. Revisa `git status --short` al retomar el proyecto. Los archivos publicados en GitHub Releases y los cambios de código en la rama son independientes.
- **TV y Chromecast.** El [visor web](https://fabringo-55657.web.app/) y el [receptor Cast](https://fabringo-55657.web.app/cast/) ya muestran el logo de Fabringo TV en la bienvenida, el tablero y la espera entre partidas. Fabri muestra la cartilla escaneada con el patrón resaltado. Después del envío a Play se subió el volumen de las voces en Hosting. Para cargar los cambios, recarga la página o reinicia la transmisión. [Guía de TV, audio y Cast](firebase/README.md).
- **Pruebas en equipos reales.** El autor confirmó la vinculación con el móvil y el audio de [Fabringo TV 1.0.0](app/tv/README.md#comprobaciones) en un JVC 2K TV con Android TV 14. En pruebas anteriores, Cast integrado en la TV funcionó mejor que sus Chromecast externos antiguos. Queda por verificar la mezcla con y sin música y si reaparece el cuadro negro al iniciar el giro en el receptor afectado.
- **Privacidad.** La [política pública de Fabringo TV](https://cajami.github.io/javiersoft-politicas-privacidad/fabringo-tv/) está disponible. La [política de la app](app/mobile/android/src/main/assets/privacidad.txt) ya describe el reconocimiento local con ML Kit y las descargas desde GitHub. Queda incorporar ambos puntos a la [política pública del móvil](https://cajami.github.io/javiersoft-politicas-privacidad/fabringo/) y cotejar la declaración de seguridad de datos de Play, incluidos TV y apoyo voluntario.
- **Campaña de 0.1.16.** La [guía de campaña](video/README.md) reúne los videos de 60 y 26,9 segundos, la imagen del B14, las publicaciones, el texto para WhatsApp y el proyecto editable. TikTok marcó el video de 60 segundos. El autor apeló y aún no ha comunicado el resultado. Consultar el [seguimiento de TikTok](video/README.md#seguimiento-de-tiktok) antes de preparar otra edición.
- **Trabajo futuro.** [iOS](app/mobile/ios/README.md) tiene una carpeta reservada. El reparto de cartillas desde el anfitrión a otros móviles sigue en fase de propuesta.

## Bases del juego

- **Sorteo.** Presenta los números uno por uno, con avance manual o automático. El Anfitrión elige el patrón ganador antes de iniciar y este queda fijo hasta el final.
- **Cartillas de Jugador.** Se pueden generar o escanear hasta diez por partida. En las generadas, el centro libre ya está cubierto y abre el QR. En las importadas con número en el centro, esa casilla se marca como las demás y el QR se abre desde el pie.
- **Pantalla de TV.** El móvil dirige la partida. La pantalla vinculada muestra el tablero y reproduce los sonidos. El anfitrión comprueba las cartillas en el móvil.

### Patrones y ritmo del sorteo

El selector muestra tarjetas con el nombre y una miniatura de 5 × 5. Se pinta el fondo de las casillas requeridas, incluido el centro cuando forma parte de la figura. El centro libre ya satisface esa posición. Durante la partida, una miniatura junto al nombre recuerda el patrón elegido.

| Patrón | Figura en la cartilla | Números que se deben acertar | Letras con números requeridos |
| --- | --- | ---: | --- |
| Cartón lleno | Cuadrícula completa | 24 | B, I, N, G, O |
| Columna B, I, G u O | Una opción para cada columna completa | 5 | La letra elegida |
| Columna N | Columna central completa | 4 | N |
| H | Columnas B y O completas y tercera fila | 12 | B, I, G, O |
| Cuatro esquinas | Una casilla en cada esquina | 4 | B, O |
| X | Las dos diagonales completas | 8 | B, I, G, O |
| Más (+) | Tercera fila y columna N completas | 8 | B, I, N, G, O |
| Letra O | Todo el contorno | 16 | B, I, N, G, O |
| Diamante relleno | Filas centradas de 1, 3, 5, 3 y 1 casillas | 12 | B, I, N, G, O |

El selector incluye los doce patrones de la tabla. Se distinguen los nombres **Columna O** y **Letra O**.

Antes de iniciar, el Anfitrión elige entre **Todas las bolas (75)** y **Solo letras del patrón**. Esta última opción usa todas las bolas de las columnas con al menos una casilla numérica requerida. Por ejemplo, Columna N usa las 15 bolas del 31 al 45 y Cuatro esquinas usa las 30 bolas de B y O. En la H y la X, la única posición en N es el centro libre, así que el filtro usa 60 bolas de B, I, G y O. El total se muestra antes de iniciar y el conjunto de bolas queda fijo junto con el patrón. El ritmo manual o automático se puede ajustar durante la partida.

El Anfitrión puede cambiar en cualquier momento entre **Bola siguiente** manual y avance automático cada **5, 10, 15, 20 o 30 segundos**. En automático, se muestra una cuenta regresiva para la próxima bola y hay un botón **Pausar** para detener el sorteo mientras se coteja una cartilla.

## Modos del sorteo

| Modo | Quién controla | Dónde se ve el sorteo |
| --- | --- | --- |
| Solo móvil | El anfitrión desde el móvil. | En el móvil del anfitrión. |
| Fabringo TV instalada | El anfitrión desde Android. | En el móvil y en el receptor de TV vinculado por QR o código. |
| Pantalla web en TV, PC o laptop | El anfitrión desde Android. | En el móvil y en un navegador compatible con audio Ogg y Web Audio. |
| Móvil con Chromecast | El anfitrión desde el móvil. | En el móvil y, al mismo tiempo, en la TV conectada al Chromecast. |

Cada partida tiene un solo dispositivo anfitrión. En el modo Chromecast, el móvil mantiene el control, la configuración y el estado del sorteo. La TV reproduce los números de esa misma partida. La partida continúa en el móvil si se corta la transmisión.

### Vincular una pantalla por internet

1. Abre la aplicación Fabringo TV en el televisor o abre el [visor web de Fabringo TV](https://fabringo-55657.web.app) en la TV o computadora. El QR y el código aparecen automáticamente y se renuevan cada cinco minutos hasta vincularse. Si aparece **Activar sonido**, pulsa **OK** en el mando, **Enter** en el teclado o haz clic antes de empezar. Hasta entonces el visor funciona en silencio.
2. En Fabringo entra en **Anfitrión → Comenzar el bingo → TV** antes de empezar o durante la partida. En **Vincular pantalla**, escanea el QR de la otra pantalla o escribe su código de ocho caracteres (dos grupos de cuatro, con separación automática). No uses **Verificar**, que corresponde a las cartillas.
3. Al aparecer **Pantalla vinculada**, pulsa **Cerrar**. El móvil conserva los botones y el historial. La TV muestra el tablero, el patrón y las últimas bolas. Reproduce las voces, los efectos y la música. Controla el volumen del acompañamiento desde **Ajustes**.
4. **Verificar** conserva el canto durante el escaneo. Una cartilla válida lo interrumpe y activa la voz del resultado. Con Android 0.1.16 o posterior, Fabri presenta la cartilla verde con las marcas del sorteo. El borde dorado identifica la figura y el amarillo señala sus números pendientes. Para cartón lleno se omite el borde individual. Se muestran hasta cuatro bolitas pendientes. A partir de cinco se indica el total con «¡Seguimos jugando!». Al ganar, la cartilla pasa a dorado con confeti y conserva el patrón resaltado. Con versiones anteriores del anfitrión solo se muestran Fabri y el resultado.
5. **Terminar** devuelve a la configuración de Anfitrión incluso al jugar sin TV. Si hay una TV vinculada, espera la siguiente partida sin pedir otro QR. Pulsa **Comenzar el bingo** para cargar el tablero vacío y **Comenzar** para sacar la primera bola. El enlace termina al salir de Anfitrión con **Volver**, al cerrar la app, al desvincular, al perder la conexión o tras 30 minutos sin actividad en la TV. La música de fondo puede seguir sonando y no reinicia el contador. El móvil no mide inactividad.
6. Para volver al móvil, pulsa **TV → Desvincular** o **Desvincular** en la pantalla. Al detectar la pérdida del enlace, el móvil retoma el sonido. Si una locución quedó sin confirmar y la app está en primer plano, la reproduce desde el inicio. Puedes vincular otro código sin perder el historial.

La pantalla web usa Firebase Hosting, Authentication anónimo y Realtime Database. El enlace por QR puede funcionar en redes distintas.

La barra de Anfitrión identifica **TV**, **Chromecast**, **Ajustes** y **Verificar** con iconos y texto. La pantalla vinculada aparece en dorado.

### Chromecast

Conecta el móvil y el receptor compatible a la misma red Wi-Fi con acceso a internet. En **Anfitrión → Comenzar el bingo → Chromecast**, elige la TV. Si ya hay una pantalla vinculada por QR, desvincúlala primero. **Cast ✓** indica que la pantalla confirmó el tablero. Desde ese botón se puede terminar la transmisión. La TV recibe el sonido, conserva el enlace entre rondas y se desconecta con la misma política de inactividad que el visor web.

El receptor personalizado publicado usa el ID de aplicación `36755870` y la ruta `/cast/` de Firebase Hosting. El emisor Android usa Google Cast Framework 22.3.1 y AppCompat 1.7.1. El receptor publicado admite dispositivos compatibles sin registrar su número de serie. Las variantes de pruebas y producción usan el mismo ID de Cast. El despliegue de Hosting no publica la aplicación en el catálogo de Cast.

Durante la mezcla, el móvil coordina el inicio del giro con la reproducción en Cast. La TV mantiene visible el ánfora en reposo hasta que llega la bola. Al probar con un Chromecast HDMI sin mando o una TV con Cast integrado, verifica la transición y el canto durante varios giros consecutivos.

Si el selector está vacío, comprueba la red local y que el receptor esté encendido y disponible. Vuelve a abrir el selector tras reiniciar el receptor. [Registro y publicación en Google Cast](https://developers.google.com/cast/docs/registration).

La variante de pruebas permite comparar el filtro estándar de Google Cast con el de Fabringo durante 20 segundos. Desde el PC, con la app de pruebas cerrada y el teléfono desbloqueado, ejecuta lo siguiente. El registro solo muestra recuentos y la prueba no inicia ninguna transmisión.

```powershell
adb shell am start -W -n com.cajami.fabringo.debug/com.fabringo.mobile.MainActivity --ez castDiagnostics true
Start-Sleep -Seconds 22
adb logcat -d --pid=$(adb shell pidof com.cajami.fabringo.debug) -s FabringoDiscovery
```

Si `standard` es positivo y `fabringo` es cero, el SDK detectó dispositivos que no anuncian disponibilidad para el ID de Fabringo. El selector solo ofrece destinos compatibles. El aviso de diagnóstico aparece al cerrar el selector vacío en la variante de pruebas.

## Emisión y validación de tarjetas

El Jugador anuncia «¡Bingo!» en persona. Ante un reclamo, el Anfitrión puede pausar el ritmo automático y validar sucesivamente las cartillas contra el mismo historial. Si dos cartillas resultan ganadoras, se reparte el premio. La partida termina cuando el Anfitrión pulsa **Terminar** y confirma la acción. El seguimiento continuo de cartillas y el botón del Jugador para anunciar bingo quedan fuera de esta fase.

- **Sorteo desde el móvil.** Cuando un jugador canta bingo, el anfitrión escanea el QR o los números impresos y Fabringo dibuja la misma cartilla, con los números en sus posiciones originales. La pantalla de verificación marca automáticamente las casillas cuyos números ya salieron y muestra si se cumple el patrón ganador fijado al iniciar. La comprobación usa solo el historial del anfitrión. El QR identifica la disposición, sin acreditar quién recibió la cartilla.
- **Fabringo TV.** El mando permite activar el sonido, reintentar la conexión y salir. El anfitrión escanea y valida las cartillas en el móvil.

### Formato del QR para 75 bolas

Fabringo codifica cada cartilla de 5 × 5 recorriendo sus filas de arriba abajo y sus columnas de izquierda a derecha. Cada posición ocupa dos dígitos ASCII, incluidos los ceros iniciales. El QR contiene únicamente el texto de 50 dígitos. El lector reconstruye las 25 posiciones mediante los pares consecutivos.

El Jugador puede importar este QR con la cámara y sin conexión. La app rechaza QR inválidos o disposiciones repetidas. Si el QR trae un número válido en el centro, la app lo conserva y el botón **Ver QR** queda debajo de la cartilla. Las cartillas generadas en Fabringo mantienen el centro libre. El lector de verificación del Anfitrión usa este mismo formato.

Desde 0.1.17, tanto Jugador como Anfitrión permiten alternar entre **Código QR** y **Cartilla física** desde la cámara. La opción activa aparece en dorado. El cambio conserva el lote del Jugador y el historial del Anfitrión. **Escanear otra** abre el último lector usado. La vinculación de TV mantiene su lector exclusivo de QR.

Jugador agrega automáticamente cada lectura válida, muestra el contador y avisa si la cartilla ya existe. Tanto con **Código QR** como con **Cartilla física**, «¡Cartilla leída!» muestra la cartilla aceptada en el centro. Mientras se encoge se pausa la lectura. Cuando desaparece, presenta la siguiente. Si vuelves a leer una cartilla, se oscurece la cartilla y aparece una X roja con «CARTILLA REPETIDA» en dos líneas. El aviso muestra su número original y se desvanece sin incrementar el contador de la derecha. El botón muestra **Cancelar escaneo** antes de la primera incorporación y luego **Empezar a jugar** o **Agregar a la partida**. Volver también incorpora el lote. Las animaciones de lectura son exclusivas de Jugador. Anfitrión valida directamente y muestra el resultado en la pantalla vinculada. Se admiten hasta diez cartillas, contando las anteriores. Antes de marcar números puedes eliminar cartillas desde el menú del contador.

**Cartilla física** lee directamente los números impresos. Centra las cinco filas en el marco y mantén el teléfono quieto. CameraX entrega imágenes a BingoCardScanner, que busca una cuadrícula de casillas claras separadas sobre fondo de color, corrige la perspectiva y lee los números con el modelo latino local de ML Kit 16.0.1. Se requieren dos lecturas completas iguales en un máximo de 1,2 segundos. Una pérdida breve de hasta cuatro números entre ellas conserva la primera lectura. El centro se ignora incluso si contiene un número de control. Comprueba los valores antes de jugar. En Jugador toca el QR central para ampliarlo. En Anfitrión elige **Verificar → Cartilla física** para comprobar el papel contra el historial, o **Código QR** para leer la pantalla del Jugador.

Las columnas conservan los rangos B 1–15, I 16–30, N 31–45, G 46–60 y O 61–75. Se validan la matriz de 5 × 5, los valores enteros, los rangos y los números repetidos. El par 13, caracteres 25 y 26 contando desde uno, representa el centro. Fabringo codifica el centro libre como `00`. El centro numérico forma parte de los ejemplos del formato recibido. [Reglas de bingo de 75 bolas](https://www.swisslos.ch/en/bingo/informations/instructions-for-playing/instructions-for-playing-and-types.html)

| Caso de referencia | Texto del QR |
| --- | --- |
| Ronda 05, centro libre | `02203148610321324962102300506311274159721230456075` |
| Centro numérico 38 | `06194354611127314768032038566909173557670524395362` |

El contenido identifica la disposición de las casillas. Dos cartillas idénticas producen el mismo texto. Si una partida vinculada necesita acreditar qué cartilla se emitió o a qué jugador se asignó, se podrá contrastar el contenido con el registro de emisión o evaluar un formato que incluya ese dato.

El antecedente reporta una lectura del ejemplo Ronda 05 a 22 × 22 mm en bingo!!. Para Fabringo queda pendiente comprobar el escaneo de la vista ampliada en móviles físicos. La corrección de errores M y el margen blanco de cuatro módulos quedan como parámetros de referencia. [Margen del QR y corrección de errores](https://www.qrcode.com/en/howto/code.html)

### Variante de 90 bolas fuera del alcance inicial

El bingo de 90 bolas suele usar 3 filas y 9 columnas por rangos numéricos, con cinco números por fila y casillas vacías. Las letras BINGO corresponden a las cinco columnas de la variante de 75 bolas. Si se incorpora la variante de 90 bolas, habrá que definir cómo identificarla al escanear, cómo codificar sus espacios vacíos y dónde ubicar el QR. [Formatos de cartilla de 75 y 90 bolas](https://www.swisslos.ch/en/bingo/informations/instructions-for-playing/instructions-for-playing-and-types.html)

## Relación entre sorteo y tarjetas

Las cartillas se juegan de forma independiente. La modalidad vinculada de la tabla es una propuesta para repartir cartillas a otros móviles. El QR de TV actual sirve exclusivamente para mostrar el sorteo.

| Modo | Flujo | Alcance de la unicidad |
| --- | --- | --- |
| Independiente | El anfitrión dirige el sorteo. Cada jugador genera cartillas o las importa por QR o cámara. El marcado es manual. | El móvil evita tableros repetidos entre sus cartillas para esa partida. Puede haber coincidencias entre móviles. |
| Vinculado | El Anfitrión crea la partida y muestra un QR para unirse. Cada Jugador envía su nombre o apodo al escanearlo. Si todavía no tiene uno, la app se lo pide. Se puede configurar de antemano desde el rol Jugador. El Anfitrión ve la lista de personas enlazadas, indica cuántas cartillas entrega a cada una y su dispositivo las genera y distribuye por Firebase. El Jugador recibe sus cartillas y las marca a mano. | El Anfitrión controla los duplicados al emitir las cartillas para la partida. |

En la propuesta de reparto, el QR de partida lo muestra el anfitrión y lo escanea el jugador para unirse. El QR de cartilla lo muestra el jugador y lo escanea el anfitrión cuando dirige desde el móvil. En una partida vinculada dirigida desde la TV, la TV muestra el QR para unirse y el anfitrión comprueba el bingo manualmente.

### Reparto y juego sin conexión

Se prevé usar Firebase durante la preparación de una partida vinculada para el ingreso y el reparto. Al iniciar se cierra el ingreso. El sorteo, el marcado, la comprobación y el cierre funcionan con datos locales hasta terminar la partida.

Como regla de inicio se propone que cada Jugador confirme que recibió y guardó su lote completo. El Anfitrión debería poder excluir de la partida a quien quede pendiente. Conviene probar una pérdida de internet después de guardar las cartillas y verificar que una solicitud repetida durante el reparto devuelve la misma asignación. [Persistencia sin conexión en Cloud Firestore](https://firebase.google.com/docs/firestore/manage-data/enable-offline) · [Operaciones atómicas en Cloud Firestore](https://firebase.google.com/docs/firestore/manage-data/transactions)

### Recuperación de la partida activa

Cada móvil guarda una sola partida activa y la recupera al abrir la app. En Anfitrión se conservan el patrón, los ajustes y el historial de bolas. En Jugador se conservan las cartillas, las marcas y el patrón. Al confirmar **Terminar** se elimina la partida guardada y se vuelve a la preparación del mismo modo. Las preferencias del anfitrión se mantienen. No hay historial de partidas terminadas.

En el futuro reparto entre móviles queda por definir el límite de jugadores y si se evitarán también cartillas con los mismos números en distintas posiciones.

## Voz del sorteo

En **Anfitrión → Música y efectos** y en **Ajustes**, el interruptor **Música navideña** enciende o apaga el acompañamiento. El volumen se ajusta del 1 % al 100 % y empieza al 20 %. Apagar la música libera el reproductor y deshabilita la barra de volumen. Al volver a encenderla, la lista comienza desde el principio con el último volumen elegido. Ambas preferencias se conservan entre partidas. Si la versión de pruebas anterior tenía un volumen del 0 %, la música queda apagada con un 20 % reservado para cuando se active.

A partir de la primera bola se repiten tres arreglos instrumentales locales en orden, «Cascabeles», «Deck the Halls» y «We Wish You a Merry Christmas». La música sigue durante las mezclas, los cantos y las verificaciones sin premio. Se pausa durante la felicitación y los aplausos o al pasar a segundo plano. Terminar la partida detiene la música.

Desde la versión 0.1.11, **Sonido del ánfora** permite activar o silenciar el choque de las bolas en **Anfitrión → Música y efectos** antes de empezar o en **Ajustes** durante la partida. Está activado por defecto. El cambio se aplica desde la siguiente mezcla, tanto manual como automática, y se guarda en el dispositivo para las próximas partidas. La animación, la voz del sorteo y los audios de verificación de cartillas funcionan de forma independiente.

Anfitrión permite elegir entre **Alex** y **Camila** de Perú y **Dalia** y **Jorge** de México. Alex es la voz predeterminada hasta elegir otra. Las partidas anteriores con voz femenina se recuperan con Camila y las de voz masculina con Alex. Pulsa **Escuchar B5** en la configuración o en **Ajustes** para probar la voz seleccionada.

La app reproduce sin conexión 75 archivos Ogg por voz. La letra se sintetiza por separado y hay 750 ms de silencio antes del número y 1,4 s antes de repetir el canto. Del 1 al 59 se repite el número completo. Del 60 al 75 se repite la letra seguida de los dígitos con 350 ms entre ellos. G60 suena «Ge, sesenta» y después «Ge, seis, cero». Si el canto anterior sigue sonando cuando toca mezclar, el avance automático espera a que termine. Esto puede alargar el intervalo seleccionado. La reproducción por Chromecast queda pendiente de validación física.

Para generar las muestras de B5 se usa `app/mobile/android/tools/preview_edge_b5.py`. Para producir las 300 locuciones se ejecuta `python app/mobile/android/tools/generate_edge_calls.py` desde la raíz con Python 3.11, edge-tts 7.3.1, NumPy y FFmpeg. El generador reutiliza las palabras guardadas en `work/voz-b5-edge` y `work/voz-b5-edge-v2`. Solo necesita conexión para sintetizar las letras y números que falten. Los Ogg de la aplicación están en `app/mobile/android/src/main/assets/calls`. El generador anterior de Piper sobrescribe los directorios `male` y `female` si se ejecuta con sus modelos.

## Entorno Android en Windows

Diagnóstico del 22 de noviembre de 2026.

| Componente | Estado |
| --- | --- |
| Equipo | Windows 11, Ryzen 7 4700U, 15,4 GiB de RAM disponibles para el sistema y aproximadamente 27,5 GiB libres en `C:`. |
| Flutter | Flutter 3.44.0 estable y Dart 3.12.0 instalados. La rama estable publicada al momento del diagnóstico era Flutter 3.50. [Novedades de Flutter](https://docs.flutter.dev/release/whats-new) |
| Android Studio y SDK | Android Studio instalado, plataforma API 36, Build Tools 36.0.0, Command-line Tools y `adb`. [Configuración de Flutter para Android](https://docs.flutter.dev/platform-integration/android/setup) |
| Java | `flutter doctor -v` usa el JDK 21.0.6 incluido en Android Studio. `JAVA_HOME` apunta a JDK 22 y `java` en `PATH` ejecuta JDK 11. Para el proyecto conviene alinear el JDK de Gradle con el que se pruebe en la compilación. [JDK y Gradle en Android](https://developer.android.com/build/jdks) |
| Licencias del SDK | `flutter doctor -v` detectó licencias pendientes. `flutter doctor --android-licenses` muestra los términos para su revisión y aceptación. |
| Dispositivos de prueba | Todas las pruebas móviles se harán en el Android físico del usuario. La experiencia de TV se validará en un televisor o receptor físico compatible según la modalidad elegida. [Pruebas en un dispositivo físico](https://developer.android.com/studio/run/device) |

## Desarrollo Android nativo

El proyecto Android de Kotlin y Jetpack Compose se compila desde `app/mobile/android`. [iOS](app/mobile/ios/README.md) se reserva para después de la integración de TV y Chromecast. La pantalla web de TV se desarrolla en `app/tv/web`. [Fabringo TV](app/tv/README.md) comparte ese visor con los receptores para Android TV, Google TV y LG webOS. El móvil conserva el control del juego.

En **Jugador** puedes generar o importar cartillas. En **Cartillas nuevas**, se elige la cantidad de una a diez con los botones − y + y se pulsa **Generar cartillas**. En **Escanear cartillas** elige **Código QR** o **Cartilla física** y pulsa **Empezar a jugar** al terminar el lote. Todas se marcan manualmente y tienen una vista de QR ampliado. La partida se guarda en el dispositivo y se elimina al terminar.

En horizontal, cuando hay espacio para dos columnas, **Cartillas nuevas** y **Escanear cartillas** aparecen lado a lado con la misma altura. Durante la partida, arriba se muestran el total de cartillas y **Terminar**. Debajo, las cartillas se recorren deslizando a los lados y cada una muestra su número original en el pie, por ejemplo **Cartilla 2 de 3**. El QR se abre desde el centro libre o desde el pie si el centro contiene un número. Al girar se mantienen las marcas y la referencia a la cartilla consultada. El escáner deja la cámara junto a las instrucciones y el contador.

En vertical, con dos o más cartillas, abre el menú del contador y elige **Vista compacta** para ver dos por fila. Elige **Vista de lista** para volver. La app recuerda la preferencia. Toca los números para marcarlos o separa dos dedos sobre una cartilla para ampliarla. También puedes tocar BINGO o la lupa del pie. Cierra con dos dedos, con **Cerrar** o con Atrás. El QR se puede abrir desde ambas vistas. En horizontal se mantiene el carrusel.

En **Jugador**, la lista, la cuadrícula y el carrusel conservan el orden de creación o importación. Al marcar o desmarcar un número en cualquier cartilla, se aplica el mismo estado en todas las que lo contienen. Cambiar el patrón o completar una cartilla conserva el orden y los QR. El centro libre cuenta como cubierto y el centro con número se marca como las demás casillas.

Mientras ninguna cartilla tenga marcas, toca el contador de cartillas para abrir **Agregar cartillas** o **Eliminar cartillas**. Puedes combinar cartillas generadas y escaneadas sin repetirlas hasta un máximo de diez. Al quitar todas las marcas vuelven a estar disponibles las opciones de edición.

Para eliminar una cartilla, deslízala a la izquierda o a la derecha o toca la papelera central. El borrado es inmediato. Las demás conservan su número y color durante la edición, incluso al girar el móvil. Si quitas la 2 de tres cartillas, verás la 1 y la 3. Al pulsar **Listo** o volver atrás, se renumeran como 1 y 2. La última cartilla se conserva.

Cuando una cartilla completa el patrón, la vista se desplaza a la primera ganadora sin reordenar las cartillas. El aviso dorado inferior indica el número de la cartilla o el total de ganadoras. **Ver otra** permite recorrerlas. El aviso se actualiza al quitar marcas o cambiar el patrón. El resultado se basa en las marcas del jugador y el anfitrión lo comprueba por QR o escaneando la cartilla física.

En Jugador, **Terminar** ofrece **Jugar de nuevo** para limpiar las marcas manteniendo el patrón, **Terminar la partida** para volver a elegir o escanear cartillas, y **Seguir jugando** para cancelar. Desde la preparación de cualquiera de los dos modos, **Volver** regresa a la pantalla principal.

**Patrón** junto a **Terminar** abre las doce figuras en Jugador. La selección se aplica a todas las cartillas y se guarda con la partida, sin alterar los QR ni las marcas. Empieza en **Cartón lleno**. Para otras figuras, las casillas necesarias se resaltan en amarillo. El pie cuenta solo los números pendientes del patrón desde cinco y muestra **✓ Patrón completo** al completarlo. Es una ayuda basada en las marcas manuales. El Anfitrión comprueba el resultado con su propio historial.

En cartón lleno, el pie de cada cartilla muestra el número de casillas pendientes a la izquierda desde **Faltan 5** y mantiene el número original de la cartilla a la derecha. **Falta 1** da un pulso breve al marcar el penúltimo número. El centro libre ya cuenta como cubierto y un centro importado con número se marca como las demás casillas. En las cartillas coral, jade y ámbar, el encabezado y el pie comparten color. Las casillas pendientes tienen fondo claro y número oscuro. Al marcarlas, el fondo toma un tono de la cartilla y el número y el borde interior se ven en blanco. La X completa es semitransparente. Cuando se marcan todos los números, aparece **✓ Cartilla completa** y la cartilla se vuelve dorada. Las casillas marcadas pasan a fondo dorado y conservan el número blanco, la X completa y el borde blanco. Al quitar una marca vuelve la presentación de la cartilla en juego.

**Anfitrión** permite configurar y dirigir el sorteo en vertical y horizontal según la orientación del dispositivo. La configuración incluye patrón ganador, bolas del sorteo, ritmo, música y efectos, y voz. Pulsa **Comenzar el bingo** para abrir el tablero y **Comenzar** para iniciar el sorteo. Después aparece **Bola siguiente** en manual o la cuenta regresiva en automático. La pantalla permanece encendida mientras la partida de Anfitrión esté visible. Durante la partida, **Ajustes** agrupa **Ritmo del sorteo**, **Música y efectos** y **Voz del sorteo**. **Cerrar** se mantiene visible al desplazarse. En pantallas anchas los grupos se distribuyen en dos columnas. La orientación sigue siempre la configuración del teléfono. Las preferencias se guardan localmente al cambiar cada opción, incluido el límite de rachas. Se recuperan al volver a Anfitrión aunque se haya salido sin empezar o se haya terminado la partida. Cada sorteo nuevo comienza sin bolas cantadas.

**Limitar rachas** está activo por defecto hasta que el usuario lo cambie. Después de dos bolas seguidas de la misma letra, el sorteo elige al azar entre las bolas pendientes de las otras letras, si quedan. Esta regla modifica las probabilidades y no se aplica si solo hay una letra disponible. Al desactivarla, todas las bolas pendientes tienen la misma probabilidad. El ajuste se conserva con la partida. Las partidas anteriores mantienen el azar sin restricciones. Ningún modo repite números.

**Verificar** permite elegir entre código QR y cartilla física y pausa el avance automático. La revisión muestra la cartilla con sus aciertos, resalta las posiciones del patrón y enumera los números pendientes. El centro libre cuenta como cubierto. Un centro numérico requerido debe haber salido. Para H o X con centro numérico elige **Todas (75)** porque el filtro de letras excluye N. Al ganar, la cartilla se vuelve dorada y aparece confeti si las animaciones están habilitadas. **Escanear otra** comprueba otra cartilla contra el mismo historial. **Volver al sorteo** deja el automático en pausa hasta pulsar **Reanudar**. La comprobación también está disponible tras la última bola.

Al verificar un QR válido, Jorge comenta el resultado una vez por escaneo, independientemente de la voz del sorteo. Abrir el escáner permite que continúe el canto. El resultado de una cartilla válida lo interrumpe para dar paso al anuncio. Si faltan de una a tres bolas, dice cuántas. Si faltan más o alguna queda fuera del filtro, avisa que faltan números. El bingo se celebra con una felicitación y aplausos. Un QR inválido no tiene locución. **Escanear otra** y **Volver al sorteo** interrumpen el mensaje. Girar el teléfono no lo repite.

Los cinco clips de `app/mobile/android/src/main/assets/results` se reproducen sin conexión. La voz se sintetizó con Edge TTS (es-MX-JorgeNeural). Las cuatro locuciones de cartillas pendientes varían el tono, el ritmo y las pausas. Comienzan con la trompa cómica de [horn_fail_wahwah_2 de TaranP](https://freesound.org/people/TaranP/sounds/362205/), que baja de volumen mientras habla Jorge. La mezcla ganadora incluye un fragmento de [Applause, small audience de nervousneal](https://freesound.org/people/nervousneal/sounds/500977/). Ambos efectos se distribuyen con licencia [CC0](https://creativecommons.org/publicdomain/zero/1.0/).

La APK de depuración usa `com.cajami.fabringo.debug` y el sufijo de versión `-pruebas`. Conserva su propia partida y se instala junto a la aplicación de Google Play.

El juego local funciona sin vincular ninguna pantalla. La vinculación de TV usa Firebase Android BoM 34.7.0 y requiere la configuración local de la variante. Consulta [configuración, permisos y pruebas](firebase/README.md). El reparto de cartillas por Firebase sigue pendiente.

Para compilar en Windows, usa Android SDK 36 y JDK 21. En este equipo se verificó con el JDK incluido en `Android Studio1`. Desde `app/mobile/android`, en PowerShell:

```powershell
$env:JAVA_HOME = 'C:/Program Files/Android/Android Studio1/jbr'
.\gradlew.bat assembleDebug lintDebug testDebugUnitTest
```

El proyecto fija Gradle 9.1.0, Android Gradle Plugin 9.0.1 y Compose BOM 2025.08.00. La APK de depuración se genera en `app/mobile/android/build/outputs/apk/debug/Fabringo-debug.apk`. Se verificaron la compilación, la firma de depuración y la codificación y lectura de 200 QR generados con cartillas de prueba. La prueba automatizada usa cartillas en memoria. La lectura de un QR con la cámara se prueba por separado. [Compatibilidad de Android Gradle Plugin 9.0.1](https://developer.android.com/build/releases/agp-9-0-0-release-notes)

### Cartillas Bingo

El acceso con el icono de impresora está en la esquina superior derecha del inicio, sin desplazar el logo ni los modos de juego. Elige **2 por hoja** (horizontal, opción inicial) o **4 por hoja** (vertical). **Vista previa** muestra la primera página real del primer lote del formato elegido. Los dos tamaños usan las mismas series. Descarga los lotes 001–100 y 101–200 una sola vez cada uno para reunir las 200 cartillas.

El archivo se guarda en **Descargas/Fabringo/**. Desde Android 10, Fabringo descarga desde GitHub Releases por HTTPS y guarda el PDF mediante MediaStore. La transferencia continúa al salir de la pantalla mientras siga vivo el proceso. Si Android cierra el proceso, pulsa **Reintentar**. En Android 7 a 9 se usa DownloadManager y se solicita permiso de escritura al descargar. La tarjeta muestra el avance, los MB restantes y una estimación si hay suficientes datos. Permite cancelar o reintentar. Tras descargar puedes abrir el PDF, compartirlo por WhatsApp o elegir otra aplicación. El envío requiere una acción del usuario. La app conserva los identificadores de descarga en el dispositivo para recuperar el estado al volver. Mientras el archivo esté disponible se ofrecen las acciones de abrir y compartir. Si se elimina vuelve a aparecer la descarga.

En la variante de pruebas se puede abrir directamente el catálogo con `adb shell am start -n com.cajami.fabringo.debug/com.fabringo.mobile.MainActivity --ez previewPrint true` al iniciar una actividad nueva. Al volver se recupera la partida guardada. Para comprobar la cabecera y el menú sin descargar archivos, usa `PrintFlowTest#printHeaderAndSavedFileActions`. Para probar también la descarga, ejecuta `PrintFlowTest#previewDownloadReopenAndShare` con el dispositivo conectado a internet. La prueba descarga el lote 001–100 de cuatro por hoja si no está guardado y verifica las opciones de compartir sin enviar mensajes. `PrintFlowTest#githubPrintDownload` verifica la URL de GitHub del lote 101–200 de cuatro por hoja, lo descarga si falta y comprueba el número de páginas.

### Identidad y apoyo voluntario en Android

La pantalla de selección muestra el logo completo. La preparación de Jugador y Anfitrión muestra el símbolo y el nombre de Fabringo en ambas orientaciones. Durante la partida, el espacio se reserva para el juego. La TV mantiene su propia marca.

El botón **♡ Apoyar Fabringo** aparece junto a **Privacidad** en la selección de modos. Un diálogo explica el aporte opcional. Solo **Abrir Ko-fi** abre [JavierSoft](https://ko-fi.com/javiersoft) en el navegador, sin parámetros de seguimiento ni datos de juego. **Cerrar** vuelve al inicio. La política local y la página pública describen el tratamiento de datos al salir de la aplicación.

Al revisar la configuración de Ko-fi, verifica el destinatario, los datos que aparecen en el pago y en el recibo y las [condiciones de Google Play para aportes directos](https://support.google.com/googleplay/android-developer/answer/10281818?hl=es). La excepción requiere que el creador reciba el 100 % del aporte y que no se concedan beneficios digitales. No incluyas teléfonos ni QR de pago personales en el repositorio.

### Pruebas de interfaz en Android

Para cambios puntuales ejecuta solo las pruebas afectadas. Para el AAB de Google Play ejecuta la batería completa, incluidas las [pruebas de Firebase, TV y Cast](firebase/README.md).

`PlayerFlowTest` usa partidas en memoria con la variante de pruebas. Comprueba el desplazamiento a las ganadoras, la recuperación del QR, la repetición, la edición de cartillas, la vuelta a la preparación de cada modo, la dirección de TV y la confirmación del enlace de apoyo con un navegador simulado. Para repetirlo con un móvil desbloqueado, ejecuta desde `app/mobile/android` con ADB disponible y prueba en ambas orientaciones.

```powershell
.\gradlew.bat assembleDebug assembleDebugAndroidTest
adb install -r build/outputs/apk/debug/Fabringo-debug.apk
adb install -r build/outputs/apk/androidTest/debug/Fabringo-debug-androidTest.apk
# Vertical, incluidas las dos pruebas de vista compacta
adb shell am instrument -w com.cajami.fabringo.debug.test/androidx.test.runner.AndroidJUnitRunner
# Horizontal, con el móvil ya girado
adb shell am instrument -w -e notClass "com.fabringo.mobile.PlayerFlowTest#compactGridZoomMarksAndRestores,com.fabringo.mobile.PlayerFlowTest#compactWinnerScrollsToLastRow" com.cajami.fabringo.debug.test/androidx.test.runner.AndroidJUnitRunner
```

### Entrega 0.1.18 para Google Play

El envío de producción figura en revisión. El AAB firmado está en `work/entregas/0.1.18-19/Fabringo-0.1.18-19.aab`, fuera de Git. Las [notas en español latino e inglés](app/mobile/android/release-notes/0.1.18.txt) reúnen el escaneo y la vista compacta de 0.1.17 con las 200 cartillas imprimibles de 0.1.18. La vista previa y los avisos de descarga se muestran por separado.

SHA-256 del AAB verificado de 44 435 307 bytes: `576CF41E59C392009DF090882C0CB4A6E242B82FA6628F0326AA116C103DE790`.

Se verificó el manifiesto de `com.cajami.fabringo` con código 19, versión 0.1.18, mínimo 24 y objetivo 36. El certificado de subida coincide con 0.1.17. Pasaron 21 pruebas unitarias, 17 de interfaz en vertical y 15 en horizontal en el móvil, tres de reglas y salas y dos de TV web y Cast simulado. Lint de producción informó 15 advertencias y ningún error.

Queda pendiente cotejar la política pública del móvil y la declaración de seguridad de datos para ML Kit y las descargas desde GitHub. Quedan pendientes las pruebas de impresión en papel y del cambio de lector con una TV física.

### Entrega 0.1.17 para Google Play

El archivo de subida es `work/entregas/0.1.17-18/Fabringo-0.1.17-18.aab`, fuera de Git. Las [notas de la versión](app/mobile/android/release-notes/0.1.17.txt) incluyen español latino e inglés. Se comprobó el manifiesto de `com.cajami.fabringo` con código 18, versión 0.1.17, mínimo 24 y objetivo 36. La firma se verificó con jarsigner y el certificado coincide con el AAB 0.1.16.

- **Jugador.** Escaneo continuo de cartillas físicas y QR, aviso de duplicados, QR ampliable para las cartillas de papel y vista compacta con zoom.
- **Anfitrión.** El botón **Verificar** comprueba cartillas de papel y QR contra el mismo historial. Se puede cambiar de lector sin salir de la cámara.
- **Pruebas.** Pasaron 21 pruebas unitarias y las pruebas de interfaz de la copia instalada en el móvil, 14 en vertical y 12 en horizontal. Las dos de la cuadrícula son exclusivas de vertical. Lint de producción informó 15 advertencias y ningún error. La imagen de referencia se reconoció en cuatro orientaciones. Pasaron las tres pruebas de reglas y salas de Firebase y las dos de TV web y Cast simulado con emuladores locales.
- **Estado.** Esta entrega quedó sustituida por la 0.1.18 (19). Sus cambios y notas se incluyen en esa versión.

### APK anterior de pruebas de 0.1.17

El APK anterior a la vista compacta está fuera de Git en `work/entregas/0.1.17-18/Fabringo-0.1.17-18.apk`. Se verificaron el paquete `com.cajami.fabringo`, el código 18, la firma v2 y el mismo certificado que el APK directo de 0.1.13. Si la firma de la tienda es distinta, desinstalar la copia de Play elimina la partida y los ajustes locales. Esta entrega no se ha publicado en Google Play.

En la variante de pruebas pasaron 12 pruebas de interfaz en cada orientación del móvil, incluido el cambio de lector en ambos modos. Lint de producción informó 15 advertencias y ningún error. Falta comprobar un lote mixto con papel y QR reales y la verificación en TV durante el cambio de lector.

### Entrega 0.1.16 para Google Play

El AAB enviado está fuera de Git en `work/entregas/0.1.16-17/Fabringo-0.1.16-17.aab`. Se comprobó el manifiesto de `com.cajami.fabringo` con código 17, versión 0.1.16, API mínima 24 y objetivo 36. La firma de subida coincide con la de 0.1.15. Las [notas en español e inglés](app/mobile/android/release-notes/0.1.16.txt) reúnen las novedades desde 0.1.13.

| Versión | Cambios incluidos |
| --- | --- |
| 0.1.14 (15) | Marca en la preparación de ambos modos. Papelera central con flechas y numeración estable durante la edición. |
| 0.1.15 (16) | Apoyo voluntario a JavierSoft desde el inicio, aviso de privacidad y dirección abreviada para vincular la TV. |
| 0.1.16 (17) | Verificación de la cartilla real en TV y Chromecast, patrón resaltado y Fabri en los resultados. La política explica qué se comparte con la pantalla. |

Pasaron 19 pruebas unitarias y las seis pruebas de interfaz en cada orientación del teléfono. Lint de producción registró 15 advertencias y ningún error. En Chromecast físico se comprobó la cartilla con 0.1.16 y la presentación de Fabri sin cartilla con la versión anterior de Play. En pruebas posteriores, el autor confirmó que TV y Cast funcionan bien. En su equipo observó mejor rendimiento con Chromecast integrado que con sus dispositivos externos antiguos.

### Entrega 0.1.13 para Google Play e instalación directa

**Fabringo 0.1.13** (`versionCode 14`) incorpora avisos de cartillas ganadoras y permite editar las cartillas y repetir la partida. El menú identifica con iconos las acciones para agregar y eliminar. La confirmación separa las opciones de volver a jugar, terminar y continuar. Las [notas en español e inglés](app/mobile/android/release-notes/0.1.13.txt) incluyen también las novedades de TV y música. La entrega requiere la configuración de producción indicada en [la guía de TV](firebase/README.md).

La firma coincide con la del APK de distribución directa 0.1.12. La instalación comprobada de Google Play usa otro certificado. Para conservar los datos de esa instalación, espera la actualización desde la tienda.

### Release para Google Play

Se publicó en Google Play **Fabringo 0.1.13**, `versionCode 14`, con identificador `com.cajami.fabringo`, Android mínimo API 24 y objetivo API 36. El AAB se firma con la clave de subida configurada localmente. Play App Signing se configura por aplicación y Google usa la clave de firma configurada para distribuir los APK de Fabringo. [Firma de aplicaciones](https://developer.android.com/studio/publish/app-signing) · [Requisitos de nivel de API](https://support.google.com/googleplay/android-developer/answer/11926878)

Se verificaron las firmas del AAB y el APK con los certificados de 0.1.12, los manifiestos y la presencia de 307 archivos de audio en cada paquete. Pasaron las 18 pruebas unitarias y las cuatro pruebas de interfaz en vertical y horizontal en el móvil. Lint de producción informó 15 advertencias y ningún error. Las copias verificadas están fuera de Git en `work/entregas/0.1.13-14/Fabringo-0.1.13-14.aab` y `work/entregas/0.1.13-14/Fabringo-0.1.13-14.apk`.

En el equipo de publicación, consulta `work/firma-android-local.md` para localizar el archivo de propiedades de firma y ejecutar el flujo con la ruta local. Esta guía queda fuera de Git. El ejemplo siguiente usa una ruta ficticia.

Desde `app/mobile/android`, en PowerShell:

```powershell
$env:JAVA_HOME = 'C:/Program Files/Android/Android Studio1/jbr'
$env:FABRINGO_SIGNING_PROPERTIES = 'C:/ruta/local/de/firma/key.properties'
.\gradlew.bat --no-configuration-cache bundleRelease lintRelease testDebugUnitTest
Remove-Item Env:FABRINGO_SIGNING_PROPERTIES
```

El comando lee el archivo de firma en su ubicación original. Cada equipo puede apuntar `FABRINGO_SIGNING_PROPERTIES` a su archivo de propiedades o mantener un `key.properties` local en `app/mobile/android`. Los cuatro campos son `storeFile`, `storePassword`, `keyAlias` y `keyPassword`. Una ruta de almacén relativa se interpreta desde la carpeta del archivo de propiedades. El AAB se genera en `app/mobile/android/build/outputs/bundle/release/Fabringo-release.aab`. La copia histórica de 0.1.11 anterior a la reorganización quedó en `work/entregas/legacy-mobile/build/outputs/bundle/release/Fabringo-0.1.11-12.aab`. Los archivos de firma y los binarios de compilación están excluidos de Git.

La pantalla de inicio muestra la versión instalada junto a **Privacidad** en vertical y horizontal. El texto de privacidad en `app/mobile/android/src/main/assets/privacidad.txt` describe cámara, ML Kit, descargas desde GitHub, almacenamiento local, Firebase, verificación de cartillas en TV, Google Cast y el enlace a Ko-fi. Su copia pública se mantiene en `Cajami/javiersoft-politicas-privacidad`, archivo `docs/fabringo/index.html`. La URL pública para la ficha está disponible en GitHub Pages. [Política de privacidad de Fabringo](https://cajami.github.io/javiersoft-politicas-privacidad/fabringo/)

Para 0.1.10 se ejecutaron `assembleDebug`, `lintDebug`, `testDebugUnitTest`, `bundleRelease` y `lintRelease`. Se verificaron el manifiesto, las 300 locuciones, la firma y la coincidencia del certificado de subida con 0.1.9. Las [notas de Google Play](app/mobile/android/release-notes/0.1.10.txt) están disponibles en español latino e inglés. La subida a Play Console es manual.

Para 0.1.9 se ejecutaron `bundleRelease`, `assembleRelease` y `lintRelease`. Se verificaron el identificador, las versiones y los niveles de API del manifiesto del AAB, así como la coincidencia del certificado de subida con 0.1.8. La entrega incluye la navegación horizontal entre cartillas, los avisos de cartón lleno, las marcas de mayor contraste y la versión visible en el inicio.

La entrega 0.1.9 resuelve AndroidX Fragment **1.9.1** mediante una restricción de Gradle. La cámara usa CameraX, que declara Fragment 1.1.0 a través de AppCompat. La restricción sustituye la versión obsoleta señalada por Google Play. Desde `app/mobile/android` se puede comprobar la versión seleccionada con `.\gradlew.bat dependencyInsight --configuration releaseRuntimeClasspath --dependency androidx.fragment:fragment`. [Notas de AndroidX Fragment](https://developer.android.com/jetpack/androidx/releases/fragment#1.9.1)

Los recursos de la ficha se prepararon en `work/`:

| Recurso | Archivo local | Formato |
| --- | --- | --- |
| Ícono | `work/fabringo-icono-google-play.png` | PNG de 512 × 512 px |
| Gráfico de funciones | `work/fabringo-grafico-google-play.png` | PNG de 1024 × 500 px |
| Capturas de teléfono | `work/capturas-telefono-play-store/001.png` a `005.png` | PNG de 765 × 1360 px (9:16) |

Las capturas se ajustaron con relleno sin cambiar los píxeles de la pantalla. El ícono y el gráfico incorporan ilustraciones generadas con IA. La captura 001 muestra el logo generado con IA como elemento principal. Las capturas 002 a 005 solo recibieron relleno. Queda pendiente obtener capturas de tablet física si se agregan a la ficha. [Recursos gráficos](https://support.google.com/googleplay/android-developer/answer/9866151) · [Declaración de recursos de IA](https://support.google.com/googleplay/android-developer/answer/17262077?hl=es-419)

Las notas de la primera versión se prepararon en `en-US` y describen la generación de hasta diez cartillas, el escaneo de QR compatibles, el marcado manual y el guardado automático sin conexión. Para futuras entregas, revisa la declaración de seguridad de los datos y la pista de distribución en Play Console. [Contenido y revisión](https://support.google.com/googleplay/android-developer/answer/9859455)

## Skills del proyecto

El entorno local tiene instaladas en `.agents/skills/` las skills `flutter-apply-architecture-best-practices`, `flutter-build-responsive-layout` y `flutter-add-widget-test` del equipo de Flutter, además de `adaptive` y `testing-setup` del equipo de Android. El equipo también cuenta con `ui-ux-pro-max` para diseño móvil. Las skills se instalan localmente y su uso es independiente de la compilación de Android. [Skills de Flutter](https://github.com/flutter/agent-plugins) · [Skills de Android](https://github.com/android/skills)

## Dirección visual

La pantalla de entrada muestra el logo horizontal de Fabringo, extraído del diseño izquierdo de la referencia, sobre los botones **Anfitrión** y **Jugador**. El ícono instalable usa la ilustración transparente completa de la bola con F, las cartillas y las bolas de colores como primer plano de un ícono adaptativo con fondo azul noche. [Íconos adaptativos de Android](https://developer.android.com/develop/ui/compose/system/icon_design_adaptive)

Los roles se muestran como tarjetas táctiles. **Anfitrión** lleva un micrófono y muestra «Dirige el sorteo». **Jugador** se destaca en dorado con un ícono de cartilla y describe las dos acciones disponibles, generar o escanear cartillas.

La dirección visual sigue la referencia compartida, con un escenario azul profundo iluminado en azul y violeta, un ánfora de acabado brillante con bolas de colores y una bola principal con luz dorada. Los cinco encabezados del tablero se distinguen por letra y color. Las dos vistas aparecen juntas en la referencia. En el móvil, cada persona entra a la vista de su rol y la TV muestra la vista del Anfitrión.

Las cartillas del Jugador alternan **coral**, **verde jade** y **ámbar**. El encabezado y el pie comparten el color de la cartilla durante el juego. La diferencia entre casillas claras y casillas de color facilita encontrar los números que faltan.

- **Anfitrión.** La pantalla usa un degradado azul. La bola actual es la pieza más grande y muestra tanto la letra como el número en tamaño destacado, por ejemplo **N 39**, con un destello al salir. En la cabecera se muestra el progreso sobre el total elegido, por ejemplo **4 de 15**. En horizontal, el tablero de 75 números ocupa cinco filas con la bola principal al costado. En vertical son cinco columnas debajo del ánfora y la bola. Los encabezados **B I N G O** están separados de los rangos. Los números pendientes se muestran a plena intensidad y los cantados se atenúan con opacidad. En el tablero, la última bola también se atenúa y lleva un contorno discreto. Las letras fuera del filtro se identifican como tales. La miniatura del patrón y el contador de tiempo quedan en segundo plano. **Bola siguiente** o **Pausar / Reanudar** quedan a mano según el ritmo. **Terminar** queda apartado de esos controles para facilitar el uso durante el sorteo.
- **Jugador.** En vertical, las cartillas completas de 5 × 5 se muestran en una o dos columnas y se recorren con desplazamiento vertical. El encabezado muestra el total, el selector **Patrón** y **Terminar**. Cada cartilla lleva su número original en una franja inferior integrada, por ejemplo **Cartilla 2 de 3**. Los encabezados **B I N G O** tienen una separación visual de la cuadrícula. Al tocar un número en cualquier cartilla, se marca o desmarca en todas las que lo contienen, incluso en otra fila o fuera del patrón. El estado final depende de la casilla que se tocó y se guarda automáticamente. La salida de una bola en el Anfitrión deja intactas las marcas y el aspecto de las cartillas del Jugador. En el centro libre se muestra un QR pequeño que se amplía al tocarlo.

Al sacar una bola, el ánfora se sacude y se oye el choque de las bolas durante la mezcla, tanto en avance manual como automático. El efecto de sonido local (`app/mobile/android/src/main/res/raw/urn_mix.wav`) dura 1,35 segundos a velocidad normal y se interrumpe si se pausa la mezcla o se sale de la pantalla. Al terminar la mezcla, el sonido se detiene antes del canto. La bola dorada sale del ánfora en un arco y revela la letra y el número con destellos y un reflejo. El tablero se actualiza con el resultado y la voz anuncia la bola. Con las animaciones desactivadas, el resultado aparece directamente sin sonido de mezcla. Recuperar una partida tampoco repite la animación ni el efecto.

El sonido del ánfora procede de [Bingo Spinner de deltaknightone](https://freesound.org/people/deltaknightone/sounds/634197/) ([CC0](https://creativecommons.org/publicdomain/zero/1.0/)). Se adaptó el fragmento de 1,60 a 2,95 segundos a mono de 32 kHz con entrada y salida suaves.

Las referencias visuales revisadas incluyen la bola principal y el tablero de **Bingo en Casa**, el tablero agrupado de **Bingo Set** y la presentación de patrones de **bingo!!**. [Bingo en Casa](https://www.bingo.es/app-bingo-para-movil/) · [Bingo Set](https://www.littlebanditgames.com/bingo-set-manual/) · [bingo!!](https://mwm.ai/apps/bingo/981450944)

Priorizar las acciones del anfitrión en el sorteo y el marcado táctil en las tarjetas. Validar objetivos táctiles, tamaño de texto, contraste y TalkBack. Distinguir las casillas marcadas mediante forma o iconos además del color. [Accesibilidad en Flutter](https://docs.flutter.dev/ui/accessibility) · [Accesibilidad en Jetpack Compose](https://developer.android.com/develop/ui/compose/accessibility)
