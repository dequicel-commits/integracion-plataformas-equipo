package cl.iplacex.peluditos;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BaseDatos {

    private static final String DB_URL = "jdbc:sqlite:" +
            System.getenv().getOrDefault("PELU_DB_PATH", "peluditos.db");

    public static Connection conectar() throws SQLException {
        Connection conn = DriverManager.getConnection(DB_URL);

        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
        }

        return conn;
    }

    public static void inicializar() {
        try (Connection conn = conectar();
                Statement stmt = conn.createStatement()) {

            // 1. TABLA_CLIENTE
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS TABLA_CLIENTE (
                        CLIENTE_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                        CLIENTE_NOMBRE TEXT NOT NULL,
                        CLIENTE_TELEFONO TEXT NOT NULL,
                        CLIENTE_CORREO TEXT,
                        CLIENTE_CANAL_CONTACTO TEXT NOT NULL,
                        CLIENTE_FECHA_CONSULTA TEXT NOT NULL,
                        CLIENTE_CONSULTA_REALIZADA TEXT NOT NULL,
                        CLIENTE_ESTADO_COMPRA TEXT NOT NULL,
                        CLIENTE_AUTORIZA INTEGER NOT NULL,
                        CLIENTE_OBSERVACIONES TEXT,
                        FLOWABLE_CASO_ID TEXT
                    );
                    """);

            boolean existeColumna = false;

            try (ResultSet columnas = stmt.executeQuery("PRAGMA table_info(TABLA_CLIENTE)")) {

                while (columnas.next()) {
                    if ("FLOWABLE_CASO_ID".equals(
                            columnas.getString("name"))) {
                        existeColumna = true;
                        break;
                    }
                }
            }

            if (!existeColumna) {
                stmt.execute(
                        "ALTER TABLE TABLA_CLIENTE ADD COLUMN FLOWABLE_CASO_ID TEXT");
            }

            // 2. TABLA_TIPO_MASCOTA
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS TABLA_TIPO_MASCOTA (
                        MASCOTA_TIPO_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                        MASCOTA_ESPECIE TEXT NOT NULL,
                        MASCOTA_TAMANO TEXT NOT NULL
                    );
                    """);

            // 3. TABLA_MASCOTA
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS TABLA_MASCOTA (
                        MASCOTA_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                        CLIENTE_ID INTEGER NOT NULL,
                        MASCOTA_TIPO_ID INTEGER NOT NULL,
                        MASCOTA_NOMBRE TEXT NOT NULL,
                        MASCOTA_CUMPLEANO TEXT,
                        MASCOTA_OBSERVACIONES TEXT,
                        MASCOTA_TIENE_ALERGIA INTEGER NOT NULL DEFAULT 0,
                        MASCOTA_ALERGIAS TEXT,
                        FOREIGN KEY (CLIENTE_ID)
                            REFERENCES TABLA_CLIENTE(CLIENTE_ID),
                        FOREIGN KEY (MASCOTA_TIPO_ID)
                            REFERENCES TABLA_TIPO_MASCOTA(MASCOTA_TIPO_ID)
                    );
                    """);

            // Migracion de campos de alergias
            boolean existeTieneAlergia = false;
            boolean existeAlergias = false;

            try (ResultSet columnasMascota = stmt.executeQuery("PRAGMA table_info(TABLA_MASCOTA)")) {

                while (columnasMascota.next()) {

                    String nombreColumna = columnasMascota.getString("name");

                    if ("MASCOTA_TIENE_ALERGIA".equalsIgnoreCase(
                            nombreColumna)) {
                        existeTieneAlergia = true;
                    }

                    if ("MASCOTA_ALERGIAS".equalsIgnoreCase(
                            nombreColumna)) {
                        existeAlergias = true;
                    }
                }
            }

            if (!existeTieneAlergia) {
                stmt.execute(
                        "ALTER TABLE TABLA_MASCOTA " +
                                "ADD COLUMN MASCOTA_TIENE_ALERGIA INTEGER NOT NULL DEFAULT 0");
            }

            if (!existeAlergias) {
                stmt.execute(
                        "ALTER TABLE TABLA_MASCOTA " +
                                "ADD COLUMN MASCOTA_ALERGIAS TEXT");
            }

            // 4. TABLA_PRODUCTO
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS TABLA_PRODUCTO (
                        PRODUCTO_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                        PRODUCTO_NOMBRE TEXT NOT NULL,
                        PRODUCTO_TIPO TEXT NOT NULL,
                        MASCOTA_TIPO_ID INTEGER NOT NULL,
                        FOREIGN KEY (MASCOTA_TIPO_ID)
                            REFERENCES TABLA_TIPO_MASCOTA(MASCOTA_TIPO_ID)
                    );
                    """);

            // 5. Registro individual de campanas por cliente
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS TABLA_CAMPANA_CLIENTE (
                        CAMPANA_CLIENTE_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                        CAMPANA_IDENTIFICADOR TEXT NOT NULL,
                        CLIENTE_ID INTEGER NOT NULL,
                        BUSINESS_KEY TEXT NOT NULL UNIQUE,
                        FLOWABLE_INSTANCIA_ID TEXT,
                        ESTADO TEXT NOT NULL DEFAULT 'PENDIENTE',
                        FECHA_CREACION TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        UNIQUE (CAMPANA_IDENTIFICADOR, CLIENTE_ID),
                        FOREIGN KEY (CLIENTE_ID)
                            REFERENCES TABLA_CLIENTE(CLIENTE_ID)
                    );
                    """);

            // Migracion para seguimiento independiente de campanas
            boolean existeCompraCampana = false;
            boolean existeResultadoCampana = false;
            boolean existeObservacionesCampana = false;

            try (ResultSet columnasCampana = stmt.executeQuery(
                    "PRAGMA table_info(TABLA_CAMPANA_CLIENTE)")) {

                while (columnasCampana.next()) {

                    String nombre = columnasCampana.getString("name");

                    if ("COMPRA_REALIZADA".equalsIgnoreCase(nombre)) {
                        existeCompraCampana = true;
                    }

                    if ("RESULTADO_CAMPANA".equalsIgnoreCase(nombre)) {
                        existeResultadoCampana = true;
                    }

                    if ("OBSERVACIONES_CAMPANA".equalsIgnoreCase(nombre)) {
                        existeObservacionesCampana = true;
                    }
                }
            }

            if (!existeCompraCampana) {
                stmt.execute(
                        "ALTER TABLE TABLA_CAMPANA_CLIENTE " +
                                "ADD COLUMN COMPRA_REALIZADA INTEGER");
            }

            if (!existeResultadoCampana) {
                stmt.execute(
                        "ALTER TABLE TABLA_CAMPANA_CLIENTE " +
                                "ADD COLUMN RESULTADO_CAMPANA TEXT");
            }

            if (!existeObservacionesCampana) {
                stmt.execute(
                        "ALTER TABLE TABLA_CAMPANA_CLIENTE " +
                                "ADD COLUMN OBSERVACIONES_CAMPANA TEXT");
            }

            cargarDatosBaseSiVacio(conn);

            System.out.println(
                    "Base de datos SQLite inicializada correctamente ("
                            + DB_URL + ").");

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Error al inicializar la base de datos SQLite", e);
        }
    }

    private static void cargarDatosBaseSiVacio(
            Connection conn) throws SQLException {

        try (Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(
                        "SELECT COUNT(*) FROM TABLA_TIPO_MASCOTA")) {

            if (rs.next() && rs.getInt(1) == 0) {

                stmt.execute(
                        "INSERT INTO TABLA_TIPO_MASCOTA " +
                                "(MASCOTA_ESPECIE, MASCOTA_TAMANO) " +
                                "VALUES ('Perro', 'Pequeno');");

                stmt.execute(
                        "INSERT INTO TABLA_TIPO_MASCOTA " +
                                "(MASCOTA_ESPECIE, MASCOTA_TAMANO) " +
                                "VALUES ('Perro', 'Mediano');");

                stmt.execute(
                        "INSERT INTO TABLA_TIPO_MASCOTA " +
                                "(MASCOTA_ESPECIE, MASCOTA_TAMANO) " +
                                "VALUES ('Perro', 'Grande');");

                stmt.execute(
                        "INSERT INTO TABLA_TIPO_MASCOTA " +
                                "(MASCOTA_ESPECIE, MASCOTA_TAMANO) " +
                                "VALUES ('Gato', 'Mediano');");

                stmt.execute(
                        "INSERT INTO TABLA_PRODUCTO " +
                                "(PRODUCTO_NOMBRE, PRODUCTO_TIPO, MASCOTA_TIPO_ID) " +
                                "VALUES ('Torta Cumpleanos Canina Pollo y Zanahoria', 'Torta', 2);");

                stmt.execute(
                        "INSERT INTO TABLA_PRODUCTO " +
                                "(PRODUCTO_NOMBRE, PRODUCTO_TIPO, MASCOTA_TIPO_ID) " +
                                "VALUES ('Galletas Naturales de Higado', 'Galletas', 1);");

                stmt.execute(
                        "INSERT INTO TABLA_PRODUCTO " +
                                "(PRODUCTO_NOMBRE, PRODUCTO_TIPO, MASCOTA_TIPO_ID) " +
                                "VALUES ('Muffin Felino de Salmon', 'Snack', 4);");
            }
        }

        // Agregar combinaciones de especie y tamano faltantes
        String[] especies = { "Perro", "Gato", "Otro" };
        String[] tamanos = { "Pequeno", "Mediano", "Grande" };

        String sqlTipos = """
                INSERT INTO TABLA_TIPO_MASCOTA
                    (MASCOTA_ESPECIE, MASCOTA_TAMANO)
                SELECT ?, ?
                WHERE NOT EXISTS (
                    SELECT 1 FROM TABLA_TIPO_MASCOTA
                    WHERE MASCOTA_ESPECIE = ?
                      AND MASCOTA_TAMANO = ?
                )
                """;

        try (PreparedStatement ps = conn.prepareStatement(sqlTipos)) {

            for (String especie : especies) {
                for (String tamano : tamanos) {

                    ps.setString(1, especie);
                    ps.setString(2, tamano);
                    ps.setString(3, especie);
                    ps.setString(4, tamano);

                    ps.executeUpdate();
                }
            }
        }
    }

    // Buscar el ID real de la combinacion seleccionada
    private static int buscarTipoMascota(
            Connection conn,
            String especie,
            String tamano) throws SQLException {

        if (especie == null || especie.isBlank()
                || tamano == null || tamano.isBlank()) {

            throw new IllegalArgumentException(
                    "Debes indicar la especie y el tamaño de la mascota");
        }

        String especieNormalizada = java.text.Normalizer.normalize(
                especie.trim(), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");

        String tamanoNormalizado = java.text.Normalizer.normalize(
                tamano.trim(), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");

        String sql = """
                SELECT MASCOTA_TIPO_ID
                FROM TABLA_TIPO_MASCOTA
                WHERE LOWER(TRIM(MASCOTA_ESPECIE)) = LOWER(?)
                  AND LOWER(TRIM(MASCOTA_TAMANO)) = LOWER(?)
                ORDER BY MASCOTA_TIPO_ID
                LIMIT 1
                """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, especieNormalizada);
            ps.setString(2, tamanoNormalizado);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("MASCOTA_TIPO_ID");
                }
            }
        }

        throw new IllegalArgumentException(
                "No existe la combinación de especie y tamaño seleccionada: "
                        + especie + " / " + tamano);
    }

    // Registrar cliente y mascota
    public static Map<String, Object> guardarClienteYMascota(
            RegistroClienteRequest req) throws SQLException {

        if (req == null || req.clienteNombre() == null
                || req.clienteNombre().isBlank()) {

            throw new IllegalArgumentException(
                    "El nombre del cliente es obligatorio");
        }

        try (Connection conn = conectar()) {

            conn.setAutoCommit(false);

            try {

                int clienteId;

                String sqlCliente = """
                        INSERT INTO TABLA_CLIENTE (
                            CLIENTE_NOMBRE,
                            CLIENTE_TELEFONO,
                            CLIENTE_CORREO,
                            CLIENTE_CANAL_CONTACTO,
                            CLIENTE_FECHA_CONSULTA,
                            CLIENTE_CONSULTA_REALIZADA,
                            CLIENTE_ESTADO_COMPRA,
                            CLIENTE_AUTORIZA,
                            CLIENTE_OBSERVACIONES,
                            FLOWABLE_CASO_ID
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """;

                try (PreparedStatement ps = conn.prepareStatement(
                        sqlCliente, Statement.RETURN_GENERATED_KEYS)) {

                    ps.setString(1, valorPorDefecto(
                            req.clienteNombre(), "Cliente Peluditos"));

                    ps.setString(2, valorPorDefecto(
                            req.clienteTelefono(), "+56912345678"));

                    ps.setString(3, req.clienteCorreo());

                    ps.setString(4, valorPorDefecto(
                            req.clienteCanalContacto(), "WhatsApp"));

                    ps.setString(5, valorPorDefecto(
                            req.clienteFechaConsulta(), "2026-11-06"));

                    ps.setString(6, valorPorDefecto(
                            req.clienteConsultaRealizada(),
                            "Consulta por torta de cumpleanos para mascota"));

                    ps.setString(7, valorPorDefecto(
                            req.clienteEstadoCompra(), "En seguimiento"));

                    ps.setInt(8,
                            Boolean.TRUE.equals(req.clienteAutoriza())
                                    ? 1
                                    : 0);

                    ps.setString(9, req.clienteObservaciones());

                    ps.setString(10, req.flowableCasoId());

                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        clienteId = keys.getInt(1);
                    }
                }

                Integer mascotaId = null;

                if (req.mascotaNombre() != null
                        && !req.mascotaNombre().isBlank()) {

                    String sqlMascota = """
                            INSERT INTO TABLA_MASCOTA (
                                CLIENTE_ID,
                                MASCOTA_TIPO_ID,
                                MASCOTA_NOMBRE,
                                MASCOTA_CUMPLEANO,
                                MASCOTA_OBSERVACIONES,
                                MASCOTA_TIENE_ALERGIA,
                                MASCOTA_ALERGIAS
                            ) VALUES (?, ?, ?, ?, ?, ?, ?)
                            """;

                    boolean tieneEspecie = req.especieMascota() != null
                            && !req.especieMascota().isBlank();

                    boolean tieneTamano = req.tamanoMascota() != null
                            && !req.tamanoMascota().isBlank();

                    if (tieneEspecie != tieneTamano) {
                        throw new IllegalArgumentException(
                                "Debes indicar tanto la especie como el tamaño de la mascota");
                    }

                    int tipoId = tieneEspecie
                            ? buscarTipoMascota(
                                    conn,
                                    req.especieMascota(),
                                    req.tamanoMascota())
                            : (req.mascotaTipoId() != null
                                    && req.mascotaTipoId() > 0
                                            ? req.mascotaTipoId()
                                            : 1);

                    try (PreparedStatement psMascota = conn.prepareStatement(
                            sqlMascota,
                            Statement.RETURN_GENERATED_KEYS)) {

                        psMascota.setInt(1, clienteId);
                        psMascota.setInt(2, tipoId);
                        psMascota.setString(3, req.mascotaNombre());
                        psMascota.setString(4, req.mascotaCumpleano());
                        psMascota.setString(5, req.mascotaObservaciones());

                        boolean tieneAlergia = Boolean.TRUE.equals(
                                req.mascotaTieneAlergia());

                        if (tieneAlergia
                                && (req.mascotaAlergias() == null
                                        || req.mascotaAlergias().isBlank())) {

                            throw new IllegalArgumentException(
                                    "Debes indicar las alergias alimentarias de la mascota");
                        }

                        psMascota.setInt(6, tieneAlergia ? 1 : 0);

                        psMascota.setString(7,
                                tieneAlergia
                                        ? req.mascotaAlergias().trim()
                                        : null);

                        psMascota.executeUpdate();

                        try (ResultSet keys = psMascota.getGeneratedKeys()) {

                            if (keys.next()) {
                                mascotaId = keys.getInt(1);
                            }
                        }
                    }
                }

                conn.commit();

                Map<String, Object> resultado = new LinkedHashMap<>();

                resultado.put("estado", "OK");

                resultado.put(
                        "mensaje",
                        "Potencial cliente guardado correctamente en la base de datos");

                resultado.put("clienteId", clienteId);
                resultado.put("mascotaId", mascotaId);

                return resultado;

            } catch (SQLException | RuntimeException ex) {

                conn.rollback();
                throw ex;
            }
        }
    }

    // Actualizar exclusivamente el seguimiento comercial
    public static Map<String, Object> actualizarSeguimiento(
            int clienteId,
            boolean compraRealizada,
            String clienteEstadoCompra,
            String clienteObservaciones) throws SQLException {

        if (clienteId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del cliente debe ser positivo");
        }

        String estadoCompra = clienteEstadoCompra;

        if (estadoCompra == null || estadoCompra.isBlank()) {

            estadoCompra = compraRealizada
                    ? "Compra realizada"
                    : "Sin compra";
        }

        String sql = """
                UPDATE TABLA_CLIENTE
                SET CLIENTE_ESTADO_COMPRA = ?,
                    CLIENTE_OBSERVACIONES = ?
                WHERE CLIENTE_ID = ?
                """;

        try (Connection conn = conectar();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, estadoCompra);
            ps.setString(2, clienteObservaciones);
            ps.setInt(3, clienteId);

            int filasActualizadas = ps.executeUpdate();

            if (filasActualizadas == 0) {

                throw new IllegalArgumentException(
                        "No existe el cliente con ID " + clienteId);
            }
        }

        Map<String, Object> resultado = new LinkedHashMap<>();

        resultado.put("estado", "OK");

        resultado.put(
                "mensaje",
                "Resultado del seguimiento comercial actualizado en la base de datos");

        resultado.put("clienteId", clienteId);
        resultado.put("clienteEstadoCompra", estadoCompra);
        resultado.put("compraRealizada", compraRealizada);

        return resultado;
    }

    // Listar clientes registrados y sus mascotas
    public static List<Map<String, Object>> listarClientes()
            throws SQLException {

        List<Map<String, Object>> lista = new ArrayList<>();

        String sql = """
                SELECT c.CLIENTE_ID,
                       c.CLIENTE_NOMBRE,
                       c.CLIENTE_TELEFONO,
                       c.CLIENTE_CORREO,
                       c.CLIENTE_CANAL_CONTACTO,
                       c.CLIENTE_FECHA_CONSULTA,
                       c.CLIENTE_CONSULTA_REALIZADA,
                       c.CLIENTE_ESTADO_COMPRA,
                       c.CLIENTE_AUTORIZA,
                       c.CLIENTE_OBSERVACIONES,
                       c.FLOWABLE_CASO_ID,
                       m.MASCOTA_ID,
                       m.MASCOTA_NOMBRE,
                       m.MASCOTA_CUMPLEANO,
                       m.MASCOTA_OBSERVACIONES,
                       m.MASCOTA_TIENE_ALERGIA,
                       m.MASCOTA_ALERGIAS,
                       t.MASCOTA_ESPECIE,
                       t.MASCOTA_TAMANO
                FROM TABLA_CLIENTE c
                LEFT JOIN TABLA_MASCOTA m
                    ON c.CLIENTE_ID = m.CLIENTE_ID
                LEFT JOIN TABLA_TIPO_MASCOTA t
                    ON m.MASCOTA_TIPO_ID = t.MASCOTA_TIPO_ID
                ORDER BY c.CLIENTE_ID DESC
                """;

        try (Connection conn = conectar();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {

                Map<String, Object> fila = new LinkedHashMap<>();

                fila.put("CLIENTE_ID",
                        rs.getInt("CLIENTE_ID"));

                fila.put("CLIENTE_NOMBRE",
                        rs.getString("CLIENTE_NOMBRE"));

                fila.put("CLIENTE_TELEFONO",
                        rs.getString("CLIENTE_TELEFONO"));

                fila.put("CLIENTE_CORREO",
                        rs.getString("CLIENTE_CORREO"));

                fila.put("CLIENTE_CANAL_CONTACTO",
                        rs.getString("CLIENTE_CANAL_CONTACTO"));

                fila.put("CLIENTE_FECHA_CONSULTA",
                        rs.getString("CLIENTE_FECHA_CONSULTA"));

                fila.put("CLIENTE_CONSULTA_REALIZADA",
                        rs.getString("CLIENTE_CONSULTA_REALIZADA"));

                fila.put("CLIENTE_ESTADO_COMPRA",
                        rs.getString("CLIENTE_ESTADO_COMPRA"));

                fila.put("CLIENTE_AUTORIZA",
                        rs.getInt("CLIENTE_AUTORIZA") == 1);

                fila.put("CLIENTE_OBSERVACIONES",
                        rs.getString("CLIENTE_OBSERVACIONES"));

                fila.put("FLOWABLE_CASO_ID",
                        rs.getString("FLOWABLE_CASO_ID"));

                fila.put("MASCOTA_ID",
                        rs.getObject("MASCOTA_ID"));

                fila.put("MASCOTA_NOMBRE",
                        rs.getString("MASCOTA_NOMBRE"));

                fila.put("MASCOTA_CUMPLEANO",
                        rs.getString("MASCOTA_CUMPLEANO"));

                fila.put("MASCOTA_TIENE_ALERGIA",
                        rs.getObject("MASCOTA_ID") != null
                                ? rs.getInt("MASCOTA_TIENE_ALERGIA") == 1
                                : null);

                fila.put("MASCOTA_ALERGIAS",
                        rs.getString("MASCOTA_ALERGIAS"));

                fila.put("MASCOTA_ESPECIE",
                        rs.getString("MASCOTA_ESPECIE"));

                fila.put("MASCOTA_TAMANO",
                        rs.getString("MASCOTA_TAMANO"));

                lista.add(fila);
            }
        }

        return lista;
    }

    // Listar productos
    public static List<Map<String, Object>> listarProductos()
            throws SQLException {

        List<Map<String, Object>> lista = new ArrayList<>();

        String sql = """
                SELECT p.PRODUCTO_ID,
                       p.PRODUCTO_NOMBRE,
                       p.PRODUCTO_TIPO,
                       t.MASCOTA_TIPO_ID,
                       t.MASCOTA_ESPECIE,
                       t.MASCOTA_TAMANO
                FROM TABLA_PRODUCTO p
                JOIN TABLA_TIPO_MASCOTA t
                    ON p.MASCOTA_TIPO_ID = t.MASCOTA_TIPO_ID
                ORDER BY p.PRODUCTO_ID ASC
                """;

        try (Connection conn = conectar();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {

                Map<String, Object> fila = new LinkedHashMap<>();

                fila.put("PRODUCTO_ID",
                        rs.getInt("PRODUCTO_ID"));

                fila.put("PRODUCTO_NOMBRE",
                        rs.getString("PRODUCTO_NOMBRE"));

                fila.put("PRODUCTO_TIPO",
                        rs.getString("PRODUCTO_TIPO"));

                fila.put("MASCOTA_TIPO_ID",
                        rs.getInt("MASCOTA_TIPO_ID"));

                fila.put("MASCOTA_ESPECIE",
                        rs.getString("MASCOTA_ESPECIE"));

                fila.put("MASCOTA_TAMANO",
                        rs.getString("MASCOTA_TAMANO"));

                lista.add(fila);
            }
        }

        return lista;
    }

    private static String valorPorDefecto(
            String valor, String porDefecto) {

        return (valor != null && !valor.isBlank())
                ? valor
                : porDefecto;
    }

    public record RegistroClienteRequest(
            String clienteNombre,
            String clienteTelefono,
            String clienteCorreo,
            String clienteCanalContacto,
            String clienteFechaConsulta,
            String clienteConsultaRealizada,
            String clienteEstadoCompra,
            Boolean clienteAutoriza,
            String clienteObservaciones,
            String mascotaNombre,
            Integer mascotaTipoId,
            String mascotaCumpleano,
            String mascotaObservaciones,
            Boolean mascotaTieneAlergia,
            String mascotaAlergias,
            String flowableCasoId,
            String especieMascota,
            String tamanoMascota) {

        // Compatibilidad con las solicitudes anteriores
        public RegistroClienteRequest(
                String clienteNombre,
                String clienteTelefono,
                String clienteCorreo,
                String clienteCanalContacto,
                String clienteFechaConsulta,
                String clienteConsultaRealizada,
                String clienteEstadoCompra,
                Boolean clienteAutoriza,
                String clienteObservaciones,
                String mascotaNombre,
                Integer mascotaTipoId,
                String mascotaCumpleano,
                String mascotaObservaciones,
                Boolean mascotaTieneAlergia,
                String mascotaAlergias,
                String flowableCasoId) {

            this(
                    clienteNombre,
                    clienteTelefono,
                    clienteCorreo,
                    clienteCanalContacto,
                    clienteFechaConsulta,
                    clienteConsultaRealizada,
                    clienteEstadoCompra,
                    clienteAutoriza,
                    clienteObservaciones,
                    mascotaNombre,
                    mascotaTipoId,
                    mascotaCumpleano,
                    mascotaObservaciones,
                    mascotaTieneAlergia,
                    mascotaAlergias,
                    flowableCasoId,
                    null,
                    null);
        }
    }

    // Reservar una campana individual para evitar duplicados
    public static boolean reservarCampanaCliente(
            String identificadorCampana,
            int clienteId,
            String businessKey) throws SQLException {

        if (identificadorCampana == null
                || identificadorCampana.isBlank()
                || clienteId <= 0
                || businessKey == null
                || businessKey.isBlank()) {

            throw new IllegalArgumentException(
                    "Datos de campana no validos");
        }

        String sql = """
                INSERT OR IGNORE INTO TABLA_CAMPANA_CLIENTE
                    (CAMPANA_IDENTIFICADOR,
                     CLIENTE_ID,
                     BUSINESS_KEY,
                     ESTADO)
                VALUES (?, ?, ?, 'RESERVADA')
                """;

        try (Connection conn = conectar();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, identificadorCampana.trim());
            ps.setInt(2, clienteId);
            ps.setString(3, businessKey.trim());

            return ps.executeUpdate() == 1;
        }
    }

    // Confirmar la instancia creada en Flowable
    public static boolean confirmarInicioCampana(
            String businessKey,
            String instanciaFlowableId) throws SQLException {

        if (businessKey == null || businessKey.isBlank()
                || instanciaFlowableId == null
                || instanciaFlowableId.isBlank()) {

            throw new IllegalArgumentException(
                    "Identificadores de campana no validos");
        }

        String sql = """
                UPDATE TABLA_CAMPANA_CLIENTE
                SET FLOWABLE_INSTANCIA_ID = ?,
                    ESTADO = 'INICIADA'
                WHERE BUSINESS_KEY = ?
                  AND ESTADO = 'RESERVADA'
                  AND FLOWABLE_INSTANCIA_ID IS NULL
                """;

        try (Connection conn = conectar();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, instanciaFlowableId.trim());
            ps.setString(2, businessKey.trim());

            return ps.executeUpdate() == 1;
        }
    }

    // Finalizar el estado de una campana
    public static boolean finalizarSeguimientoCampana(
            String identificadorCampana,
            int clienteId) throws SQLException {

        if (identificadorCampana == null
                || identificadorCampana.isBlank()
                || clienteId <= 0) {

            throw new IllegalArgumentException(
                    "Datos de campaña no válidos");
        }

        String sql = """
                UPDATE TABLA_CAMPANA_CLIENTE
                SET ESTADO = 'FINALIZADA'
                WHERE CAMPANA_IDENTIFICADOR = ?
                  AND CLIENTE_ID = ?
                  AND ESTADO = 'INICIADA'
                """;

        try (Connection conn = conectar();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, identificadorCampana.trim());
            ps.setInt(2, clienteId);

            return ps.executeUpdate() == 1;
        }
    }

    // Guardar el resultado de la campana sin modificar
    // el seguimiento comercial del cliente
    public static boolean guardarSeguimientoCampana(
            String identificadorCampana,
            int clienteId,
            boolean compraRealizada,
            String clienteEstadoCompra,
            String clienteObservaciones) throws SQLException {

        if (identificadorCampana == null
                || identificadorCampana.isBlank()
                || clienteId <= 0) {

            throw new IllegalArgumentException(
                    "Datos de campaña no válidos");
        }

        String resultado = compraRealizada
                ? "Compra realizada"
                : "Sin compra";

        String sql = """
                UPDATE TABLA_CAMPANA_CLIENTE
                SET ESTADO = 'FINALIZADA',
                    COMPRA_REALIZADA = ?,
                    RESULTADO_CAMPANA = ?,
                    OBSERVACIONES_CAMPANA = ?
                WHERE CAMPANA_IDENTIFICADOR = ?
                  AND CLIENTE_ID = ?
                  AND ESTADO = 'INICIADA'
                  AND FLOWABLE_INSTANCIA_ID IS NOT NULL
                """;

        try (Connection conn = conectar();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, compraRealizada ? 1 : 0);
            ps.setString(2, resultado);
            ps.setString(3, clienteObservaciones);
            ps.setString(4, identificadorCampana.trim());
            ps.setInt(5, clienteId);

            if (ps.executeUpdate() != 1) {

                throw new IllegalStateException(
                        "No existe una campaña iniciada para este cliente");
            }

            return true;
        }
    }

    // Consultar si existen clientes pendientes de campana
    public static boolean hayClientesPendientesCampana(
            String identificadorCampana) throws SQLException {

        if (identificadorCampana == null
                || identificadorCampana.isBlank()) {

            throw new IllegalArgumentException(
                    "El identificador de campana es obligatorio");
        }

        String sql = """
                SELECT COUNT(*) AS pendientes
                FROM TABLA_CAMPANA_CLIENTE
                WHERE CAMPANA_IDENTIFICADOR = ?
                  AND ESTADO IN (
                      'RESERVADA',
                      'INICIADA',
                      'PENDIENTE'
                  )
                """;

        try (Connection conn = conectar();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, identificadorCampana.trim());

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next()
                        && rs.getInt("pendientes") > 0;
            }
        }
    }

    // Consultar una reserva de campana existente
    public static Map<String, Object> consultarReservaCampana(
            String businessKey) throws SQLException {

        if (businessKey == null || businessKey.isBlank()) {

            throw new IllegalArgumentException(
                    "Business Key no valido");
        }

        String sql = """
                SELECT CAMPANA_CLIENTE_ID,
                       CAMPANA_IDENTIFICADOR,
                       CLIENTE_ID,
                       BUSINESS_KEY,
                       FLOWABLE_INSTANCIA_ID,
                       ESTADO,
                       FECHA_CREACION
                FROM TABLA_CAMPANA_CLIENTE
                WHERE BUSINESS_KEY = ?
                """;

        try (Connection conn = conectar();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, businessKey.trim());

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    return Map.of();
                }

                Map<String, Object> reserva = new LinkedHashMap<>();

                reserva.put("CAMPANA_CLIENTE_ID",
                        rs.getInt("CAMPANA_CLIENTE_ID"));

                reserva.put("CAMPANA_IDENTIFICADOR",
                        rs.getString("CAMPANA_IDENTIFICADOR"));

                reserva.put("CLIENTE_ID",
                        rs.getInt("CLIENTE_ID"));

                reserva.put("BUSINESS_KEY",
                        rs.getString("BUSINESS_KEY"));

                reserva.put("FLOWABLE_INSTANCIA_ID",
                        rs.getString("FLOWABLE_INSTANCIA_ID"));

                reserva.put("ESTADO",
                        rs.getString("ESTADO"));

                reserva.put("FECHA_CREACION",
                        rs.getString("FECHA_CREACION"));

                return reserva;
            }
        }
    }
}