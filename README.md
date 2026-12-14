# AETHERIUM-MOTD 0.5.0

Plugin independiente para Paper 1.21.4 y Java 21.

## Funciones
- Editor en el juego para cambiar, agregar y eliminar líneas del MOTD.
- Editor de plantillas globales y específicas del perfil, sin abrir `config.yml`.
- MiniMessage: colores HEX, gradientes, negrita, cursiva, subrayado, tachado y decoraciones.
- Plantillas reutilizables con marcadores como `{{title}}`, `{{ornament}}` y `{{motto}}`.
- Gestión de perfiles desde el juego: crear copias y eliminar perfiles no activos.
- Emojis Unicode y alias configurables como `:star:`, `:crown:` y `:sword:`.
- Componentes MOTD preparados al cargar/recargar la configuración para evitar parsearlos en cada ping.
- Si una línea contiene MiniMessage inválido, se registra una advertencia y se muestra como texto plano.
- No impone un límite artificial de caracteres en la configuración ni recorta las líneas.

## Editor desde el juego

Los comandos guardan los cambios directamente en la configuración y actualizan la vista previa sin reiniciar:

```text
/amotd line set 1 <MiniMessage...>
/amotd line add <MiniMessage...>
/amotd line remove 2

/amotd template set title <MiniMessage...>
/amotd template set-profile title <MiniMessage...>
/amotd template delete title
/amotd template delete-profile title

/amotd preview
```

Ejemplos:

```text
/amotd line set 1 <gradient:#7542A8:#E8C76F>༺ AETHERIUM ༻</gradient>
/amotd template set motto <gradient:#B987D0:#F3D45F>Los dioses también pueden caer</gradient>
/amotd line add <#E8C76F>✦ Bienvenido a AETHERIUM ✦</#E8C76F>
```

Los números de línea comienzan en 1. Las plantillas globales se comparten entre perfiles; las plantillas específicas solo afectan al perfil activo. Al usar `set-profile`, la plantilla local tiene prioridad sobre la global con el mismo nombre.

## Perfiles
- `/amotd profiles`: lista perfiles.
- `/amotd profile <nombre>`: activa un perfil.
- `/amotd profile create <nombre>`: crea una copia del perfil activo.
- `/amotd profile delete <nombre>`: elimina un perfil que no esté activo. El perfil `celestial` está protegido.

## Otros comandos
- `/amotd help`: ayuda.
- `/amotd preview`: vista previa en el chat.
- `/amotd reload`: recarga `config.yml`.
- `/amotd info`: información del plugin.

Permiso de administración: `aetherium.motd.admin`. Los permisos `aetherium.motd.reload` y `aetherium.motd.preview` funcionan de forma independiente.

## Compilar
Requiere JDK 21 y Gradle. Las pruebas unitarias se ejecutan con `gradle test`; la compilación completa usa:
```bash
gradle clean build
```
El JAR se genera en `build/libs/AETHERIUM-MOTD-0.5.0.jar`.

## Instalar
1. Copia el JAR en la carpeta `plugins` del servidor Paper 1.21.4.
2. Inicia el servidor para generar `plugins/AETHERIUM-MOTD/config.yml`.
3. Administra las líneas y plantillas con `/amotd` o edita la configuración.
4. Usa `/amotd preview` para revisar el resultado.

## Límites reales
El plugin no aplica truncamiento propio, pero no puede eliminar los límites del protocolo Minecraft ni el espacio visual de la lista de servidores. El cliente puede recortar textos largos; algunos emojis dependen de la fuente instalada y pueden mostrarse como tofu/cuadrados. El MOTD no admite imágenes ni animación real.


## Marcadores dinámicos 0.5.0

Estos marcadores se resuelven en cada ping de la lista de servidores, por lo que reflejan el estado actual sin reiniciar el plugin:

| Marcador | Valor |
|---|---|
| `{{online}}` | Jugadores conectados |
| `{{max_players}}` | Capacidad máxima |
| `{{world_count}}` | Mundos actualmente cargados |
| `{{server_version}}` | Versión de Minecraft del servidor |
| `{{core_status}}` | `online` u `offline` según AETHERIUM-CORE |
| `{{worlds_status}}` | `online` u `offline` según AETHERIUM-WORLDS |

Los marcadores desconocidos se conservan literalmente. CORE y WORLDS son dependencias opcionales: MOTD sigue funcionando sin ellos y muestra `offline` en sus indicadores. Los valores de estado indican presencia/habilitación del plugin, no certifican la salud interna de todos sus módulos.
