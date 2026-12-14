# ECG Directo

[![CI](https://github.com/merastarchaser/ECG-Directo/actions/workflows/ci.yml/badge.svg)](https://github.com/merastarchaser/ECG-Directo/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/merastarchaser/ECG-Directo)](https://github.com/merastarchaser/ECG-Directo/releases/latest)
[![License MIT](https://img.shields.io/badge/license-MIT-pink)](LICENSE)

Captura el ECG del **OnePlus Watch 4** y consulta los registros en un teléfono Android. La app lee el sensor eléctrico del reloj con un permiso estándar de salud y sincroniza las lecturas mediante Wear OS. Funciona sin root. **Un mismo APK ofrece la interfaz de reloj y la de teléfono.**

<p align="center">
  <img src="docs/screenshots/watch-capture.png" width="235" alt="Captura ECG con cuenta regresiva, consejos y flecha fija">
  <img src="docs/screenshots/phone-detail.png" width="235" alt="Detalle del trazado y estimación orientativa en el teléfono">
</p>

Las capturas muestran interfaces reales ejecutadas en emuladores con **señales sintéticas de demostración**. La pantalla de captura del reloj se reproduce para documentar la interfaz. Las imágenes no representan registros de una persona ni validación clínica.

## Descargar e instalar

Descarga **ECG-Directo-2.0.1.apk** en [Releases](https://github.com/merastarchaser/ECG-Directo/releases/latest). Instala ese mismo archivo en el teléfono y el reloj vinculados. Cada release incluye la suma SHA-256 y los datos de firma para verificar el archivo. La guía explica la instalación por ADB, los permisos y cómo actualizar conservando los datos. [Guía de instalación](docs/INSTALLATION.md)

## Funciones

| Función | Comportamiento |
| --- | --- |
| ECG eléctrico | 7.500 muestras por lectura, equivalentes a 30 segundos a 250 Hz nominales. |
| Reloj | Preparación, cuenta regresiva y señal en vivo con consejos para apoyar los brazos y permanecer quieto. |
| Cancelación por contacto | Después de detectar el dedo, una pérdida de contacto sostenida cancela la medición. La flecha inferior permanece fija al desplazar el contenido. |
| Sincronización automática | Las lecturas completas se ponen en cola y se guardan en el teléfono vinculado cuando Wear OS entrega los datos. La app del teléfono puede estar en segundo plano. |
| Historial | Navegación entre los registros locales recibidos en el teléfono. Las lecturas antiguas también se ponen en cola al abrir la app del reloj. |
| Vista de detalle | Segmentos de cinco segundos, conmutación entre deriva reducida y señal bruta. |
| Hoja completa | Vista horizontal con tres tiras de diez segundos y una escala vertical común. |
| Análisis orientativo | Frecuencia estimada, número de latidos detectados, R–R mediano y variación entre intervalos cuando el detector obtiene suficiente consistencia. |
| Resultados | Intervalos estables, intervalos variables o lectura no concluyente. |
| Orientación | Explicación de los resultados y recomendaciones generales sobre cuándo consultar. |
| CSV | Exportación de las 7.500 muestras originales, con fecha de inicio y tiempo relativo. |

Consulta las [instrucciones de uso](docs/USER_GUIDE.md), la [galería de pantallas](docs/SCREENSHOTS.md) y la [descripción del algoritmo y sus límites](docs/ANALYSIS.md).

## Compatibilidad

Probado manualmente en **OnePlus Watch 4 OPWWE261**, con firmware **OPWWE261_11_A.115**, Wear OS 6 / Android 16, y **Honor Magic6 Pro BVL-N49**. La app requiere Android 12 / API 31 o posterior para instalarse, Google Play services para sincronizar y un reloj que exponga `com.google.wear.sensor.ECG_RAW_PRO` con tipo `69812`. El permiso de salud y el acceso real al sensor se verificaron en el Watch 4 indicado. La compatibilidad ECG con otros modelos o versiones de firmware necesita pruebas específicas.

La captura de ECG opera con la app del reloj visible. La vinculación inicial de un reloj OnePlus sigue realizándose con la herramienta de emparejamiento del fabricante. Una vez vinculado, ECG Directo realiza su propia captura y transferencia.

## Alcance del análisis

El algoritmo describe intervalos entre picos detectados y ofrece una estimación experimental. **Carece de validación clínica en el Watch 4.** Una lectura estable no confirma ritmo sinusal ni descarta una enfermedad. La app no identifica fibrilación auricular u otras arritmias. Evita autodiagnosticarte o cambiar tratamientos con esta lectura. Si tienes dolor en el pecho, falta de aire o desmayo, busca atención urgente según tus síntomas. [Guía ACC/AHA](https://www.ahajournals.org/doi/10.1161/CIR.0000000000001193) · [Orientación sobre palpitaciones del NHS](https://www.nhs.uk/symptoms/heart-palpitations/)

## Datos y sincronización

Cada dispositivo guarda su historial en el almacenamiento privado de la app. El CSV se escribe en el destino elegido por el usuario. Wear OS puede transportar datos por Bluetooth o mediante servidores de Google con cifrado de extremo a extremo. El repositorio y sus capturas contienen únicamente datos sintéticos. [Privacidad y formato](docs/PRIVACY.md) · [Wear OS Data Layer](https://developer.android.com/training/wearables/data/overview)

## Compilar y contribuir

Requiere **JDK 21**, **Android SDK 36**, **Build Tools 36.0.0** y el **Gradle Wrapper 9.8.2** incluido.

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease
```

CI verifica los tests, Android Lint, compilación, enlaces de documentación y capturas. `main` exige PR, revisión del propietario y las comprobaciones requeridas. Los detalles de firma, reproducción de capturas y aprobación están en [CONTRIBUTING.md](CONTRIBUTING.md) y [desarrollo y releases](docs/DEVELOPMENT.md).

Licencia [MIT](LICENSE). Proyecto independiente de OnePlus, OPPO, Honor y Apple.
