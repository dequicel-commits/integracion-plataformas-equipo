# Modelos BPMN — Peluditos Pet Chile (Entrega 4)

Directorio unificado con los modelos BPMN del proceso actual (AS-IS) y del proceso propuesto e integrado con Flowable Engine OSS (TO-BE), incluyendo los dos recorridos operativos:
1. **Recorrido 1 — Registro de consultas y seguimiento comercial** (con los External Workers 1 y 2, incorporando especie, tamaño y alergias alimentarias de la mascota).
2. **Recorrido 2 — Seguimiento individual de campañas, cumpleaños y fechas especiales por cliente** (con los External Workers 3 y 4 y la compuerta de elegibilidad).

## Archivos incluidos

- **`AS-IS.bpmn`**: modelo del proceso actual de atención de consultas.
- **`TO-BE.bpmn`** y **`peluditos-integracion-oss-entrega2.bpmn20.xml`**: definición BPMN 2.0 ejecutable en Flowable Engine OSS (`key: peluditosPetChileTOBE12`), integrada con los **5 External Workers**:
  - **Worker 1 (`Activity_10hj4gn`):** *Guardar datos del potencial cliente* (`topic: guardar-cliente-peluditos`).
  - **Worker 2 (`FormTask_13` / `FormTask_11`):** *Actualizar estado a Compra realizada / Sin compra* (`topic: actualizar-seguimiento-peluditos`).
  - **Worker 3 (`FormTask_23`):** *Validar cliente elegible y alergias* (`topic: seleccionar-clientes-campana`). Valida si el cliente tiene `CLIENTE_AUTORIZA = true` y cumple los filtros de **fecha/mes de cumpleaños** (`mesCumpleanos`) y **tipo/tamaño de mascota** (`especieMascota`, `tamanoMascota`), considerando además sus alergias alimentarias.
  - **Worker 4 (`FormTask_29`):** *Registrar seguimiento de campaña del cliente* (`topic: registrar-seguimiento-campana`). Guarda en SQLite la respuesta y resultado individual del cliente en la campaña.
  - **Worker 5 (`Task_ConsultarPendientesCampana`):** *Consultar clientes pendientes de campaña* (`topic: consultar-pendientes-campana`). Consulta en SQLite los clientes que aún quedan pendientes de seguimiento en la campaña antes de finalizar la instancia.
- **`TO-BE-Entrega4.png`**: representación visual actualizada del modelo TO-BE generada por Flowable Engine OSS.
- **`form_registro_cliente.form`** y **`form_seguimiento_comercial.form`**: definiciones de formularios para Flowable (incluyendo `especieMascota`, `tamanoMascota`, `mascotaTieneAlergia` y `mascotaAlergias`).

## Nuevas variables en `FormTask_1` (Registro de Cliente y Mascota)

| Variable | Tipo | Uso |
| :--- | :--- | :--- |
| `especieMascota` | `text` (selector) | Especie explícita de la mascota (`Perro`, `Gato`, `Otro`). |
| `tamanoMascota` | `text` (selector) | Tamaño explícito de la mascota (`Pequeño`, `Mediano`, `Grande`). |
| `mascotaTieneAlergia` | `boolean` (checkbox) | Indica si la mascota presenta alergias alimentarias (`true` / `false`). |
| `mascotaAlergias` | `text` | Detalle de las alergias alimentarias (obligatorio si `mascotaTieneAlergia == true`). |

## Recorrido 2 — Seguimiento Individual por Cliente (1 instancia por cliente)

Para cumplir con el seguimiento **individual por cliente** (y no por lote), cuando se activa una campaña comercial para los clientes que cumplen los filtros, el servicio inicia **una instancia independiente en Flowable OSS por cada `clienteId`** enviando un `POST /runtime/process-instances` con el mensaje `Activar campañas y fechas especiales - Entrega 3`:

```json
{
  "message": "Activar campañas y fechas especiales - Entrega 3",
  "businessKey": "campana-2026-11-cliente-3",
  "variables": [
    { "name": "clienteId", "value": 3 },
    { "name": "tipoCampana", "value": "CUMPLEANOS" },
    { "name": "mesCumpleanos", "value": "11" },
    { "name": "especieMascota", "value": "Perro" },
    { "name": "tamanoMascota", "value": "Mediano" }
  ]
}
```

| Actividad BPMN | ID | Tipo | Variables de Entrada / Salida en Flowable |
| :--- | :--- | :--- | :--- |
| **Inicio campañas, cumpleaños y fechas especiales** | `StartNoneEvent_20` | `StartMessageEvent` (`MensajeActivarCampanasEntrega3`) | Inicia **1 instancia independiente por cliente** mediante mensaje en Flowable OSS. |
| **Identificar oportunidad de campaña para el cliente** | `FormTask_21` | `UserTask` | **Confirma criterios del cliente:** `clienteId`, `tipoCampana`, `mesCumpleanos` (opcional), `especieMascota`, `tamanoMascota`. |
| **Validar cliente elegible y alergias** | `FormTask_23` | `ServiceTask` (`external-worker`)<br>Topic: **`seleccionar-clientes-campana`** | **Lee:** `clienteId`, `tipoCampana`, `mesCumpleanos`, `especieMascota`, `tamanoMascota`.<br>**Escribe:** `clientesSeleccionados` (`true`/`false`), `cantidadClientesCampana`, `listaClientesCampana`. |
| **¿Cliente elegible?** | `ExclusiveGateway_Campana_Clientes` | `ExclusiveGateway` | **Ruta SÍ** (`${clientesSeleccionados == true}`) $\rightarrow$ continúa a `FormTask_25`.<br>**Ruta NO** (`${clientesSeleccionados == false}`) $\rightarrow$ finaliza en `EndNoneEvent_SinClientes` (*Cliente no elegible para campaña*). |
| **Preparar y enviar promoción al cliente** / **Registrar respuesta del cliente** | `FormTask_25` / `FormTask_27` | `UserTask` | **Registra:** `clienteId`, `promocionEnviada`, `respuestaClienteCampana`, `compraRealizadaCampana` (`true`/`false`), `observacionesCampana`. |
| **Registrar seguimiento de campaña del cliente** | `FormTask_29` | `ServiceTask` (`external-worker`)<br>Topic: **`registrar-seguimiento-campana`** | **Lee:** `clienteId`, `tipoCampana`, `promocionEnviada`, `respuestaClienteCampana`, `compraRealizadaCampana`, `observacionesCampana`.<br>**Escribe:** `seguimientoCampanaRegistrado` (`true`), `estadoCampana` (`"Finalizada"`). |
| **Consultar clientes pendientes de campaña** | `Task_ConsultarPendientesCampana` | `ServiceTask` (`external-worker`)<br>Topic: **`consultar-pendientes-campana`** | **Consulta:** clientes que aún permanecen pendientes de seguimiento en la campaña antes de cerrar la instancia en `EndNoneEvent_31`. |

## Despliegue en Flowable Engine OSS (`:8080`)

Desde la raíz del repositorio:

```powershell
curl.exe -i -u rest-admin:test -F "file=@BPMN/peluditos-integracion-oss-entrega2.bpmn20.xml" "http://127.0.0.1:8080/flowable-rest/service/repository/deployments"
```
