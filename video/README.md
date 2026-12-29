# Fabringo · Campaña de lanzamiento de 0.1.16

La primera publicación combina [la historia del bingo familiar](01-Novedades.txt) y [el B14](Fabringo-B14.png). La imagen 4:5 es una recreación de las dos fotos del autor con ImageGen. Sirve para ilustrar la experiencia. Los detalles pequeños de la interfaz pueden variar respecto al producto.

Para la segunda publicación, usa [el anuncio completo de 60 segundos](Fabringo.mp4), [su texto](02-Video.txt) y la [portada](Portada.jpg). El [corte de 26,9 segundos](Fabringo-TV.mp4) y la [versión breve del texto](02-Video-breve.txt) se centran en TV y Chromecast. Si la publicación admite enlaces, usa la [ficha de Google Play](https://play.google.com/store/apps/details?id=com.cajami.fabringo). Donde el enlace quede como texto, basta con «Busca Fabringo en Google Play».

Para compartir el video completo por WhatsApp, copia el [mensaje para contactos](03-WhatsApp.txt). Los asteriscos marcan la negrita en WhatsApp. El envío queda a cargo del autor.

El máster incluye texto en pantalla. [Fabringo.srt](Fabringo.srt) contiene la locución completa para accesibilidad. Evita mostrar dos capas de subtítulos simultáneamente.

## Seguimiento de TikTok

El autor recibió «Infracción de las Normas de la comunidad» al intentar publicar el anuncio de 60 segundos. Presentó una apelación. Falta conocer la respuesta y la categoría exacta. No se ha confirmado qué descripción ni qué opciones de publicación usó. Tampoco consta que se haya probado el corte breve en TikTok.

1. Revisar la respuesta en las notificaciones de la cuenta y guardar el motivo exacto antes de modificar el video.
2. Si TikTok menciona juegos de azar, explicar que Fabringo organiza partidas familiares sin apuestas ni premios monetarios. La coincidencia visual con juegos de azar es solo una hipótesis.
3. Comprobar los avisos de [promoción de marca propia](https://support.tiktok.com/es/business-and-creator/creator-and-business-accounts/promoting-a-brand-product-or-service), [contenido generado por IA](https://support.tiktok.com/es/using-tiktok/creating-videos/ai-generated-content) y [uso comercial de música](https://support.tiktok.com/es/business-and-creator/creator-and-business-accounts/commercial-use-of-music-on-tiktok). El anuncio incluye voz sintética, una recreación fotográfica e instrumental original.
4. Si se decide hacer otra edición, conservar el máster y trabajar en una copia. Se propuso abrir con una reunión familiar y aclarar «Sin apuestas ni premios monetarios». Esa edición todavía no se ha producido.

## Materiales y edición

Consulta el [guion por fotogramas](composicion/SPEC.md) y la [revisión de las exportaciones](composicion/REVIEW.md). Ambos videos son verticales de 1080 × 1920 a 30 fps.

- HyperFrames 0.8.228, GSAP 3.15.0 y FFmpeg. El proyecto usa la tipografía DM Sans con su licencia y el distintivo de Google Play del material de ArtuDesk.
- Las capturas de la app y del visor se combinan con Fabri, la foto original del inicio de Cast y la recreación del B14. Los recuadros animados sobre el 29 ilustran el marcado simultáneo.
- Sound generó la voz latina y el instrumental. Se combinaron dos tomas de la misma voz para mejorar la dicción. La mezcla estéreo está en `composicion/assets/mezcla.wav`. Las tomas independientes se conservan localmente en `work/promo`.
- Para volver a exportar, entra en `video/composicion`, ejecuta `npm install`, `npm run check` y `npm run render`. Para cambiar tiempos y textos, edita `escenas.cjs` y ejecuta `node escenas.cjs` antes de comprobar la composición. Este paso regenera el HTML y el SRT. El diseño se ajusta en `style.css`.
- Para generar el corte de TV desde el máster a 30 fps, ejecuta `pwsh -File video/corte.ps1` desde la raíz. Revisa los puntos de corte si cambia la duración de alguna escena.

