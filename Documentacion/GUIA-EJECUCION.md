# Guía de ejecución y configuración - Peluditos Pet Chile

**Asignatura:** Integración de Plataformas - IPLACEX  
**Grupo:** 3  
**Entrega:** Entrega 4 - Examen final  
**Fecha:** 30 de noviembre de 2026

## 1. Objetivo

Esta guía tiene como finalidad explicar los pasos necesarios para preparar, configurar, ejecutar y comprobar el funcionamiento del sistema Peluditos Pet Chile.

La solución está compuesta por una interfaz web propia, servicios Jakarta REST, Flowable OSS, cinco External Workers y dos bases de datos con diferentes responsabilidades.

El sistema permite registrar clientes y mascotas, realizar el seguimiento comercial y gestionar promociones de cumpleaños, fechas especiales y otras oportunidades comerciales.

### 1.1. Instalación inicial vs. uso diario

Para facilitar la operación del sistema, esta guía diferencia dos momentos:

- **Instalación inicial (una sola vez en el computador):** instalar requisitos de software (Sección 2), descargar el repositorio (Sección 3), configurar Apache Tomcat y Flowable OSS con base H2 persistente y desplegar el BPMN (Sección 5), y compilar los proyectos Maven `servicio-peluditos` y `external-worker-peluditos` (Secciones 6.2 y 7.2).
- **Uso diario por la emprendedora:** basta con hacer doble clic en `Inicio-Windows\Abrir-Peluditos.cmd` (Sección 8.1), que inicia automáticamente Apache Tomcat si está detenido, solicita las credenciales de Flowable, levanta Jakarta REST y los cinco External Workers y abre el navegador (o bien iniciar cada componente manualmente según la Sección 8). Al finalizar la jornada, cerrar los componentes según la Sección 17.

## 2. Requisitos de software

| Herramienta | Versión de referencia | Descarga oficial |
|---|---|---|
| Java JDK | 17 | [Eclipse Temurin (Adoptium) JDK 17](https://adoptium.net/temurin/releases/?version=17) |
| Apache Maven | 3.9+ | [Apache Maven Downloads](https://maven.apache.org/download.cgi) |
| Flowable OSS | 7.2.0 | [Flowable Engine Releases (GitHub)](https://github.com/flowable/flowable-engine/releases) |
| Apache Tomcat | 10.1.x (referencia 10.1.60) | [Apache Tomcat 10 Downloads](https://tomcat.apache.org/download-10.cgi) |
| Jakarta REST | Jersey 3.1.11 | Gestionado automáticamente por Maven |
| SQLite JDBC | 3.47.1.0 | Gestionado automáticamente por Maven |
| H2 | Base de datos del motor Flowable | Incluido en Flowable OSS |
| Git | Control de versiones | [Git Downloads](https://git-scm.com/downloads) |
| Visual Studio Code | Editor de código opcional | [Visual Studio Code](https://code.visualstudio.com/) |
| Navegador web | Edge, Chrome o equivalente | Navegador instalado en Windows |

Los proyectos Maven están configurados para compilar con Java 17. También se realizaron pruebas anteriores utilizando JDK 21.

### 2.1. Sistema operativo y terminal

Durante las pruebas de integración se utilizó Windows 11.

Los comandos de esta guía están preparados para Windows y PowerShell. Pueden ejecutarse directamente desde una ventana de PowerShell o desde la terminal integrada de Visual Studio Code, utilizando el perfil PowerShell.

Para otros sistemas operativos, los comandos deberán adaptarse según el entorno.

Visual Studio Code no es obligatorio para ejecutar el sistema.

### 2.2. Verificar las herramientas

Antes de continuar, comprobar que Java, Maven y Git estén instalados correctamente.

```powershell
java -version
mvn -version
git --version
```

## 3. Descargar el proyecto

Abrir una terminal desde la ubicación donde se desea guardar el proyecto y ejecutar:

```powershell
git clone https://github.com/dequicel-commits/integracion-plataformas-equipo.git

cd integracion-plataformas-equipo
```

La versión integrada del proyecto se encuentra en la rama `main`.

Si el repositorio ya está descargado, revisar primero los cambios locales mediante:

```powershell
git status
```

Esto permite evitar la pérdida de modificaciones pendientes.

### 3.1. Estructura del repositorio

| Carpeta | Contenido |
|---|---|
| BPMN | Modelos y proceso ejecutable |
| Arquitectura | Diagramas de arquitectura |
| interfaz-peluditos | Interfaz HTML, CSS y JavaScript |
| servicio-peluditos | Servicios Jakarta REST y persistencia SQLite |
| external-worker-peluditos | Aplicación Java de los cinco Workers |
| Inicio-Windows | Scripts de inicio rápido en Windows (`Abrir-Peluditos.cmd` e `Iniciar-Peluditos.ps1`) |
| Documentacion | Documentación técnica y funcional |
| Evidencias | Capturas y resultados de pruebas |
| Actas | Registros de coordinación |
| Videos | Material audiovisual del proyecto |

## 4. Arquitectura de la solución

![Arquitectura Peluditos Entrega 4](../Arquitectura/Arquitectura_Peluditos_Entrega4.png)

La arquitectura está organizada en cuatro componentes principales:

- Interfaces web.
- Servicios e integración.
- Automatización mediante External Workers.
- Bases de datos.

Jakarta REST permite comunicar la interfaz web con SQLite y Flowable OSS.

Los External Workers adquieren los trabajos generados por Flowable, realizan las operaciones correspondientes mediante los servicios REST y notifican sus resultados al motor BPMN.

Los parámetros necesarios para comunicar los componentes se configuran mediante variables de entorno.

## 5. Preparación de Flowable OSS

Para ejecutar el motor de procesos se requiere Apache Tomcat 10.1 y el archivo `flowable-rest.war` correspondiente a Flowable OSS 7.2.0.

### 5.1. Instalación

1. Descargar y descomprimir Apache Tomcat.
2. Obtener el archivo `flowable-rest.war` de Flowable OSS.
3. Copiar el archivo WAR dentro de la carpeta `webapps` de Tomcat.
4. Configurar la base de datos y las credenciales de Flowable.
5. Iniciar Apache Tomcat.

En Windows, Tomcat puede iniciarse desde su carpeta `bin` utilizando:

```powershell
.\startup.bat
```

Si se presentan problemas con el inicio, comprobar las variables de Java y Tomcat, además de la disponibilidad del puerto 8080.

### 5.2. Configuración de la base de datos de Flowable

Durante las pruebas locales se utilizó H2 con almacenamiento persistente.

La configuración de referencia utilizada en `flowable-default.properties` es:

```properties
spring.datasource.url=jdbc:h2:~/flowable-db/ossdb;AUTO_SERVER=TRUE;AUTO_SERVER_PORT=9091;DB_CLOSE_DELAY=-1
flowable.database-schema-update=true
flowable.history-level=full
```

La expresión `~` corresponde al directorio personal de la cuenta que ejecuta Tomcat.

La base de datos H2 debe mantenerse en una ubicación persistente para conservar las instancias, tareas e historial de Flowable.

No se deben eliminar sus archivos para reiniciar el sistema.

### 5.3. Verificar Flowable REST

Desde PowerShell:

```powershell
$credencial = Get-Credential -UserName "rest-admin" -Message "Credenciales REST de Flowable"

Invoke-WebRequest -Uri "http://localhost:8080/flowable-rest/service/management/engine" -Credential $credencial -UseBasicParsing | Select-Object StatusCode
```

Una respuesta HTTP 200 indica que el servicio se encuentra disponible y que las credenciales utilizadas son válidas para esta operación.

### 5.4. Desplegar el proceso BPMN

Desde la carpeta principal del repositorio, ejecutar:

```powershell
curl.exe -i -u rest-admin -F "file=@BPMN/peluditos-integracion-oss-entrega2.bpmn20.xml" "http://127.0.0.1:8080/flowable-rest/service/repository/deployments"
```

Ingresar la contraseña cuando sea solicitada.

El resultado esperado es HTTP 201.

El archivo conserva `entrega2` en su nombre, pero contiene el proceso ejecutable utilizado durante la Entrega 4.

La clave del proceso es:

`peluditosPetChileTOBE12`

Durante las pruebas locales del 30 de noviembre se utilizó la versión 4 del proceso desplegado.

El número de versión puede ser diferente en una instalación nueva.

No es necesario desplegar nuevamente el proceso si la versión requerida ya se encuentra disponible.

El diagrama actualizado del proceso ejecutable con los cinco External Workers puede consultarse en:

![Proceso BPMN TO-BE Entrega 4](../BPMN/TO-BE-Entrega4.png)

## 6. Configuración de Jakarta REST

Abrir una nueva terminal desde la carpeta principal del repositorio.

```powershell
cd servicio-peluditos
```

### 6.1. Variables de entorno

| Variable | Función |
|---|---|
| PELU_HOST | Dirección de escucha del servidor |
| PELU_PORT | Puerto del servicio REST |
| PELU_DB_PATH | Ubicación de la base SQLite |
| PELU_INTERFAZ_PATH | Ubicación de la interfaz web |
| FLOWABLE_REST_URL | Dirección REST de Flowable |
| FLOWABLE_USER | Usuario REST de Flowable |
| FLOWABLE_PASSWORD | Contraseña REST de Flowable |
| PELU_CAMPANAS_HABILITADAS | Habilitar la gestión de promociones |

Configurar las siguientes variables:

```powershell
$env:PELU_HOST="localhost"
$env:PELU_PORT="7072"
$env:PELU_DB_PATH=(Join-Path (Get-Location) "peluditos.db")
$env:PELU_INTERFAZ_PATH=(Resolve-Path "..\interfaz-peluditos").Path
$env:FLOWABLE_REST_URL="http://127.0.0.1:8080/flowable-rest/service"
$env:FLOWABLE_USER="rest-admin"
$env:PELU_CAMPANAS_HABILITADAS="true"

$credencial = Get-Credential -UserName "rest-admin" -Message "Credenciales REST de Flowable"
$env:FLOWABLE_PASSWORD=$credencial.GetNetworkCredential().Password
```

Estos valores corresponden a una instalación local de referencia.

Para conservar los datos de una instalación existente, utilizar la ruta correspondiente a su archivo SQLite.

### 6.2. Compilar el servicio

```powershell
mvn clean package
```

El resultado esperado es:

`BUILD SUCCESS`

### 6.3. Iniciar Jakarta REST

```powershell
mvn compile exec:java "-Dexec.mainClass=cl.iplacex.peluditos.ServidorJakarta"
```

El servidor estará disponible en:

`http://localhost:7072`

La terminal debe permanecer abierta mientras se utiliza el sistema.

### 6.4. Verificar el servicio REST

Desde otra terminal:

```powershell
curl.exe -i http://localhost:7072/api/seguimiento

curl.exe -i http://localhost:7072/api/clientes
```

Se espera una respuesta HTTP 200.

Cuando se utiliza una base de datos nueva, la consulta de clientes puede devolver una lista vacía:

```json
[]
```

Esto no representa necesariamente un error.

## 7. Configuración de External Workers

Abrir otra terminal desde la carpeta principal del repositorio.

```powershell
cd external-worker-peluditos
```

### 7.1. Variables de entorno

| Variable | Función |
|---|---|
| FLOWABLE_API_URL | Dirección de la API de trabajos externos |
| FLOWABLE_USER | Usuario REST de Flowable |
| FLOWABLE_PASSWORD | Contraseña REST |
| SERVICIO_PELUDITOS_URL | Dirección del servicio Jakarta REST |
| WORKER_LOOP | Mantener la consulta continua de trabajos |

Configurar:

```powershell
$env:FLOWABLE_API_URL="http://127.0.0.1:8080/flowable-rest/external-job-api"
$env:FLOWABLE_USER="rest-admin"
$env:SERVICIO_PELUDITOS_URL="http://localhost:7072"
$env:WORKER_LOOP="true"

$credencial = Get-Credential -UserName "rest-admin" -Message "Credenciales REST de Flowable"
$env:FLOWABLE_PASSWORD=$credencial.GetNetworkCredential().Password
```

Las variables deben configurarse en la terminal donde se ejecutará cada componente.

### 7.2. Compilar los Workers

```powershell
mvn clean package
```

El resultado esperado es `BUILD SUCCESS`.

### 7.3. Iniciar los Workers

```powershell
mvn compile exec:java "-Dexec.mainClass=cl.iplacex.peluditos.App"
```

Mantener abierta la terminal durante el funcionamiento de la aplicación.

El modo continuo permite consultar periódicamente los trabajos pendientes del motor Flowable.

### 7.4. External Workers implementados

| Worker | Topic | Función |
|---|---|---|
| Worker 1 | guardar-cliente-peluditos | Registrar clientes y mascotas |
| Worker 2 | actualizar-seguimiento-peluditos | Actualizar seguimiento comercial |
| Worker 3 | seleccionar-clientes-campana | Validar clientes elegibles y recuperar información de la mascota |
| Worker 4 | registrar-seguimiento-campana | Registrar resultados de promociones |
| Worker 5 | consultar-pendientes-campana | Consultar clientes pendientes de una promoción |

Los cinco Workers se ejecutan desde una misma aplicación Java.

## 8. Orden de inicio de los componentes

Para utilizar la aplicación se recomienda seguir este orden:

1. Iniciar Apache Tomcat y Flowable OSS.
2. Desplegar el BPMN si todavía no está disponible.
3. Iniciar Jakarta REST.
4. Iniciar los External Workers.
5. Abrir la interfaz desde el navegador.

SQLite se inicializa automáticamente al ejecutar Jakarta REST.

### 8.1. Inicio rápido diario en Windows (`Inicio-Windows\Abrir-Peluditos.cmd`)

Una vez completada la instalación inicial (Tomcat con `flowable-rest.war` configurado, proceso BPMN desplegado y proyectos Maven compilados), para el uso diario en Windows se puede iniciar toda la plataforma en un solo paso haciendo doble clic sobre:

```text
Inicio-Windows\Abrir-Peluditos.cmd
```

Este acceso directo ejecuta `Inicio-Windows\Iniciar-Peluditos.ps1`, que realiza automáticamente las siguientes acciones:

1. Comprueba el puerto `8080`: si Apache Tomcat no está iniciado, lo arranca automáticamente utilizando la variable de entorno `CATALINA_HOME` (o solicitando la ruta de la carpeta de Tomcat si `CATALINA_HOME` no está definida).
2. Solicita en consola el usuario (`Enter` para `rest-admin`) y la contraseña de Flowable OSS, y espera hasta confirmar respuesta HTTP `200` de Flowable REST.
3. Configura las variables de entorno necesarias, incluyendo `PELU_CAMPANAS_HABILITADAS=true` para habilitar el módulo de promociones, e inicia el servicio Jakarta REST en `http://localhost:7072` (creando `servicio-peluditos\peluditos.db` automáticamente si aún no existe y considerando un tiempo de espera ampliado en la primera ejecución).
4. Inicia la aplicación de los cinco External Workers en modo continuo.
5. Abre automáticamente el panel de la emprendedora en el navegador predeterminado.

Las ventanas de consola abiertas por el script (Tomcat, Jakarta REST y External Workers) deben permanecer activas mientras se utiliza el sistema.

![Inicio automático completo](../Evidencias/Integracion/Entrega-4/INT-Inicio-Automatico-Completo.png)

## 9. Acceso a la interfaz web

| Pantalla | Dirección local |
|---|---|
| Registro de consultas | http://localhost:7072/interfaz/index.html |
| Panel de la emprendedora | http://localhost:7072/interfaz/emprendedora.html |
| Clientes registrados | http://localhost:7072/interfaz/clientes.html |
| Seguimiento comercial | http://localhost:7072/interfaz/seguimiento.html |
| Gestión de promociones | http://localhost:7072/interfaz/campanas.html |

La interfaz utiliza JavaScript para comunicarse con los servicios REST.

Si se modifica el puerto del servidor, también debe modificarse el puerto utilizado para acceder desde el navegador.

## 10. Uso de la aplicación

### 10.1. Registro de clientes y mascotas

1. Abrir el formulario de consultas.
2. Completar los datos del cliente.
3. Ingresar los datos de su mascota.
4. Seleccionar la especie y tamaño.
5. Indicar el cumpleaños de la mascota, cuando se conozca.
6. Registrar alergias y observaciones, cuando corresponda.
7. Indicar si el cliente autoriza recibir promociones.
8. Revisar y enviar los datos.
9. Consultar el cliente registrado desde el panel de la emprendedora.

El Worker 1 registra los datos en SQLite y completa la tarea correspondiente en Flowable.

![Formulario de mascota](../Evidencias/Integracion/Entrega-4/INT-Formulario-Mascota-Alergias.png)

### 10.2. Panel de gestión

El panel de la emprendedora permite acceder a tres secciones:

- Clientes registrados.
- Seguimiento comercial.
- Gestión de promociones.

![Panel de gestión](../Evidencias/Integracion/Entrega-4/INT-Panel-Gestion-Promociones.png)

### 10.3. Seguimiento comercial

1. Ingresar al panel de gestión.
2. Seleccionar Gestionar seguimiento.
3. Elegir un cliente con seguimiento pendiente.
4. Indicar si realizó o no una compra.
5. Registrar las observaciones correspondientes.
6. Enviar el resultado.

El Worker 2 solicita la actualización del estado comercial del cliente y permite que el proceso BPMN continúe por la ruta correspondiente.

#### Validaciones del seguimiento comercial

El sistema incorpora controles para proteger la información
comercial de los clientes:

- Es obligatorio indicar si el cliente realizó una compra.
- El cliente debe corresponder al proceso BPMN asociado.
- El Worker 2 requiere un identificador de cliente válido.
- Las solicitudes incorrectas se rechazan sin modificar
  los estados comerciales de los clientes.

Cuando los datos ingresados no son válidos, el servicio
responde con HTTP 400 y un mensaje comprensible.

Durante las pruebas de integración del 2 de diciembre de 2026
se verificaron ambas validaciones y el funcionamiento normal
de las rutas con compra y sin compra.

[Ver evidencias de las validaciones](../Evidencias/Integracion/Entrega-4/README.md)

### 10.4. Gestión de promociones

Desde el panel de gestión, seleccionar Gestionar promociones.

Las opciones disponibles son:

- Cumpleaños de mascotas.
- Navidad.
- Halloween.
- Día del perro.
- Día del gato.
- Aniversarios.
- Lanzamientos de productos.
- Otras promociones configurables.

Para configurar una promoción:

1. Seleccionar el motivo.
2. Indicar el año.
3. Seleccionar el mes si corresponde a cumpleaños.
4. Aplicar los filtros de especie y tamaño.
5. Presionar Consultar clientes.
6. Revisar la cantidad de clientes elegibles.
7. Presionar Iniciar promoción.

![Formulario de promociones](../Evidencias/Integracion/Entrega-4/INT-Formulario-Gestion-Promociones.png)

Solo se consideran clientes que hayan autorizado recibir promociones.

El sistema genera instancias individuales de Flowable por cliente y evita iniciar nuevamente una promoción con el mismo identificador para un cliente que ya se encuentre registrado en ella.

### 10.5. Seguimiento de promociones

Después de iniciar una promoción:

1. Consultar el listado de promociones.
2. Seleccionar la acción disponible.
3. Revisar la oportunidad de promoción.
4. Preparar la promoción.
5. Contactar al cliente.
6. Registrar su respuesta.
7. Indicar si realizó una compra.
8. Agregar observaciones.
9. Actualizar el listado para consultar el resultado.

Los Workers 3, 4 y 5 participan en la validación, registro y consulta de pendientes del proceso.

El contacto y envío de promociones se realiza manualmente por la emprendedora.

La aplicación no envía mensajes automáticamente por WhatsApp, Instagram u otros canales.

Antes de ofrecer productos alimenticios, se recomienda consultar la información de alergias de la mascota.

![Historial de promociones](../Evidencias/Integracion/Entrega-4/INT-Historial-Promociones.png)

## 11. Servicios REST principales

| Método | Endpoint | Función |
|---|---|---|
| POST | /api/consultas/{referencia} | Iniciar una consulta en Flowable |
| POST | /api/consultas/{casoId}/seguimiento | Comunicar el seguimiento al proceso BPMN |
| POST | /api/clientes | Registrar cliente y mascota |
| GET | /api/clientes | Consultar clientes registrados |
| PUT | /api/clientes/{id}/seguimiento | Actualizar seguimiento comercial |
| GET | /api/seguimiento | Comprobar disponibilidad del servicio |
| POST | /api/campanas/elegibles | Consultar clientes elegibles |
| POST | /api/campanas/iniciar | Iniciar promociones individuales |
| GET | /api/campanas/seguimiento | Consultar historial y tareas |
| POST | /api/campanas/seguimiento/{id}/avanzar | Avanzar tareas de promociones |
| PUT | /api/clientes/{id}/seguimiento-campana | Registrar resultado de promoción |
| GET | /api/clientes/campanas/{identificadorCampana}/pendientes | Consultar clientes pendientes |

Los servicios intercambian información mediante JSON.

Las credenciales necesarias para acceder a Flowable se administran desde los componentes Java y no se incorporan al código JavaScript de promociones.

### 11.1. Ejemplo de consulta de clientes elegibles

```powershell
$campana = @{
    identificadorCampana = "cumpleanos-noviembre-2026"
    tipoCampana = "CUMPLEANOS"
    mesCumpleanos = "11"
    especieMascota = "Todos"
    tamanoMascota = "Todos"
} | ConvertTo-Json

Invoke-RestMethod -Method Post `
    -Uri "http://localhost:7072/api/campanas/elegibles" `
    -ContentType "application/json" `
    -Body $campana
```

Esta operación permite consultar la cantidad de clientes elegibles sin iniciar promociones.

El resultado depende de los registros existentes en la base de datos.

### 11.2. Consultar historial de promociones

```powershell
Invoke-RestMethod -Method Get `
    -Uri "http://localhost:7072/api/campanas/seguimiento"
```

Esta operación permite recuperar las promociones registradas y consultar la información disponible sobre su estado y resultado.

## 12. Persistencia de datos

### 12.1. SQLite

SQLite almacena la información comercial del emprendimiento.

La clase `BaseDatos.java` inicializa las tablas y actualiza las estructuras necesarias para el funcionamiento del sistema.

Entre las tablas principales se encuentran:

- TABLA_CLIENTE
- TABLA_MASCOTA
- TABLA_TIPO_MASCOTA
- TABLA_PRODUCTO
- TABLA_CAMPANA_CLIENTE

Durante la Entrega 4 se incorporó el almacenamiento independiente de los resultados de promociones.

Esto evita que el resultado de una promoción sobrescriba el seguimiento comercial del cliente.

Para conservar la información después de reiniciar Jakarta REST, se debe utilizar siempre la misma ruta definida mediante `PELU_DB_PATH`.

### 12.2. Justificación de SQLite

Se seleccionó SQLite porque Peluditos Pet Chile es un emprendimiento pequeño que requiere una solución sencilla, de bajo costo y fácil instalación.

Esta tecnología permite almacenar información de manera persistente sin instalar un servidor de base de datos adicional.

Su principal limitación corresponde a las escrituras concurrentes.

Si el emprendimiento aumenta considerablemente la cantidad de usuarios y operaciones simultáneas, se recomienda evaluar alternativas como PostgreSQL o MySQL.

### 12.3. H2

H2 almacena la información interna del motor Flowable, incluyendo instancias de procesos, tareas, variables e historial.

Esta base es independiente de SQLite.

Durante las pruebas anteriores se comprobó que el historial de los procesos permanecía disponible después de reiniciar Tomcat.

### 12.4. Respaldo de datos

Antes de realizar respaldos, detener los componentes que utilizan las bases de datos.

Los archivos deben conservarse en una ubicación segura.

No se deben publicar bases de datos que contengan información personal de clientes.

## 13. Resultados de las pruebas de integración

Durante las pruebas locales realizadas el 30 de noviembre de 2026 se verificaron los siguientes aspectos:

| Prueba | Resultado |
|---|---|
| Compilación Jakarta REST | Exitosa |
| Compilación External Workers | Exitosa |
| Despliegue BPMN | Correcto |
| Registro de clientes y mascotas | Correcto |
| Registro de especie, tamaño y alergias | Correcto |
| Seguimiento con compra realizada | Correcto |
| Seguimiento sin compra | Correcto |
| Recuperación de registros SQLite | Correcta |
| Selección de clientes autorizados | Correcta |
| Instancias individuales de promociones | Correctas |
| Protección contra duplicados | Correcta |
| Recorrido de campaña mediante Flowable | Finalizado |
| Consulta de promociones pendientes | Correcta |
| Consulta de elegibles desde la interfaz | Correcta |
| Visualización del historial | Correcta |

Las pruebas comerciales se realizaron utilizando datos ficticios.

### 13.1. Seguimiento comercial

Se comprobaron las rutas Compra realizada y Sin compra mediante la ejecución del Worker 2.

Ambas instancias finalizaron en Flowable y los resultados fueron recuperados mediante el servicio REST de clientes.

### 13.2. Promociones individuales

Se utilizaron tres clientes ficticios, de los cuales dos habían autorizado recibir promociones.

La consulta de cumpleaños de noviembre permitió identificar dos clientes elegibles.

Al iniciar la campaña se generaron dos instancias individuales.

Al repetir la solicitud, el sistema detectó dos registros duplicados y no inició nuevas instancias.

### 13.3. Consulta de promociones pendientes

Se comprobó la consulta de clientes pendientes utilizada por el Worker 5.

Durante el recorrido se obtuvieron resultados que indicaban la existencia de clientes pendientes y posteriormente la ausencia de pendientes.

### 13.4. Separación del seguimiento comercial

Se comprobó que el resultado de una promoción de Navidad podía registrarse en el historial de promociones sin sobrescribir nuevamente el estado comercial del cliente.

Los registros anteriores a esta corrección conservan sus datos históricos.

### 13.5. Verificación de la interfaz final

Se comprobó el funcionamiento del panel actualizado, la consulta de clientes elegibles y la visualización del historial de promociones.

La validación completa de todas las tareas desde la nueva interfaz forma parte de las pruebas QA de la versión final.

Las evidencias se encuentran disponibles en:

[Evidencias de integración - Entrega 4](../Evidencias/Integracion/Entrega-4/)

## 14. Problemas frecuentes

| Problema | Solución sugerida |
|---|---|
| Jakarta REST no inicia | Revisar Java, Maven y el puerto configurado |
| Flowable responde HTTP 401 | Revisar credenciales y permisos |
| Flowable no responde | Comprobar Tomcat y el despliegue del WAR |
| Workers no reciben tareas | Revisar BPMN, topics, URLs y modo continuo |
| No se muestra la interfaz | Comprobar PELU_INTERFAZ_PATH |
| No aparecen clientes | Revisar la ubicación PELU_DB_PATH |
| No funcionan las promociones | Comprobar PELU_CAMPANAS_HABILITADAS |
| No se encuentran clientes elegibles | Revisar autorización y filtros |
| El estado no cambia inmediatamente | Actualizar el listado y revisar los Workers |
| Puerto ocupado | Identificar el proceso que lo utiliza antes de detenerlo |

## 15. Portabilidad y seguridad

Las direcciones, puertos, rutas y credenciales pueden configurarse mediante variables de entorno.

Esto permite adaptar los componentes a diferentes entornos sin modificar directamente el código fuente.

Los valores utilizados en esta guía corresponden a una instalación local de referencia.

Si los componentes se ejecutan en diferentes computadores, se deberán utilizar las direcciones correspondientes y comprobar la conectividad entre ellos.

No se deben publicar contraseñas, tokens ni credenciales reales en GitHub.

La aplicación está orientada a un entorno local o controlado.

Para exponerla públicamente, se requieren medidas adicionales de autenticación, autorización y protección de las comunicaciones.

## 16. Limitaciones conocidas

- El envío de promociones se realiza manualmente.
- SQLite presenta limitaciones de concurrencia de escrituras.
- Los registros anteriores a las correcciones pueden conservar mensajes históricos.
- Las pruebas automatizadas incluidas son básicas.
- Se debe confirmar la instalación de la versión final en el entorno de destino.
- La recuperación completa desde respaldos requiere validaciones adicionales.
- Ante interrupciones durante el inicio de una promoción, puede ser necesario revisar los registros reservados y las instancias de Flowable antes de reintentar.

## 17. Detener los componentes

Para finalizar el uso del sistema:

1. Cerrar o dejar de utilizar la interfaz web.
2. Detener los External Workers con Ctrl + C.
3. Detener Jakarta REST con Ctrl + C.
4. Detener Apache Tomcat.

Tomcat puede detenerse desde su carpeta `bin` mediante:

```powershell
.\shutdown.bat
```

No es necesario eliminar las bases de datos para volver a iniciar el sistema.

## 18. Evidencias y documentación relacionada

- [Arquitectura Entrega 4](../Arquitectura/Arquitectura_Peluditos_Entrega4.png)
- [Arquitectura editable](../Arquitectura/Arquitectura_Peluditos_Entrega4.mmd)
- [Evidencias de integración](../Evidencias/Integracion/Entrega-4/)
- [Evidencias de implementación](../Evidencias/Implementacion/Entrega-4/)
- [Evidencias QA](../Evidencias/QA/Entrega-4/)
- [Modelos BPMN](../BPMN/)
- [Diagrama BPMN TO-BE Entrega 4](../BPMN/TO-BE-Entrega4.png)
- [Respuesta a observaciones Entrega 4](RESPUESTA-OBSERVACIONES-ENTREGA4.md)
- [Actas de reunión](../Actas/)
- [Videos del proyecto](../Videos/)

## 19. Conclusión

Durante la Entrega 4 se completó la integración de la interfaz web, los servicios Jakarta REST, Flowable OSS, los cinco External Workers y las bases de datos SQLite y H2.

Se incorporó la gestión de promociones, la ejecución de instancias individuales por cliente y el almacenamiento independiente de los resultados promocionales.

Las pruebas realizadas permitieron comprobar los principales recorridos comerciales y las operaciones de integración descritas en esta guía.

La configuración mediante variables de entorno facilita la preparación del sistema en diferentes computadores.

Esta documentación busca facilitar la instalación, ejecución y utilización de Peluditos Pet Chile, considerando las verificaciones realizadas y las limitaciones conocidas.
