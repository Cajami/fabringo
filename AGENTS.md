# Fabringo

Para retomar el proyecto consulta [Estado del proyecto](README.md#estado-del-proyecto). Allí se indican las publicaciones confirmadas en Google Play, los envíos de móvil y TV y las comprobaciones pendientes. La guía de [TV y Google Cast](firebase/README.md) describe las salas, la configuración local y el despliegue.

## Estado y desarrollo móvil

- La aplicación de `app/mobile/android` usa Kotlin y Jetpack Compose. Para compilarla en Windows se usa JDK 21 y Android SDK 36. Las versiones del wrapper y de las dependencias están en `app/mobile/android/gradle/wrapper/gradle-wrapper.properties` y `app/mobile/android/build.gradle.kts`.
- **Jugador** permite generar o importar hasta diez cartillas de 75 bolas, marcar o desmarcar el mismo número en todas sin cambiar su orden y recuperar la partida local. En vertical se recorren en lista o en vista compacta con zoom y en horizontal en carrusel. Valida que el giro conserve las cartillas, las marcas y el QR abierto. **Anfitrión** permite configurar y dirigir el sorteo en vertical y horizontal. Verifica que el giro conserve el historial y la revisión del QR, que la pantalla permanezca encendida durante la partida y que las cuatro voces terminen cada canto antes de revelar otra bola. Para TV web, verifica la vinculación, el audio exclusivo y la vuelta al móvil. La prueba de reglas de Firebase se ejecuta con el emulador según firebase/README.md. Google Cast usa el receptor publicado de Fabringo.
- Para verificar cambios móviles, ejecuta desde `app/mobile/android` `./gradlew.bat assembleDebug lintDebug` y prueba los flujos afectados en el Android físico del usuario. Si usas una copia de prueba con un identificador distinto, conserva la instalación y los datos originales. En cambios puntuales ejecuta únicamente los escenarios afectados, sin recorrer funciones ajenas al cambio. Reserva la batería completa de pruebas para la preparación del AAB de Google Play.
- El pie de cada cartilla avisa desde cinco números pendientes y el estado completo se muestra en dorado. Cuenta un centro importado con número como casilla marcable y el centro libre como cubierto. Mantén legibles los números marcados y verifica el regreso al color de juego al quitar una marca.

- **Cartillas Bingo** descarga los PDF y el índice desde GitHub Releases. El catálogo maestro está en el repositorio. Consulta [Cartillas impresas](cartillas/README.md) antes de ampliar los lotes. Firebase Hosting sirve la TV, Cast y sus recursos.

## Receptores de TV

Consulta [Fabringo TV](app/tv/README.md) para compilar y probar los receptores. El visor de `app/tv/web` se comparte entre navegador, Cast, Android TV y LG webOS. Mantén las rutas públicas y el protocolo de salas compatibles. El móvil dirige el sorteo y escanea las cartillas.

## Publicación y documentación

- Gestiona por separado los paquetes de móvil y TV. Una prueba interna o un envío en revisión no confirman la publicación. Para TV revisa `app/tv/android/build.gradle.kts` y el canal **Solo en Android TV**. Para una nueva entrega móvil de Google Play, revisa `versionCode` y `versionName` en `app/mobile/android/build.gradle.kts`. El inicio muestra el `versionName` de la app instalada. Usa el flujo de firma local del README, verifica el manifiesto y la firma del AAB e indica su ruta exacta para la subida manual.
- Mantén la documentación del proyecto actualizada en el mismo cambio que modifique requisitos, instalación, arquitectura o flujos de móvil y TV.
- Verifica versiones, compatibilidad e instrucciones de Flutter y Android en sus fuentes oficiales cuando una decisión dependa de esos datos. Documenta las versiones que el proyecto haya probado.
- Mantén fuera de Git y de GitHub toda información sensible: llaves privadas y de firma Android, archivos de almacén de claves, contraseñas, tokens, claves de API, credenciales de cuentas de servicio de Google Play o Firebase, archivos de entorno reales y datos privados. Guarda los secretos en el entorno local o en un gestor de secretos. Los archivos de ejemplo deben contener únicamente valores ficticios.
- Antes de cada commit o push, revisa los nombres y el contenido de los archivos preparados, incluidos los que Git ya sigue. Si detectas un secreto, detén la publicación y retíralo del cambio sin mostrar su valor.
