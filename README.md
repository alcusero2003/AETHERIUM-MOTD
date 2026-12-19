# AETHERIUM-MOTD 0.6.0

Plugin Paper 1.21.4 · Java 21. Mantiene el editor, perfiles, plantillas MiniMessage, alias Unicode y marcadores de 0.5.0, y agrega herramientas para administrar la presentación del servidor desde el juego.

## Funciones 0.6.0
- Rotación automática de diseños MOTD por intervalo, configurable y sin animación falsa: cambia el diseño servido en cada ventana de rotación.
- Rotación de iconos desde `plugins/AETHERIUM-MOTD/icons/` (PNG 64x64 recomendado).
- Efectos de color: celestial, demonic, astral, aurora e imperial.
- Modo mantenimiento con mensaje MiniMessage propio.
- Eventos con nombre y cuenta regresiva ISO-8601.
- Marcadores dinámicos: `%online%`, `%max_players%`, `%world_count%`, `%server_version%`, `%tps%`, `%uptime%`, `%event%`, `%countdown%`, `%server_status%`, `%core_status%`, `%worlds_status%`.
- Copias de seguridad automáticas al crear una copia manual, retención configurable y restauración de la última copia.
- Continúa siendo independiente: CORE y WORLDS son opcionales.

## Comandos
```text
/amotd help
/amotd profiles
/amotd profile <nombre>
/amotd profile create <nombre>
/amotd profile delete <nombre>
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
/amotd backup restore
/amotd preview
/amotd reload
/amotd info
```

Fecha de evento: usa una fecha ISO-8601 con zona horaria, por ejemplo `2027-01-01T20:00:00-03:00`.

## Configuración de rotación
Activa `rotation.enabled: true`, define `rotation.interval-seconds` y enumera los IDs bajo `rotation.designs`. Cada ID debe existir en `designs.<id>` y contener `lines`. Cada diseño puede indicar un efecto propio.

## Iconos
Crea la carpeta `plugins/AETHERIUM-MOTD/icons/`, coloca allí varios iconos cuadrados PNG y activa `icons.enabled: true`. La selección rota según `icons.rotation-seconds`. El cliente de Minecraft decide cómo muestra el icono en su lista de servidores.

## Mantenimiento, eventos y estadísticas
- `/amotd maintenance on [mensaje]` activa el estado de mantenimiento. `off` lo desactiva.
- `/amotd event set <nombre> <fecha>` configura el evento y su cuenta regresiva; `clear` lo desactiva.
- Los marcadores de TPS y uptime se resuelven en cada ping. TPS representa la media de 1 minuto reportada por Paper.
- Los indicadores CORE/WORLDS indican si el plugin está habilitado; no certifican la salud de todos sus módulos.

## Backups
`/amotd backup create` copia el `config.yml` actual a `plugins/AETHERIUM-MOTD/backups/`. Se conservan las últimas `backups.keep` copias. `/amotd backup restore` restaura la más reciente y recarga la configuración.

## Compilar
Requiere JDK 21 y Gradle:
```bash
gradle clean test build
```
El JAR se genera en `build/libs/AETHERIUM-MOTD-0.6.0.jar`.

## Compatibilidad
Paper 1.21.4, Java 21. El modo de rotación y los iconos están desactivados por defecto para preservar el MOTD del perfil anterior. El plugin no fuerza animaciones en la lista de servidores ni elimina los límites de presentación del cliente Minecraft.
