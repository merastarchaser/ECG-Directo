# Funcionamiento de las aplicaciones

[Volver al proyecto](../README.md) · [Galería](SCREENSHOTS.md)

## Medir en el reloj

Abre **ECG Directo** y pulsa **Medir**. Concede el permiso de frecuencia cardíaca si aparece y vuelve a pulsar el botón. Siéntate en reposo, apoya los brazos y toca el electrodo con un dedo de la otra mano. La app detecta el contacto, muestra la señal eléctrica y cuenta los segundos restantes.

La lectura completa contiene 7.500 muestras, equivalentes a 30 segundos a 250 Hz nominales. Antes de empezar a guardar muestras se descarta un breve tramo de estabilización. Mantén el reloj y el dedo quietos hasta que se indique que la lectura está guardada. Estas indicaciones de postura y contacto están alineadas con las recomendaciones de preparación para ECG de reloj. [Soporte de Apple](https://support.apple.com/es-es/120278)

### Cancelar o regresar

Después del primer contacto, retirar el dedo cancela la lectura cuando la pérdida dura al menos 250 ms. Ese margen tolera una interrupción muy breve del sensor. La ausencia de eventos del sensor durante 750 ms también cancela una captura que ya había detectado contacto. Si el contacto se recupera antes de cancelar, el conteo reinicia para evitar unir segmentos discontinuos.

La flecha centrada al pie de la pantalla cancela y vuelve a la pantalla del ECG. Permanece fija mientras desplazas los consejos. Salir de la app o apagar la pantalla de forma que la actividad deje de estar visible también interrumpe la captura. Una medición incompleta no se guarda como registro terminado. Si no se completa en 85 segundos, aparece un aviso para intentarlo de nuevo.

### Al finalizar

La app guarda la lectura y presenta su resultado orientativo. Aparece **Guardado · Envío automático**. Ese mensaje confirma el guardado local y la puesta en cola del envío. El sistema puede entregar los datos más tarde si el teléfono está desconectado. No se requiere un botón de envío.

## Recepción automática en el teléfono

Con ambos dispositivos vinculados, Wear OS transporta cada lectura completa. El receptor de la app guarda el registro incluso si la pantalla de ECG Directo está en segundo plano. Si la app está abierta, actualiza el historial al recibirlo.

La apertura del reloj vuelve a revisar los registros locales que todavía no se han publicado en la cola. El teléfono comprueba el formato, detecta las lecturas ya guardadas y retira el elemento de transferencia después del guardado. El historial que ya existe en ambos dispositivos se conserva.

Una desinstalación o limpieza de datos puede eliminar el historial local. La app no ofrece una copia de seguridad recuperable del historial completo. Exporta a CSV las lecturas que quieras conservar. [Privacidad y sincronización](PRIVACY.md)

## Detalle del registro

La tarjeta superior incluye fecha, resultado y frecuencia estimada cuando el detector obtiene suficiente consistencia. La sección **Trazado** presenta cinco segundos. Los botones **‹ 5 s** y **5 s ›** recorren los 30 segundos.

- **Deriva reducida** centra visualmente la línea base para facilitar la inspección. La amplitud continúa sin calibrar.
- **Ver señal bruta** muestra las muestras originales. El control cambia a **Reducir deriva** para regresar a la vista centrada.
- **Ver hoja completa** abre el registro en horizontal.
- **Exportar CSV** abre el selector de archivos de Android para elegir el destino.

La vista del trazado emplea una escala vertical común calculada para el registro. El tamaño en pantalla no corresponde a una calibración física en milivoltios o milímetros.

## Hoja completa

El teléfono gira a horizontal y muestra las tiras **0–10 s**, **10–20 s** y **20–30 s**. Las tres comparten escala vertical y cubren el mismo registro de una derivación. Puedes alternar la señal centrada y la señal bruta desde el encabezado. **Volver** regresa al detalle.

La hoja es una visualización en pantalla. La exportación disponible es CSV. [Vista completa en la galería](SCREENSHOTS.md)

## Análisis y explicaciones

**Análisis de la señal** muestra, cuando es posible, el número de latidos detectados, el intervalo R–R mediano y su variación. El resultado depende del algoritmo experimental y de la calidad de la señal.

| Resultado | Lectura dentro de la app |
| --- | --- |
| Intervalos estables | El espaciado de los picos detectados presenta variación limitada dentro de esta captura. |
| Intervalos variables | El algoritmo encuentra mayor variación entre intervalos consecutivos. Movimiento, contacto o el ritmo pueden influir. |
| Lectura no concluyente | El detector no obtuvo suficiente consistencia para estimar la frecuencia y los intervalos. El trazado sigue disponible. |

La sección **Cuándo consultar** muestra orientación general y un recordatorio de buscar atención urgente ante dolor torácico, falta de aire o desmayo. La señal no ofrece un diagnóstico y no debe usarse para decidir tratamientos. [Cómo se calcula y qué límites tiene](ANALYSIS.md)

## Historial

Al pie de la pantalla del teléfono aparece **Registro N de M**. **Más reciente** y **Anterior** recorren las lecturas por fecha de inicio. El reloj muestra el resultado del registro más reciente.

## CSV

El archivo contiene una cabecera y 7.500 filas. Las columnas son `start_unix_ms`, `time_ms` y `ecg_raw`. El tiempo relativo avanza en pasos nominales de 4 ms. La primera muestra está en 0 ms y la última en 29.996 ms. La exportación conserva las muestras originales aunque estés visualizando la deriva reducida. [Formato de datos](PRIVACY.md)
