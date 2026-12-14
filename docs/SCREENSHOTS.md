# Galería de funciones

[Volver al proyecto](../README.md) · [Guía de uso](USER_GUIDE.md)

Capturas reales de las vistas de ECG Directo en emuladores Android 16. Todas utilizan señales sintéticas de demostración y fechas fijas. La captura en curso del reloj se reproduce desde el test de documentación. El conjunto permite inspeccionar la interfaz sin publicar información de salud personal. [Cómo reproducirlas](DEVELOPMENT.md)

## Reloj

| Preparación | Medición en vivo |
| --- | --- |
| ![Pantalla para preparar e iniciar la lectura](screenshots/watch-ready.png) | ![Cuenta regresiva, trazado, contacto y consejos](screenshots/watch-capture.png) |

La preparación pide reposo y apoyo de los brazos. Durante la lectura se muestra el tiempo restante, el trazado en vivo y la indicación de mantener el contacto.

| Flecha fija con el contenido desplazado | Cancelación por pérdida de contacto |
| --- | --- |
| ![Flecha inferior centrada fuera del área desplazable](screenshots/watch-fixed-back.png) | ![Regreso al inicio con aviso de contacto perdido](screenshots/watch-cancelled.png) |

La flecha permite volver en cualquier momento. Una lectura incompleta se cancela y no se añade al historial. Las imágenes ilustran esos estados de la UI.

![Resultado del registro más reciente en el reloj](screenshots/watch-result.png)

El resultado se presenta en el reloj y el registro completo se entrega automáticamente al teléfono vinculado cuando Wear OS dispone de conexión.

## Teléfono y navegación del trazado

| Antes de recibir registros | Detalle de una señal sintética regular |
| --- | --- |
| <img src="screenshots/phone-empty.png" width="320" alt="Pantalla inicial sin registros"> | <img src="screenshots/phone-detail.png" width="320" alt="Resultado orientativo y primeros cinco segundos"> |

| Otro segmento de cinco segundos | Señal bruta |
| --- | --- |
| <img src="screenshots/phone-segment.png" width="320" alt="Navegación por segmentos del registro"> | <img src="screenshots/phone-raw.png" width="320" alt="Vista original de la señal sin centrar la deriva"> |

## Métricas, orientación e historial

| Análisis de la señal | Recomendaciones e historial |
| --- | --- |
| <img src="screenshots/phone-analysis.png" width="320" alt="Frecuencia, intervalos y explicación R-R"> | <img src="screenshots/phone-guidance-history.png" width="320" alt="Orientación de consulta y botones del historial"> |

El análisis incluye una explicación de sus límites. El historial permite consultar registros anteriores sin volver a medir.

## Otros resultados orientativos

| Intervalos variables sintéticos | Ruido sintético no concluyente |
| --- | --- |
| <img src="screenshots/phone-variable.png" width="320" alt="Resultado descriptivo de intervalos variables"> | <img src="screenshots/phone-inconclusive.png" width="320" alt="Lectura no concluyente, frecuencia sin estimar"> |

Estas etiquetas describen el comportamiento del detector en las señales de demostración. No son diagnósticos de una persona.

## Hoja de 30 segundos

![Hoja completa horizontal con tres tiras de diez segundos](screenshots/phone-full-sheet.png)

Las tres tiras comparten escala vertical, y el encabezado permite volver a la señal bruta o reducir la deriva. Los tiempos y la frecuencia de muestreo son nominales.

## Exportación CSV

<img src="screenshots/phone-export-csv.png" width="320" alt="Selector de Android para guardar el CSV">

El selector permite elegir dónde guardar el CSV de la lectura visible. Contiene las muestras originales aunque se esté viendo la señal centrada.
