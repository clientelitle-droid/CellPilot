# CellPilot

Aplicación Android ligera para diagnóstico de redes móviles.

## Primera versión
- Consulta la tecnología de red móvil actual.
- Solicita permisos de teléfono y ubicación en tiempo de uso.
- Lee la información de celdas que Android y el módem exponen.
- Muestra nivel de señal y dBm cuando están disponibles.
- No mantiene escaneos en segundo plano.

## Limitaciones importantes
Las aplicaciones normales no pueden fijar arbitrariamente celdas LTE/5G ni cambiar bandas en la mayoría de teléfonos. Esas funciones dependen del fabricante, el módem, el operador y permisos de sistema. Esta versión no simula ni promete esos cambios.

## Compilar
En GitHub, abre **Actions** y selecciona **Build CellPilot APK**. El APK de depuración aparecerá como artefacto cuando la ejecución termine correctamente.

Requiere JDK 17 y Gradle 8.9. Android SDK 35.
