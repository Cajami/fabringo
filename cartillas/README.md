# Cartillas impresas de Fabringo

## Estado y archivos

El alcance acordado es **200 cartillas únicas en total**, repartidas en dos lotes de 100. Ya están generadas las 200 [imágenes maestras](imagenes/) y los cuatro PDF locales. Los dos formatos de un lote contienen las mismas cartillas en el mismo orden. Para reunir las 200 se necesita una copia de cada lote. No hay que generar más imágenes para continuar con las pruebas.

| Lote | Series | A4 vertical, 4 por hoja | A4 horizontal, 2 por hoja |
| --- | --- | --- | --- |
| 1 | FAB-0000001 a FAB-0000100 | [25 páginas · 7,54 MB](pdfs/4-por-hoja/Fabringo-0000001-0000100.pdf) | [50 páginas · 7,57 MB](pdfs/2-por-hoja/Fabringo-0000001-0000100.pdf) |
| 2 | FAB-0000101 a FAB-0000200 | [25 páginas · 7,57 MB](pdfs/4-por-hoja/Fabringo-0000101-0000200.pdf) | [50 páginas · 7,60 MB](pdfs/2-por-hoja/Fabringo-0000101-0000200.pdf) |

Los cuatro PDF suman 30,28 MB y 150 páginas. Los PNG ocupan unos 207 MB. Usar los archivos de esta carpeta. Los bocetos y las pruebas antiguas de `work/` pueden tener la misma numeración con otros números y QR. Las primeras tres imágenes de la colección se conservaron al añadir las 197 restantes.

## Descargas públicas

| A4 | 001–100 | 101–200 |
| --- | --- | --- |
| 2 por hoja | [PDF 1](https://github.com/Cajami/fabringo/releases/download/cartillas-v1/Fabringo-001-100-2xA4.pdf) | [PDF 2](https://github.com/Cajami/fabringo/releases/download/cartillas-v1/Fabringo-101-200-2xA4.pdf) |
| 4 por hoja | [PDF 1](https://github.com/Cajami/fabringo/releases/download/cartillas-v1/Fabringo-001-100-4xA4.pdf) | [PDF 2](https://github.com/Cajami/fabringo/releases/download/cartillas-v1/Fabringo-101-200-4xA4.pdf) |

## Catálogo y diseño

El [catálogo](catalogo.json) conserva las asignaciones de los números de serie. Cada lote contiene 100 cartillas. Los lotes iniciales abarcan FAB-0000001 a FAB-0000100 y FAB-0000101 a FAB-0000200. La próxima serie comienza en FAB-0000201. Conservar el catálogo y las imágenes juntos al ampliar la colección.

Cada registro incluye su matriz, el texto del QR de 50 dígitos y la ruta del PNG. El centro libre vale 00. La unicidad se comprueba por el conjunto de 24 números, independientemente de su posición. Se permiten números individuales comunes entre cartillas.

Los números se sortean por columna en los rangos B 1–15, I 16–30, N 31–45, G 46–60 y O 61–75. El QR codifica la matriz por filas, dos dígitos por casilla, con corrección M y cuatro módulos de margen. El identificador FAB queda en el pie y en el catálogo, fuera del QR. [Formato de lectura de Fabringo](../README.md#formato-del-qr-para-75-bolas).

El diseño aprobado conserva el fondo blanco, el logo superior entre las bolas 28, 16, 2 y 29, los círculos de colores y el QR central ampliado. A la izquierda figura «JavierSoft · github.com/cajami» en vertical. El lateral derecho queda libre. El borde azul redondeado forma parte del PNG. El PDF añade las guías de corte.

## Comprobaciones realizadas

- Se validaron los 200 registros, los conjuntos de 24 números y los QR leídos de los PNG. Los originales tienen 2000 × 2800 píxeles, equivalentes a unos 423 ppp en 12 cm de ancho y 546 ppp en 9,3 cm.
- Se reconstruyeron las 400 imágenes incrustadas en los PDF y se compararon píxel por píxel con los PNG. Todas coincidieron. Se inspeccionó la distribución de la primera página de cada formato.
- Se renderizaron las 150 páginas en escala de grises con Poppler. ZXing leyó los 400 QR y el validador Android [decodeCardQr](../app/mobile/android/src/main/kotlin/com/fabringo/mobile/Game.kt) aceptó los datos correspondientes a cada registro. Estas comprobaciones fueron digitales. Las utilidades locales de esa revisión se usaron por separado del generador.

## Próximos pasos

1. Imprimir la página 1 del lote 1 en ambos formatos. Medir las cartillas, revisar la nitidez de números y QR, comprobar las guías y recortar. En el teléfono físico, importar las cartillas en Jugador y cotejarlas con Anfitrión. Comparar las series 1 y 2 entre tamaños. Si se importa la misma serie dos veces en una partida, se espera el aviso de duplicado.
2. Comprobar el envío desde un teléfono con las aplicaciones que vaya a usar el destinatario.

## Distribución y pruebas en Android

La función de descarga forma parte de [Fabringo móvil 0.1.18 (19)](../README.md#entrega-0118-para-google-play), en revisión en Google Play. Los cuatro PDF están publicados en [GitHub Releases](https://github.com/Cajami/fabringo/releases/tag/cartillas-v1). En Android 0.1.18, **Cartillas Bingo** consulta el [índice](https://github.com/Cajami/fabringo/releases/download/cartillas-v1/index.json) y conserva una copia local para el uso sin conexión. Se incluyen dos vistas previas en la app. Se obtienen de la primera página de cada tamaño del lote 1 con Poppler, usando `pdftoppm -f 1 -l 1 -singlefile -scale-to 1080 -png` y los nombres `print_2` y `print_4` en `app/mobile/android/src/main/res/drawable-nodpi`. Los PDF se descargan bajo demanda.
En el móvil de pruebas se verificaron las 50 páginas del primer lote de dos por hoja y las 25 páginas de ambos lotes de cuatro por hoja. Se comprobó que el PDF del segundo lote descargado desde GitHub coincide con el original. Las pruebas de compartir comprueban las acciones disponibles sin enviar mensajes.

El catálogo maestro [catalogo.json](catalogo.json) permanece en el repositorio. Ni el catálogo ni las descargas se publican en Firebase Hosting. Desde la raíz, ejecuta `node cartillas/herramientas/descargas.mjs` para preparar los PDF y el índice de lotes en `work/cartillas-release/`. Publica ambos formatos de cada lote nuevo en la versión estable `cartillas-v1`, comprueba las descargas y actualiza `index.json` al final. El índice solo contiene rangos y tamaños en bytes.

Para ampliar en el futuro, conservar las asignaciones actuales y comprobar los nuevos conjuntos contra todo el catálogo.

## Impresión

Elegir A4 al 100 % y desactivar el ajuste de escala del visor. Cada lote se ofrece en dos tamaños con los mismos números y códigos. Elegir uno de los formatos para evitar duplicar cartillas durante el juego.

| Carpeta | Orientación | Tamaño dentro del borde | Páginas por lote |
| --- | --- | --- | --- |
| [2-por-hoja](pdfs/2-por-hoja/) | Horizontal | 120 × 168 mm | 50 |
| [4-por-hoja](pdfs/4-por-hoja/) | Vertical | 93 × 130,2 mm | 25 |

Las guías dejan 3 mm de blanco alrededor del borde. Las líneas exteriores de la versión vertical quedan a 3 mm del borde izquierdo y derecho del papel y algunas impresoras pueden omitirlas. Probar una hoja antes de imprimir un lote completo.

## Reproducción desde la raíz del repositorio

Los PNG de 2000 × 2800 se conservan fuera de Android y del directorio web. El empaquetado local con Python, Pillow 13.0.0 y ReportLab 4.4.9 reutiliza regiones idénticas de las imágenes a resolución original. No hay despliegue automático.

Para reconstruir únicamente los PDF de los lotes completos con esas bibliotecas instaladas, ejecutar en PowerShell:

```powershell
python -B cartillas/herramientas/pdfs.py
```

Para verificar o ampliar el catálogo, usar Windows con Segoe UI, el logotipo del proyecto, Java 22.0.1 en PATH y ZXing core 3.5.3. El JDK de dibujo se eligió para reproducir exactamente las tres primeras imágenes. La compilación de Android sigue sus propios requisitos.

```powershell
$zxing = Get-ChildItem "$HOME/.gradle/caches/modules-2/files-2.1/com.google.zxing/core/3.5.3" -Recurse -Filter core-3.5.3.jar | Select-Object -First 1 -ExpandProperty FullName
python -B cartillas/herramientas/catalogo.py 200 $zxing
```

El argumento es el total deseado. El generador reserva los registros nuevos antes de dibujar y comprueba los PNG existentes sin sustituirlos. Si se interrumpe, repetir con el mismo total. Para ampliar, incrementar el total en múltiplos de 100, verificar las imágenes y volver a empaquetar los PDF.
