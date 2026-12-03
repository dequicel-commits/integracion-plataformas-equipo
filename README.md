# Peluditos Pet Chile — Integración de Plataformas

**Proyecto académico — IPLACEX**

Sistema de gestión comercial desarrollado para **Peluditos Pet Chile**,
orientado al registro de clientes y mascotas, la atención de consultas,
el seguimiento comercial y la gestión de promociones.

La solución integra las siguientes tecnologías:

- **BPMN y Flowable Engine OSS 7.2.0:** automatización de procesos.
- **Java con Jakarta REST:** servicios web.
- **External Workers:** ejecución de tareas automáticas.
- **SQLite:** almacenamiento de información comercial.
- **H2:** almacenamiento de procesos e historial de Flowable.
- **HTML, CSS y JavaScript:** interfaz web.
- **Apache Tomcat 10.1:** ejecución de Flowable OSS.
- **Maven:** compilación y ejecución de los componentes Java.

**Profesor:** Santiago Neira  
**Grupo:** 3  
**Etapa:** Entrega 4 — Examen final  
**Fecha de entrega:** 3 de diciembre de 2026  
**Versiones anteriores:** `entrega-1`, `entrega-2` y Entrega 3.

---

## 1. Integrantes del equipo

| Integrante | Rol en Entrega 4 |
|---|---|
| Elvis Brayan Gutiérrez Bernal | Implementador |
| Felipe Octavio Quicel Soto | QA / Tester |
| Geraldine Andrea González Acuña | Integradora |
| Lautaro Nelson Salinas Alvear | Analista y modelador BPMN |

## 2. Objetivo del proyecto

Implementar una solución que facilite el registro y seguimiento
comercial de los clientes de Peluditos Pet Chile, incorporando
la gestión de promociones y oportunidades comerciales.

La aplicación permite:

- Registrar consultas de potenciales clientes.
- Registrar información de clientes y mascotas.
- Iniciar procesos BPMN mediante Flowable OSS.
- Guardar y consultar información comercial.
- Gestionar el seguimiento de clientes.
- Registrar compras realizadas y no realizadas.
- Gestionar promociones de cumpleaños y fechas especiales.
- Seleccionar clientes que autorizaron recibir promociones.
- Evitar promociones duplicadas.
- Consultar estados y resultados comerciales.
- Mantener un historial de promociones.

La Entrega 4 reúne los avances de las entregas anteriores,
completando la integración de los componentes, la persistencia
de los datos, la configuración externa y la instalación del
sistema en otro entorno.

## 3. Arquitectura de la solución

La solución utiliza componentes que se comunican mediante
servicios REST.

![Arquitectura Peluditos Pet Chile](Arquitectura/Arquitectura_Peluditos_Entrega4.png)

### Componentes principales

| Componente | Función |
|---|---|
| Interfaz web | Registro, seguimiento comercial y promociones |
| Jakarta REST | Comunicación entre la interfaz, Flowable y SQLite |
| Flowable OSS | Ejecución y control de los procesos BPMN |
| External Worker 1 | Registro de clientes y mascotas |
| External Worker 2 | Actualización del seguimiento comercial |
| External Worker 3 | Selección de clientes elegibles para promociones |
| External Worker 4 | Registro de resultados de promociones |
| External Worker 5 | Consulta de clientes pendientes de promociones |
| SQLite | Almacenamiento de información comercial |
| H2 | Almacenamiento de procesos e historial de Flowable |
| Inicio automático | Inicio de los componentes y apertura de la aplicación |

La arquitectura completa se encuentra disponible en:

- [Documentación de arquitectura](Arquitectura/README.md)
- [Diagrama editable](Arquitectura/Arquitectura_Peluditos_Entrega4.mmd)

## 4. Estructura del repositorio

| Archivo o carpeta | Contenido |
|---|---|
| README.md | Presentación general del proyecto |
| Actas | Registros de coordinación del equipo |
| Arquitectura | Diagramas de arquitectura |
| BPMN | Modelos de procesos |
| Inicio-Windows | Archivos de inicio automático |
| interfaz-peluditos | Interfaz web propia |
| servicio-peluditos | Servicios Jakarta REST y SQLite |
| external-worker-peluditos | Aplicación de los cinco External Workers |
| Documentacion | Guías y documentación del proyecto |
| Evidencias | Capturas y resultados de las pruebas |
| Videos | Material audiovisual |
| configuracion.env.ejemplo | Parámetros de configuración de referencia |

## 5. Requisitos para ejecutar el proyecto

| Herramienta | Versión de referencia |
|---|---|
| Java JDK | 17 |
| Apache Maven | 3.9 o superior |
| Apache Tomcat | 10.1 |
| Flowable OSS | 7.2.0 |
| SQLite JDBC | 3.47.1.0 |
| Jakarta REST / Jersey | 3.1.11 |

También se requiere:

- Un navegador web.
- Acceso al repositorio.
- Windows para utilizar los archivos de inicio automático.

Visual Studio Code es opcional.

Las pruebas de instalación se realizaron en Windows.
Para utilizar otro sistema operativo se deberán adaptar
los comandos correspondientes.

## 6. Configuración mediante variables de entorno

La aplicación utiliza variables de entorno para evitar
que las direcciones, rutas y credenciales dependan de
un computador específico.

| Variable | Descripción | Valor de referencia |
|---|---|---|
| PELU_HOST | Dirección de Jakarta REST | localhost |
| PELU_PORT | Puerto de Jakarta REST | 7072 |
| PELU_DB_PATH | Ubicación de SQLite | Ruta del archivo peluditos.db |
| PELU_INTERFAZ_PATH | Ubicación de la interfaz | Ruta de interfaz-peluditos |
| PELU_CAMPANAS_HABILITADAS | Habilitar promociones | true |
| FLOWABLE_REST_URL | API general de Flowable | http://localhost:8080/flowable-rest/service |
| FLOWABLE_API_URL | API de trabajos externos | http://localhost:8080/flowable-rest/external-job-api |
| FLOWABLE_USER | Usuario de Flowable | rest-admin |
| FLOWABLE_PASSWORD | Contraseña de Flowable | Ingreso privado |
| SERVICIO_PELUDITOS_URL | Dirección del servicio comercial | http://localhost:7072 |
| WORKER_LOOP | Ejecución continua de los Workers | true |
| CATALINA_HOME | Ubicación de Apache Tomcat | Ruta de instalación |

Se proporciona un archivo independiente de configuración
de ejemplo, sin contraseñas reales:

[Configuración de ejemplo](configuracion.env.ejemplo)

Este archivo sirve como referencia y no se carga
automáticamente.

Los procedimientos de configuración se encuentran
explicados en la [guía de ejecución](Documentacion/GUIA-EJECUCION.md).

## 7. Modelo BPMN

El proyecto utiliza Flowable OSS para ejecutar los
procesos comerciales y promocionales.

![Modelo BPMN Entrega 4](BPMN/TO-BE-Entrega4.png)

Archivo ejecutable:

`BPMN/peluditos-integracion-oss-entrega2.bpmn20.xml`

El archivo conserva su nombre original, pero contiene
el proceso utilizado en la Entrega 4.

Identificador del proceso:

`peluditosPetChileTOBE12`

Para desplegar el modelo desde PowerShell:

```powershell
curl.exe -i -u rest-admin -F "file=@BPMN/peluditos-integracion-oss-entrega2.bpmn20.xml" "http://localhost:8080/flowable-rest/service/repository/deployments"
```

Se debe ingresar la contraseña cuando sea solicitada.

El resultado esperado es HTTP 201.

No es necesario desplegar nuevamente el proceso si la
versión requerida ya se encuentra disponible.

[Consultar los modelos BPMN](BPMN/)

## 8. Instalación y ejecución

### Instalación inicial

1. Instalar Java, Maven y Apache Tomcat.
2. Descargar el repositorio.
3. Preparar Flowable OSS y su base de datos H2.
4. Desplegar el modelo BPMN.
5. Configurar las variables de entorno.
6. Compilar los componentes Java.
7. Iniciar Jakarta REST.
8. Iniciar los External Workers.
9. Abrir la interfaz web.
10. Comprobar el funcionamiento del sistema.

### Ejecución manual de Jakarta REST

Desde la carpeta `servicio-peluditos` y después de
configurar las variables de entorno:

```powershell
mvn clean package
mvn compile exec:java "-Dexec.mainClass=cl.iplacex.peluditos.ServidorJakarta"
```

### Ejecución manual de los External Workers

Desde la carpeta `external-worker-peluditos` y después
de configurar las variables correspondientes:

```powershell
mvn clean package
mvn compile exec:java "-Dexec.mainClass=cl.iplacex.peluditos.App" "-Dexec.args=--loop"
```

Las instrucciones completas se encuentran en:

[Guía de ejecución y configuración](Documentacion/GUIA-EJECUCION.md)

### Inicio automático en Windows

Una vez realizada la instalación inicial, la emprendedora
puede iniciar la aplicación haciendo doble clic en:

`Inicio-Windows/Abrir-Peluditos.cmd`

El inicio automático permite:

- Iniciar Tomcat si se encuentra detenido.
- Solicitar las credenciales de Flowable.
- Comprobar la disponibilidad de Flowable REST.
- Configurar las variables de entorno.
- Iniciar Jakarta REST.
- Comprobar la disponibilidad del servicio.
- Iniciar los cinco External Workers.
- Abrir el panel de la emprendedora.

![Inicio automático](Evidencias/Integracion/Entrega-4/INT-Inicio-Automatico-Completo.png)

Las ventanas de los componentes deben permanecer abiertas
mientras se utiliza la aplicación.

## 9. Acceso a la aplicación

| Pantalla | Dirección local |
|---|---|
| Registro de consultas | http://localhost:7072/interfaz/index.html |
| Panel de la emprendedora | http://localhost:7072/interfaz/emprendedora.html |
| Clientes registrados | http://localhost:7072/interfaz/clientes.html |
| Seguimiento comercial | http://localhost:7072/interfaz/seguimiento.html |
| Gestión de promociones | http://localhost:7072/interfaz/campanas.html |

Estas direcciones corresponden a la configuración local
de referencia.

## 10. External Workers

Los cinco External Workers se ejecutan desde una misma
aplicación Java.

| Worker | Topic | Función |
|---|---|---|
| Worker 1 | guardar-cliente-peluditos | Registrar clientes y mascotas |
| Worker 2 | actualizar-seguimiento-peluditos | Actualizar el seguimiento comercial |
| Worker 3 | seleccionar-clientes-campana | Seleccionar clientes elegibles |
| Worker 4 | registrar-seguimiento-campana | Registrar resultados de promociones |
| Worker 5 | consultar-pendientes-campana | Consultar clientes pendientes |

Los Workers permiten comunicar las tareas de Flowable
con los servicios REST y continuar los procesos según
los resultados obtenidos.

## 11. Catálogo de servicios web

| Método | Ruta | Función |
|---|---|---|
| POST | /api/consultas/{referencia} | Iniciar una consulta en Flowable |
| POST | /api/consultas/{casoId}/seguimiento | Registrar seguimiento comercial |
| POST | /api/clientes | Registrar cliente y mascota |
| GET | /api/clientes | Consultar clientes |
| PUT | /api/clientes/{id}/seguimiento | Actualizar seguimiento comercial |
| GET | /api/seguimiento | Comprobar disponibilidad del servicio |
| POST | /api/campanas/elegibles | Consultar clientes elegibles |
| POST | /api/campanas/iniciar | Iniciar promociones individuales |
| GET | /api/campanas/seguimiento | Consultar historial y tareas |
| POST | /api/campanas/seguimiento/{id}/avanzar | Avanzar tareas de promociones |
| PUT | /api/clientes/{id}/seguimiento-campana | Registrar resultados de promociones |
| GET | /api/clientes/campanas/{identificadorCampana}/pendientes | Consultar clientes pendientes |

Los servicios utilizan JSON para intercambiar información.

## 12. Seguimiento comercial y promociones

### Seguimiento comercial

Los estados comerciales principales son:

- **En seguimiento:** cliente registrado, pendiente de decisión.
- **Compra realizada:** cliente que concretó la compra.
- **Sin compra:** cliente que no concretó la compra.

El sistema exige indicar la decisión de compra y
comprueba que el cliente corresponda al proceso BPMN
asociado.

### Gestión de promociones

La emprendedora puede gestionar promociones relacionadas con:

- Cumpleaños de mascotas.
- Navidad.
- Halloween.
- Día del perro.
- Día del gato.
- Aniversarios.
- Lanzamientos de productos.
- Otras promociones configurables.

Se consideran los clientes que han autorizado recibir
promociones.

El sistema genera procesos individuales y evita iniciar
promociones duplicadas para un mismo cliente.

Los resultados de las promociones se almacenan de forma
separada del seguimiento comercial.

## 13. Persistencia de datos

La solución utiliza dos bases de datos con diferentes
responsabilidades.

### SQLite

Almacena:

- Clientes.
- Mascotas.
- Información comercial.
- Seguimientos.
- Resultados de promociones.

### H2

Almacena:

- Instancias de procesos.
- Tareas.
- Variables de Flowable.
- Historial de ejecución.

Durante las pruebas se comprobó que la información
permanece disponible después de reiniciar los componentes.

SQLite permite utilizar una base de datos sencilla
sin instalar un servidor adicional.

Para conservar la información se deben mantener las
rutas de las bases de datos utilizadas.

La configuración está disponible en la guía de ejecución.

## 14. Pruebas y resultados

Durante la Entrega 4 se realizaron pruebas de implementación,
integración y QA.

| Prueba | Resultado |
|---|---|
| Compilación de los componentes Java | Correcto |
| Registro de clientes y mascotas | Correcto |
| Ejecución de procesos BPMN | Correcto |
| Seguimiento con compra | Correcto |
| Seguimiento sin compra | Correcto |
| Persistencia SQLite | Correcto |
| Persistencia H2 | Correcto |
| Gestión de promociones | Correcto |
| Selección de clientes elegibles | Correcto |
| Protección contra duplicados | Correcto |
| Inicio automático | Correcto |
| Instalación en Windows Sandbox | Correcto |
| Validación de la decisión de compra | Correcto |
| Validación del cliente asociado al proceso | Correcto |

### Correcciones del 2 de diciembre de 2026

Durante las pruebas QA se identificaron dos problemas
relacionados con el seguimiento comercial.

Se corrigió:

- El avance sin indicar la decisión de compra.
- El envío de un identificador de cliente que no
  correspondía al proceso asociado.

Las solicitudes incorrectas fueron rechazadas mediante
HTTP 400 sin modificar los datos de los clientes.

Posteriormente, Felipe realizó una validación independiente
y confirmó que ambas incidencias fueron solucionadas y
que los recorridos válidos continúan funcionando.

[Resultados de la validación final](Evidencias/QA/Entrega-4/Reprueba-2026-12-02/README.md)

### Instalación en otro entorno

Lautaro comprobó la instalación del sistema desde cero
en Windows Sandbox.

Se verificó la instalación de las herramientas,
el despliegue BPMN, la ejecución de los componentes
y el registro de un cliente.

[Prueba QA-09](Evidencias/QA/Entrega-4/Prueba2026-11-30/QA-09-Instalacion-Windows-Sandbox.md)

## 15. Evidencias y documentación

### Evidencias de la Entrega 4

- [Evidencias BPMN](Evidencias/BPMN/)
- [Evidencias de implementación](Evidencias/Implementacion/Entrega-4/)
- [Evidencias de integración](Evidencias/Integracion/Entrega-4/)
- [Evidencias QA](Evidencias/QA/Entrega-4/)
- [Informe de pruebas QA](Evidencias/QA/Entrega-4/INFORME-PRUEBAS-QA.md)

### Documentación del proyecto

- [Índice de documentación](Documentacion/README.md)
- [Guía de ejecución y configuración](Documentacion/GUIA-EJECUCION.md)
- [Configuración de ejemplo](configuracion.env.ejemplo)
- [Respuesta a las observaciones del profesor](Documentacion/RESPUESTA-OBSERVACIONES-ENTREGA4.md)
- [Arquitectura](Arquitectura/README.md)
- [Modelos BPMN](BPMN/README.md)

### Documentación de entregas anteriores

Se mantienen los documentos anteriores para conocer
los avances y cambios realizados durante el desarrollo
del proyecto.

- [Análisis de requisitos](Documentacion/Analisis/ANALISIS-REQUISITOS-ENTREGA3.md)
- [Requisitos del proyecto y resultados de las pruebas](Documentacion/Analisis/MATRIZ-TRAZABILIDAD-ENTREGA3.md)
- [Diagrama entidad-relación](Documentacion/Analisis/DIAGRAMA-ENTIDAD-RELACION.MD)
- [Implementación Entrega 3](Documentacion/IMPLEMENTACION-ENTREGA3.md)
- [Informe QA Entrega 3](Documentacion/Informe-Pruebas-QA-Entrega3.md)

### Actas de reunión

- [Actas del equipo](Actas/)
- [Acta del 24 al 30 de noviembre](Actas/Acta-2026-11-30.md)
- [Acta del 1 y 2 de diciembre](Actas/Acta-2026-12-02.md)

## 16. Videos de la Entrega 4

### Video técnico para el profesor

Presentación de la arquitectura, funcionamiento del sistema
y contribuciones de los cuatro integrantes.

**Enlace:** [Ver video técnico del Grupo 3](https://drive.google.com/file/d/1C6DvYhOOW9Efd4K1dWSggqVYZz0cJZLa/view?usp=sharing)

### Video tutorial para la emprendedora

Demostración del uso de la aplicación, registro de clientes
y mascotas, seguimiento comercial y gestión de promociones.

**Enlace:** [Ver video tutorial para la emprendedora](https://drive.google.com/file/d/1nqybwXV0TOME9gx-tQZBTAluk7sanl-N/view?usp=sharing)

### Video tutorial de instalación

Explicación de los requisitos, configuración, instalación
y puesta en marcha del sistema en otro computador.

**Enlace:** [Ver video tutorial de instalación](https://drive.google.com/file/d/1K909hGpjmHnIGu6skrucKJhGflvdSFcY/view?usp=sharing)

Los videos se encuentran organizados en la carpeta
`Videos/Entrega-4/`.

## 17. Seguridad y limitaciones

- No se deben publicar contraseñas ni credenciales reales.
- No se deben publicar bases de datos con información personal.
- Las rutas y los puertos deben adaptarse al entorno.
- La aplicación está orientada a un entorno local o controlado.
- Para utilizarla públicamente se requieren medidas
  adicionales de seguridad.
- El contacto con los clientes y el envío de promociones
  se realiza manualmente.
- SQLite presenta limitaciones cuando existen muchas
  operaciones de escritura simultáneas.
- Las pruebas automatizadas existentes son básicas y
  se complementan con pruebas funcionales.

## 18. Estado de la Entrega 4

La solución integra los procesos BPMN, Flowable OSS,
los servicios Jakarta REST, los cinco External Workers,
las bases de datos y la interfaz web propia.

Las principales funcionalidades fueron comprobadas
mediante pruebas de implementación, integración y QA.

También se verificó la instalación en otro entorno,
se incorporó el inicio automático y se actualizó
la documentación para facilitar la instalación y
utilización del sistema.

La entrega se completa mediante la publicación de los
videos solicitados y la creación del tag `entrega-final`.

---

**Proyecto desarrollado por el Grupo 3 de IPLACEX.**

**Asignatura:** Integración de Plataformas.  
**Caso de estudio:** Peluditos Pet Chile.  
**Entrega:** Entrega 4 — Examen final, diciembre de 2026.
