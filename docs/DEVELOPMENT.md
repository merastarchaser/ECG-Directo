# Desarrollo, pruebas y releases

[Volver al proyecto](../README.md) · [Contribuciones](../CONTRIBUTING.md)

## Arquitectura

El módulo `app` produce un único APK que decide su interfaz mediante `PackageManager.FEATURE_WATCH`. Teléfono y reloj utilizan `local.ecgdirecto` y la misma firma, requisito de Data Layer.

| Archivo | Responsabilidad |
| --- | --- |
| `MainActivity.java` | Pantallas de reloj y teléfono, ciclo de medición, historial, detalle y CSV. |
| `EcgRecorder.java` | Acceso al sensor, estabilización, muestras, cuenta regresiva y cancelación. |
| `Recording.java` | Formato binario, escritura atómica, lectura y exportación original. |
| `PublishRecording.java` | Cola WorkManager y publicación persistente en Wear OS. |
| `RecordingListener.java` | Recepción en segundo plano, validación, deduplicación y consumo de la cola. |
| `RhythmAnalysis.java` | Estimación de intervalos y controles experimentales de consistencia. |
| `TraceView.java` | Gráfico y reducción visual de deriva. |
| `SheetActivity.java` | Hoja horizontal de 30 segundos. |
| `EcgUi.java` | Elementos compartidos de interfaz. |

## Requisitos reproducibles

- JDK 21.
- Android SDK Platform 36 y Build Tools 36.0.0.
- Android Gradle Plugin 9.5.0, WorkManager 2.12.0 y Google Play services Wearable 20.0.1.
- Gradle Wrapper 9.8.2, incluido con SHA-256 de distribución.

Configura `ANDROID_HOME` o un `local.properties` local con `sdk.dir`. Ese archivo está excluido del repositorio. En Windows usa `gradlew.bat`.

```sh
sdkmanager 'platforms;android-36' 'build-tools;36.0.0'
./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease assembleDebugAndroidTest
```

### Salidas

| Archivo | Uso |
| --- | --- |
| `app/build/outputs/apk/debug/app-debug.apk` | Pruebas locales, firmado con la clave debug del entorno. |
| `app/build/outputs/apk/release/app-release-unsigned.apk` | Compilación release para alinear y firmar. |
| `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk` | Capturas de documentación en emuladores aislados. |

La distribución mediante instalación manual permite utilizar el mismo APK en reloj y teléfono. Android Lint incluye una excepción localizada a `InvalidWearFeatureAttribute` porque la distribución conjunta no cumple el modelo de publicación de Google Play. La excepción y el motivo aparecen junto al `uses-feature` del manifiesto. El resto de errores Lint continúa bloqueando la compilación. Las advertencias se conservan en los informes CI.

## Tests

`RecordingTest` comprueba el formato de 30.012 bytes, conservación de muestras, fechas, rechazo de paquetes truncados o inválidos y las 7.500 filas CSV con espaciado de 4 ms.

`RhythmAnalysisTest` comprueba señal plana, ruido, datos parciales o no finitos y la frecuencia de una señal sintética regular. Son pruebas de software y no validación clínica.

`ScreenshotTest` genera la galería usando vistas reales y señales sintéticas. Se ejecuta solo cuando recibe `ecgScreenshots=true` y el almacenamiento del paquete está vacío. La compilación CI verifica que ese test compila. Su ejecución para producir la galería es manual y requiere emuladores.

## Reproducir las capturas

Usa dos emuladores aislados con Android 16 / API 36, uno de teléfono y otro de Wear OS. Las capturas publicadas utilizan un teléfono de 1080×2400 y un reloj circular de 466×466. No ejecutes el generador en un dispositivo con registros personales.

```sh
# Ejecutar para cada emulador, sustituyendo SERIAL.
adb -s SERIAL install -g app/build/outputs/apk/debug/app-debug.apk
adb -s SERIAL install app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s SERIAL shell am instrument -w \
  -e ecgScreenshots true \
  -e class local.ohealth.ecg.ScreenshotTest \
  local.ecgdirecto.test/androidx.test.runner.AndroidJUnitRunner
adb -s SERIAL pull \
  /sdcard/Android/data/local.ecgdirecto/files/screenshots \
  captures-SERIAL
```

El generador exige un perfil recién instalado y sin registros. Su simulación de la medición reproduce el trazado y los consejos para documentar la UI. La sincronización con hardware real se valida aparte. Revisa las imágenes antes de reemplazar los PNG de `docs/screenshots` y ejecuta `python3 scripts/check_docs.py`.

## Preparar una release

1. Revisa y fusiona el PR aprobado por el propietario con ambos checks verdes.
2. Compila en modo release desde el commit aprobado.
3. Alinea y firma el APK con la identidad existente, conservada fuera del repositorio.
4. Verifica el paquete y publica una release etiquetada con APK, `SHA256SUMS.txt` y `BUILD-INFO.json`.
5. Conserva una copia segura de la clave para permitir futuras actualizaciones sobre instalaciones existentes.

```sh
./gradlew testDebugUnitTest lintDebug assembleRelease
zipalign -P 16 -f 4 \
  app/build/outputs/apk/release/app-release-unsigned.apk \
  ECG-Directo-aligned.apk
apksigner sign --ks /RUTA/SEGURA/clave-existente.jks \
  --ks-key-alias ALIAS_EXISTENTE \
  --out ECG-Directo-VERSION.apk ECG-Directo-aligned.apk
apksigner verify --verbose --print-certs ECG-Directo-VERSION.apk
shasum -a 256 ECG-Directo-VERSION.apk > SHA256SUMS.txt
```

Las contraseñas se introducen localmente. La identidad de firma de la release inicial procede de la clave de desarrollo usada en las instalaciones originales. La APK de release tiene depuración desactivada. Cambiar la clave requiere planificar una migración de firma y datos antes de distribuir una actualización.

CI produce un APK sin firmar y no publica automáticamente nuevas releases. Esto mantiene el material privado de firma fuera de los PR y requiere una publicación deliberada del mantenedor. Los colaboradores descargan el APK firmado desde Releases.

## Gobierno del repositorio

La protección de `main` exige revisión de CODEOWNERS, CI actualizado y conversaciones resueltas. La configuración en GitHub es la autoridad efectiva y puede inspeccionarse en la sección Rules del repositorio. [Contribuir y aprobar PR](../CONTRIBUTING.md)
