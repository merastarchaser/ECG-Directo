# Señal, métricas y límites

[Volver al proyecto](../README.md)

## Captura eléctrica

`EcgRecorder` solicita a Android el sensor `69812` y comprueba su cadena `com.google.wear.sensor.ECG_RAW_PRO`. La implementación interpreta los campos de contacto y muestras del sensor observados en el Watch 4 probado. Pide eventos cada 4.000 microsegundos y conserva 7.500 muestras por registro. La frecuencia de 250 Hz y los tiempos exportados son nominales. El formato actual no almacena una marca de tiempo independiente por muestra.

Se descartan 200 muestras iniciales para estabilizar el contacto. Un hueco entre eventos superior a 160 ms, un retroceso de tiempo o un paquete inválido reinicia el segmento en curso. La pérdida sostenida de contacto cancela la lectura con las condiciones descritas en la [guía de uso](USER_GUIDE.md).

## Detector experimental

`RhythmAnalysis` analiza localmente un registro completo.

1. Suaviza la señal y resta una línea base.
2. Calcula energía a partir de la pendiente para buscar complejos repetidos.
3. Compara dos umbrales de detección y la similitud de las envolventes de energía.
4. Rechaza casos con contraste insuficiente, pocos picos, cobertura temporal insuficiente, intervalos extremos o baja consistencia.
5. Calcula intervalos entre los picos retenidos.

El detector no analiza ondas P, elevación ST, intervalos QT ni morfología diagnóstica. Los picos son estimaciones de complejos eléctricos, no anotaciones verificadas por un profesional.

## Métricas

| Métrica | Cálculo |
| --- | --- |
| Frecuencia estimada | `60000 / mediana(RR_ms)`, redondeada a latidos por minuto. |
| Latidos detectados | Número de picos retenidos por el detector. Puede diferir del conteo real. |
| R–R mediano | Mediana del tiempo nominal entre picos consecutivos. |
| Variación entre intervalos | `100 × sqrt(media((RR[i] − RR[i−1])²)) / mediana(RR)`. |

La etiqueta **Intervalos variables** se muestra desde un 13 % de variación. Ese umbral es una heurística del proyecto. No es un umbral clínico de normalidad o de arritmia. **Intervalos estables** describe el espaciado observado y no confirma ritmo sinusal. **Lectura no concluyente** evita mostrar una estimación cuando fallan los controles de consistencia.

## Visualización y exportación

`TraceView.centered` resta una media móvil de hasta un segundo para reducir la deriva de la línea base. Es un procesamiento de visualización. La conmutación a señal bruta y la exportación CSV permiten inspeccionar las muestras originales. La cuadrícula y la escala vertical sirven para explorar el trazado y carecen de calibración física. La hoja comparte la misma escala entre sus tres tiras.

## Evidencia disponible

El acceso al sensor, la lectura con contacto, la cancelación, la conservación de datos y la transferencia se probaron manualmente en un Watch 4 OPWWE261 y un Honor Magic6 Pro. También se hicieron comprobaciones de ingeniería con señales planas, ruido, señales sintéticas y fragmentos públicos de MIT-BIH.

Las comprobaciones de ingeniería no constituyen validación clínica, estimaciones de sensibilidad/especificidad o certificación. No se publican datos personales de las pruebas. Los tests incluidos cubren serialización, rechazo de datos corruptos, CSV y comportamiento básico del análisis. [MIT-BIH](https://physionet.org/content/mitdb/1.0.0/)

## Interpretación de salud

La app carece de validación clínica específica para el Watch 4 y no diagnostica fibrilación auricular ni otras arritmias. Una medición de una derivación y una clasificación de regularidad no sustituyen una evaluación médica. El diagnóstico inicial de fibrilación auricular requiere interpretación visual del ECG por un profesional, independientemente del dispositivo que lo haya registrado. [Guía ACC/AHA](https://www.ahajournals.org/doi/10.1161/CIR.0000000000001193)

La orientación de la app recomienda repetir la lectura en reposo si resulta variable o no concluyente, y consultar si las palpitaciones se repiten o empeoran. Dolor en el pecho, falta de aire o desmayo requieren atención urgente según los síntomas, aunque una lectura parezca estable. [NHS](https://www.nhs.uk/symptoms/heart-palpitations/)
