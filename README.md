# Stone Video

Reproductor de video para Android con servidor MCP, hecho a partir de Stone 1.7.23.

- Pestañas: **♪ Música |** Videos · Shorts · Carpetas · VM · Géneros (de películas: terror, romance…).
- Siempre en modo Cine: volumen de 0 a 300 %.
- **Shorts**: videos verticales (alto > ancho) de hasta 10 min; si no se sabe el tamaño, los de menos de 1 min.
- **VM** (videos musicales) («video oficial», «lyric video»…, carpeta «Música», o con artista y duración de canción).
- Conexión IPC con Gateway Hub igual que Stone (servidor `stone-video`): sin puerto, relay ni tokens.
- **Video (1.0.0):** sigue donde lo dejaste en cada video, historial, deslizar a los lados para buscar (o cambiar de
  video, en Ajustes › Vídeo; ⏮ ⏭ siempre cambian), doble toque que suma ±10 s con pausa en el centro, zoom 1–4× con
  dos dedos, encuadre 16:9 y 4:3, velocidad 0,5–3,0×, «Pausar al terminar este», subtítulos .srt/.vtt/.ass/.ssa
  (junto al video o importados, máximo 5 MB), pista de audio, ordenar por fecha de añadido, guía de gestos, carpeta
  privada con PIN y carpetas visibles. Detalle en `CHANGELOG.md`; lo que falta, en `ROADMAP.md`.
- **Carpeta privada:** saca videos de la biblioteca de Stone Video y de lo que ve Arka; dentro de la app solo se abren
  con un PIN (guardado solo como hash con sal). **No es cifrado:** los archivos no se mueven ni se borran, otras apps
  y los gestores de archivos los siguen viendo, y el PIN protege lo mismo que el bloqueo de pantalla del teléfono
  («Olvidé el PIN» pide ese bloqueo, o espera 24 h si no hay). No tiene herramienta MCP, a propósito.
- APK: `android-native/StoneVideo-<versión>.apk`. Se instala junto a Stone.
- **De 0.8.4 a 1.0.0 hay que desinstalar una vez:** la 1.0.0 está firmada con otra clave de depuración. Se pierden los
  datos de la app (listas, favoritos, contadores, papelera de la app, ajustes y Personalizado, carpeta elegida y el interruptor de la
  Conexión IPC); los videos y la música del teléfono no se tocan.
