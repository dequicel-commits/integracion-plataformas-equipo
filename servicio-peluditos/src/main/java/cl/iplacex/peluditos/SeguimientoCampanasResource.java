package cl.iplacex.peluditos;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Path("/api/campanas/seguimiento")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class SeguimientoCampanasResource {

    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();
    private final String url = System.getenv().getOrDefault(
            "FLOWABLE_REST_URL", "http://127.0.0.1:8080/flowable-rest/service");
    private final String usuario = System.getenv().getOrDefault("FLOWABLE_USER", "rest-admin");
    private final String clave = System.getenv("FLOWABLE_PASSWORD");

    public record AvanceRequest(String tareaId, Boolean promocionEnviada,
            Boolean compraRealizada, String respuesta, String observaciones) {}

    private static final String CONSULTA = """
            SELECT p.CAMPANA_CLIENTE_ID, p.CAMPANA_IDENTIFICADOR, p.CLIENTE_ID,
                   c.CLIENTE_NOMBRE, c.CLIENTE_AUTORIZA, p.FLOWABLE_INSTANCIA_ID,
                   p.ESTADO, p.COMPRA_REALIZADA, p.RESULTADO_CAMPANA,
                   p.OBSERVACIONES_CAMPANA, p.FECHA_CREACION
            FROM TABLA_CAMPANA_CLIENTE p
            JOIN TABLA_CLIENTE c ON p.CLIENTE_ID = c.CLIENTE_ID
            """;

    private Map<String, Object> fila(ResultSet rs) throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("CAMPANA_CLIENTE_ID"));
        m.put("promocion", rs.getString("CAMPANA_IDENTIFICADOR"));
        m.put("clienteId", rs.getInt("CLIENTE_ID"));
        m.put("cliente", rs.getString("CLIENTE_NOMBRE"));
        m.put("autorizado", rs.getInt("CLIENTE_AUTORIZA") == 1);
        m.put("instanciaId", rs.getString("FLOWABLE_INSTANCIA_ID"));
        m.put("estado", rs.getString("ESTADO"));
        m.put("resultado", rs.getString("RESULTADO_CAMPANA"));
        m.put("observaciones", rs.getString("OBSERVACIONES_CAMPANA"));
        m.put("fecha", rs.getString("FECHA_CREACION"));
        return m;
    }

    private List<Map<String, Object>> consultar(Integer id) throws Exception {
        List<Map<String, Object>> filas = new ArrayList<>();
        String sql = CONSULTA + (id == null
                ? " ORDER BY p.CAMPANA_CLIENTE_ID DESC"
                : " WHERE p.CAMPANA_CLIENTE_ID = ?");
        try (Connection c = BaseDatos.conectar();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (id != null) ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) filas.add(fila(rs));
            }
        }
        return filas;
    }

    private boolean habilitado() {
        return "true".equalsIgnoreCase(System.getenv().getOrDefault(
                "PELU_CAMPANAS_HABILITADAS", "false"));
    }

    private Response error(int codigo, String mensaje) {
        return Response.status(codigo).entity(Map.of("estado", "ERROR", "mensaje", mensaje)).build();
    }

    private String token() {
        if (clave == null || clave.isBlank()) throw new IllegalStateException("Falta configurar Flowable");
        return Base64.getEncoder().encodeToString((usuario + ":" + clave).getBytes(StandardCharsets.UTF_8));
    }

    private HttpRequest.Builder solicitud(String ruta) {
        return HttpRequest.newBuilder(URI.create(url + ruta))
                .timeout(Duration.ofSeconds(10))
                .header("Authorization", "Basic " + token())
                .header("Accept", "application/json");
    }

    private JsonNode tareaActual(String instancia) throws Exception {
        if (instancia == null || instancia.isBlank()) return null;
        String filtro = URLEncoder.encode(instancia, StandardCharsets.UTF_8);
        HttpResponse<String> r = http.send(solicitud("/runtime/tasks?processInstanceId="
                + filtro + "&size=100").GET().build(), HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() != 200) throw new IllegalStateException("No se pudieron consultar tareas");
        JsonNode datos = json.readTree(r.body()).path("data");
        if (!datos.isArray()) throw new IllegalStateException("Respuesta de tareas no válida");
        for (JsonNode t : datos) {
            if (!instancia.equals(t.path("processInstanceId").asText())) continue;
            String paso = t.path("taskDefinitionKey").asText();
            if ("FormTask_21".equals(paso) || "FormTask_25".equals(paso) || "FormTask_27".equals(paso)) return t;
        }
        return null;
    }

    @GET
    public Response listar() {
        if (!habilitado()) return error(503, "Gestión de promociones deshabilitada");
        try {
            List<Map<String, Object>> filas = consultar(null);
            for (Map<String, Object> m : filas) {
                String estado = (String) m.get("estado");
                if (!"INICIADA".equals(estado)) continue;
                JsonNode tarea = tareaActual((String) m.get("instanciaId"));
                if (tarea != null) {
                    m.put("tareaId", tarea.path("id").asText());
                    m.put("paso", tarea.path("taskDefinitionKey").asText());
                }
            }
            return Response.ok(filas).build();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return error(503, "Consulta interrumpida");
        } catch (Exception e) {
            System.err.println("[Promociones] Error al consultar: " + e.getMessage());
            return error(502, "No se pudieron consultar las promociones");
        }
    }

    @POST
    @Path("/{id}/avanzar")
    public Response avanzar(@PathParam("id") int id, AvanceRequest datos) {
        if (!habilitado()) return error(503, "Gestión de promociones deshabilitada");
        if (id <= 0 || datos == null || datos.tareaId() == null || datos.tareaId().isBlank())
            return error(400, "Selecciona una tarea válida");
        try {
            List<Map<String, Object>> filas = consultar(id);
            if (filas.isEmpty()) return error(404, "Promoción no encontrada");
            Map<String, Object> m = filas.get(0);
            if (!"INICIADA".equals(m.get("estado"))) return error(409, "La promoción no está activa");
            if (!Boolean.TRUE.equals(m.get("autorizado"))) return error(409, "El cliente no autoriza el contacto");
            JsonNode tarea = tareaActual((String) m.get("instanciaId"));
            if (tarea == null || !datos.tareaId().equals(tarea.path("id").asText()))
                return error(409, "La tarea cambió. Actualiza el listado");
            String paso = tarea.path("taskDefinitionKey").asText();
            Map<String, Object> cuerpo = new LinkedHashMap<>();
            cuerpo.put("action", "complete");
            if ("FormTask_27".equals(paso)) {
                if (datos.promocionEnviada() == null || datos.compraRealizada() == null
                        || datos.respuesta() == null || datos.respuesta().isBlank())
                    return error(400, "Indica el envío, el resultado y la respuesta del cliente");
                if (!datos.promocionEnviada() && datos.compraRealizada())
                    return error(400, "No puedes registrar una compra de una promoción no enviada");
                if (datos.respuesta().length() > 1000 || (datos.observaciones() != null && datos.observaciones().length() > 2000))
                    return error(400, "La respuesta u observaciones son demasiado extensas");
                cuerpo.put("variables", List.of(
                        Map.of("name", "promocionEnviada", "type", "boolean", "value", datos.promocionEnviada()),
                        Map.of("name", "compraRealizadaCampana", "type", "boolean", "value", datos.compraRealizada()),
                        Map.of("name", "respuestaClienteCampana", "type", "string", "value", datos.respuesta().trim()),
                        Map.of("name", "observacionesCampana", "type", "string", "value", datos.observaciones() == null ? "" : datos.observaciones().trim())
                ));
            }
            String tareaId = URLEncoder.encode(tarea.path("id").asText(), StandardCharsets.UTF_8);
            HttpResponse<String> r = http.send(solicitud("/runtime/tasks/" + tareaId)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(cuerpo)))
                    .build(), HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() != 200 && r.statusCode() != 204)
                return error(409, "No se pudo completar la tarea. Actualiza el listado");
            return Response.ok(Map.of("estado", "OK", "mensaje", "Tarea registrada en Flowable. Actualiza para ver el avance")).build();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return error(503, "Operación interrumpida. Actualiza antes de reintentar");
        } catch (Exception e) {
            System.err.println("[Promociones] Error al avanzar: " + e.getMessage());
            return error(502, "No se pudo completar la tarea. Actualiza antes de reintentar");
        }
    }
}
