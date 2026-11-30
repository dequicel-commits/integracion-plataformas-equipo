package cl.iplacex.peluditos;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.Base64;
import java.time.Duration;
import java.nio.charset.StandardCharsets;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest;
import java.net.http.HttpClient;
import java.net.URI;
import java.net.URLEncoder;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;

@Path("/api/campanas")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class CampanasResource {

    private static final String MENSAJE_CAMPANA =
            "Activar campañas y fechas especiales - Entrega 3";

    private final ObjectMapper json = new ObjectMapper();

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private final String urlFlowable = System.getenv().getOrDefault(
            "FLOWABLE_REST_URL",
            "http://127.0.0.1:8080/flowable-rest/service");

    private final String usuarioFlowable = System.getenv().getOrDefault(
            "FLOWABLE_USER", "rest-admin");

    private final String claveFlowable =
            System.getenv("FLOWABLE_PASSWORD");

    public record SolicitudCampana(
            String identificadorCampana,
            String tipoCampana,
            String mesCumpleanos,
            String especieMascota,
            String tamanoMascota) {
    }

    // Iniciar una instancia independiente por cliente elegible.

    @POST
    @Path("/iniciar")
    public synchronized Response iniciarCampanas(SolicitudCampana datos) {

        Response error = validarSolicitud(datos);

        if (error != null) {
            return error;
        }

        try {

            var clientes = seleccionarClientes(datos);

            int duplicadas = 0;
            int iniciadas = 0;

            for (Map<String, Object> cliente : clientes) {

                int clienteId =
                        ((Number) cliente.get("CLIENTE_ID")).intValue();

                String businessKey = construirBusinessKey(
                        datos.identificadorCampana(), clienteId);

                if (existeReservaCampana(businessKey)) {
                    duplicadas++;
                    continue;
                }

                String instanciaExistente =
                        buscarInstanciaExistente(businessKey);

                if (instanciaExistente != null) {
                    duplicadas++;
                    continue;
                }

                String instanciaId = iniciarCampanaConReserva(
                        datos, clienteId, businessKey);

                if (instanciaId == null) {
                    duplicadas++;
                } else {
                    iniciadas++;
                }
            }

            System.out.println(
                    "Campanas elegibles: " + clientes.size()
                    + " | Duplicadas: " + duplicadas
                    + " | Iniciadas: " + iniciadas);

            return Response.ok(Map.of(
                    "estado", "COMPLETADO",
                    "elegibles", clientes.size(),
                    "duplicadas", duplicadas,
                    "iniciadas", iniciadas))
                    .build();

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            return Response.status(503)
                    .entity(Map.of(
                            "estado", "ERROR",
                            "mensaje", "Conexion con Flowable interrumpida"))
                    .build();

        } catch (Exception e) {

            System.err.println(
                    "Error al iniciar campanas: " + e.getMessage());

            return Response.status(502)
                    .entity(Map.of(
                            "estado", "ERROR",
                            "mensaje", "No fue posible iniciar las campanas"))
                    .build();
        }
    }

    // Consultar clientes elegibles sin iniciar procesos.

    @POST
    @Path("/elegibles")
    public Response consultarElegibles(SolicitudCampana datos) {

        Response error = validarSolicitud(datos);

        if (error != null) {
            return error;
        }

        try {

            var clientes = seleccionarClientes(datos);

            return Response.ok(Map.of(
                    "estado", "CONSULTA",
                    "cantidadElegibles", clientes.size(),
                    "mensaje", "Consulta realizada sin iniciar campanas"))
                    .build();

        } catch (Exception e) {

            return Response.serverError()
                    .entity(Map.of(
                            "estado", "ERROR",
                            "mensaje", "No se pudieron consultar los clientes"))
                    .build();
        }
    }

    // Validar los datos recibidos y la habilitacion de campanas.

    private Response validarSolicitud(SolicitudCampana datos) {

        if (datos == null
                || datos.identificadorCampana() == null
                || datos.identificadorCampana().isBlank()
                || datos.tipoCampana() == null
                || datos.tipoCampana().isBlank()) {

            return Response.status(400)
                    .entity(Map.of(
                            "estado", "ERROR",
                            "mensaje", "Faltan datos obligatorios de la campana"))
                    .build();
        }

        String tipo = datos.tipoCampana().trim();

        if (!"CUMPLEANOS".equalsIgnoreCase(tipo)
                && !"FECHA_ESPECIAL".equalsIgnoreCase(tipo)) {

            return Response.status(400)
                    .entity(Map.of(
                            "estado", "ERROR",
                            "mensaje", "Tipo de campana no valido"))
                    .build();
        }

        String mes = datos.mesCumpleanos();

        if (("CUMPLEANOS".equalsIgnoreCase(tipo)
                || (mes != null && !mes.isBlank()))
                && (mes == null || !mes.matches("0[1-9]|1[0-2]"))) {

            return Response.status(400)
                    .entity(Map.of(
                            "estado", "ERROR",
                            "mensaje", "El mes debe estar entre 01 y 12"))
                    .build();
        }

        String habilitada = System.getenv().getOrDefault(
                "PELU_CAMPANAS_HABILITADAS", "false");

        if (!"true".equalsIgnoreCase(habilitada)) {

            return Response.status(Response.Status.NOT_IMPLEMENTED)
                    .entity(Map.of(
                            "estado", "PENDIENTE",
                            "mensaje", "Gestion de campanas deshabilitada"))
                    .build();
        }

        return null;
    }

    // Seleccionar clientes que autorizaron promociones.

    private List<Map<String, Object>> seleccionarClientes(
            SolicitudCampana datos) throws Exception {

        List<Map<String, Object>> elegibles = new ArrayList<>();

        Set<Integer> clientesSeleccionados = new HashSet<>();

        for (Map<String, Object> cliente : BaseDatos.listarClientes()) {

            if (!Boolean.TRUE.equals(cliente.get("CLIENTE_AUTORIZA"))) {
                continue;
            }

            // El mes de nacimiento solamente filtra
            // las campanas de cumpleaños.

            if ("CUMPLEANOS".equalsIgnoreCase(
                    datos.tipoCampana().trim())) {

                Object fecha = cliente.get("MASCOTA_CUMPLEANO");

                if (fecha == null) {
                    continue;
                }

                String cumpleano = fecha.toString();

                if (!cumpleano.matches("\\d{4}-\\d{2}-\\d{2}")) {
                    continue;
                }

                String mes = cumpleano.substring(5, 7);

                if (!mes.equals(datos.mesCumpleanos())) {
                    continue;
                }
            }

            String especie = String.valueOf(
                    cliente.get("MASCOTA_ESPECIE"));

            String tamano = String.valueOf(
                    cliente.get("MASCOTA_TAMANO"));

            if (datos.especieMascota() != null
                    && !datos.especieMascota().isBlank()
                    && !"Todos".equalsIgnoreCase(
                            datos.especieMascota().trim())
                    && !especie.equalsIgnoreCase(
                            datos.especieMascota().trim())) {

                continue;
            }

            if (datos.tamanoMascota() != null
                    && !datos.tamanoMascota().isBlank()
                    && !"Todos".equalsIgnoreCase(
                            datos.tamanoMascota().trim())
                    && !tamano.equalsIgnoreCase(
                            datos.tamanoMascota().trim())) {

                continue;
            }

            int clienteId =
                    ((Number) cliente.get("CLIENTE_ID")).intValue();

            // Evitar seleccionar varias veces al mismo cliente.

            if (clientesSeleccionados.add(clienteId)) {
                elegibles.add(cliente);
            }
        }

        return elegibles;
    }

    // Crear una clave unica por campaña y cliente.

    private String construirBusinessKey(
            String identificadorCampana,
            int clienteId) {

        if (clienteId <= 0) {
            throw new IllegalArgumentException(
                    "El identificador del cliente no es valido");
        }

        return identificadorCampana.trim()
                + "-cliente-" + clienteId;
    }

    // Preparar las variables que se enviaran a Flowable.

    private List<Map<String, Object>> construirVariablesCampana(
            SolicitudCampana datos,
            int clienteId) {

        List<Map<String, Object>> variables = new ArrayList<>();

        variables.add(Map.of(
                "name", "initiator",
                "type", "string",
                "value", usuarioFlowable));

        variables.add(Map.of(
                "name", "clienteId",
                "type", "integer",
                "value", clienteId));

        variables.add(Map.of(
                "name", "identificadorCampana",
                "type", "string",
                "value", datos.identificadorCampana().trim()));

        variables.add(Map.of(
                "name", "tipoCampana",
                "type", "string",
                "value", datos.tipoCampana().trim().toUpperCase(
                        java.util.Locale.ROOT)));

        if (datos.mesCumpleanos() != null
                && !datos.mesCumpleanos().isBlank()) {

            variables.add(Map.of(
                    "name", "mesCumpleanos",
                    "type", "string",
                    "value", datos.mesCumpleanos()));
        }

        if (datos.especieMascota() != null
                && !datos.especieMascota().isBlank()
                && !"Todos".equalsIgnoreCase(
                        datos.especieMascota().trim())) {

            variables.add(Map.of(
                    "name", "especieMascota",
                    "type", "string",
                    "value", datos.especieMascota().trim()));
        }

        if (datos.tamanoMascota() != null
                && !datos.tamanoMascota().isBlank()
                && !"Todos".equalsIgnoreCase(
                        datos.tamanoMascota().trim())) {

            variables.add(Map.of(
                    "name", "tamanoMascota",
                    "type", "string",
                    "value", datos.tamanoMascota().trim()));
        }

        return variables;
    }

    // Obtener la autorizacion para conectarse a Flowable.

    private String obtenerTokenFlowable() {

        if (claveFlowable == null || claveFlowable.isBlank()) {

            throw new IllegalStateException(
                    "FLOWABLE_PASSWORD no esta configurada");
        }

        return Base64.getEncoder().encodeToString(
                (usuarioFlowable + ":" + claveFlowable)
                        .getBytes(StandardCharsets.UTF_8));
    }

    // Iniciar una instancia mediante el evento de mensaje BPMN.

    private JsonNode iniciarInstanciaCampana(
            String businessKey,
            List<Map<String, Object>> variables) throws Exception {

        String token = obtenerTokenFlowable();

        Map<String, Object> cuerpo = Map.of(
                "message", MENSAJE_CAMPANA,
                "businessKey", businessKey,
                "variables", variables);

        HttpRequest solicitud = HttpRequest.newBuilder()
                .uri(URI.create(
                        urlFlowable + "/runtime/process-instances"))
                .timeout(Duration.ofSeconds(10))
                .header("Authorization", "Basic " + token)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        json.writeValueAsString(cuerpo)))
                .build();

        HttpResponse<String> respuesta = http.send(
                solicitud,
                HttpResponse.BodyHandlers.ofString());

        if (respuesta.statusCode() != 201) {

            throw new IllegalStateException(
                    "Flowable respondio HTTP "
                    + respuesta.statusCode());
        }

        return json.readTree(respuesta.body());
    }

    // Consultar instancias activas o historicas de Flowable.

    private JsonNode consultarInstancias(
            String endpoint,
            String businessKey) throws Exception {

        String token = obtenerTokenFlowable();

        String filtro = URLEncoder.encode(
                businessKey, StandardCharsets.UTF_8);

        ArrayNode resultados = json.createArrayNode();

        int inicio = 0;
        int tamanoPagina = 100;

        while (true) {

            String direccion = urlFlowable
                    + endpoint
                    + "?businessKey=" + filtro
                    + "&start=" + inicio
                    + "&size=" + tamanoPagina;

            HttpRequest solicitud = HttpRequest.newBuilder()
                    .uri(URI.create(direccion))
                    .timeout(Duration.ofSeconds(10))
                    .header("Authorization", "Basic " + token)
                    .GET()
                    .build();

            HttpResponse<String> respuesta = http.send(
                    solicitud,
                    HttpResponse.BodyHandlers.ofString());

            if (respuesta.statusCode() != 200) {

                throw new IllegalStateException(
                        "Flowable respondio HTTP "
                        + respuesta.statusCode());
            }

            JsonNode pagina = json.readTree(respuesta.body());
            JsonNode datos = pagina.path("data");

            if (!datos.isArray()) {

                throw new IllegalStateException(
                        "Respuesta de Flowable sin lista de instancias");
            }

            for (JsonNode instancia : datos) {
                resultados.add(instancia);
            }

            int total = pagina.path("total").asInt(-1);

            if (total < 0) {

                throw new IllegalStateException(
                        "Flowable no informo el total de instancias");
            }

            inicio += datos.size();

            if (inicio >= total) {
                break;
            }

            if (datos.isEmpty()) {

                throw new IllegalStateException(
                        "Flowable devolvio una pagina vacia antes del final");
            }
        }

        return resultados;
    }

    private JsonNode consultarCampanas(
            String businessKey) throws Exception {

        return consultarInstancias(
                "/history/historic-process-instances",
                businessKey);
    }

    private JsonNode consultarInstanciasActivas(
            String businessKey) throws Exception {

        return consultarInstancias(
                "/runtime/process-instances",
                businessKey);
    }

    // Comprobar si existe una reserva previa en SQLite.

    private boolean existeReservaCampana(
            String businessKey) throws Exception {

        Map<String, Object> reserva =
                BaseDatos.consultarReservaCampana(businessKey);

        return !reserva.isEmpty();
    }

    // Reservar una campaña por cliente antes de iniciar Flowable.

    private boolean intentarReservarCampana(
            String identificadorCampana,
            int clienteId,
            String businessKey) throws Exception {

        return BaseDatos.reservarCampanaCliente(
                identificadorCampana,
                clienteId,
                businessKey);
    }

    // Confirmar la instancia creada en SQLite.

    private boolean confirmarInstanciaCampana(
            String businessKey,
            String instanciaFlowableId) throws Exception {

        if (businessKey == null || businessKey.isBlank()
                || instanciaFlowableId == null
                || instanciaFlowableId.isBlank()) {

            throw new IllegalArgumentException(
                    "Identificadores de campana no validos");
        }

        return BaseDatos.confirmarInicioCampana(
                businessKey,
                instanciaFlowableId);
    }

    private String iniciarCampanaConReserva(
            SolicitudCampana datos,
            int clienteId,
            String businessKey) throws Exception {

        boolean reservada = intentarReservarCampana(
                datos.identificadorCampana().trim(),
                clienteId,
                businessKey);

        if (!reservada) {
            return null;
        }

        // Si Flowable falla, conservar la reserva
        // para impedir la creacion accidental de duplicados.

        JsonNode instancia = iniciarInstanciaCampana(
                businessKey,
                construirVariablesCampana(datos, clienteId));

        String instanciaId = instancia.path("id").asText("");

        if (instanciaId.isBlank()) {

            throw new IllegalStateException(
                    "Flowable no devolvio un ID de instancia");
        }

        boolean confirmada = confirmarInstanciaCampana(
                businessKey,
                instanciaId);

        if (!confirmada) {

            throw new IllegalStateException(
                    "No fue posible confirmar la instancia en SQLite");
        }

        System.out.println(
                "[Campanas] Cliente ID: " + clienteId
                + " | Business Key: " + businessKey
                + " | Instancia Flowable: " + instanciaId);

        return instanciaId;
    }

    // Verificar instancias activas e historicas
    // para evitar campañas duplicadas.

    private String buscarInstanciaExistente(
            String businessKey) throws Exception {

        JsonNode activas = consultarInstanciasActivas(businessKey);
        JsonNode historicas = consultarCampanas(businessKey);

        Set<String> identificadores = new HashSet<>();

        for (JsonNode coleccion :
                new JsonNode[] { activas, historicas }) {

            if (!coleccion.isArray()) {

                throw new IllegalStateException(
                        "Respuesta inesperada de Flowable");
            }

            for (JsonNode instancia : coleccion) {

                if (!businessKey.equals(
                        instancia.path("businessKey").asText())) {
                    continue;
                }

                String id = instancia.path("id").asText("");

                if (!id.isBlank()) {
                    identificadores.add(id);
                }
            }
        }

        if (identificadores.size() > 1) {

            throw new IllegalStateException(
                    "Existen varias instancias con el mismo Business Key");
        }

        return identificadores.isEmpty()
                ? null
                : identificadores.iterator().next();
    }
}
