package cl.iplacex.peluditos;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.flowable.external.client.AcquiredExternalWorkerJob;
import org.flowable.external.client.ExternalWorkerClient;
import org.flowable.external.client.impl.JavaHttpClientRestInvoker;
import org.flowable.external.client.impl.RestExternalWorkerClient;

public class App {

    private static final String TOPIC_GUARDAR_CLIENTE = "guardar-cliente-peluditos";
    private static final String TOPIC_ACTUALIZAR_SEGUIMIENTO = "actualizar-seguimiento-peluditos";
    private static final String TOPIC_SELECCIONAR_CAMPANA = "seleccionar-clientes-campana";
    private static final String TOPIC_SEGUIMIENTO_CAMPANA = "registrar-seguimiento-campana";
    private static final String TOPIC_CONSULTAR_PENDIENTES_CAMPANA = "consultar-pendientes-campana";

    public static void main(String[] args) throws Exception {

        String urlEnv = System.getenv("FLOWABLE_API_URL");
        String usuarioEnv = System.getenv("FLOWABLE_USER");
        String claveEnv = System.getenv("FLOWABLE_PASSWORD");

        if (urlEnv == null || urlEnv.isBlank()) {
            throw new IllegalStateException(
                    "Debes configurar FLOWABLE_API_URL para conectar con Flowable.");
        }

        if (usuarioEnv == null || usuarioEnv.isBlank()) {
            throw new IllegalStateException(
                    "Debes configurar FLOWABLE_USER.");
        }

        if (claveEnv == null || claveEnv.isBlank()) {
            throw new IllegalStateException(
                    "Debes configurar FLOWABLE_PASSWORD.");
        }

        List<ExternalWorkerClient> clientesWorker = List.of(
                RestExternalWorkerClient.create(
                        "peluditos-worker-entrega3",
                        JavaHttpClientRestInvoker.withBasicAuth(
                                urlEnv, usuarioEnv, claveEnv)));

        ObjectMapper mapper = new ObjectMapper();
        HttpClient clienteHttp = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        boolean modoContinuo = Arrays.asList(args).contains("--loop")
                || "true".equalsIgnoreCase(System.getenv("WORKER_LOOP"));

        boolean soloWorker5 = Arrays.asList(args).contains("--solo-worker5");

        do {
            for (ExternalWorkerClient worker : clientesWorker) {
                try {

                    if (soloWorker5) {
                        // Ejecutar exclusivamente el Worker 5
                        procesarConsultarPendientesCampana(
                                worker, mapper, clienteHttp, !modoContinuo);
                        continue;
                    }

                    // 1. Ejecutar Worker 1: Guardar cliente y mascota
                    procesarGuardarClientes(worker, mapper, clienteHttp, !modoContinuo);

                    // 2. Ejecutar Worker 2: Actualizar seguimiento comercial
                    procesarActualizarSeguimiento(worker, mapper, clienteHttp, !modoContinuo);

                    // 3. Seleccionar clientes elegibles para campanas
                    procesarSeleccionarClientesCampana(worker, mapper, clienteHttp, !modoContinuo);

                    // 4. Registrar seguimiento de una campana
                    procesarSeguimientoCampana(worker, mapper, clienteHttp, !modoContinuo);

                    // 5. Consultar clientes pendientes de campana
                    procesarConsultarPendientesCampana(
                            worker, mapper, clienteHttp, !modoContinuo);

                } catch (Exception e) {
                    System.err.println(
                            "[Error Worker] No se pudo consultar Flowable: " + e.getMessage());
                }
            }

            if (modoContinuo) {
                Thread.sleep(2000);
            }
        } while (modoContinuo);

    }

    /**
     * WORKER 1 (topic: guardar-cliente-peluditos)
     * Toma los datos ingresados al inicio del proceso BPMN, invoca POST
     * /api/clientes
     * en el servicio Jakarta REST (:7072) y devuelve a Flowable los IDs generados
     * en SQLite.
     */
    private static void procesarGuardarClientes(
            ExternalWorkerClient worker,
            ObjectMapper mapper,
            HttpClient clienteHttp,
            boolean mostrarSiCero) {
        List<AcquiredExternalWorkerJob> trabajos = worker.createJobAcquireBuilder()
                .topic(TOPIC_GUARDAR_CLIENTE)
                .numberOfTasks(5)
                .lockDuration(Duration.ofMinutes(2))
                .acquireAndLock();

        if (mostrarSiCero || !trabajos.isEmpty()) {
            System.out.println(
                    "[Worker 1] Trabajos recibidos (topic: " + TOPIC_GUARDAR_CLIENTE + "): " + trabajos.size());
        }

        for (AcquiredExternalWorkerJob trabajo : trabajos) {
            try {
                Map<String, Object> vars = trabajo.getVariables();
                System.out.println("[QA] Scope ID del proceso: " + trabajo.getScopeId());
                System.out.println("[QA] Scope Type: " + trabajo.getScopeType());

                String consulta = leerTexto(vars, "clienteConsultaRealizada", "Torta de cumpleanos para perro mediano");
                String obsMascota = leerTexto(vars, "mascotaObservaciones", "Sin alergias alimentarias");

                int tipoMascotaPorDefecto = inferirTipoMascota(consulta, obsMascota);

                // Obtener especie y tamaño seleccionados en el formulario BPMN
                String especieMascota = leerTexto(vars, "especieMascota", "");
                String tamanoMascota = leerTexto(vars, "tamanoMascota", "");

                // Buscar el ID correspondiente en SQLite
                if (!especieMascota.isBlank() && !tamanoMascota.isBlank()) {
                    String especie = java.text.Normalizer.normalize(
                            especieMascota.trim(), java.text.Normalizer.Form.NFD)
                            .replaceAll("\\p{M}", "").toLowerCase();

                    String tamano = java.text.Normalizer.normalize(
                            tamanoMascota.trim(), java.text.Normalizer.Form.NFD)
                            .replaceAll("\\p{M}", "").toLowerCase();

                    if (!especie.equals("perro") && !especie.equals("gato")
                            && !especie.equals("otro")) {
                        throw new IllegalArgumentException(
                                "Especie de mascota no válida: " + especieMascota);
                    }

                    if (!tamano.equals("pequeno") && !tamano.equals("mediano")
                            && !tamano.equals("grande")) {
                        throw new IllegalArgumentException(
                                "Tamaño de mascota no válido: " + tamanoMascota);
                    }

                    if (especie.equals("perro")) {
                        tipoMascotaPorDefecto = tamano.equals("pequeno") ? 1
                                : tamano.equals("mediano") ? 2 : 3;
                    } else if (especie.equals("gato")) {
                        tipoMascotaPorDefecto = tamano.equals("pequeno") ? 5
                                : tamano.equals("mediano") ? 4 : 6;
                    } else {
                        tipoMascotaPorDefecto = tamano.equals("pequeno") ? 7
                                : tamano.equals("mediano") ? 8 : 9;
                    }
                }

                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("clienteNombre", leerTexto(vars, "clienteNombre", "Camila Rojas"));
                payload.put("clienteTelefono", leerTexto(vars, "clienteTelefono", "+56987654321"));
                payload.put("clienteCorreo", leerTexto(vars, "clienteCorreo", null));
                payload.put("clienteCanalContacto", leerTexto(vars, "clienteCanalContacto", "Instagram"));
                payload.put("clienteFechaConsulta",
                        leerTexto(vars, "clienteFechaConsulta", LocalDate.now().toString()));
                payload.put("clienteConsultaRealizada", consulta);
                payload.put("clienteEstadoCompra", leerTexto(vars, "clienteEstadoCompra", "En seguimiento"));
                payload.put("clienteAutoriza", leerBooleano(vars, "clienteAutoriza", true));
                payload.put("clienteObservaciones",
                        leerTexto(vars, "clienteObservaciones", "Consulta registrada en Peluditos"));
                payload.put("flowableCasoId", trabajo.getScopeId());

                int mascotaTipoId;

                if (!especieMascota.isBlank() && !tamanoMascota.isBlank()) {
                    // Priorizar los selectores del formulario BPMN
                    mascotaTipoId = tipoMascotaPorDefecto;
                } else if (especieMascota.isBlank() && tamanoMascota.isBlank()) {
                    // Compatibilidad con procesos anteriores
                    mascotaTipoId = leerEntero(vars, "mascotaTipoId", tipoMascotaPorDefecto);
                } else {
                    throw new IllegalArgumentException(
                            "Debes indicar tanto la especie como el tamaño de la mascota");
                }

                payload.put("mascotaTipoId", mascotaTipoId);
                payload.put("especieMascota", especieMascota);
                payload.put("tamanoMascota", tamanoMascota);
                payload.put("mascotaNombre", leerTexto(vars, "mascotaNombre", ""));

                payload.put("mascotaCumpleano", leerTexto(vars, "mascotaCumpleano", null));
                payload.put("mascotaObservaciones", obsMascota);

                // Nuevos campos de alergias del formulario BPMN
                boolean tieneAlergia = leerBooleano(vars, "mascotaTieneAlergia", false);

                payload.put("mascotaTieneAlergia", tieneAlergia);
                payload.put("mascotaAlergias",
                        tieneAlergia ? leerTexto(vars, "mascotaAlergias", "") : null);

                String jsonBody = mapper.writeValueAsString(payload);
                System.out.println("[Worker 1] Enviando POST /api/clientes: " + jsonBody);

                HttpResponse<String> respuesta = enviarPeticionServicio(clienteHttp, "POST", "/api/clientes", jsonBody);
                System.out.println("[Worker 1] Respuesta de /api/clientes (HTTP " + respuesta.statusCode() + "): "
                        + respuesta.body());

                if (respuesta.statusCode() == 200 || respuesta.statusCode() == 201) {
                    JsonNode nodo = mapper.readTree(respuesta.body());
                    int clienteId = nodo.path("clienteId").asInt(1);
                    int mascotaId = nodo.path("mascotaId").asInt(1);
                    boolean compraRealizadaInicial = leerBooleano(vars, "compraRealizada", true);

                    worker.createCompletionBuilder(trabajo)
                            .variable("clienteRegistrado", true)
                            .variable("clienteId", clienteId)
                            .variable("mascotaId", mascotaId)
                            .variable("compraRealizada", compraRealizadaInicial)
                            .complete();

                    System.out.println("[Worker 1] Trabajo completado en Flowable (jobId: " + trabajo.getId()
                            + ", clienteId: " + clienteId + ", mascotaId: " + mascotaId + ").");
                } else {
                    reportarFalloFlowable(worker, trabajo,
                            "Error en POST /api/clientes: HTTP " + respuesta.statusCode(),
                            respuesta.body());
                }
            } catch (Exception e) {
                reportarFalloFlowable(worker, trabajo,
                        "Excepcion al ejecutar Worker 1 (guardar-cliente-peluditos): " + e.getMessage(),
                        e.toString());
            }
        }
    }

    /**
     * WORKER 2 (topic: actualizar-seguimiento-peluditos)
     * Se ejecuta al cerrar el seguimiento comercial (ruta SI con compra o ruta NO
     * sin compra).
     * Toma clienteId, compraRealizada y observaciones desde Flowable e invoca
     * PUT /api/clientes/{clienteId}/seguimiento en el servicio Jakarta REST
     * (:7072).
     */
    private static void procesarActualizarSeguimiento(
            ExternalWorkerClient worker,
            ObjectMapper mapper,
            HttpClient clienteHttp,
            boolean mostrarSiCero) {
        List<AcquiredExternalWorkerJob> trabajos = worker.createJobAcquireBuilder()
                .topic(TOPIC_ACTUALIZAR_SEGUIMIENTO)
                .numberOfTasks(5)
                .lockDuration(Duration.ofMinutes(2))
                .acquireAndLock();

        if (mostrarSiCero || !trabajos.isEmpty()) {
            System.out.println(
                    "[Worker 2] Trabajos recibidos (topic: " + TOPIC_ACTUALIZAR_SEGUIMIENTO + "): " + trabajos.size());
        }

        for (AcquiredExternalWorkerJob trabajo : trabajos) {
            try {
                Map<String, Object> vars = trabajo.getVariables();

                String elementId = trabajo.getElementId() != null ? trabajo.getElementId() : "";

                // Determinar si la compra fue realizada segun la variable de Flowable o la
                // actividad del BPMN
                boolean porDefectoCompro = !elementId.equalsIgnoreCase("FormTask_11");
                boolean compraRealizada = leerBooleano(vars, "compraRealizada", porDefectoCompro);
                if (elementId.equalsIgnoreCase("FormTask_11")) {
                    compraRealizada = false;
                } else if (elementId.equalsIgnoreCase("FormTask_13")) {
                    compraRealizada = true;
                }

                int clienteId = leerEntero(vars, "clienteId", 0);
                if (clienteId <= 0) {
                    throw new IllegalArgumentException(
                            "El seguimiento requiere un clienteId valido");
                }

                String estadoPorDefecto = compraRealizada ? "Compra realizada" : "Sin compra";
                String estadoCompra = leerTexto(vars, "resultadoSeguimiento", estadoPorDefecto);
                String observaciones = leerTexto(
                        vars,
                        "observacionesSeguimiento",
                        leerTexto(vars, "clienteObservaciones",
                                compraRealizada
                                        ? "Seguimiento finalizado: compra realizada"
                                        : "Seguimiento finalizado: el cliente no realizó una compra"));

                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("compraRealizada", compraRealizada);
                payload.put("clienteEstadoCompra", estadoCompra);
                payload.put("clienteObservaciones", observaciones);

                String jsonBody = mapper.writeValueAsString(payload);
                String ruta = "/api/clientes/" + clienteId + "/seguimiento";
                System.out.println("[Worker 2] Enviando PUT " + ruta + ": " + jsonBody);

                HttpResponse<String> respuesta = enviarPeticionServicio(clienteHttp, "PUT", ruta, jsonBody);
                System.out.println("[Worker 2] Respuesta de " + ruta + " (HTTP " + respuesta.statusCode() + "): "
                        + respuesta.body());

                if (respuesta.statusCode() == 200 || respuesta.statusCode() == 201) {
                    worker.createCompletionBuilder(trabajo)
                            .variable("seguimientoActualizado", true)
                            .variable("clienteEstadoCompra", estadoCompra)
                            .variable("compraRealizada", compraRealizada)
                            .complete();

                    System.out.println("[Worker 2] Trabajo completado en Flowable (jobId: " + trabajo.getId()
                            + ", clienteId: " + clienteId + ", estado: " + estadoCompra + ").");
                } else {
                    reportarFalloFlowable(worker, trabajo,
                            "Error en PUT " + ruta + ": HTTP " + respuesta.statusCode(),
                            respuesta.body());
                }
            } catch (Exception e) {
                reportarFalloFlowable(worker, trabajo,
                        "Excepcion al ejecutar Worker 2 (actualizar-seguimiento-peluditos): " + e.getMessage(),
                        e.toString());
            }
        }
    }

    /**
     * WORKER 3 (topic: seleccionar-clientes-campana)
     *
     * Valida un único cliente por instancia de Flowable.
     * Comprueba autorización, especie, tamaño y cumpleaños.
     * Incluye información de alergias para revisión de promociones.
     *
     * Devuelve las variables:
     * - clientesSeleccionados
     * - cantidadClientesCampana
     * - listaClientesCampana
     */
    private static void procesarSeleccionarClientesCampana(
            ExternalWorkerClient worker,
            ObjectMapper mapper,
            HttpClient clienteHttp,
            boolean mostrarSiCero) {

        List<AcquiredExternalWorkerJob> trabajos = worker.createJobAcquireBuilder()
                .topic(TOPIC_SELECCIONAR_CAMPANA)
                .numberOfTasks(5)
                .lockDuration(Duration.ofMinutes(2))
                .acquireAndLock();

        if (mostrarSiCero || !trabajos.isEmpty()) {
            System.out.println(
                    "[Worker 3] Trabajos recibidos: " + trabajos.size());
        }

        for (AcquiredExternalWorkerJob trabajo : trabajos) {
            try {
                Map<String, Object> vars = trabajo.getVariables();

                // Datos de la campaña
                int clienteIdInstancia = leerEntero(vars, "clienteId", 0);
                String tipoCampana = leerTexto(
                        vars, "tipoCampana", "FECHA_ESPECIAL");
                String mesCumpleanos = leerTexto(
                        vars, "mesCumpleanos", "");
                String especie = leerTexto(
                        vars, "especieMascota", "Todos");
                String tamano = leerTexto(
                        vars, "tamanoMascota", "Todos");

                // Cada instancia debe tener su propio cliente
                if (clienteIdInstancia <= 0) {
                    throw new IllegalArgumentException(
                            "La campaña debe indicar un clienteId válido");
                }

                // Validar tipo de campaña
                if (!tipoCampana.equalsIgnoreCase("CUMPLEANOS")
                        && !tipoCampana.equalsIgnoreCase("FECHA_ESPECIAL")) {
                    throw new IllegalArgumentException(
                            "tipoCampana no válido: " + tipoCampana);
                }

                // Validar mes cuando se proporciona
                int mesFiltro = 0;

                if (!mesCumpleanos.isBlank()) {
                    mesFiltro = Integer.parseInt(mesCumpleanos);

                    if (mesFiltro < 1 || mesFiltro > 12) {
                        throw new IllegalArgumentException(
                                "mesCumpleanos debe estar entre 1 y 12");
                    }
                }

                // Normalizar tamaño para reconocer Pequeño y Pequeno
                String tamanoFiltro = java.text.Normalizer.normalize(
                        tamano.trim(),
                        java.text.Normalizer.Form.NFD)
                        .replaceAll("\\p{M}", "")
                        .toLowerCase(java.util.Locale.ROOT);

                // Consultar clientes desde Jakarta REST
                HttpResponse<String> respuesta = enviarPeticionServicio(
                        clienteHttp, "GET", "/api/clientes", null);

                if (respuesta.statusCode() != 200) {
                    reportarFalloFlowable(
                            worker,
                            trabajo,
                            "Error al consultar GET /api/clientes: HTTP "
                                    + respuesta.statusCode(),
                            respuesta.body());
                    continue;
                }

                JsonNode clientes = mapper.readTree(respuesta.body());

                if (!clientes.isArray()) {
                    throw new IllegalStateException(
                            "GET /api/clientes no devolvió una lista JSON");
                }

                List<Map<String, Object>> seleccionados = new ArrayList<>();

                // Revisar únicamente el cliente de esta instancia
                for (JsonNode cliente : clientes) {

                    int clienteId = cliente.path("CLIENTE_ID").asInt(0);

                    if (clienteId != clienteIdInstancia) {
                        continue;
                    }

                    // Debe haber autorizado recibir promociones
                    if (!cliente.path("CLIENTE_AUTORIZA")
                            .asBoolean(false)) {
                        continue;
                    }

                    // Filtro de especie
                    String especieRegistrada = cliente.path(
                            "MASCOTA_ESPECIE").asText("");

                    if (!"Todos".equalsIgnoreCase(especie)
                            && !especie.equalsIgnoreCase(especieRegistrada)) {
                        continue;
                    }

                    // Filtro de tamaño
                    String tamanoRegistrado = java.text.Normalizer.normalize(
                            cliente.path("MASCOTA_TAMANO")
                                    .asText("").trim(),
                            java.text.Normalizer.Form.NFD)
                            .replaceAll("\\p{M}", "")
                            .toLowerCase(java.util.Locale.ROOT);

                    if (!"todos".equals(tamanoFiltro)
                            && !tamanoFiltro.equals(tamanoRegistrado)) {
                        continue;
                    }

                    // Filtro de cumpleaños
                    if (tipoCampana.equalsIgnoreCase("CUMPLEANOS")
                            && mesFiltro > 0) {

                        String fecha = cliente.path(
                                "MASCOTA_CUMPLEANO").asText("");

                        if (fecha.isBlank()) {
                            continue;
                        }

                        int mesRegistrado = java.time.LocalDate
                                .parse(fecha)
                                .getMonthValue();

                        if (mesRegistrado != mesFiltro) {
                            continue;
                        }
                    }

                    // Preparar información del cliente seleccionado
                    Map<String, Object> seleccionado = new LinkedHashMap<>();

                    seleccionado.put("clienteId", clienteId);
                    seleccionado.put(
                            "clienteNombre",
                            cliente.path("CLIENTE_NOMBRE").asText(""));
                    seleccionado.put(
                            "mascotaNombre",
                            cliente.path("MASCOTA_NOMBRE").asText(""));

                    // Alergias: informar, no excluir automáticamente
                    JsonNode alergia = cliente.path(
                            "MASCOTA_TIENE_ALERGIA");

                    Boolean tieneAlergia = null;

                    if (!alergia.isMissingNode() && !alergia.isNull()) {
                        tieneAlergia = alergia.asBoolean();
                    }

                    String detalleAlergias = cliente.path(
                            "MASCOTA_ALERGIAS").asText("");

                    seleccionado.put(
                            "mascotaTieneAlergia", tieneAlergia);
                    seleccionado.put(
                            "mascotaAlergias", detalleAlergias);

                    // Revisión humana antes de ofrecer alimentos
                    seleccionado.put(
                            "requiereRevisionAlergias",
                            tieneAlergia == null
                                    || tieneAlergia
                                    || detalleAlergias.isBlank());

                    seleccionados.add(seleccionado);

                    // Esta instancia solo procesa un cliente
                    break;
                }

                boolean hayClientes = !seleccionados.isEmpty();

                // Mantener compatibilidad con el Worker 4
                String listaJson = mapper.writeValueAsString(
                        seleccionados);

                worker.createCompletionBuilder(trabajo)
                        .variable(
                                "clientesSeleccionados", hayClientes)
                        .variable(
                                "cantidadClientesCampana",
                                seleccionados.size())
                        .variable(
                                "listaClientesCampana", listaJson)
                        .complete();

                System.out.println(
                        "[Worker 3] Instancia del cliente "
                                + clienteIdInstancia
                                + ". Clientes elegibles: "
                                + seleccionados.size());

            } catch (Exception e) {
                reportarFalloFlowable(
                        worker,
                        trabajo,
                        "Error al ejecutar Worker 3: "
                                + e.getMessage(),
                        e.toString());
            }
        }
    }

    /**
     * WORKER 4 (topic: registrar-seguimiento-campana)
     * Recibe los resultados consignados en FormTask_27, verifica que clienteId
     * pertenezca a listaClientesCampana y actualiza el seguimiento mediante
     * PUT /api/clientes/{id}/seguimiento-campana.
     * Guarda el resultado en el historial independiente de promociones,
     * sin modificar el seguimiento comercial del cliente.
     */
    private static void procesarSeguimientoCampana(
            ExternalWorkerClient worker,
            ObjectMapper mapper,
            HttpClient clienteHttp,
            boolean mostrarSiCero) {
        List<AcquiredExternalWorkerJob> trabajos = worker.createJobAcquireBuilder()
                .topic(TOPIC_SEGUIMIENTO_CAMPANA)
                .numberOfTasks(5)
                .lockDuration(Duration.ofMinutes(2))
                .acquireAndLock();

        if (mostrarSiCero || !trabajos.isEmpty()) {
            System.out.println("[Worker 4] Trabajos recibidos: " + trabajos.size());
        }

        for (AcquiredExternalWorkerJob trabajo : trabajos) {
            try {
                Map<String, Object> vars = trabajo.getVariables();
                if (vars == null) {
                    throw new IllegalArgumentException("No se recibieron variables del proceso");
                }

                // No se usa un cliente por defecto: se evita actualizar a otro cliente.
                int clienteId = leerEntero(vars, "clienteId", 0);
                if (clienteId <= 0) {
                    throw new IllegalArgumentException("FormTask_27 debe indicar un clienteId valido");
                }

                // Worker 3 devuelve esta lista como texto JSON.
                String listaJson = leerTexto(vars, "listaClientesCampana", "");
                if (listaJson.isBlank()) {
                    throw new IllegalArgumentException("Falta listaClientesCampana del Worker 3");
                }
                JsonNode listaSeleccionados = mapper.readTree(listaJson);
                if (!listaSeleccionados.isArray()) {
                    throw new IllegalArgumentException("listaClientesCampana no es una lista JSON");
                }
                boolean clienteSeleccionado = false;
                for (JsonNode item : listaSeleccionados) {
                    if (item.path("clienteId").asInt(0) == clienteId) {
                        clienteSeleccionado = true;
                        break;
                    }
                }
                if (!clienteSeleccionado) {
                    throw new IllegalArgumentException(
                            "clienteId " + clienteId + " no pertenece a listaClientesCampana");
                }

                String tipoCampana = leerTexto(vars, "tipoCampana", "");
                if (tipoCampana.isBlank()) {
                    throw new IllegalArgumentException("Falta tipoCampana");
                }
                boolean promocionEnviada = leerBooleanoObligatorio(vars, "promocionEnviada");
                boolean compraRealizada = leerBooleanoObligatorio(vars, "compraRealizadaCampana");
                String respuestaCliente = leerTexto(vars, "respuestaClienteCampana", "");
                if (respuestaCliente.isBlank()) {
                    throw new IllegalArgumentException("Falta respuestaClienteCampana");
                }
                String observaciones = leerTexto(vars, "observacionesCampana", "");

                // Mensajes visibles en el historial independiente de promociones.
                String estado = compraRealizada
                        ? "Compra realizada"
                        : "Sin compra";
                String detalle = (promocionEnviada
                        ? "Promoción enviada. "
                        : "Promoción no enviada. ")
                        + "Respuesta del cliente: " + respuestaCliente
                        + (observaciones.isBlank() ? "" : " | Observaciones: " + observaciones);

                String identificadorCampana = leerTexto(vars, "identificadorCampana", "").trim();

                if (identificadorCampana.isBlank()) {
                    throw new IllegalArgumentException(
                            "Falta identificadorCampana. " +
                                    "La instancia debe revisarse antes de registrar el seguimiento.");
                }

                // Preparar los datos para el endpoint de campañas.
                Map<String, Object> payload = new LinkedHashMap<>();

                payload.put("identificadorCampana", identificadorCampana);
                payload.put("compraRealizada", compraRealizada);
                payload.put("clienteEstadoCompra", estado);
                payload.put("clienteObservaciones", detalle);

                // Registrar seguimiento y finalizar la campaña en SQLite.
                String ruta = "/api/clientes/" + clienteId
                        + "/seguimiento-campana";

                HttpResponse<String> respuesta = enviarPeticionServicio(
                        clienteHttp,
                        "PUT",
                        ruta,
                        mapper.writeValueAsString(payload));

                if (respuesta.statusCode() == 200 || respuesta.statusCode() == 201) {
                    worker.createCompletionBuilder(trabajo)
                            .variable("seguimientoCampanaRegistrado", true)
                            .variable("estadoCampana", "Finalizada")
                            .complete();
                    System.out.println("[Worker 4] Seguimiento registrado. Cliente ID: " + clienteId);
                } else {
                    reportarFalloFlowable(worker, trabajo,
                            "Error en PUT " + ruta + ": HTTP " + respuesta.statusCode(),
                            respuesta.body());
                }
            } catch (Exception e) {
                reportarFalloFlowable(worker, trabajo,
                        "Error al ejecutar Worker 4: " + e.getMessage(), e.toString());
            }
        }
    }

    /** Exige un valor booleano explicito para no inventar resultados. */
    private static boolean leerBooleanoObligatorio(Map<String, Object> vars, String clave) {
        Object valor = vars.get(clave);
        if (valor instanceof Boolean b) {
            return b;
        }
        if (valor != null) {
            String texto = String.valueOf(valor).trim();
            if (texto.equalsIgnoreCase("true")) {
                return true;
            }
            if (texto.equalsIgnoreCase("false")) {
                return false;
            }
        }
        throw new IllegalArgumentException("Falta un valor booleano valido para " + clave);
    }

    private static void reportarFalloFlowable(
            ExternalWorkerClient worker,
            AcquiredExternalWorkerJob trabajo,
            String mensajeError,
            String detalleError) {
        System.err.println("[Error Worker] " + mensajeError + " (jobId: " + trabajo.getId() + ")");
        try {
            worker.createFailureBuilder(trabajo)
                    .message(mensajeError)
                    .details(detalleError)
                    .retries(1)
                    .retryTimeout(Duration.ofSeconds(15))
                    .fail();
        } catch (Exception ex) {
            System.err.println("[Error Worker] No se pudo notificar el fallo a Flowable: " + ex.getMessage());
        }
    }

    private static int obtenerUltimoClienteId(HttpClient cliente, ObjectMapper mapper) {
        try {
            HttpResponse<String> resp = enviarPeticionServicio(cliente, "GET", "/api/clientes", null);
            if (resp.statusCode() == 200) {
                JsonNode lista = mapper.readTree(resp.body());
                if (lista.isArray() && !lista.isEmpty()) {
                    return lista.get(0).path("CLIENTE_ID").asInt(1);
                }
            }
        } catch (Exception ignored) {
        }
        return 1;
    }

    /**
     * WORKER 5
     * Topic: consultar-pendientes-campana
     * Consulta si quedan clientes pendientes en la campana.
     */
    private static void procesarConsultarPendientesCampana(
            ExternalWorkerClient worker,
            ObjectMapper mapper,
            HttpClient clienteHttp,
            boolean mostrarSiCero) {

        List<AcquiredExternalWorkerJob> trabajos = worker.createJobAcquireBuilder()
                .topic(TOPIC_CONSULTAR_PENDIENTES_CAMPANA)
                .numberOfTasks(5)
                .lockDuration(Duration.ofMinutes(2))
                .acquireAndLock();

        if (mostrarSiCero || !trabajos.isEmpty()) {
            System.out.println(
                    "[Worker 5] Trabajos recibidos: " + trabajos.size());
        }

        for (AcquiredExternalWorkerJob trabajo : trabajos) {
            try {
                Map<String, Object> vars = trabajo.getVariables();

                String identificadorCampana = leerTexto(
                        vars, "identificadorCampana", "");

                if (identificadorCampana.isBlank()) {
                    throw new IllegalArgumentException(
                            "Falta identificadorCampana en Flowable.");
                }

                String ruta = "/api/clientes/campanas/"
                        + java.net.URLEncoder.encode(
                                identificadorCampana,
                                java.nio.charset.StandardCharsets.UTF_8)
                        + "/pendientes";

                HttpResponse<String> respuesta = enviarPeticionServicio(
                        clienteHttp, "GET", ruta, null);

                if (respuesta.statusCode() != 200) {
                    throw new IllegalStateException(
                            "Error REST HTTP "
                                    + respuesta.statusCode()
                                    + ": " + respuesta.body());
                }

                JsonNode json = mapper.readTree(respuesta.body());
                JsonNode campo = json.path("clientesPendienteCampana");

                if (!campo.isBoolean()) {
                    throw new IllegalStateException(
                            "La respuesta no contiene un booleano "
                                    + "clientesPendienteCampana.");
                }

                boolean hayPendientes = campo.asBoolean();

                System.out.println(
                        "[Worker 5] Campana: " + identificadorCampana);
                System.out.println(
                        "[Worker 5] Clientes pendientes: " + hayPendientes);

                worker.createCompletionBuilder(trabajo)
                        .variable("clientesPendienteCampana", hayPendientes)
                        .complete();

                System.out.println(
                        "[Worker 5] Tarea completada correctamente.");

            } catch (Exception e) {
                reportarFalloFlowable(
                        worker,
                        trabajo,
                        "Error al ejecutar Worker 5: "
                                + e.getMessage(),
                        e.toString());
            }
        }
    }

    private static int inferirTipoMascota(String consulta, String observaciones) {
        String texto = (consulta + " " + observaciones).toUpperCase();
        if (texto.contains("GAT")) {
            return 4; // Gato Mediano (precargado en TABLA_TIPO_MASCOTA con ID 4)
        }
        if (texto.contains("BEBE") || texto.contains("PEQUE") || texto.contains("CACHORR")) {
            return 1; // Perro Pequeno
        }
        if (texto.contains("GRANDE")) {
            return 3; // Perro Grande
        }
        return 2; // Perro Mediano
    }

    private static HttpResponse<String> enviarPeticionServicio(
            HttpClient cliente,
            String metodo,
            String ruta,
            String jsonBody) throws Exception {

        String baseConfigurada = System.getenv("SERVICIO_PELUDITOS_URL");

        if (baseConfigurada == null || baseConfigurada.isBlank()) {
            throw new IllegalStateException(
                    "Debes configurar SERVICIO_PELUDITOS_URL.");
        }

        String basePrincipal = baseConfigurada.trim();

        // Si la direccion incluye /api/, conservar solamente la URL base.
        int idxApi = basePrincipal.indexOf("/api/");
        if (idxApi > 0) {
            basePrincipal = basePrincipal.substring(0, idxApi);
        }

        // Evitar una doble barra al construir la direccion.
        while (basePrincipal.endsWith("/")) {
            basePrincipal = basePrincipal.substring(0, basePrincipal.length() - 1);
        }

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(basePrincipal + ruta))
                .version(HttpClient.Version.HTTP_1_1)
                .timeout(Duration.ofSeconds(5));

        if ("POST".equalsIgnoreCase(metodo)) {
            builder.header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            jsonBody != null ? jsonBody : "{}"));
        } else if ("PUT".equalsIgnoreCase(metodo)) {
            builder.header("Content-Type", "application/json")
                    .PUT(HttpRequest.BodyPublishers.ofString(
                            jsonBody != null ? jsonBody : "{}"));
        } else {
            builder.GET();
        }

        return cliente.send(
                builder.build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static String leerTexto(Map<String, Object> vars, String clave, String porDefecto) {
        if (vars != null && vars.containsKey(clave) && vars.get(clave) != null) {
            String valor = String.valueOf(vars.get(clave)).trim();
            if (!valor.isEmpty()) {
                return valor;
            }
        }
        return porDefecto;
    }

    private static boolean leerBooleano(Map<String, Object> vars, String clave, boolean porDefecto) {
        if (vars != null && vars.containsKey(clave) && vars.get(clave) != null) {
            Object val = vars.get(clave);
            if (val instanceof Boolean b) {
                return b;
            }
            return Boolean.parseBoolean(String.valueOf(val));
        }
        return porDefecto;
    }

    private static int leerEntero(Map<String, Object> vars, String clave, int porDefecto) {
        if (vars != null && vars.containsKey(clave) && vars.get(clave) != null) {
            Object val = vars.get(clave);
            if (val instanceof Number n) {
                return n.intValue();
            }
            try {
                return Integer.parseInt(String.valueOf(val).trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return porDefecto;
    }
}
