# AETHERIUM-MOTD 0.6.0

Plugin Paper 26.4.1 · Java 25. Mantiene el editor, perfiles, plantillas MiniMessage, alias Unicode y marcadores de 0.5.0, y agrega herramientas para administrar la presentación del servidor desde el juego.

## Funciones 0.7.1
- Rotación secuencial o aleatoria sin repetición inmediata, configurable por intervalos; la selección aleatoria se mantiene por ventana para que no parpadee entre pings.\n- Programación por día y franja horaria, con zona horaria configurable y diseños especiales durante eventos.
- Rotación de iconos desde `plugins/AETHERIUM-MOTD/icons/` (PNG 64x64 recomendado); la carpeta se vuelve a revisar cada 30 segundos para detectar altas o bajas sin reiniciar.
- Efectos de color: celestial, demonic, astral, aurora e imperial.
- Modo mantenimiento con mensaje MiniMessage propio.
- Eventos con nombre y cuenta regresiva ISO-8601.
- Marcadores dinámicos: `%online%`, `%max_players%`, `%world_count%`, `%server_version%`, `%tps%`, `%tps_5m%`, `%tps_15m%`, `%uptime%`, `%ram_used%`, `%ram_max%`, `%worlds_list%`, `%worlds_players%`, `%modules_status%`, `%event%`, `%countdown%`, `%server_status%`, `%maintenance_reason%`, `%maintenance_eta%`, `%core_status%`, `%worlds_status%`, `%characters_status%`, `%divinidades_status%`.
- Copias de seguridad automáticas al crear una copia manual, retención configurable y restauración de la última copia.
- Integración opcional con CORE, WORLDS, CHARACTERS y DIVINIDADES: detección por nombre de plugin, sin dependencias obligatorias ni fallos si faltan.\n- Panel administrativo visual dentro del juego (`/amotd gui`) para cambiar perfil, previsualizar, activar/desactivar mantenimiento, crear backups y consultar estadísticas.\n- Panel de administración por comandos para estadísticas, módulos detectados y transferencia de perfiles YAML.\n- Continúa siendo independiente: todos los módulos AETHERIUM son opcionales.

## Comandos
```text
/amotd help
/amotd profiles
/amotd profile <nombre>
/amotd profile create <nombre>
/amotd profile delete <nombre>\n/amotd profile export <nombre>\n/amotd profile import <nombre>
/amotd line set <n> <MiniMessage...>
/amotd line add <MiniMessage...>
/amotd line remove <n>
/amotd template set <nombre> <MiniMessage...>
/amotd template set-profile <nombre> <MiniMessage...>
/amotd template delete <nombre>
/amotd template delete-profile <nombre>
/amotd maintenance <on|off> [mensaje MiniMessage]
/amotd effect <celestial|demonic|astral|aurora|imperial|none>
/amotd event set <nombre-sin-espacios> <fecha-ISO-8601>
/amotd event clear
/amotd backup create
/amotd backup restore\n/amotd stats\n/amotd modules\n/amotd rotation mode <sequential|random>
/amotd preview
/amotd reload
/amotd info
```

Fecha de evento: usa una fecha ISO-8601 con zona horaria, por ejemplo `2027-01-01T20:00:00-03:00`.

## Configuración de rotación
Activa `rotation.enabled: true`, define `rotation.interval-seconds` y enumera los IDs bajo `rotation.designs`. Cada ID debe existir en `designs.<id>` y contener `lines`. Cada diseño puede indicar un efecto propio.

## Mensajes rotativos
La sección `messages` permite alternar anuncios de texto sin cambiar el diseño principal. La primera línea del diseño/perfil se conserva y el mensaje ocupa la segunda línea, manteniendo el formato clásico de dos líneas de la lista de servidores.
- `messages.enabled` activa o desactiva los anuncios (activado por defecto).
- `messages.interval-seconds` define cada cuántos segundos cambia el mensaje (45 por defecto; mínimo 5).
- `messages.mode` acepta `sequential` o `random`; el modo aleatorio evita repetir el mensaje inmediatamente.
- `messages.entries` contiene textos MiniMessage y admite marcadores dinámicos como `%online%`, `%max_players%`, `%event%` y `%countdown%`.
Los mensajes rotativos funcionan independientemente de la rotación de diseños e iconos.

## Iconos
Crea la carpeta `plugins/AETHERIUM-MOTD/icons/`, coloca allí varios iconos cuadrados PNG y activa `icons.enabled: true`. La selección rota según `icons.rotation-seconds`. El cliente de Minecraft decide cómo muestra el icono en su lista de servidores.

## Mantenimiento, eventos y estadísticas
- `/amotd maintenance on [mensaje]` activa el estado de mantenimiento. `off` lo desactiva.
- `/amotd event set <nombre> <inicio-ISO> [fin-ISO]` configura el evento y su cuenta regresiva; si no se indica fin, usa `event.duration-hours`. `/amotd event design <id>` asigna un diseño especial existente; `clear` lo desactiva.
- `%countdown%` indica el tiempo hasta el inicio del evento; mientras está activo, muestra el tiempo restante hasta su finalización; después indica que terminó.\n- Los marcadores de TPS y uptime se resuelven en cada ping. TPS representa la media de 1 minuto reportada por Paper.
- Los indicadores de módulos muestran si el plugin correspondiente está habilitado; no certifican la salud interna de todos sus servicios.\n- `/amotd stats` muestra jugadores, mundos, TPS de 1/5/15 minutos, uptime y memoria JVM.\n- `/amotd modules` detecta CORE, WORLDS, CHARACTERS y DIVINIDADES de forma independiente.\n- `/amotd maintenance on <motivo> [fecha-ISO-8601]` permite anunciar el motivo y la estimación de regreso.\n- `rotation.schedule` admite entradas con `days`, `start`, `end` y `design`; `rotation.timezone` define la zona horaria. Los horarios tienen prioridad sobre el modo secuencial/aleatorio. `event.design` se muestra durante la ventana del evento (`starts-at` a `ends-at`).\n- `/amotd profile export <nombre>` y `import <nombre>` intercambian perfiles en `plugins/AETHERIUM-MOTD/profiles-export/`.

## Backups
Los backups automáticos pueden ejecutarse al iniciar y cada `backups.interval-hours` (24 por defecto); `backups.automatic` y `backups.auto-on-start` permiten desactivarlos. `backups.keep` controla la retención. El historial de acciones administrativas se guarda en `logs/admin.log`.\n\n`/amotd backup create` copia el `config.yml` actual a `plugins/AETHERIUM-MOTD/backups/`. Se conservan las últimas `backups.keep` copias. `/amotd backup restore` restaura la más reciente y recarga la configuración.

## Historial y seguridad

Las acciones administrativas ejecutadas mediante `/amotd` se registran en `plugins/AETHERIUM-MOTD/logs/admin.log`. Los perfiles importados se validan y se limitan a la carpeta `profiles-export`; no se permite cargar rutas externas.

## Compilar
Requiere JDK 25 y Gradle:
```bash
gradle clean test build
```
El JAR se genera en `build/libs/AETHERIUM-MOTD-0.7.1.jar`.

## Compatibilidad
Paper 26.4.1, Java 25. El modo de rotación y los iconos están desactivados por defecto para preservar el MOTD del perfil anterior. El plugin no fuerza animaciones en la lista de servidores ni elimina los límites de presentación del cliente Minecraft.


## Novedades 0.7.0 conservadas en 0.7.1

- 12 anuncios en español con formato MiniMessage.
- Rotación de mensajes cada 45 segundos por defecto.
- Modos secuencial y aleatorio; el aleatorio evita repetir el mensaje inmediatamente.
- La primera línea del perfil/diseño permanece intacta y el anuncio ocupa la segunda línea.
- Los mensajes admiten placeholders dinámicos y funcionan independientemente de la rotación de diseños e iconos.

## Integración opcional con AETHERIUM-CORE

- Registra el módulo `aetherium:motd` mediante el `ModuleRegistry` publicado por CORE.
- La integración usa reflexión para no introducir una dependencia obligatoria de CORE.
- Si CORE no está instalado, deshabilitado o no publica la API esperada, el MOTD continúa funcionando de forma autónoma.
- Al deshabilitar el plugin, se desregistra el módulo cuando la conexión se estableció correctamente.
