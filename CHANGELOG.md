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
