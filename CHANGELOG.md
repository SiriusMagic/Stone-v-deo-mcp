# Stone Video 1.0.0 (versionCode 17)

> **Hace falta desinstalar una vez.** Esta APK está firmada con otra clave de depuración que la 0.8.4 (el entorno de
> compilación cambió), así que Android no la deja instalar encima. Desinstala Stone Video 0.8.4 y luego instala la 1.0.0.
> **Se pierde lo guardado dentro de la app:** listas, favoritos, contadores de reproducción, papelera de Stone Video,
> ajustes y Personalizado, la carpeta elegida para escanear y el interruptor de Conexión IPC con Gateway Hub (hay que
> volver a encenderlo). **Tus videos y tu música no se tocan**: siguen en el teléfono y se vuelven a encontrar al escanear.

Entre paréntesis, la frase de ejemplo para Arka y la herramienta MCP de cada función.

- **Seguir donde lo dejaste, por video:** cada video de 1 min o más vuelve a empezar donde se quedó, con el aviso
  «Seguías en 12:34» y «Desde el inicio». No se recuerda si apenas empezó (menos de 8 s) ni si casi terminó (quedan
  menos de 25 s, o el 4 % en películas largas). *(«¿Dónde me quedé en la película?» → `video_resume_position`)*
- **Historial de videos** en Ajustes › Vídeo: lo visto, del más reciente al más antiguo, con fecha, hasta dónde llegó
  y «Borrar historial» (pide confirmar; no toca los videos). *(«¿Qué videos vi ayer?» → `video_history`)*
- **Deslizar a los lados para buscar:** arrastra en horizontal y aparece cuánto avanzas y a qué minuto llegas; se aplica
  al soltar. Una pantalla de ancho recorre la quinta parte del video (mínimo 20 s, máximo 6 min). **Cambiar de video**
  sigue en los botones ⏮ ⏭ de los controles, y en Ajustes › Vídeo › «Deslizar a los lados» puedes volver a «Cambiar de
  video». *(«Adelanta dos minutos» → `player_seek_by`; «Que deslizar cambie de video» → `video_set_swipe_mode`)*
- **Doble toque que suma:** en el 36 % izquierdo retrocede y en el 36 % derecho avanza 10 s; cada toque más en el mismo
  lado (en menos de 0,75 s) suma otros 10 s y se ve el total («+30 s»). En el centro, pausa o sigue. *(`player_seek_by`)*
- **Zoom con dos dedos (1× a 4×)** y, ampliado, arrastrar mueve la imagen sin salirse de ella. Un aviso arriba dice el
  zoom; tocarlo vuelve a 1×. Cada video nuevo empieza en 1×. *(«Haz zoom al doble» → `video_set_zoom`)*
- **Encuadre 16:9 y 4:3:** marcos fijos, centrados, además de Automático, Original, Llenar y Estirar (en ⋮ y en
  Ajustes › Vídeo). *(«Pon el video en 4:3» → `video_set_scale` con `16_9` o `4_3`)*
- **Velocidad de 0,5× a 3,0×** en pasos de 0,1: deslizador y accesos rápidos (0,5 · 0,8 · Normal · 1,2 · 1,5 · 2 · 2,5 ·
  3). *(«Pon la velocidad a 2,5» → `player_set_speed`)*
- **«Pausar al terminar este»** en ⋮ › Reproducción: se pausa una vez cuando acaba lo que suena, en vez de pasar al
  siguiente. *(«Pausa cuando acabe este video» → `player_pause_after_current`)*
- **Subtítulos de archivo (.srt, .vtt, .ass, .ssa):** ⋮ › Subtítulos lista los de dentro del video, los archivos con el
  mismo nombre junto a él («Peli.srt», «Peli.es.vtt») y «Importar archivo…» con el selector de Android. El archivo
  elegido se recuerda para ese video. En Android 13+ Android suele ocultar a las apps los archivos que no son
  multimedia, así que la búsqueda por nombre puede no encontrar nada: «Importar» siempre funciona. El archivo se lee
  una vez (máximo 5 MB; si pesa más, lo dice), se entiende en UTF-8, UTF-16 con BOM o Latin-1, y se guarda una copia en
  UTF-8 dentro de la app: Stone Video no se queda con permiso permanente sobre el original (si tenía uno, lo devuelve)
  y borra la copia anterior al cambiar o quitar el subtítulo.
  *(«¿Qué subtítulos tiene?» → `video_subtitles`; «Pon los subtítulos del archivo» → `video_set_subtitle`)*
- **Carpeta privada con PIN** (Ajustes › Biblioteca › Carpeta privada; ⋮ › Mover a carpeta privada): el video sale de
  la biblioteca, de las listas, del historial y de todo lo que ve Arka; dentro de Stone Video solo se abre desde la
  carpeta privada con el PIN (4 a 8 cifras). **No es cifrado ni lo esconde del teléfono:** los archivos se quedan donde
  están (no se mueven, no se renombran, nada se borra), la galería, otras apps y los gestores de archivos los siguen
  viendo, y el PIN solo protege tanto como el bloqueo de pantalla del teléfono. Se avisa al crear el PIN. El PIN no se
  guarda: solo un hash PBKDF2 con sal; tras 5 fallos hay que esperar (30 s, luego el doble, hasta 10 min). La espera se
  mide con el tiempo desde que se encendió el teléfono, así que cambiar la hora no la acorta; si se reinicia, la espera
  vuelve a empezar. **«Olvidé el PIN»** pide primero el bloqueo de pantalla del teléfono (la pantalla de Android para
  confirmar el PIN, patrón o huella); si el teléfono no tiene bloqueo, empieza una espera de 24 h que se ve y se puede
  cancelar, y solo al acabar deja borrar el PIN (los videos vuelven a la biblioteca). Mientras suena un video privado,
  la notificación, la pantalla de bloqueo y el widget dicen «Video privado», sin título ni portada; al marcar privado un
  video que está en la cola se cambia al momento, y al pasar a otro video (o al acabar el privado) los privados salen
  de la cola y nunca se guardan en la cola recordada. Al volverse privado se borran sus imágenes de la memoria (Stone
  Video no guarda miniaturas en disco) y cualquier rastro suyo en el registro de actividad de los agentes. La carpeta
  privada y su PIN no salen en capturas ni en grabaciones (FLAG_SECURE) y el informe de errores no hace captura ahí.
  *Sin herramienta MCP ni intención en Arka, a propósito: un agente nunca lista, abre, desbloquea ni nombra un video
  privado, ni ve el PIN. Si suena uno, `player_state` y `player_queue` dicen `private: true` sin título ni id.*
- **Carpetas visibles** (Ajustes › Biblioteca): apaga una carpeta y sus videos salen de la biblioteca (los archivos se
  quedan). *(«Oculta la carpeta de WhatsApp» → `library_hide_folder`; «¿Qué carpetas tengo ocultas?» →
  `library_hidden_folders`)*
- **Diseño propio del reproductor:** el brillo y el volumen se ven en una cápsula horizontal arriba (icono, barra y
  número) en lugar de una columna alta a un lado; la cabecera del menú ⋮ dice «duración · ancho × alto» y el menú va en
  tres grupos propios: Imagen y sonido (subtítulos, audio, encuadre, velocidad), Reproducción (modo, pausar al terminar,
  ventana flotante) y Archivo (información, carpeta privada, borrar). Mantener pulsado muestra «2×». Los toques que
  empiezan en el borde de la pantalla se dejan al gesto atrás de Android.
- **Pista de audio también para Arka** (en el teléfono sigue en ⋮ › Audio): elegir idioma o comentario. *(«Pon el audio en inglés» → `video_audio_tracks` y
  `video_set_audio_track`)*
- **Ordenar por fecha de añadido** (Biblioteca › Ordenar): lo último que Android indexó primero; en carpetas elegidas
  a mano, por la fecha del archivo. *(«Ordena por lo último añadido» → `library_sort` con `date_added`)*
- **Bloqueo táctil de verdad:** con el candado puesto, ningún gesto sobre la imagen hace nada (ni tocar, ni deslizar,
  ni mantener, ni pellizcar); solo funciona el candado.
- **Guía de gestos:** la primera vez que se abre un video aparece una tarjeta con los gestos; «Entendido» la cierra para
  siempre. *Sin herramienta MCP: es una ayuda de una sola vez.*
- `stone_help` encuentra las herramientas nuevas por categoría (player, video, library).

**Sin probar en un teléfono real** (solo pruebas automáticas y compilación): los gestos (deslizar, doble toque, zoom y
movimiento con dos dedos), el zoom sobre la vista del reproductor, «Pausar al terminar este», la búsqueda de
subtítulos por nombre y que se vean, el aviso de reanudar y las pantallas nuevas, la pantalla de Android para confirmar
el bloqueo y la espera de 24 h, que la notificación, la pantalla de bloqueo y el widget digan «Video privado», que
FLAG_SECURE tape la carpeta privada en capturas, la conversión de subtítulos con archivos reales, la pista de audio, el
orden por fecha de añadido y la guía de gestos. El bloqueo táctil está probado con toques simulados (deslizar en las
dos direcciones); el zoom y mantener pulsado no se pudieron simular en la prueba.

# Stone Video 0.8.4: estados y errores

- **Biblioteca vacía que dice qué hacer:** Música y Videos explican qué va ahí y traen el botón «Agregar música» /
  «Agregar videos»; una búsqueda sin resultados lo dice y sugiere otras palabras (en Videos ya no dice «No hay videos»).
- **Silueta de carga:** al abrir, mientras se lee el índice o se busca por primera vez, la biblioteca muestra la forma
  de la lista o de la cuadrícula en vez de quedar en blanco o decir «No hay videos todavía».
- **Si falla la búsqueda de archivos:** sin biblioteca, la pestaña muestra qué pasó con «Reintentar» y «Agregar…»; con
  biblioteca, la línea roja de arriba trae «Reintentar». En Carpetas y Géneros sin videos ya no queda la lista en blanco.
- **Errores junto al campo:** en Editar etiquetas y Editar información de video, borrar el nombre o escribir una fecha
  que no es AAAA o AAAA-MM-DD avisa bajo el campo y no deja guardar; el color Hex de Personalizado dice cómo escribirlo.
- **Buscar letras y Completar etiquetas:** silueta mientras buscan, franja «Sin conexión» arriba cuando no hay internet
  y, si fallan, el motivo con «Volver» y «Reintentar». El navegador de letras también tiene la franja y «Reintentar».
- Si la portada elegida en Completar etiquetas no se puede descargar, el editor lo dice (antes no pasaba nada).
- Sin herramienta MCP nueva: son estados de pantalla, no cambian qué se puede hacer.

# Stone Video 0.8.3

- **Temas suaves:** los temas beige y taupe pierden el azul y el acento pasa a un dorado apagado, más descansado a la vista.
- Sin herramienta MCP nueva: es solo color.

# Stone Video 0.8.2

- **Barra de carga nueva** al abrir la biblioteca: segmentos que se van fijando con un pulso por delante; se llena
  despacio y no pasa del 90 % hasta que termina de buscar.
- **Favorito con estallido:** el corazón del reproductor rebota al marcarlo y suelta corazoncitos.
- Sin herramienta MCP nueva: es solo dibujo (Favorito ya tenía la suya).

# Cambios de Stone Video

## 0.8.1 (versionCode 13)
- **Seleccionar se ve más claro:** al mantener pulsado un video, cada miniatura muestra un círculo arriba a la
  izquierda; al marcarla, su esquina se curva alrededor del check con el borde del acento (como en Stone). En la
  cuadrícula, en la lista (check más pequeño, a la medida de la miniatura) y en las carátulas grandes de música.
- Sin herramienta MCP ni intención en Arka: es solo dibujo, no cambia qué se puede hacer.

## 0.8.0 (versionCode 12)
- **Conexión IPC con Gateway Hub:** Stone Video ya no abre el puerto 8766 ni usa el relay ni tokens. Sus herramientas solo
  llegan a Arka (Gateway Hub) por IPC nativo de Android firmado, como Stone 1.8.0. En Ajustes › «Conexión IPC con Gateway
  Hub» hay un interruptor (apagado de fábrica), «Ir al Hub» y las últimas llamadas (nunca argumentos ni respuestas).
- Si algo deja de funcionar con Arka, enciende el interruptor: los tokens y el enlace público anteriores ya no sirven.
- Privacidad y términos explican la nueva conexión.

## 0.7.0 (versionCode 11)
- **Solo el hub:** el Modo MCP (puerto 8766, solo en el teléfono) responde únicamente a lo que llega por el relay, es
  decir, al hub. Otra app del teléfono que llame directo recibe «no permitido», aunque tenga un token.
- **Historial de accesos del Modo MCP:** quién intentó usar Stone Video (dirección, respuesta y herramienta; nunca el
  token ni los argumentos), las últimas 200, solo en el teléfono. Se ve en Arka › MCP › Puertos, con aviso si alguien
  insiste.

## 0.6.0 (versionCode 10)
- **El Modo MCP lo controla Arka**: se quita la pantalla «Modo MCP» (Activar MCP, Redireccionar a Hub, Crear token, tokens,
  Actividad y Analítica). Activarlo, permitirlo en local para Lucía y crear tokens se hace en **Arka › MCP**; Ajustes ›
  Modo MCP solo muestra el estado y «Abrir Arka». Si ya estaba conectada al hub, sigue con el mismo enlace; los tokens
  LLM y Hub creados aquí dejan de funcionar (créalos en Arka).
- Lucía usa las herramientas en el teléfono aunque el enlace público esté apagado; lo decide «Permitir MCP local» en Arka.
- App más ligera: 5,11 MB → 5,02 MB.

## 0.5.1 (versionCode 9)
- **Sin el Pingüino**: quedan Nutria (ahora la de fábrica), Corderito, Foca, Panda rojo y Gatito, todas del mismo tamaño.
  Si tenías el Pingüino o la Nutria, pasa sola a la Nutria.

## 0.5.0 (versionCode 8)
- **Mascotas nuevas**: Pingüino (la de fábrica), Nutria, Corderito, Foca, Panda rojo y Gatito, con sus auriculares. Se ven
  dentro de la app y como icono de inicio (Personalizado › Mascota e icono de inicio, ahora en dos filas de tres).
- Se quitan las anteriores (Panda, Koala y Zorro). Si tenías una elegida, pasa sola a la nueva que ocupa su lugar
  (Panda → Panda rojo, Koala → Nutria, Zorro → Gatito).

## 0.4.3 (versionCode 7)
- Lucía (Gateway Hub) puede usar las herramientas de Stone Video en el teléfono, sin internet, mientras «Redireccionar a
  Hub» esté activado (las mismas reglas que por MCP).

## 0.4.2 (versionCode 6)
- En Gateway Hub, Stone Video es ahora su propio módulo (`video_`) en vez de compartir `music_` con Stone: las dos se
  vinculan a la vez sin pisarse.
- **Conectar todas** (Gateway Hub 0.0.21): con un toque en el Hub se activa aquí «Redireccionar a Hub» y queda vinculada.

## 0.4.1 (versionCode 5)
- Arreglado «No se pudo iniciar» en Modo MCP: Stone Video usaba el mismo puerto interno que Stone (8765), así que con
  Stone abierta no podía arrancar. Ahora usa el 8766 y las dos funcionan a la vez. Una prueba lo comprueba.

## 0.4.0 (versionCode 4)
- Los tokens nuevos del Modo MCP empiezan por **`stv_`** (antes `stn_`, el de Stone): Gateway Hub reconoce cada app por
  su prefijo y los confundía. Los tokens ya creados siguen funcionando; para vincular con el hub, crea uno nuevo.

## 0.3.0 (versionCode 3)
- La pestaña «MV» pasa a llamarse **VM** (videos musicales) en español.
- **Fuera Playlists:** la pestaña y las opciones «Añadir a playlist» del reproductor, del menú del video y de la
  selección. Pestañas: ♪ Música | Videos · Shorts · Carpetas · VM · Géneros.

## 0.2.0 (versionCode 2)
- Pestañas: **♪ Música** primero, con un separador, y luego Videos · Shorts · Carpetas · Playlists · MV · **Géneros**.
- **Géneros** ahora agrupa videos por su género (terror, romance…): el que pongas en «Editar información de video» o
  el que Android ya conozca. Los videos sin género van juntos al final.
- Fuera Artistas y Álbumes (y tocar el artista en el reproductor ya no lleva a ellos).
- Fuera de Ajustes: Reproducción, Niveles de audio y Temporizador para dormir (también del menú del reproductor y de los
  accesos rápidos). Las herramientas MCP para cambiar el modo y los niveles de audio también se quitaron.
- **Siempre en modo Cine:** volumen de 0 a 300 % y aceleración completa, como el modo Cine de Stone.

## 0.1.0 (versionCode 1)
- Nace como copia de Stone 1.7.23, con id propio (`com.zirakusa.stone.video`) y nombre «Stone Video».
- Abre en **Videos**. Pestañas nuevas **Shorts** (cuadrícula de tarjetas verticales) y **MV**; **Carpetas** ahora
  muestra carpetas de videos.
- Pestañas con letra grande y barra de acento bajo la activa.
- El escaneo guarda ancho y alto de cada video (con su rotación) para reconocer los verticales.
- El servidor MCP se presenta como `stone-video`.
