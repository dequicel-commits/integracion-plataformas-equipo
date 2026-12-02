> Actualización de cierre, 1 de diciembre de 2026: las comprobaciones posteriores están en [la ronda manual del 30 de noviembre](../Prueba2026-11-30/README.md) y [el cierre de QA-09, ejecutada por Lautaro](../Prueba2026-11-30/QA-09-Instalacion-Windows-Sandbox.md). Este documento conserva el resultado y los pendientes que existían el 29 de noviembre.

# Revisión funcional del 29 de noviembre de 2026

**Proyecto:** Peluditos Pet Chile  
**Responsable:** Felipe Quicel  
**Versión probada:** `31831100c2fa1cf4d5b3d8c309d90e458b72de99`  
**Resultado:** siete pruebas comerciales aprobadas dentro del alcance descrito. Campañas, campos nuevos e instalación en otro entorno siguen pendientes.

## Entorno y alcance

Probé una copia de esta versión con Windows, Java 21.0.12, Maven 3.10.0 y Flowable OSS 7.2.0. El servicio Jakarta REST funcionó en el puerto 7072 y Flowable en el 8080. Utilicé SQLite para los registros comerciales y H2 persistente para el motor, con bases separadas de las pruebas anteriores.

Esta revisión corresponde a los recorridos de registro y seguimiento comercial. No acredita el funcionamiento de las campañas ni una instalación en otro computador. Los resultados del 25 de noviembre se conservan como una ejecución anterior.

## Resultados

| Caso | Prueba | Resultado comprobado |
| --- | --- | --- |
| FINAL-01 | Registro y seguimiento con compra | Cliente 1 guardado; estado Compra realizada; instancia finalizada sin tareas pendientes. |
| FINAL-02 | Registro y seguimiento sin compra | Cliente 2 guardado; estado Sin compra; instancia finalizada por la ruta correspondiente. |
| FINAL-03 | Listado | Los datos visibles y los estados coinciden con los registros consultados por API. |
| FINAL-04 | Formulario vacío | El navegador bloquea el avance; no aparece un cliente ni un proceso adicional. |
| FINAL-05 | Correo sin arroba | El navegador rechaza correoinvalido; no aparece un cliente ni un proceso adicional. |
| FINAL-06 | Persistencia tras reinicio | Se conservan tres clientes, la instancia y tarea pendientes, y los historiales de los procesos finalizados. |
| FINAL-07 | Recorrido posterior al reinicio | Se guarda el cliente 4 y se completa su seguimiento con compra; los registros anteriores se mantienen. |

Los siete casos quedaron aprobados para esta versión. Las validaciones FINAL-04 y FINAL-05 corresponden al navegador; no prueban todos los campos ni el rechazo de solicitudes directas al servidor.

## Registro, compra y sin compra

Registré a Cliente QA Final Compra con Lunita QA Final y a Cliente QA Final sin compra con Copito QA Final. Completé el seguimiento de uno con compra y del otro sin compra. El listado mostró ambos estados.

![Listado con las dos rutas](Capturas/FINAL-03-01-listado-ambas-rutas.png)

La consola registró respuestas HTTP 201 para el guardado del Worker 1 y HTTP 200 para las actualizaciones del Worker 2. Las comprobaciones del historial también confirmaron el fin de cada instancia.

![Trabajos procesados por los workers](Capturas/FINAL-06-02-workers-antes-apagado.png)

Registros: [después de registrar al cliente 1](Registros/FINAL-01-despues-registro.json), [compra del cliente 1](Registros/FINAL-01-despues-compra.json), [registro del cliente 2](Registros/FINAL-02-despues-registro.json) y [sin compra del cliente 2](Registros/FINAL-02-despues-sin-compra.json).

## Validaciones del navegador

Intenté avanzar con el formulario vacío y después con un correo sin arroba. En ambos casos el navegador impidió continuar. Las consultas posteriores conservaron los dos clientes anteriores y no mostraron nuevos procesos activos.

![Formulario vacío](Capturas/FINAL-04-01-formulario-vacio-rechazado.png)

![Correo con formato incorrecto](Capturas/FINAL-05-01-correo-sin-arroba-rechazado.png)

Registros: [formulario vacío](Registros/FINAL-04-despues-formulario-vacio.json) y [correo incorrecto](Registros/FINAL-05-despues-correo-invalido.json).

## Persistencia

Antes del reinicio dejé al cliente 3 En seguimiento. Detuve los componentes y comprobé que los puertos 7072 y 8080 dejaran de aceptar conexiones. Luego reinicié utilizando las mismas rutas de las bases.

![Flowable detenido](Capturas/FINAL-06-04-Flowable-apagado.png)

Después se recuperaron los tres clientes con los mismos datos y estados. La comparación de Flowable conservó los IDs de la instancia y tarea pendientes y los historiales anteriores. El cliente 3 quedó pendiente de forma deliberada.

![Tres clientes recuperados después del reinicio](Capturas/FINAL-06-07-listado-tres-clientes-tras-reinicio.png)

Registros: [antes del reinicio](Registros/FINAL-06-antes-reinicio.json), [componentes detenidos](Registros/FINAL-06-apagado.json), [datos recuperados](Registros/FINAL-06-datos-despues-reinicio.json) y [comparación de Flowable](Registros/FINAL-06-Flowable-despues-reinicio.json).

## Recorrido posterior al reinicio

Registré a Cliente QA Final Post Reinicio con Sam QA Final. Se creó el cliente 4 y después completé su seguimiento con compra. La API y el historial confirmaron el guardado, el resultado y el fin del proceso. Los clientes 1, 2 y 3 conservaron sus datos.

![Registro posterior al reinicio](Capturas/FINAL-07-01-registro-tras-reinicio.png)

![Seguimiento posterior al reinicio](Capturas/FINAL-07-02-seguimiento-tras-reinicio.png)

Registros: [cliente 4 registrado](Registros/FINAL-07-despues-registro.json) y [seguimiento del cliente 4](Registros/FINAL-07-despues-seguimiento.json).

## Pendientes del cierre

- Integrar y probar campañas de cumpleaños y fechas especiales desde la interfaz propia.
- Comprobar una instancia independiente por cliente y el guardado individual de su resultado.
- Verificar especie, tamaño y alergias de extremo a extremo.
- Ejecutar QA-09 siguiendo la documentación en otro entorno.
- Repetir las pruebas afectadas cuando se incorpore el commit definitivo.

Estas evidencias permiten publicar el avance de QA del 29 de noviembre. No constituyen una aprobación completa del examen final.
