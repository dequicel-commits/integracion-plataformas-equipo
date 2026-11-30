
"use strict";

const API_CAMPANAS = "/api/campanas";

const $ = id => document.getElementById(id);

const meses = [
    "enero", "febrero", "marzo", "abril",
    "mayo", "junio", "julio", "agosto",
    "septiembre", "octubre", "noviembre", "diciembre"
];

let solicitudConsultada = null;
let promocionSeleccionada = null;
let ocupado = false;

async function solicitar(ruta, metodo = "GET", datos = null) {

    const opciones = {
        method: metodo,
        headers: {
            "Accept": "application/json"
        },
        cache: "no-store"
    };

    if (datos !== null) {
        opciones.headers["Content-Type"] = "application/json";
        opciones.body = JSON.stringify(datos);
    }

    const respuesta = await fetch(
        API_CAMPANAS + ruta, opciones
    );

    let resultado;

    try {
        resultado = await respuesta.json();
    } catch {
        throw new Error("El servidor no entregó una respuesta válida.");
    }

    if (!respuesta.ok) {
        throw new Error(
            resultado.mensaje || "No se pudo completar la operación."
        );
    }

    return resultado;
}

function mensaje(id, texto, error = false) {

    const elemento = $(id);

    elemento.textContent = texto;
    elemento.style.color = error ? "#a12622" : "#164940";
}

function normalizar(texto) {

    return texto.toLowerCase()
        .normalize("NFD")
        .replace(/[\u0300-\u036f]/g, "")
        .replace(/[^a-z0-9]+/g, "-")
        .replace(/^-+|-+$/g, "");
}

function nombrePromocion(texto) {

    if (!texto) return "Sin nombre";

    const nombres = {
        "cumpleanos": "Cumpleaños",
        "navidad": "Navidad",
        "halloween": "Halloween",
        "dia-del-perro": "Día del perro",
        "dia-del-gato": "Día del gato",
        "aniversario": "Aniversario",
        "lanzamiento": "Lanzamiento"
    };

    for (const [clave, nombre] of Object.entries(nombres)) {

        if (texto.startsWith(clave + "-")) {

            return nombre + " " + texto
                .substring(clave.length + 1)
                .replace(/-/g, " ");
        }
    }

    const limpio = texto.replace(/-/g, " ");

    return limpio.charAt(0).toUpperCase() + limpio.slice(1);
}

function invalidarConsulta() {

    solicitudConsultada = null;
    $("iniciar-promocion").disabled = true;
    mensaje("estado-campana", "");
}

function cambiarTipo() {

    const tipo = $("tipo-promocion").value;

    $("grupo-mes").hidden = tipo !== "cumpleanos";
    $("otra-promocion").hidden = tipo !== "otra";
    $("nombre-promocion").required = tipo === "otra";

    if (tipo === "dia-del-perro") {
        $("especie-promocion").value = "Perro";
    }

    if (tipo === "dia-del-gato") {
        $("especie-promocion").value = "Gato";
    }

    invalidarConsulta();
}

function obtenerSolicitud() {

    const formulario = $("form-campana");

    if (!formulario.reportValidity()) {
        return null;
    }

    const tipo = $("tipo-promocion").value;
    const anio = $("anio-promocion").value;
    const mes = $("mes-cumpleanos").value;

    let identificador;

    if (tipo === "cumpleanos") {

        identificador =
            "cumpleanos-" + meses[Number(mes) - 1] + "-" + anio;

    } else if (tipo === "otra") {

        const nombre = normalizar(
            $("nombre-promocion").value
        );

        if (!nombre) {
            mensaje(
                "estado-campana",
                "Ingresa un nombre válido para la promoción.",
                true
            );
            return null;
        }

        identificador = nombre + "-" + anio;

    } else {

        identificador = tipo + "-" + anio;
    }

    return {
        identificadorCampana: identificador,
        tipoCampana: tipo === "cumpleanos"
            ? "CUMPLEANOS"
            : "FECHA_ESPECIAL",
        mesCumpleanos: tipo === "cumpleanos" ? mes : null,
        especieMascota: $("especie-promocion").value,
        tamanoMascota: $("tamano-promocion").value
    };
}

async function consultarElegibles() {

    if (ocupado) return;

    const datos = obtenerSolicitud();

    if (!datos) return;

    ocupado = true;
    invalidarConsulta();

    $("consultar-elegibles").disabled = true;

    mensaje(
        "estado-campana",
        "Consultando clientes..."
    );

    try {

        const resultado = await solicitar(
            "/elegibles", "POST", datos
        );

        const actual = obtenerSolicitud();

        if (JSON.stringify(actual) !== JSON.stringify(datos)) {
            mensaje("estado-campana", "Los filtros cambiaron. Consulta nuevamente.");
            return;
        }

        const cantidad = Number(resultado.cantidadElegibles);

        mensaje(
            "estado-campana",
            cantidad === 1
                ? "Se encontró 1 cliente que cumple los requisitos."
                : "Se encontraron " + cantidad +
                " clientes que cumplen los requisitos."
        );

        solicitudConsultada = datos;

        $("iniciar-promocion").disabled = cantidad <= 0;

    } catch (error) {

        mensaje("estado-campana", error.message, true);

    } finally {

        ocupado = false;
        $("consultar-elegibles").disabled = false;
    }
}

async function iniciarPromocion(evento) {

    evento.preventDefault();

    if (ocupado || !solicitudConsultada) return;

    const datos = obtenerSolicitud();

    if (!datos) return;

    if (JSON.stringify(datos) !==
        JSON.stringify(solicitudConsultada)) {

        invalidarConsulta();

        mensaje(
            "estado-campana",
            "Consulta nuevamente los clientes antes de iniciar.",
            true
        );

        return;
    }

    if (!confirm("¿Deseas iniciar esta promoción para los clientes elegibles?")) {
        return;
    }

    ocupado = true;

    $("iniciar-promocion").disabled = true;
    $("consultar-elegibles").disabled = true;

    mensaje("estado-campana", "Iniciando promoción...");

    try {

        const resultado = await solicitar(
            "/iniciar", "POST", datos
        );

        mensaje(
            "estado-campana",
            "Promociones iniciadas: " + resultado.iniciadas +
            ". Clientes que ya tenían esta promoción: " +
            resultado.duplicadas + "."
        );

        solicitudConsultada = null;

        await cargarPromociones();

    } catch (error) {

        solicitudConsultada = null;

        mensaje(
            "estado-campana",
            error.message + " Revisa el listado antes de reintentar.",
            true
        );

    } finally {

        ocupado = false;
        $("consultar-elegibles").disabled = false;
    }
}

function estadoPromocion(item) {

    if (item.estado === "FINALIZADA") {
        return "Finalizada";
    }

    if (item.estado === "RESERVADA") {
        return "Pendiente de inicio";
    }

    if (!item.autorizado) {
        return "Contacto no autorizado";
    }

    switch (item.paso) {

        case "FormTask_21":
            return "Pendiente de revisión";

        case "FormTask_25":
            return "Preparar promoción";

        case "FormTask_27":
            return "Esperando respuesta";

        default:
            return item.estado === "INICIADA"
                ? "En proceso"
                : "Pendiente";
    }
}

function agregarCelda(fila, contenido) {

    const celda = document.createElement("td");

    celda.textContent = contenido || "—";

    fila.appendChild(celda);

    return celda;
}

async function cargarPromociones() {

    const cuerpo = $("lista-promociones");
    const boton = $("actualizar-promociones");

    boton.disabled = true;

    mensaje("estado-listado", "Consultando promociones...");

    try {

        const promociones = await solicitar("/seguimiento");

        if (!Array.isArray(promociones)) {
            throw new Error("El listado recibido no es válido.");
        }

        cuerpo.replaceChildren();

        for (const item of promociones) {

            const fila = document.createElement("tr");

            agregarCelda(fila, item.cliente);
            agregarCelda(fila, nombrePromocion(item.promocion));
            agregarCelda(fila, estadoPromocion(item));

            agregarCelda(
                fila,
                item.resultado ||
                (item.estado === "FINALIZADA"
                    ? "Sin resultado disponible"
                    : "Pendiente")
            );

            agregarCelda(fila, item.observaciones);

            const acciones = agregarCelda(fila, "");

            if (item.estado === "INICIADA" &&
                item.autorizado && item.tareaId) {

                acciones.textContent = "";

                const accion = document.createElement("button");

                accion.type = "button";
                accion.style.margin = "0";

                if (item.paso === "FormTask_21") {

                    accion.textContent = "Revisar cliente";

                    accion.addEventListener("click", () => {
                        avanzarPromocion(item, accion);
                    });

                } else if (item.paso === "FormTask_25") {

                    accion.textContent = "Continuar";

                    accion.addEventListener("click", () => {

                        if (confirm("¿Terminaste de preparar la promoción?")) {
                            avanzarPromocion(item, accion);
                        }
                    });

                } else if (item.paso === "FormTask_27") {

                    accion.textContent = "Registrar respuesta";

                    accion.addEventListener("click", () => {
                        abrirRespuesta(item);
                    });
                }

                if (accion.textContent) {
                    acciones.appendChild(accion);
                }
            }

            cuerpo.appendChild(fila);
        }

        mensaje(
            "estado-listado",
            promociones.length === 0
                ? "Todavía no hay promociones registradas."
                : "Promociones registradas: " + promociones.length
        );

    } catch (error) {

        cuerpo.replaceChildren();

        mensaje("estado-listado", error.message, true);

    } finally {

        boton.disabled = false;
    }
}

async function avanzarPromocion(item, boton) {

    boton.disabled = true;

    try {

        const resultado = await solicitar(
            "/seguimiento/" + item.id + "/avanzar",
            "POST",
            { tareaId: item.tareaId }
        );

        await cargarPromociones();

        mensaje(
            "estado-listado",
            resultado.mensaje
        );

    } catch (error) {

        mensaje("estado-listado", error.message, true);

    } finally {

        boton.disabled = false;
    }
}

function abrirRespuesta(item) {

    promocionSeleccionada = item;

    $("form-respuesta").reset();
    $("seccion-respuesta").hidden = false;

    $("cliente-promocion").textContent =
        item.cliente + " — " + nombrePromocion(item.promocion);

    mensaje("estado-respuesta", "");

    controlarCompra();

    $("seccion-respuesta").scrollIntoView({
        behavior: "smooth"
    });
}

function controlarCompra() {

    const enviada = $("promocion-enviada").value === "true";

    if (!enviada) {
        $("compra-promocion").value = "false";
    }

    $("compra-promocion").disabled = !enviada;
}

function cerrarRespuesta() {

    promocionSeleccionada = null;
    $("seccion-respuesta").hidden = true;
    $("form-respuesta").reset();
}

async function guardarRespuesta(evento) {

    evento.preventDefault();

    if (!promocionSeleccionada) return;

    const item = promocionSeleccionada;
    const boton = $("guardar-respuesta");

    const datos = {

        tareaId: item.tareaId,

        promocionEnviada:
            $("promocion-enviada").value === "true",

        compraRealizada:
            $("compra-promocion").value === "true",

        respuesta:
            $("respuesta-cliente").value.trim(),

        observaciones:
            $("observaciones-promocion").value.trim()
    };

    if (!datos.respuesta) {

        mensaje(
            "estado-respuesta",
            "Ingresa la respuesta del cliente.",
            true
        );

        return;
    }

    boton.disabled = true;
    $("cancelar-respuesta").disabled = true;

    try {

        const resultado = await solicitar(
            "/seguimiento/" + item.id + "/avanzar",
            "POST",
            datos
        );

        cerrarRespuesta();

        await cargarPromociones();

        mensaje(
            "estado-listado",
            resultado.mensaje
        );

    } catch (error) {

        mensaje("estado-respuesta", error.message, true);

    } finally {

        boton.disabled = false;
        $("cancelar-respuesta").disabled = false;
    }
}

document.addEventListener("DOMContentLoaded", () => {

    const hoy = new Date();

    $("anio-promocion").value = hoy.getFullYear();

    $("mes-cumpleanos").value =
        String(hoy.getMonth() + 1).padStart(2, "0");

    $("tipo-promocion").addEventListener("change", cambiarTipo);

    $("form-campana").addEventListener("input", invalidarConsulta);

    $("consultar-elegibles").addEventListener(
        "click", consultarElegibles
    );

    $("form-campana").addEventListener(
        "submit", iniciarPromocion
    );

    $("actualizar-promociones").addEventListener(
        "click", cargarPromociones
    );

    $("form-respuesta").addEventListener(
        "submit", guardarRespuesta
    );

    $("cancelar-respuesta").addEventListener(
        "click", cerrarRespuesta
    );

    $("promocion-enviada").addEventListener(
        "change", controlarCompra
    );

    cambiarTipo();

    cargarPromociones();
});
