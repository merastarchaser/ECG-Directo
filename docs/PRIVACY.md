# Datos y privacidad

[Volver al proyecto](../README.md)

## Almacenamiento

Cada instalación guarda los registros en `files/ecg/<startedAt>.ecg`, dentro de su almacenamiento privado. `Recording.save` usa `AtomicFile` para evitar que una escritura incompleta sustituya un registro válido. Desinstalar o borrar datos elimina esos archivos. El manifiesto desactiva la copia de seguridad con `allowBackup=false`; Android y el fabricante pueden aplicar políticas adicionales a transferencias de dispositivo.

## Formato binario

Cada registro ocupa **30.012 bytes** con orden de bytes big-endian.

| Posición | Tipo | Contenido |
| --- | --- | --- |
| 0–3 | Entero de 32 bits | Identificador `0x45434731` (`ECG1`). |
| 4–11 | Entero de 64 bits | Inicio del registro en milisegundos Unix. |
| 12–30011 | 7.500 valores float32 | Muestras originales del sensor. |

La decodificación exige longitud exacta, identificador conocido, fecha positiva y valores finitos. El identificador de transferencia utiliza la fecha de inicio. El diseño presupone que no existen dos registros distintos con el mismo milisegundo de inicio. Si el teléfono encuentra el mismo identificador con muestras distintas, registra el conflicto y conserva el archivo existente.

## Transferencia

El reloj guarda primero y usa WorkManager para publicar un `DataItem` de Wear OS en `/ecg-directo/v2/recordings/<startedAt>`. La cola persistente y el sistema de Wear OS permiten que el teléfono reciba los datos más tarde o en segundo plano. Tras guardarlos, el receptor elimina el elemento de transferencia. Publicar en la cola no equivale a confirmar que el teléfono ya guardó el archivo.

La transferencia exige el mismo paquete y firma en ambos dispositivos. Google Play services puede usar Bluetooth o una ruta mediante servidores de Google. La ruta de nube de Wear OS emplea cifrado de extremo a extremo. La aplicación no ofrece una opción para garantizar transferencia exclusivamente por Bluetooth. [Documentación de Data Layer](https://developer.android.com/training/wearables/data/overview)

Las marcas locales de publicación evitan reenviar el historial completo cada vez que se abre el reloj. Si se desinstala la app del teléfono después de consumir la cola, el historial antiguo no vuelve a entregarse automáticamente solo por reinstalarla. Conserva los CSV que necesites.

## CSV y registros de funcionamiento

El CSV contiene datos de salud y la fecha del registro. La app utiliza el selector de documentos de Android para que el usuario elija el destino. El proveedor de archivos elegido puede ser local o un servicio externo.

Los mensajes de funcionamiento informan de guardado, sincronización o errores. El código de producción no imprime las muestras ECG en esos mensajes. Para soporte público, comparte datos técnicos y pasos de reproducción en lugar de trazados personales.

## Capturas del repositorio

Las capturas se generan con señales sintéticas y fechas fijas en emuladores aislados. El APK de pruebas de documentación es independiente del APK de release. Las señales de demostración no se incluyen como historial precargado del APK distribuido.
