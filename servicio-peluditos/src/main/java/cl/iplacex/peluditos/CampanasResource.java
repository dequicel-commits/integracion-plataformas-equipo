package cl.iplacex.peluditos;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.Map;
import java.util.Base64;
import java.time.Duration;
import java.nio.charset.StandardCharsets;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest;
import java.net.http.HttpClient;
import java.net.URI;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;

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

    private final String claveFlowable = System.getenv("FLOWABLE_PASSWORD");

    @POST
    @Path("/iniciar")
    public synchronized Response iniciarCampanas(SolicitudCampana datos) {

        if (datos == null ||
                datos.identificadorCampana() == null ||
                datos.identificadorCampana().isBlank() ||
                datos.tipoCampana() == null ||
                datos.tipoCampana().isBlank() ||
                datos.mesCumpleanos() == null ||
                datos.mesCumpleanos().isBlank()) {

            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of(
                            "estado", "ERROR",
                            "mensaje", "Faltan datos obligatorios de la campana"))
                    .build();
        }

        if (!datos.mesCumpleanos().matches("0[1-9]|1[0-2]")) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of(
                            "estado", "ERROR",
                            "mensaje", "El mes debe estar entre 01 y 12"))
                    .build();
        }

        String habilitada = System.getenv()
                .getOrDefault("PELU_CAMPANAS_HABILITADAS", "false");

        String rutaBase = System.getenv()
                .getOrDefault("PELU_DB_PATH", "");

        if (!"true".equalsIgnoreCase(habilitada)
                || !java.nio.file.Path.of(rutaBase)
                        .toAbsolutePath()
                        .normalize()
                        .equals(
                            java.nio.file.Path.of(
                                    "peluditos-qa-integracion.db")
                                    .toAbsolutePath()
                                    .normalize())) {

            return Response.status(Response.Status.NOT_IMPLEMENTED)
                    .entity(Map.of(
                            "estado", "PENDIENTE",
                            "mensaje", "Inicio automatico restringido a QA"))
                    .build();
        }
        if (!"campana-qa-integracion-final-267".equals(
                datos.identificadorCampana().trim())) {

            return Response.status(403)
                    .entity(Map.of(
                            "estado", "BLOQUEADO",
                            "mensaje", "Solo se permite la campana de prueba QA"))
                    .build();
        }

        try {
            var clientes = seleccionarClientes(datos);

            if (clientes.size() != 1 ||
                    ((Number) clientes.get(0).get("CLIENTE_ID"))
                            .intValue() != 4) {

                return Response.status(409)
                        .entity(Map.of(
                                "estado", "BLOQUEADO",
                                "mensaje", "La prueba requiere exclusivamente al cliente QA 4"))
                        .build();
            }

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
                    "iniciadas", iniciadas)).build();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            return Response.status(503)
                    .entity(Map.of(
                            "estado", "ERROR",
                            "mensaje", "Conexion con Flowable interrumpida"))
                    .build();

        } catch (Exception e) {
            return Response.status(502)
                    .entity(Map.of(
                            "estado", "ERROR",
                            "mensaje", "No fue posible verificar las campanas"))
                    .build();
        }

    }
    public record SolicitudCampana(
            String identificadorCampana,
            String tipoCampana,
            String mesCumpleanos,
            String especieMascota,
            String tamanoMascota
    ) {}
    private JsonNode consultarCampanas(String businessKey)
            throws Exception {

        if (claveFlowable == null || claveFlowable.isBlank()) {
            throw new IllegalStateException(
                    "FLOWABLE_PASSWORD no esta configurada");
        }

        String token = Base64.getEncoder().encodeToString(
                (usuarioFlowable + ":" + claveFlowable)
                        .getBytes(StandardCharsets.UTF_8));

        String filtro = java.net.URLEncoder.encode(
                businessKey, StandardCharsets.UTF_8);

        com.fasterxml.jackson.databind.node.ArrayNode resultados =
                json.createArrayNode();

        int inicio = 0;
        int tamanoPagina = 100;

        while (true) {

            String direccion = urlFlowable
                    + "/history/historic-process-instances"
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
                        "Respuesta de Flowable sin lista historica");
            }

            for (JsonNode instancia : datos) {
                resultados.add(instancia);
            }

            int total = pagina.path("total").asInt(-1);

            if (total < 0) {
                throw new IllegalStateException(
                        "Flowable no informo el total historico");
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
    private java.util.List<Map<String, Object>> seleccionarClientes(
            SolicitudCampana datos) throws Exception {

        java.util.List<Map<String, Object>> elegibles =
                new java.util.ArrayList<>();

        for (Map<String, Object> cliente : BaseDatos.listarClientes()) {

            if (!Boolean.TRUE.equals(cliente.get("CLIENTE_AUTORIZA"))) {
                continue;
            }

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

            String especie = String.valueOf(
                    cliente.get("MASCOTA_ESPECIE"));

            String tamano = String.valueOf(
                    cliente.get("MASCOTA_TAMANO"));

            if (datos.especieMascota() != null &&
                    !datos.especieMascota().isBlank() &&
                    !especie.equalsIgnoreCase(
                            datos.especieMascota().trim())) {
                continue;
            }

            if (datos.tamanoMascota() != null &&
                    !datos.tamanoMascota().isBlank() &&
                    !tamano.equalsIgnoreCase(
                            datos.tamanoMascota().trim())) {
                continue;
            }

            elegibles.add(cliente);
        }

        return elegibles;
    }
    @POST
    @Path("/elegibles")
    public Response consultarElegibles(SolicitudCampana datos) {

        if (datos == null ||
                datos.mesCumpleanos() == null ||
                !datos.mesCumpleanos().matches("0[1-9]|1[0-2]")) {

            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of(
                            "estado", "ERROR",
                            "mensaje", "Debe indicar un mes valido entre 01 y 12"))
                    .build();
        }

        String habilitada = System.getenv()
                .getOrDefault("PELU_CAMPANAS_HABILITADAS", "false");

        String rutaBase = System.getenv()
                .getOrDefault("PELU_DB_PATH", "");

        if (!"true".equalsIgnoreCase(habilitada)
                || !java.nio.file.Path.of(rutaBase)
                        .toAbsolutePath()
                        .normalize()
                        .equals(
                            java.nio.file.Path.of(
                                    "peluditos-qa-integracion.db")
                                    .toAbsolutePath()
                                    .normalize())) {

            return Response.status(Response.Status.NOT_IMPLEMENTED)
                    .entity(Map.of(
                            "estado", "PENDIENTE",
                            "mensaje", "Inicio automatico restringido a QA"))
                    .build();
        }
        if (!"campana-qa-integracion-final-267".equals(
                datos.identificadorCampana().trim())) {

            return Response.status(403)
                    .entity(Map.of(
                            "estado", "BLOQUEADO",
                            "mensaje", "Solo se permite la campana de prueba QA"))
                    .build();
        }

        try {
            var clientes = seleccionarClientes(datos);

            if (clientes.size() != 1 ||
                    ((Number) clientes.get(0).get("CLIENTE_ID"))
                            .intValue() != 4) {

                return Response.status(409)
                        .entity(Map.of(
                                "estado", "BLOQUEADO",
                                "mensaje", "La prueba requiere exclusivamente al cliente QA 4"))
                        .build();
            }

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

    private java.util.List<Map<String, Object>> construirVariablesCampana(
            SolicitudCampana datos,
            int clienteId) {

        java.util.List<Map<String, Object>> variables =
                new java.util.ArrayList<>();

        variables.add(Map.of(
                "name", "initiator",
                "type", "string",
                "value", "rest-admin"));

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
                "value", datos.tipoCampana().trim()));

        variables.add(Map.of(
                "name", "mesCumpleanos",
                "type", "string",
                "value", datos.mesCumpleanos()));

        if (datos.especieMascota() != null &&
                !datos.especieMascota().isBlank()) {
            variables.add(Map.of(
                    "name", "especieMascota",
                    "type", "string",
                    "value", datos.especieMascota().trim()));
        }

        if (datos.tamanoMascota() != null &&
                !datos.tamanoMascota().isBlank()) {
            variables.add(Map.of(
                    "name", "tamanoMascota",
                    "type", "string",
                    "value", datos.tamanoMascota().trim()));
        }

        return variables;
    }

    private JsonNode iniciarInstanciaCampana(
            String businessKey,
            java.util.List<Map<String, Object>> variables)
            throws Exception {

        if (claveFlowable == null || claveFlowable.isBlank()) {
            throw new IllegalStateException(
                    "FLOWABLE_PASSWORD no esta configurada");
        }

        String token = Base64.getEncoder().encodeToString(
                (usuarioFlowable + ":" + claveFlowable)
                        .getBytes(StandardCharsets.UTF_8));

        Map<String, Object> cuerpo = Map.of(
                "message", MENSAJE_CAMPANA,
                "businessKey", businessKey,
                "variables", variables);

        HttpRequest solicitud = HttpRequest.newBuilder()
                .uri(URI.create(urlFlowable + "/runtime/process-instances"))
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
                    "Flowable respondio HTTP " + respuesta.statusCode());
        }

        return json.readTree(respuesta.body());
    }
    private boolean existeReservaCampana(String businessKey)
            throws Exception {

        Map<String, Object> reserva =
                BaseDatos.consultarReservaCampana(businessKey);

        if (reserva.isEmpty()) {
            return false;
        }

        String estado = String.valueOf(reserva.get("ESTADO"));

        if ("RESERVADA".equals(estado) ||
                "INICIADA".equals(estado)) {
            return true;
        }

        // Un estado desconocido tambien debe impedir
        // iniciar otra instancia automaticamente.
        return true;
    }
    private JsonNode consultarInstanciasActivas(String businessKey)
            throws Exception {

        if (claveFlowable == null || claveFlowable.isBlank()) {
            throw new IllegalStateException(
                    "FLOWABLE_PASSWORD no esta configurada");
        }

        String token = Base64.getEncoder().encodeToString(
                (usuarioFlowable + ":" + claveFlowable)
                        .getBytes(StandardCharsets.UTF_8));

        String filtro = java.net.URLEncoder.encode(
                businessKey, StandardCharsets.UTF_8);

        com.fasterxml.jackson.databind.node.ArrayNode resultados =
                json.createArrayNode();

        int inicio = 0;
        int tamanoPagina = 100;

        while (true) {

            String direccion = urlFlowable
                    + "/runtime/process-instances?businessKey=" + filtro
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
                        "Flowable respondio HTTP " + respuesta.statusCode());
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

    private boolean intentarReservarCampana(
            String identificadorCampana,
            int clienteId,
            String businessKey) throws Exception {

        // SQLite protege la reserva mediante UNIQUE.
        return BaseDatos.reservarCampanaCliente(
                identificadorCampana,
                clienteId,
                businessKey);
    }

    private boolean confirmarInstanciaCampana(
            String businessKey,
            String instanciaFlowableId) throws Exception {

        if (businessKey == null || businessKey.isBlank() ||
                instanciaFlowableId == null ||
                instanciaFlowableId.isBlank()) {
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
                datos.identificadorCampana(),
                clienteId,
                businessKey);

        if (!reservada) {
            return null;
        }

        // Si Flowable falla, conservar la reserva.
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

        return instanciaId;
    }

    private String buscarInstanciaExistente(String businessKey)
            throws Exception {

        JsonNode activas = consultarInstanciasActivas(businessKey);
        JsonNode historicas = consultarCampanas(businessKey);

        java.util.Set<String> identificadores =
                new java.util.HashSet<>();

        for (JsonNode coleccion :
                new JsonNode[] {activas, historicas}) {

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
