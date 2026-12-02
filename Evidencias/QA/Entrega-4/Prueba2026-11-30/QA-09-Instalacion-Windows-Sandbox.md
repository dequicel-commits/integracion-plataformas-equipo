# QA-09 · Instalación en Windows Sandbox

**Proyecto:** Peluditos Pet Chile  
**Ejecutor:** Lautaro Salinas  
**Fecha de la instalación reportada:** 30 de noviembre de 2026  
**Confirmación del inicio actualizado:** 1 de diciembre de 2026  
**Resultado:** aprobada según el reporte de ejecución de Lautaro.  
**Actualización del informe QA:** Felipe Quicel, 1 de diciembre de 2026.

## Qué se comprobó

Lautaro informó que hizo la instalación desde cero en Windows Sandbox, con JDK 17, Maven 3.9.9, Tomcat 10.1 y Flowable OSS 7.2.0. Desplegó el BPMN e inició Jakarta REST y los External Workers.

Según su confirmación, el sistema creó las bases `peluditos.db` y `ossdb`. Después registró un cliente y lo encontró en Seguimiento comercial.

En la primera ejecución observó que la descarga del plugin exec de Maven podía superar el tiempo de espera del inicio. Informó que el reintento funcionaba al quedar las dependencias en caché. El 1 de diciembre Geraldine comunicó la ampliación del tiempo de espera y la incorporación del inicio automático a main. Ese mismo día Lautaro volvió a probar el inicio y confirmó que funcionaba.

## Confirmaciones del ejecutor

Comunicación del equipo, 30 de noviembre de 2026, 23:47:28, Lautaro:

> @Felipe: Confirmada la prueba QA-09 en Windows limpio (Windows Sandbox) ✅. Instalando desde cero JDK 17, Maven 3.9.9, Tomcat 10.1 y Flowable 7.2.0, desplegando el BPMN e iniciando Jakarta REST + External Workers, el sistema levantó correctamente, creó peluditos.db y ossdb, y al registrar un cliente apareció en Seguimiento comercial sin problemas. Puedes actualizar el informe QA y grabar tu parte del video 👍.

Comunicación del equipo, 1 de diciembre de 2026, 18:15:17, Lautaro:

> ya lo probe e inicia del 10, gran trabajo Geraldine

El [documento de respuesta a las observaciones](../../../../Documentacion/RESPUESTA-OBSERVACIONES-ENTREGA4.md) también deja constancia de la instalación en Windows Sandbox.

## Alcance del cierre

La ejecución en Sandbox corresponde a Lautaro. Felipe incorpora su resultado al informe y a la matriz de QA; no lo presenta como una instalación realizada personalmente.

El respaldo disponible en esta actualización es la confirmación escrita del ejecutor y la documentación del equipo. El ZIP revisado no incluye capturas ni logs propios de esa sesión de Sandbox. La imagen de inicio automático que aparece en las evidencias de integración no se identifica aquí como una captura de Sandbox.

Se documenta la instalación, el arranque y el registro visible en Seguimiento comercial. No se atribuyen a esta sesión pruebas de campañas, de compra o sin compra, ni de persistencia tras reinicio que no fueron descritas en esos mensajes.

La copia del repositorio revisada para actualizar los documentos es `e937069e5e6832e1922b9fb11ad8de4b23687df5`. Los mensajes no indican el commit exacto instalado en Sandbox, por lo que no se le asigna ese identificador a la ejecución.

QA-09 queda cerrada en la matriz con la indicación «Aprobada según reporte de Lautaro». Las capturas y resultados de las pruebas manuales de Felipe del 30 de noviembre se conservan sin cambios.
