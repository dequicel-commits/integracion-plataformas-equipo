# Respuesta a las observaciones de la Entrega 3

**Proyecto:** Peluditos Pet Chile  
**Asignatura:** Integración de Plataformas — IPLACEX  
**Grupo:** 3  
**Entrega:** Entrega 4 - Examen final

## 1. Modelo BPMN de oportunidades comerciales

Considerando las observaciones realizadas por el profesor, se amplió el alcance del proceso de oportunidades comerciales para permitir la gestión de diferentes promociones:

- Cumpleaños de mascotas.
- Navidad.
- Halloween.
- Día del perro y del gato.
- Aniversarios.
- Lanzamientos de productos.
- Otras promociones configurables.

También se modificó el funcionamiento de las campañas para generar una instancia individual de Flowable por cada cliente elegible, en lugar de procesar a todos los clientes dentro de una sola instancia.

Esto permite registrar de manera independiente la respuesta de cada cliente, identificar si realizó una compra y consultar el resultado de cada promoción.

Además, se incorporó un control para evitar iniciar promociones duplicadas para un mismo cliente.

Se realizaron pruebas de ejecución en Flowable OSS con campañas de cumpleaños y Navidad, verificando las instancias individuales y sus resultados.

**Documentación y evidencias:**

- [Modelo BPMN Entrega 4](../BPMN/TO-BE-Entrega4.png)
- [Proceso BPMN ejecutable](../BPMN/peluditos-integracion-oss-entrega2.bpmn20.xml)
- [Instancias individuales](../Evidencias/Integracion/Entrega-4/INT-Flowable-Campanas-Instancias-Independientes.png)
- [Protección contra duplicados](../Evidencias/Integracion/Entrega-4/INT-Campana-Proteccion-Duplicados.png)

## 2. Alcance y Producto Mínimo Viable (MVP)

Para la entrega final se priorizó un alcance que pudiera ser utilizado por la emprendedora, concentrando el desarrollo en las funcionalidades principales del negocio.

El MVP considera:

- Registro de clientes y mascotas.
- Registro de consultas comerciales.
- Seguimiento de clientes con compra realizada o sin compra.
- Consulta de clientes registrados.
- Gestión de promociones y fechas especiales.
- Seguimiento individual de las promociones.
- Almacenamiento persistente de la información.

Estas funcionalidades se encuentran integradas mediante una interfaz web propia, servicios Jakarta REST, Flowable OSS y cinco External Workers.

Se decidió mantener el contacto con los clientes y el envío de promociones de manera manual, evitando incorporar integraciones adicionales con redes sociales o servicios de mensajería que pudieran aumentar la complejidad del proyecto.

De esta manera, se priorizó un alcance acotado y funcional, considerando el tiempo disponible y las necesidades de la emprendedora.

**Documentación y evidencias:**

- [Panel de gestión](../Evidencias/Integracion/Entrega-4/INT-Panel-Gestion-Promociones.png)
- [Gestión de promociones](../Evidencias/Integracion/Entrega-4/INT-Formulario-Gestion-Promociones.png)
- [Historial de promociones](../Evidencias/Integracion/Entrega-4/INT-Historial-Promociones.png)

## 3. Configuración externa y portabilidad

Se incorporó la configuración mediante variables de entorno para permitir que los principales componentes del sistema puedan ejecutarse en diferentes computadores sin modificar directamente el código fuente.

Entre los parámetros configurables se encuentran:

| Variable | Función |
|---|---|
| PELU_HOST | Dirección del servidor Jakarta |
| PELU_PORT | Puerto del servicio REST |
| PELU_DB_PATH | Ubicación de la base de datos SQLite |
| PELU_INTERFAZ_PATH | Ubicación de la interfaz web |
| FLOWABLE_REST_URL | Dirección REST de Flowable |
| FLOWABLE_API_URL | Dirección de la API de External Workers |
| FLOWABLE_USER | Usuario de Flowable |
| FLOWABLE_PASSWORD | Contraseña de Flowable |
| SERVICIO_PELUDITOS_URL | Dirección del servicio Jakarta |
| WORKER_LOOP | Ejecución continua de los Workers |
| PELU_CAMPANAS_HABILITADAS | Habilitación de promociones |

Las direcciones y puertos utilizados durante las pruebas locales se dejaron documentados como valores de referencia.

Las credenciales se ingresan al momento de configurar el entorno, sin necesidad de incorporarlas directamente al código fuente.

También se actualizó la guía de ejecución, incluyendo los requisitos de software, la configuración de los componentes, el despliegue BPMN y el orden de inicio de los servicios.

### Mejora del inicio automático en Windows

Se incorporó un procedimiento de inicio automático mediante el archivo `Abrir-Peluditos.cmd`, facilitando la ejecución de los componentes del sistema una vez realizada su instalación y configuración inicial.

Este procedimiento permite:

- Iniciar Apache Tomcat cuando no está activo.
- Verificar la disponibilidad de Flowable.
- Solicitar las credenciales de Flowable manteniendo la contraseña oculta en la consola.
- Configurar las variables de entorno necesarias.
- Iniciar Jakarta REST y verificar su respuesta HTTP 200.
- Iniciar los External Workers.
- Abrir el panel de la emprendedora en el navegador.

También se amplió el tiempo de espera de Jakarta para facilitar la descarga de dependencias de Maven durante la primera ejecución en un computador nuevo.

Adicionalmente, mediante la prueba QA-09 se confirmó la instalación y ejecución del sistema en un entorno limpio utilizando Windows Sandbox, incluyendo la creación de las bases de datos y el registro de un cliente en el seguimiento comercial.

**Documentación y evidencias:**

- [Guía de ejecución](GUIA-EJECUCION.md)
- [Arquitectura Entrega 4](../Arquitectura/Arquitectura_Peluditos_Entrega4.png)
- [Inicio automático en Windows](../Evidencias/Integracion/Entrega-4/INT-Inicio-Automatico-Completo.png)

## 4. Evaluación y justificación de SQLite

Como equipo, analizamos la observación del profesor respecto al uso de SQLite y sus limitaciones frente a un escenario multiusuario.

Para esta entrega decidimos mantener SQLite, considerando el alcance del MVP, el tamaño actual del emprendimiento y el tiempo disponible para finalizar la integración.

### Ventajas de SQLite

- No requiere instalar un servidor de base de datos adicional.
- Facilita la instalación y configuración del sistema.
- Permite almacenar información de manera persistente.
- Reduce los requisitos de infraestructura.
- Facilita el respaldo de la información.

### Limitaciones técnicas

SQLite permite realizar consultas concurrentes, pero solo admite una operación de escritura a la vez sobre la base de datos.

En un escenario donde varios usuarios intenten modificar información simultáneamente, podrían producirse esperas o bloqueos temporales.

Por otra parte, SQLite no funciona como un servidor de base de datos independiente, como PostgreSQL o MySQL.

Aunque diferentes usuarios podrían acceder al sistema mediante los servicios REST de Jakarta, un aumento considerable de las operaciones simultáneas podría afectar su rendimiento.

### Comparación de alternativas

| Característica | SQLite | PostgreSQL / MySQL |
|---|---|---|
| Instalación | Sencilla | Requiere configurar un servidor |
| Arquitectura | Base de datos integrada | Cliente-servidor |
| Escrituras concurrentes | Limitadas | Mayor capacidad |
| Administración | Reducida | Requiere mayor administración |
| Escalabilidad | Adecuada para aplicaciones pequeñas | Adecuada para escenarios de mayor demanda |

### Decisión del equipo

Consideramos que SQLite es una alternativa adecuada para el alcance actual del MVP, pero no necesariamente representa la mejor solución para un futuro escenario con numerosos usuarios y operaciones concurrentes.

Si Peluditos Pet Chile aumenta su cantidad de usuarios o necesita operar con mayor concurrencia, recomendamos evaluar una migración a PostgreSQL.

Esta migración permitiría disponer de un motor cliente-servidor con mayor capacidad para administrar conexiones y escrituras simultáneas.

La migración no se incorporó en esta entrega para evitar comprometer la estabilidad del sistema y los plazos establecidos.

Por lo tanto, la permanencia de SQLite corresponde a una decisión asociada al alcance y las restricciones actuales del proyecto, reconociendo sus limitaciones técnicas.

**Documentación relacionada:**

- [Guía de ejecución — Persistencia y justificación de SQLite](GUIA-EJECUCION.md#12-persistencia-de-datos)

## 5. Mejora de la interfaz de registro de mascotas

Se incorporaron campos estructurados en el formulario de registro de mascotas, considerando las sugerencias realizadas por el profesor.

Los campos incorporados permiten registrar:

- Especie de la mascota.
- Tamaño de la mascota.
- Indicador de alergias.
- Detalle de alergias, cuando corresponda.

Estos datos se almacenan mediante los servicios REST y pueden utilizarse para seleccionar clientes según las características de sus mascotas.

La información de alergias también permite apoyar la revisión de productos antes de ofrecer promociones relacionadas con alimentos.

Esto facilita la organización de los datos y permite disponer de información útil para futuras estadísticas y oportunidades comerciales.

**Evidencias:**

- [Formulario de mascotas y alergias](../Evidencias/Integracion/Entrega-4/INT-Formulario-Mascota-Alergias.png)
- [Información almacenada](../Evidencias/Integracion/Entrega-4/INT-SQLite-Cliente-Mascota-Alergias.png)

## 6. Conclusión

Las observaciones realizadas durante la Entrega 3 permitieron orientar las prioridades del equipo para la entrega final.

Se amplió el alcance de las promociones, se incorporó el seguimiento individual por cliente, se definió un MVP acotado, se mejoró la configuración externa y se agregaron campos estructurados para las mascotas.

También se justificó la permanencia de SQLite, reconociendo sus limitaciones y considerando alternativas para una futura ampliación del sistema.

Como mejora adicional, se incorporó el inicio automático en Windows para facilitar la ejecución de la aplicación y reducir los pasos necesarios para su uso habitual.

Con estas mejoras se buscó entregar una solución integrada y usable para la emprendedora, priorizando las funcionalidades principales del negocio.
