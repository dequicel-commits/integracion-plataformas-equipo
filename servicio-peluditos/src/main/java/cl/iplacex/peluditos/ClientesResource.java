package cl.iplacex.peluditos;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/api/clientes")
public class ClientesResource {

    // Listar los clientes registrados
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response listarClientes() {
        try {
            return Response.ok(BaseDatos.listarClientes()).build();

        } catch (Exception e) {
            return Response.serverError()
                    .entity(new Mensaje(
                            "ERROR",
                            "No se pudieron consultar los clientes"))
                    .build();
        }
    }

    // Registrar clientes y mascotas
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response registrarCliente(
            BaseDatos.RegistroClienteRequest datos) {

        try {
            return Response.status(Response.Status.CREATED)
                    .entity(BaseDatos.guardarClienteYMascota(datos))
                    .build();

        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new Mensaje("ERROR", e.getMessage()))
                    .build();

        } catch (Exception e) {
            return Response.serverError()
                    .entity(new Mensaje(
                            "ERROR",
                            "No se pudo registrar el cliente"))
                    .build();
        }
    }

    // Seguimiento comercial normal
    @PUT
    @Path("/{id}/seguimiento")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response actualizarSeguimiento(
            @PathParam("id") int clienteId,
            SeguimientoRequest datos) {

        if (datos == null || datos.compraRealizada() == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new Mensaje(
                            "ERROR",
                            "Debe indicar compraRealizada"))
                    .build();
        }

        try {
            return Response.ok(BaseDatos.actualizarSeguimiento(
                    clienteId,
                    datos.compraRealizada(),
                    datos.clienteEstadoCompra(),
                    datos.clienteObservaciones()
            )).build();

        } catch (IllegalArgumentException e) {
            return Response.status(
                    clienteId <= 0
                            ? Response.Status.BAD_REQUEST
                            : Response.Status.NOT_FOUND)
                    .entity(new Mensaje("ERROR", e.getMessage()))
                    .build();

        } catch (Exception e) {
            return Response.serverError()
                    .entity(new Mensaje(
                            "ERROR",
                            "No se pudo actualizar el seguimiento"))
                    .build();
        }
    }

    // Seguimiento específico de campañas
    @PUT
    @Path("/{id}/seguimiento-campana")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response actualizarSeguimientoCampana(
            @PathParam("id") int clienteId,
            SeguimientoCampanaRequest datos) {

        if (clienteId <= 0 ||
                datos == null ||
                datos.identificadorCampana() == null ||
                datos.identificadorCampana().isBlank() ||
                datos.compraRealizada() == null) {

            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new Mensaje(
                            "ERROR",
                            "Datos de campana incompletos"))
                    .build();
        }

        try {
            boolean guardado = BaseDatos.guardarSeguimientoCampana(
                    datos.identificadorCampana(),
                    clienteId,
                    datos.compraRealizada(),
                    datos.clienteEstadoCompra(),
                    datos.clienteObservaciones()
            );

            if (guardado) {
                return Response.ok(new Mensaje(
                        "OK",
                        "Seguimiento de campana finalizado"))
                        .build();
            }

            return Response.status(Response.Status.CONFLICT)
                    .entity(new Mensaje(
                            "ERROR",
                            "No se pudo finalizar la campana"))
                    .build();

        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new Mensaje("ERROR", e.getMessage()))
                    .build();

        } catch (IllegalStateException e) {
            return Response.status(Response.Status.CONFLICT)
                    .entity(new Mensaje("ERROR", e.getMessage()))
                    .build();

        } catch (Exception e) {
            return Response.serverError()
                    .entity(new Mensaje(
                            "ERROR",
                            "No se pudo guardar el seguimiento de campana"))
                    .build();
        }
    }


    // Consultar si una campaña tiene clientes pendientes
    @GET
    @Path("/campanas/{identificadorCampana}/pendientes")
    @Produces(MediaType.APPLICATION_JSON)
    public Response consultarClientesPendientesCampana(
            @PathParam("identificadorCampana") String identificadorCampana) {

        if (identificadorCampana == null ||
                identificadorCampana.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new Mensaje(
                            "ERROR",
                            "El identificador de campaña es obligatorio"))
                    .build();
        }

        try {
            boolean pendientes =
                    BaseDatos.hayClientesPendientesCampana(
                            identificadorCampana);

            java.util.Map<String, Object> resultado =
                    new java.util.LinkedHashMap<>();

            resultado.put("identificadorCampana", identificadorCampana);
            resultado.put("clientesPendienteCampana", pendientes);

            return Response.ok(resultado).build();

        } catch (Exception e) {
            return Response.serverError()
                    .entity(new Mensaje(
                            "ERROR",
                            "No se pudieron consultar los clientes pendientes"))
                    .build();
        }
    }

    // Datos del seguimiento comercial normal
    public record SeguimientoRequest(
            Boolean compraRealizada,
            String clienteEstadoCompra,
            String clienteObservaciones
    ) {}

    // Datos del seguimiento específico de campañas
    public record SeguimientoCampanaRequest(
            String identificadorCampana,
            Boolean compraRealizada,
            String clienteEstadoCompra,
            String clienteObservaciones
    ) {}

    // Respuestas del servicio REST
    public record Mensaje(
            String estado,
            String mensaje
    ) {}
}
