# Reprueba final del seguimiento comercial

**Responsable:** Felipe Quicel  
**Fecha:** 2 de diciembre de 2026  
**Versión probada:** `06eb2a15cc9663e31354b943e039cb7cf791621c`  
**Resultado:** cuatro comprobaciones aprobadas.

Después de que el equipo corrigió las dos incidencias reportadas, repetí las solicitudes que habían fallado y comprobé los dos recorridos válidos del seguimiento comercial.

Ejecuté la reprueba desde PowerShell con Flowable OSS 7.2.0, Jakarta REST y los workers de la versión corregida. Usé dos clientes ficticios nuevos, QA CIERRE A y QA CIERRE B, con SQLite y H2 separadas de las pruebas anteriores. El servicio funcionó en el puerto 17074 y el motor en el 18082, ambos locales.

## Resultados

| Comprobación | Resultado observado | Estado |
|---|---|---|
| Enviar `{}` sin `compraRealizada` | HTTP 400. Se mantuvieron los datos de ambos clientes y sus tareas pendientes. | Aprobada |
| Enviar el ID de B al caso de A | HTTP 400. Se mantuvieron los datos de ambos clientes y sus tareas pendientes. | Aprobada |
| Completar A con `compraRealizada: true` | HTTP 200. A cambió de En seguimiento a Compra realizada. El proceso terminó en Venta concretada. | Aprobada |
| Completar B con `compraRealizada: false` | HTTP 200. B cambió de En seguimiento a Sin compra. El proceso terminó en Venta no concretada de potencial cliente. | Aprobada |

Los dos rechazos se comprobaron antes de completar los recorridos válidos. Para verificar que no hubo cambios se compararon los registros de A y B y los identificadores de sus tareas antes y después de cada solicitud. En los recorridos válidos también se consultó el historial de Flowable para comprobar la finalización del proceso.

## Capturas de la ejecución

**Decisión de compra obligatoria:**

![Solicitud sin decisión rechazada con HTTP 400](Capturas/01-decision-obligatoria.PNG)

**Cliente correspondiente al caso:**

![ID de otro cliente rechazado sin cambios](Capturas/02-cliente-correcto.PNG)

**Recorridos con compra y sin compra:**

![Ambos recorridos válidos con HTTP 200 y procesos finalizados](Capturas/03-recorridos-validos.png)

Las capturas se conservaron tal como fueron proporcionadas durante la ejecución, sin editar su contenido.

## Registros

- [Decisión de compra obligatoria](Registros/01-decision-obligatoria.json)
- [ID de otro cliente rechazado](Registros/02-cliente-correcto.json)
- [Recorrido con compra](Registros/03-ruta-con-compra.json)
- [Recorrido sin compra](Registros/04-ruta-sin-compra.json)
- [Resumen de la reprueba](Registros/resumen-reprueba.json)
- [Versión y alcance](version-y-alcance.json)
- [Índice de archivos y hashes](indice-evidencias.json)

## Cierre

Las dos incidencias del seguimiento comercial quedan cerradas para la versión probada. Las solicitudes inválidas se rechazan sin avanzar los casos, y los recorridos válidos con compra y sin compra siguen funcionando.

Esta reprueba cubre las correcciones del seguimiento comercial. Las pruebas manuales de campañas, los campos opcionales, las alergias y la persistencia de las rondas anteriores se conservan en sus informes. La instalación QA-09 en Windows Sandbox corresponde a la ejecución reportada por Lautaro; no se volvió a ejecutar como parte de esta ronda.
