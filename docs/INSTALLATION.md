# Instalación y actualización

[Volver al proyecto](../README.md)

## Requisitos

- OnePlus Watch 4 con sensor `ECG_RAW_PRO` accesible. La implementación se verificó en OPWWE261, firmware OPWWE261_11_A.115, Android 16 / Wear OS 6.
- Teléfono Android 12 / API 31 o posterior. El funcionamiento se probó en Honor Magic6 Pro BVL-N49.
- Reloj vinculado al teléfono, Bluetooth y Google Play services operativos en ambos dispositivos.
- Android Platform Tools (`adb`) en el ordenador y permiso para instalar aplicaciones externas en el teléfono.

La versión mínima de instalación no garantiza acceso al sensor en otro reloj o firmware. Si el sensor o el permiso no están disponibles, la app muestra el error de acceso.

## Descargar y verificar

Descarga `ECG-Directo-2.0.1.apk`, `SHA256SUMS.txt` y `BUILD-INFO.json` de [Releases](https://github.com/merastarchaser/ECG-Directo/releases/latest). El mismo APK se instala en ambos dispositivos.

```sh
# macOS, desde la carpeta que contiene los archivos de la release
shasum -a 256 -c SHA256SUMS.txt

# Linux
sha256sum -c SHA256SUMS.txt
```

Android SDK Build Tools también permite comprobar la firma del paquete.

```sh
apksigner verify --verbose --print-certs ECG-Directo-2.0.1.apk
```

Compara el SHA-256 del certificado con `BUILD-INFO.json`. La firma del APK de release mantiene la identidad de las instalaciones iniciales. El paquete publicado está compilado en modo release, con depuración desactivada. La clave privada se conserva fuera del repositorio.

## Teléfono

Puedes abrir el APK en el teléfono y autorizar la instalación desde la aplicación que lo descargó. Si usas ADB, activa las opciones de desarrollador, habilita depuración USB, conecta el teléfono y acepta la autorización.

```sh
adb devices -l
adb -s IDENTIFICADOR_TELEFONO install -r ECG-Directo-2.0.1.apk
```

## Reloj

1. En el reloj, abre Ajustes → Sistema → Información y toca varias veces el número de compilación para habilitar las opciones de desarrollador. Los nombres pueden variar según el firmware.
2. Activa depuración inalámbrica con el reloj y el ordenador en la misma Wi-Fi.
3. Selecciona el emparejamiento con código. El puerto de emparejamiento y el puerto de conexión pueden ser distintos.
4. Ejecuta los comandos usando la dirección y los puertos mostrados por el reloj. ADB solicitará el código.

```sh
adb pair IP_RELOJ:PUERTO_EMPAREJAMIENTO
adb connect IP_RELOJ:PUERTO_CONEXION
adb devices -l
adb -s IDENTIFICADOR_RELOJ install -r ECG-Directo-2.0.1.apk
```

Abre **ECG Directo** en el reloj. Concede el permiso de frecuencia cardíaca cuando se solicite y vuelve a pulsar **Medir**. Una vez terminada la instalación, puedes desactivar la depuración inalámbrica.

## Primera lectura

La [guía de uso](USER_GUIDE.md) explica cómo iniciar, cancelar, consultar y exportar una lectura. La captura requiere que la app del reloj permanezca visible. Después de guardar, Wear OS entrega automáticamente el registro al teléfono.

## Actualizar conservando registros

Instala la nueva versión con `adb install -r` y el mismo identificador de paquete `local.ecgdirecto`. La firma debe coincidir con la instalada. Actualiza ambos dispositivos para mantener el mismo protocolo y abre la app del reloj para poner en cola su historial pendiente.

Si Android muestra `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, compara los certificados antes de continuar. Desinstalar la app elimina el historial privado del dispositivo. Exporta las lecturas que quieras conservar antes de una desinstalación. Los APK de depuración generados en otros ordenadores suelen tener una firma diferente.

## Problemas frecuentes

| Situación | Qué comprobar |
| --- | --- |
| El dispositivo aparece como `unauthorized` | Desbloquea el dispositivo y acepta la autorización ADB. |
| El reloj no conecta por Wi-Fi | Dirección, puerto de conexión, misma red y estado de la depuración inalámbrica. |
| Falta el permiso de frecuencia cardíaca | Ajustes → Aplicaciones → ECG Directo → Permisos, y vuelve a abrir la medición. |
| Sensor no compatible | El reloj debe exponer el tipo 69812 y la cadena `com.google.wear.sensor.ECG_RAW_PRO`. |
| No llega una lectura | Confirma que se completó y guardó, que el reloj está vinculado y que ambos equipos tienen Google Play services. Abre las apps una vez y permite la actividad en segundo plano en las opciones de batería del teléfono si el fabricante la restringe. |
| Se interrumpe la medición | Apoya los brazos, ajusta el reloj y mantén el contacto con el electrodo. Una pérdida sostenida cancela la lectura. |
| No hay estimación de frecuencia | La lectura puede ser no concluyente. Repite en reposo. El trazado permanece disponible para inspección. |

Para reportar un problema, incluye modelo, firmware y pasos de reproducción. Evita adjuntar registros de salud personales a una incidencia pública.
