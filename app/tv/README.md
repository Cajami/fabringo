# Fabringo TV

El móvil dirige el sorteo, conserva el historial y escanea las cartillas. La TV muestra el tablero y la verificación, reproduce el audio y confirma los eventos de la sala `tv1`. Necesita internet y un móvil anfitrión. El mando permite activar el sonido con OK, reintentar y salir con Atrás. Al pasar a segundo plano la app instalada cierra la sala. Al regresar se genera otro QR.

| Destino | Entrada | Distribución |
| --- | --- | --- |
| Navegador | `web/dist/index.html` | [Hosting](https://fabringo-55657.web.app/) |
| Chromecast | `web/dist/cast/index.html` | [Receptor publicado](https://fabringo-55657.web.app/cast/) |
| Android TV y Google TV | `android/` | Producción en revisión, paquete independiente `com.cajami.fabringotv` |
| LG webOS | `lg/appinfo.json` | IPK de pruebas 1.0.0 · Publicación en pausa |

En Android el mínimo inicial es API 29. En LG el objetivo de pruebas inicial es webOS 22 en adelante. Queda pendiente validar el IPK en un televisor LG. Las versiones de TV son independientes del móvil.

## Google Play TV 1.0.0 (1)

**Cambios en revisión** según Play Console, con última actualización el 31 de diciembre de 2026. El mismo AAB pasó de la prueba interna al envío de producción en el canal **Solo en Android TV**, con 178 países o regiones seleccionados. La aprobación y la disponibilidad pública siguen pendientes. El estado del móvil se mantiene por separado en el [resumen del proyecto](../../README.md#estado-del-proyecto).

La ficha en español latinoamericano utiliza la [política de privacidad de Fabringo TV](https://cajami.github.io/javiersoft-politicas-privacidad/fabringo-tv/). Se guardó con cuatro capturas de TV y el banner. Play Console también exigió dos capturas de teléfono o tablet y se reutilizaron las vistas del tablero y del resultado ganador. Revisar ese campo si Google solicita ajustes.

El directorio local `work/entregas/tv-1.0.0-1/` contiene el AAB firmado `FabringoTV-1.0.0-1.aab`, el icono de 512 × 512, el banner de 1280 × 720, el gráfico de 1024 × 500 y las capturas de Android TV 14. Los [textos de la ficha](android/play-store.md) indican que hace falta el móvil anfitrión.

Se verificaron el manifiesto de `com.cajami.fabringotv`, API mínima 29, objetivo 36, el requisito Leanback y la firma con el certificado de subida de Fabringo. SHA-256 del AAB: `F71E98315B65F7BB42C52E736D1E6D287CEF47655ECFD244F895CE1D16315979`. Lint de producción informó cuatro advertencias y cero errores.

Para regenerar el AAB, configura temporalmente `FABRINGO_SIGNING_PROPERTIES` como en la [guía de firma](../../README.md#release-para-google-play) y ejecuta desde la raíz `app/mobile/android/gradlew.bat -p app/tv/android --no-configuration-cache bundleRelease lintRelease`. Retira la variable al terminar. Verifica siempre la firma antes de copiar la salida de `app/tv/android/build/outputs/bundle/release/`. Sin propiedades de firma se genera un paquete sin firmar.

El icono y el logo de [brand](brand/) se generaron con IA a partir de los diseños de Fabringo. El navegador, Google Cast, Android TV y LG comparten el logo de Fabringo TV en la bienvenida, el tablero y la espera entre partidas. La pestaña del navegador usa el icono cuadrado de TV. El móvil conserva la marca Fabringo.

## Compilar desde la raíz

Usa las [herramientas y configuración de Firebase](../../firebase/README.md#configuración-local), incluido `work/firebase-config.local.json`. Los paquetes contienen la configuración web compilada. Conserva las salidas fuera de Git. El código, los gráficos y el SDK de Firebase se empaquetan localmente. Las voces y la música se descargan de Hosting. Android incluye el sonido del ánfora. LG también lo solicita a Hosting.

### Android TV

Usa JDK 21 y Android SDK 36. Se reutiliza el wrapper de Gradle del móvil. Gradle ejecuta la compilación del visor en `android/build/receiver` antes de empaquetar.

```powershell
npm.cmd ci --prefix app/tv/web --ignore-scripts
app/mobile/android/gradlew.bat -p app/tv/android assembleDebug lintDebug
```

La salida es `app/tv/android/build/outputs/apk/debug/FabringoTV-debug.apk`. Instala solo en el televisor de pruebas elegido con `adb -s <destino> install -r app/tv/android/build/outputs/apk/debug/FabringoTV-debug.apk`. El WebView resuelve la interfaz desde los recursos del APK bajo el origen HTTPS de Fabringo. La ruta interna `/installed/` no requiere publicar una página nueva.

### LG webOS

**Publicación en pausa.** Se conserva el proyecto para retomarlo cuando haya un televisor LG disponible. webOS 22 y posteriores son el objetivo de las pruebas. La compatibilidad sigue sin confirmar.

1. Preparar el televisor con [Developer Mode](https://webostv.developer.lge.com/develop/getting-started/developer-mode-app) y conectarlo a la misma red que la computadora.
2. Compilar e instalar el IPK. Antes de probar el audio, revisar el cambio pendiente de [Firebase Hosting](../../firebase/README.md).
3. Comprobar la vinculación por QR, el tablero, las voces con y sin música, la verificación de cartillas y la desconexión. Probar el foco, las flechas, OK, Atrás y el puntero en los controles disponibles. El móvil dirige la partida.
4. Preparar la ficha en [LG Seller Lounge](https://seller.lgappstv.com/), el recorrido de prueba desde el móvil y la [lista de comprobaciones de LG](https://webostv.developer.lge.com/distribute/app-self-checklist) con resultados reales antes de enviar a revisión.

Con la CLI de webOS TV 3.2.6 y el perfil TV, desde la raíz del repositorio ejecuta lo siguiente.

```powershell
npm.cmd --prefix app/tv/web run build:lg
ares-package.cmd app/tv/lg/build/app -o app/tv/lg/build
```

El resultado es `app/tv/lg/build/com.cajami.fabringotv_1.0.0_all.ipk`. Antes de probar audio en LG hay que desplegar la configuración de Hosting que permite leer OGG y WAV desde el origen local. Verifica la cabecera `Access-Control-Allow-Origin` del audio publicado. Los permisos de las salas privadas se mantienen en Realtime Database.

## Comprobaciones

**JVC 2K TV con Android TV 14.** Antes de incorporar la marca definitiva se instaló y abrió la APK de pruebas de Fabringo TV 1.0.0 (1). El autor confirmó que la vinculación con el móvil y la reproducción de audio funcionaron bien. Queda pendiente probar el receptor en un televisor LG con webOS.

En el emulador Android TV 14 (API 34, 1920 × 1080) se comprobó el arranque de la APK, la aparición del QR, su renovación al volver de Inicio y la salida con Atrás. Con la marca definitiva se capturaron la vinculación, el tablero y dos resultados de verificación en el emulador. En Chromium se probaron el visor instalado con audio remoto, el navegador y Cast simulado contra los emuladores de Firebase.

Las [pruebas locales](../../firebase/README.md#configuración-local) usan el proyecto demo. La compilación de demostración genera también `web/installed/` para probar el visor local con Chromium. Antes de cualquier despliegue vuelve a generar Hosting con `npm.cmd --prefix app/tv/web run build`.

En cada televisor prueba QR y código, canto sin duplicación en el móvil, música, mezcla, verificación de cartillas, segunda partida, Home y Atrás. Comprueba que el móvil recupera el audio y el historial y que al volver aparece otro código. Verifica la recuperación de un fallo de red con OK.
