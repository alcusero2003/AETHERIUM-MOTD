# AETHERIUM-MOTD 0.2.0

Plugin independiente para Paper 1.21.4 y Java 21.

## Funciones
- MiniMessage: colores HEX, gradientes, negrita, cursiva, subrayado, tachado y decoraciones.
- Emojis Unicode y alias configurables como `:star:`, `:crown:` y `:sword:`.
- Cuatro perfiles iniciales y perfiles adicionales editables desde `config.yml`.
- Cambio de perfil en caliente, listado de perfiles y autocompletado.
- Componentes MOTD preparados al cargar/recargar la configuración para evitar parsearlos en cada ping.
- Si una línea contiene MiniMessage inválido, se registra una advertencia y se muestra como texto plano, sin romper la respuesta del servidor.
- No impone un límite artificial de caracteres en la configuración ni recorta las líneas.

## Comandos
- `/aetheriummotd help`: ayuda.
- `/aetheriummotd profiles`: lista los perfiles configurados.
- `/aetheriummotd profile <nombre>`: cambia de perfil y guarda la selección.
- `/aetheriummotd preview`: vista previa en el chat.
- `/aetheriummotd reload`: recarga `config.yml`.
- `/aetheriummotd info`: información del plugin.

Permiso general: `aetherium.motd.admin`. Permisos adicionales: `aetherium.motd.reload` y `aetherium.motd.preview`.

## Compilar
Requiere JDK 21 y Gradle:
```bash
gradle clean build
```
El JAR se genera en `build/libs/AETHERIUM-MOTD-0.2.0.jar`.

## Instalar
1. Copia el JAR en la carpeta `plugins` del servidor Paper 1.21.4.
2. Inicia el servidor para generar `plugins/AETHERIUM-MOTD/config.yml`.
3. Edita perfiles y líneas.
4. Ejecuta `/aetheriummotd reload`.

## Formato
Se usa MiniMessage. Ejemplo:
```yaml
- "<gradient:#7542A8:#B987D0>༺ AETHERIUM ༻</gradient> <#E8C76F>✦</#E8C76F>"
```
Documentación: https://docs.advntr.dev/minimessage/format.html

## Límites reales
El plugin no aplica truncamiento propio, pero no puede eliminar los límites del protocolo Minecraft ni el espacio visual de la lista de servidores. El cliente puede recortar textos largos; algunos emojis dependen de la fuente instalada y pueden mostrarse como tofu/cuadrados. El MOTD no admite imágenes ni animación real.
