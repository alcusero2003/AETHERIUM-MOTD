# AETHERIUM-MOTD 0.3.0

Plugin independiente para Paper 1.21.4 y Java 21.

## Funciones
- MiniMessage: colores HEX, gradientes, negrita, cursiva, subrayado, tachado y decoraciones.
- Plantillas reutilizables con marcadores como `{{title}}`, `{{ornament}}` y `{{motto}}`.
- Plantillas globales y sobrescrituras específicas por perfil.
- Gestión de perfiles desde el juego: crear copias y eliminar perfiles no activos.
- Emojis Unicode y alias configurables como `:star:`, `:crown:` y `:sword:`.
- Perfiles editables desde `config.yml`, cambio en caliente, listado y autocompletado.
- Componentes MOTD preparados al cargar/recargar la configuración para evitar parsearlos en cada ping.
- Si una línea contiene MiniMessage inválido, se registra una advertencia y se muestra como texto plano, sin romper la respuesta del servidor.
- No impone un límite artificial de caracteres en la configuración ni recorta las líneas.

## Plantillas
Define estilos una sola vez en la sección global `templates` y reutilízalos en las líneas:

```yaml
templates:
  title: "<gradient:#7542A8:#B987D0>༺ AETHERIUM ༻</gradient>"
  ornament: "<gradient:#7542A8:#E8C76F>✧━━━━✦━━━━✧</gradient>"
  motto: "<gradient:#B987D0:#F3D45F>Los dioses también pueden caer</gradient>"

profiles:
  celestial:
    lines:
      - "{{ornament}} {{title}} {{ornament}}"
      - "{{motto}}"
```

Puedes crear nombres propios con letras, números, guion y guion bajo. Las plantillas admiten MiniMessage y alias de emojis. Un perfil puede definir su propia sección `templates`; sus valores reemplazan los globales con el mismo nombre. Las plantillas se expanden una sola vez para evitar referencias circulares.

## Comandos
- `/amotd help`: ayuda.
- `/amotd profiles`: lista perfiles.
- `/amotd profile <nombre>`: activa un perfil.
- `/amotd profile create <nombre>`: crea una copia del perfil activo.
- `/amotd profile delete <nombre>`: elimina un perfil que no esté activo. El perfil `celestial` está protegido.
- `/amotd preview`: vista previa en el chat.
- `/amotd reload`: recarga `config.yml`.
- `/amotd info`: información del plugin.

Permiso general: `aetherium.motd.admin`. Permisos adicionales: `aetherium.motd.reload` y `aetherium.motd.preview`.

## Compilar
Requiere JDK 21 y Gradle:
```bash
gradle clean build
```
El JAR se genera en `build/libs/AETHERIUM-MOTD-0.3.0.jar`.

## Instalar
1. Copia el JAR en la carpeta `plugins` del servidor Paper 1.21.4.
2. Inicia el servidor para generar `plugins/AETHERIUM-MOTD/config.yml`.
3. Edita perfiles, plantillas y líneas.
4. Ejecuta `/amotd reload`.

## Límites reales
El plugin no aplica truncamiento propio, pero no puede eliminar los límites del protocolo Minecraft ni el espacio visual de la lista de servidores. El cliente puede recortar textos largos; algunos emojis dependen de la fuente instalada y pueden mostrarse como tofu/cuadrados. El MOTD no admite imágenes ni animación real.
