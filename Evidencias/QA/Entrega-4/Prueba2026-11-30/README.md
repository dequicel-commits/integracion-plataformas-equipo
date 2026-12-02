# Pruebas manuales de campañas

Peluditos Pet Chile · Felipe Quicel · 30 de noviembre de 2026

En esta ronda revisé el registro de clientes, los filtros de las promociones, el seguimiento individual y la recuperación del listado después de reiniciar los componentes. Guardé las capturas de las pruebas y registré dos problemas con los campos opcionales. Después de la corrección del equipo, repetí ese registro y revisé el resultado.

Las pruebas principales corresponden a la versión `6b9d73a853dffa75de7463accdb7f18bf4de440c`. La repetición del registro con los workers corregidos corresponde a `f557b095712ae7aad12236c8ea9fb9a7899c3497`.

Este informe reúne las acciones que ejecuté desde el navegador y la terminal. Las capturas muestran los resultados que obtuve. La comprobación de tarea ajena se hizo mediante un script que ejecuté en PowerShell; su resultado se adjunta por separado.

## Clientes de prueba

Primero registré siete clientes, de A a G, con distintas condiciones:

- A, B y C tienen perros pequeños, cumpleaños en noviembre y autorización para recibir promociones.
- D cumple en diciembre.
- E no autoriza promociones.
- F tiene un gato grande y G un perro mediano.

Para B ingresé una alergia ficticia con descripción y revisé que apareciera en el resumen. En las fechas ingresadas, A quedó con 2019-11-05 y D con 2026-12-05. Usé estos casos para comprobar el filtro por mes; no evalué la validación de fechas futuras.

![Resumen de B con la descripción de alergias](Capturas/MANUAL-03-resumen-B-alergia.png)

Después del envío, el listado mostró los siete clientes en seguimiento.

![Listado de los siete clientes](Capturas/MANUAL-10-listado-siete-clientes-A-G.png)

## Cumpleaños y resultados individuales

Seleccioné cumpleaños de noviembre de 2026 para perros pequeños. La consulta encontró tres clientes y al iniciar la promoción aparecieron A, B y C, con cero duplicados.

![Promociones de cumpleaños para A, B y C](Capturas/MANUAL-15-cumpleanos-tres-iniciadas-A-B-C.png)

Completé A con compra y B sin compra. Dejé C pendiente para comprobar que los resultados se registraran por separado. En el listado, A y B quedaron finalizados y C mantuvo su revisión pendiente.

![A con compra, B sin compra y C pendiente](Capturas/MANUAL-19-A-compra-B-sin-compra-C-pendiente.png)

## Navidad y duplicados

Seleccioné Navidad 2026, Perro y Pequeño. El campo del mes de cumpleaños se ocultó. La consulta encontró cuatro clientes y al iniciar aparecieron A, B, C y D. D quedó incluido aunque cumple en diciembre. Con estos filtros, E, F y G quedaron fuera.

![Consulta de Navidad con cuatro clientes elegibles](Capturas/MANUAL-21-Navidad-cuatro-elegibles.png)

El listado quedó con siete promociones: tres de cumpleaños y cuatro de Navidad.

![Cuatro promociones de Navidad y siete en total](Capturas/MANUAL-22-Navidad-cuatro-iniciadas-siete-total.png)

Intenté iniciar nuevamente la misma promoción de Navidad. El sistema indicó cero promociones nuevas y cuatro clientes que ya la tenían. El total se mantuvo en siete.

![Reintento de Navidad sin duplicados](Capturas/MANUAL-23-Navidad-cero-nuevas-cuatro-duplicadas.png)

## Reinicio y continuación del seguimiento

Detuve los workers, el servicio y Flowable con Ctrl+C. Después inicié los componentes nuevamente con las mismas bases y actualicé el listado.

Las siete promociones seguían disponibles. A conservó el resultado con compra, B siguió sin compra, C mantuvo su cumpleaños pendiente y las cuatro promociones de Navidad también quedaron pendientes.

![Listado recuperado después del reinicio](Capturas/MANUAL-24-campanas-conservadas-tras-reinicio.png)

Luego retomé la promoción de cumpleaños de C y la completé sin compra. El listado mostró C finalizada y las cuatro promociones de Navidad continuaron pendientes.

![Cumpleaños de C completado después del reinicio](Capturas/MANUAL-25-C-finalizada-despues-reinicio.png)

Esta prueba comprueba lo observado al recuperar y utilizar el listado. No presenta una comparación técnica de los identificadores internos de Flowable.

## Consulta sin clientes y tarea ajena

Consulté Navidad 2026 para Otra mascota y tamaño Grande. El resultado fue cero clientes y el botón «Iniciar promoción» quedó inhabilitado. Esta comprobación corresponde a la interfaz.

![Consulta sin clientes elegibles](Capturas/MANUAL-28-campana-sin-elegibles.png)

También ejecuté en PowerShell el script de prueba de tarea ajena. Intentó avanzar la promoción de A usando una tarea de B. La salida indicó HTTP 409, que era el resultado esperado, y mostró que los clientes y las promociones no cambiaron.

![Resultado de la prueba de tarea ajena](Capturas/MANUAL-29-tarea-ajena-rechazada-409.png)

Se adjunta el [registro generado por esa ejecución](Registros/20261130-162538-tarea-ajena.json). Esta prueba se ejecutó desde la terminal, no desde el formulario.

## Campos opcionales: problema encontrado

Registré a H con Nube Manual, sin correo ni cumpleaños. El resumen no mostró esos campos. Después del envío abrí la API de clientes en el navegador y observé que se habían guardado valores de ejemplo.

![Resumen de H sin correo ni cumpleaños](Capturas/MANUAL-26-resumen-H-sin-cumpleanos.png)

Registré dos incidencias:

- **INC-01:** el cumpleaños vacío se guardó como `2026-11-15`.
- **INC-02:** el correo vacío se guardó como `camila.rojas@correo.cl`.

En ambos casos esperaba que el campo se mantuviera vacío o nulo. Informé el resultado al equipo.

![Valores de ejemplo observados en H](Capturas/MANUAL-27-H-fecha-ejemplo-en-API.png)

## Repetición con la corrección

Después de la corrección de Worker 1 realizada por Geraldine, repetí la prueba con los workers actualizados. Registré a I con Sol Manual y dejé correo y cumpleaños vacíos.

Antes de enviar marqué alergias sin completar su descripción. El navegador impidió continuar y pidió llenar el campo. Después escribí el detalle ficticio y pude revisar el resumen.

![El detalle de alergias vacío impide continuar](Capturas/MANUAL-31-alergias-detalle-vacio-rechazado.png)

![Resumen permitido después de completar el detalle](Capturas/MANUAL-32-alergias-con-detalle-permite-resumen.png)

Confirmé el envío y volví a abrir la API de clientes en el navegador. I apareció con correo y cumpleaños en `null`, el indicador de alergias en `true` y la descripción que había ingresado.

![Resultado corregido de I en la API](Capturas/MANUAL-33-I-correo-cumpleanos-null-corregidos.png)

Con este resultado marqué INC-01 e INC-02 como corregidas y verificadas para registros nuevos. H conserva los valores de la prueba anterior; no modifiqué ese registro.

## Estado de esta ronda

La [matriz de pruebas](MATRIZ-RONDA-MANUAL.csv) indica el resultado y la captura correspondiente a cada caso. Las [incidencias](INCIDENCIAS.json) conservan el error observado y el resultado de la repetición.

Esta ronda cubre el seguimiento de campañas. No repetí aquí el recorrido completo del seguimiento comercial.

## Actualización de QA-09 · 1 de diciembre de 2026

Lautaro confirmó la instalación desde cero en Windows Sandbox el 30 de noviembre: inició los componentes, se crearon las bases y registró un cliente que apareció en Seguimiento comercial. El 1 de diciembre volvió a confirmar el funcionamiento del inicio automático actualizado.

Incorporé ese resultado a la matriz como «Aprobada según reporte de Lautaro». La instalación fue ejecutada por él; mis pruebas manuales del 30 de noviembre se mantienen con su alcance original.

El [cierre de QA-09](QA-09-Instalacion-Windows-Sandbox.md) recoge las confirmaciones, el entorno y el alcance informado. No se adjuntan capturas ni logs de esa sesión de Sandbox en el ZIP recibido. Las tareas de preparación y entrega del video se gestionan por separado.
