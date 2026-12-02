# Evidencias de integración - Entrega 4

En esta carpeta se encuentran las evidencias de integración
de los servicios REST, Flowable OSS, External Workers,
persistencia SQLite e interfaz web de Peluditos Pet Chile.

## Inicio automático en Windows

Se incorporó una mejora para facilitar el inicio de los
componentes de la aplicación desde un único archivo.

La evidencia muestra:

- Inicio de Apache Tomcat.
- Verificación de Flowable mediante HTTP 200.
- Configuración de las variables de entorno.
- Inicio y verificación de Jakarta REST mediante HTTP 200.
- Apertura de la ventana de External Workers.
- Ejecución de la apertura del panel de la emprendedora.

Las credenciales se ingresan durante la ejecución y la
contraseña permanece oculta en la consola.

[Evidencia del inicio automático](INT-Inicio-Automatico-Completo.png)

## Correcciones del seguimiento comercial

**Fecha:** 2 de diciembre de 2026.

A partir de las incidencias detectadas durante las pruebas QA,
se incorporaron nuevas validaciones en el servicio Jakarta REST
y una protección adicional en el Worker 2.

Las correcciones realizadas fueron:

- Validación obligatoria de la decisión de compra.
- Validación del cliente asociado al proceso BPMN.
- Eliminación del cliente por defecto en el Worker 2.
- Mejora de los mensajes de error para la emprendedora.

### Resultados de las pruebas de integración

| Prueba | Resultado | Evidencia |
|---|---|---|
| Seguimiento sin decisión de compra | HTTP 400 | [Ver captura](INT-Validacion-Compra-Obligatoria.png) |
| Seguimiento con ID de otro cliente | HTTP 400 | [Ver captura](INT-Validacion-Cliente-Incorrecto.png) |
| Verificación de los estados de los clientes | Sin modificaciones | [Ver captura](INT-Validacion-Clientes-Sin-Cambios.png) |
| Seguimiento con compra y sin compra | Correcto | [Ver captura](INT-Validacion-Ambas-Rutas.png) |

Ambos componentes Java fueron compilados correctamente,
sin errores ni fallos en las pruebas automatizadas existentes.

Las pruebas de integración permitieron comprobar que las
solicitudes incorrectas son rechazadas sin modificar los
estados de los clientes y que las dos rutas del seguimiento
comercial continúan funcionando correctamente.

Las correcciones se encuentran incorporadas en la rama main,
mediante el commit 2e2ed2f.

El 2 de diciembre de 2026, Felipe completó la validación independiente sobre la versión `06eb2a15`: los dos casos inválidos devolvieron HTTP 400 sin cambiar clientes ni tareas; los recorridos válidos con compra y sin compra devolvieron HTTP 200 y finalizaron en Flowable.

[Resultados, capturas y registros de la reprueba QA](../../QA/Entrega-4/Reprueba-2026-12-02/README.md).
