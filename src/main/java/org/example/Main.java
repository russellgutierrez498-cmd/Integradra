package org.example;

import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;

import java.io.File;
import java.sql.*;
import java.sql.Date;
import java.util.*;

public class Main {

    // Función auxiliar para leer columnas de MySQL de forma segura
    private static String getColumnaSegura(ResultSet rs, String columna, String valorDefecto) {
        try {
            String val = rs.getString(columna);
            return (val != null && !val.trim().isEmpty()) ? val : valorDefecto;
        } catch (SQLException e) {
            return valorDefecto;
        }
    }

    public static void main(String[] args) {

        // --- CREAR LA CARPETA "uploads" SI NO EXISTE ---
        File uploadsDir = new File("uploads");
        if (!uploadsDir.exists()) {
            uploadsDir.mkdirs();
        }

        // 1. Iniciar Javalin en el Puerto 7000 con CORS y carpeta de archivos estáticos
        var app = Javalin.create(config -> {
            config.bundledPlugins.enableCors(cors -> {
                cors.addRule(it -> it.anyHost());
            });

            // Permite que el navegador acceda a las imágenes en la carpeta "uploads"
            config.staticFiles.add("uploads", Location.EXTERNAL);

        }).start(7000);

        // 2. Configurar CORS (Permite peticiones desde Live Server / puerto 5500)
        app.before(ctx -> {
            ctx.header("Access-Control-Allow-Origin", "*");
            ctx.header("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
            ctx.header("Access-Control-Allow-Headers", "*");
        });

        // 3. Responder OK a peticiones Preflight OPTIONS
        app.options("/*", ctx -> ctx.status(200));

        // -------------------------------------------------------------
        // 1. ENDPOINT: Promociones Modal (index.html)
        // -------------------------------------------------------------
        app.post("/api/citas/promocion", ctx -> {
            SolicitudCita solicitud = ctx.bodyAsClass(SolicitudCita.class);
            String nombreCompleto = solicitud.getNombre().trim();
            String nombre = nombreCompleto;
            String apellidos = "";

            if (nombreCompleto.contains(" ")) {
                int primerEspacio = nombreCompleto.indexOf(" ");
                nombre = nombreCompleto.substring(0, primerEspacio);
                apellidos = nombreCompleto.substring(primerEspacio + 1);
            }

            try (Connection conn = Database.getConnection()) {
                String sqlPaciente = "INSERT INTO pacientes (nombre, apellidos, celular, origen) VALUES (?, ?, ?, 'Promoción Web')";
                PreparedStatement stmtP = conn.prepareStatement(sqlPaciente, Statement.RETURN_GENERATED_KEYS);
                stmtP.setString(1, nombre);
                stmtP.setString(2, apellidos);
                stmtP.setString(3, solicitud.getTelefono());
                stmtP.executeUpdate();

                ResultSet rsP = stmtP.getGeneratedKeys();
                int idPaciente = rsP.next() ? rsP.getInt(1) : 0;

                Integer idDoctor = solicitud.getDoctor().contains("Dr. Guzmán") ? 1 : null;

                String sqlCita = "INSERT INTO citas (id_paciente, id_doctor, fecha, hora, motivo, estado) VALUES (?, ?, ?, ?, ?, 'Pendiente')";
                PreparedStatement stmtC = conn.prepareStatement(sqlCita);
                stmtC.setInt(1, idPaciente);
                if (idDoctor != null) stmtC.setInt(2, idDoctor);
                else stmtC.setNull(2, java.sql.Types.INTEGER);

                stmtC.setDate(3, Date.valueOf(solicitud.getFecha()));
                stmtC.setTime(4, Time.valueOf(solicitud.getHora() + ":00"));
                stmtC.setString(5, "Promoción: " + solicitud.getPromocion());
                stmtC.executeUpdate();

                ctx.status(201).json(Map.of("status", "success", "mensaje", "Cita registrada en BD"));
            } catch (SQLException e) {
                e.printStackTrace();
                ctx.status(500).json(Map.of("status", "error", "mensaje", "Error en servidor"));
            }
        });

        // -------------------------------------------------------------
        // 2. ENDPOINT: Horas Ocupadas (agendar.html)
        // -------------------------------------------------------------
        app.get("/api/citas/ocupadas", ctx -> {
            String fecha = ctx.queryParam("fecha");
            List<String> horasOcupadas = new ArrayList<>();

            if (fecha != null && !fecha.isEmpty()) {
                try (Connection conn = Database.getConnection()) {
                    String sql = "SELECT DATE_FORMAT(hora, '%H:%i') as hora FROM citas WHERE fecha = ? AND estado != 'Cancelada'";
                    PreparedStatement stmt = conn.prepareStatement(sql);
                    stmt.setDate(1, Date.valueOf(fecha));
                    ResultSet rs = stmt.executeQuery();
                    while (rs.next()) horasOcupadas.add(rs.getString("hora"));
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            ctx.json(horasOcupadas);
        });

        // -------------------------------------------------------------
        // 3. ENDPOINT: Agendar Cita Completa (agendar.html)
        // -------------------------------------------------------------
        app.post("/api/agendar-completo", ctx -> {
            SolicitudAgendarCompleto datos = ctx.bodyAsClass(SolicitudAgendarCompleto.class);

            try (Connection conn = Database.getConnection()) {
                String sqlPaciente = "INSERT INTO pacientes (nombre, apellidos, celular, correo, origen) VALUES (?, ?, ?, ?, ?)";
                PreparedStatement stmtP = conn.prepareStatement(sqlPaciente, Statement.RETURN_GENERATED_KEYS);
                stmtP.setString(1, datos.getNombre());
                stmtP.setString(2, datos.getApellidos());
                stmtP.setString(3, datos.getCelular());
                stmtP.setString(4, datos.getCorreo());
                stmtP.setString(5, datos.getOrigen() != null ? datos.getOrigen() : "Recomendación");
                stmtP.executeUpdate();

                ResultSet rsP = stmtP.getGeneratedKeys();
                int idPaciente = rsP.next() ? rsP.getInt(1) : 0;

                String sqlCita = "INSERT INTO citas (id_paciente, id_doctor, fecha, hora, motivo, estado) VALUES (?, ?, ?, ?, ?, 'Pendiente')";
                PreparedStatement stmtC = conn.prepareStatement(sqlCita);
                stmtC.setInt(1, idPaciente);
                if (datos.getId_doctor() != null) stmtC.setInt(2, datos.getId_doctor());
                else stmtC.setNull(2, java.sql.Types.INTEGER);

                stmtC.setDate(3, Date.valueOf(datos.getFecha()));
                stmtC.setTime(4, Time.valueOf(datos.getHora() + ":00"));
                stmtC.setString(5, datos.getMotivo());
                stmtC.executeUpdate();

                ctx.status(201).json(Map.of("status", "success", "mensaje", "Cita agendada exitosamente"));
            } catch (SQLException e) {
                e.printStackTrace();
                ctx.status(500).json(Map.of("status", "error", "mensaje", "Error al procesar la cita"));
            }
        });

        // -------------------------------------------------------------
        // ENDPOINT: Eliminar Cita por ID
        // -------------------------------------------------------------
        app.delete("/api/citas/{id}", ctx -> {
            int idCita = Integer.parseInt(ctx.pathParam("id"));

            try (Connection conn = Database.getConnection()) {
                String sql = "DELETE FROM citas WHERE id_cita = ?";
                PreparedStatement stmt = conn.prepareStatement(sql);
                stmt.setInt(1, idCita);
                int filasAfectadas = stmt.executeUpdate();

                if (filasAfectadas > 0) {
                    ctx.json(Map.of("status", "success", "mensaje", "Cita eliminada correctamente"));
                } else {
                    ctx.status(404).json(Map.of("status", "error", "mensaje", "Cita no encontrada"));
                }
            } catch (SQLException e) {
                e.printStackTrace();
                ctx.status(500).json(Map.of("status", "error", "mensaje", "Error en base de datos"));
            }
        });

        // -------------------------------------------------------------
        // 4. ENDPOINT: Login (login.html)
        // -------------------------------------------------------------
        app.post("/api/login", AuthController::login);

        // -------------------------------------------------------------
        // 5. ENDPOINT: Dashboard Métricas (dashboard.html)
        // -------------------------------------------------------------
        app.get("/api/dashboard", ctx -> {
            Map<String, Object> respuesta = new HashMap<>();

            try (Connection conn = Database.getConnection()) {
                Statement stmt1 = conn.createStatement();
                ResultSet rs1 = stmt1.executeQuery("SELECT COUNT(*) FROM pacientes");
                respuesta.put("totalPacientes", rs1.next() ? rs1.getInt(1) : 0);

                ResultSet rs2 = stmt1.executeQuery("SELECT COUNT(*) FROM citas WHERE estado = 'Pendiente'");
                respuesta.put("citasPendientes", rs2.next() ? rs2.getInt(1) : 0);

                ResultSet rs3 = stmt1.executeQuery("SELECT COUNT(*) FROM inventario WHERE stock_actual <= stock_minimo");
                respuesta.put("insumosCriticos", rs3.next() ? rs3.getInt(1) : 0);

                Map<String, Integer> diasMap = new HashMap<>();
                ResultSet rsDias = stmt1.executeQuery("SELECT DAYOFWEEK(fecha) as dia, COUNT(*) as cant FROM citas WHERE estado != 'Cancelada' GROUP BY DAYOFWEEK(fecha)");
                while (rsDias.next()) {
                    diasMap.put(String.valueOf(rsDias.getInt("dia")), rsDias.getInt("cant"));
                }
                respuesta.put("dias", diasMap);

                Map<String, Integer> serviciosMap = new LinkedHashMap<>();
                ResultSet rsServ = stmt1.executeQuery("SELECT motivo, COUNT(*) as cant FROM citas GROUP BY motivo");
                while (rsServ.next()) {
                    serviciosMap.put(rsServ.getString("motivo"), rsServ.getInt("cant"));
                }
                respuesta.put("servicios", serviciosMap);

                List<String> invLabels = new ArrayList<>();
                List<Integer> invData = new ArrayList<>();
                ResultSet rsInv = stmt1.executeQuery("SELECT nombre_articulo, stock_actual FROM inventario ORDER BY stock_actual ASC LIMIT 5");
                while (rsInv.next()) {
                    invLabels.add(rsInv.getString("nombre_articulo"));
                    invData.add(rsInv.getInt("stock_actual"));
                }
                respuesta.put("invLabels", invLabels);
                respuesta.put("invData", invData);

                ctx.json(respuesta);
            } catch (SQLException e) {
                e.printStackTrace();
                ctx.status(500).json(Map.of("error", "Error consultando dashboard"));
            }
        });

        // -------------------------------------------------------------
        // 6. ENDPOINT: Origen Pacientes (dashboard.html)
        // -------------------------------------------------------------
        app.get("/api/dashboard/origen", ctx -> {
            List<Map<String, Object>> listaOrigen = new ArrayList<>();

            try (Connection conn = Database.getConnection()) {
                String sql = "SELECT COALESCE(origen, 'Sin especificar') as origen, COUNT(*) as cantidad FROM pacientes GROUP BY origen";
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql);

                while (rs.next()) {
                    Map<String, Object> fila = new HashMap<>();
                    fila.put("origen", rs.getString("origen"));
                    fila.put("cantidad", rs.getInt("cantidad"));
                    listaOrigen.add(fila);
                }
                ctx.json(listaOrigen);

            } catch (SQLException e) {
                e.printStackTrace();
                ctx.status(500).json(Map.of("error", "Error al consultar origen"));
            }
        });
        // -------------------------------------------------------------
        // 9. ENDPOINT: Lista General de Pacientes
        // -------------------------------------------------------------
        io.javalin.http.Handler obtenerPacientesHandler = ctx -> {
            List<Map<String, Object>> listaPacientes = new ArrayList<>();
            try (Connection conn = Database.getConnection()) {
                String sql = "SELECT * FROM pacientes ORDER BY id_paciente DESC";
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql);

                while (rs.next()) {
                    Map<String, Object> p = new HashMap<>();
                    p.put("id_paciente", rs.getInt("id_paciente"));
                    p.put("nombre", getColumnaSegura(rs, "nombre", "Sin Nombre"));
                    p.put("apellidos", getColumnaSegura(rs, "apellidos", ""));
                    p.put("celular", getColumnaSegura(rs, "celular", "Sin teléfono"));
                    p.put("correo", getColumnaSegura(rs, "correo", "Sin correo"));
                    listaPacientes.add(p);
                }
                ctx.json(listaPacientes);
            } catch (SQLException e) {
                e.printStackTrace();
                ctx.status(500).json(Map.of("error", "Error consultando los pacientes"));
            }
        };

        app.get("/api/pacientes", obtenerPacientesHandler);
        app.get("/api/pacientes/", obtenerPacientesHandler);

        // -------------------------------------------------------------
        // 10. ENDPOINT: Detalle de Paciente Individual por ID
        // -------------------------------------------------------------
        app.get("/api/pacientes/{id}", ctx -> {
            int idPaciente = Integer.parseInt(ctx.pathParam("id"));

            try (Connection conn = Database.getConnection()) {
                String sql = "SELECT * FROM pacientes WHERE id_paciente = ?";
                PreparedStatement stmt = conn.prepareStatement(sql);
                stmt.setInt(1, idPaciente);
                ResultSet rs = stmt.executeQuery();

                if (rs.next()) {
                    Map<String, Object> p = new HashMap<>();
                    p.put("id_paciente", rs.getInt("id_paciente"));
                    p.put("nombre", getColumnaSegura(rs, "nombre", "Paciente"));
                    p.put("apellidos", getColumnaSegura(rs, "apellidos", ""));
                    p.put("celular", getColumnaSegura(rs, "celular", "Sin registro"));
                    p.put("correo", getColumnaSegura(rs, "correo", "Sin registro"));
                    p.put("direccion", getColumnaSegura(rs, "direccion", "No registrada"));
                    p.put("ocupacion", getColumnaSegura(rs, "ocupacion", "No registrada"));
                    p.put("antecedentes", getColumnaSegura(rs, "antecedentes", "Sin antecedentes reportados"));
                    p.put("fecha_nacimiento", getColumnaSegura(rs, "fecha_nacimiento", ""));
                    p.put("notas", getColumnaSegura(rs, "notas_clinicas", ""));

                    ctx.json(p);
                } else {
                    ctx.status(404).json(Map.of("mensaje", "Paciente no encontrado"));
                }
            } catch (Exception e) {
                e.printStackTrace();
                ctx.status(500).json(Map.of("mensaje", "Error interno en BD: " + e.getMessage()));
            }
        });

        // -------------------------------------------------------------
        // 11. ENDPOINT: Registrar Nuevo Paciente
        // -------------------------------------------------------------
        app.post("/api/pacientes", ctx -> {
            try {
                Map<String, Object> body = ctx.bodyAsClass(Map.class);

                String nombre = body.getOrDefault("nombre", "").toString();
                String apellidos = body.getOrDefault("apellidos", "").toString();
                String fechaNac = body.getOrDefault("fecha_nacimiento", "").toString();
                String genero = body.getOrDefault("genero", "Otro").toString();
                String celular = body.getOrDefault("celular", "").toString();
                String correo = body.getOrDefault("correo", "").toString();
                String antecedentes = body.getOrDefault("antecedentes", "").toString();

                try (Connection conn = Database.getConnection()) {
                    String sql = "INSERT INTO pacientes (nombre, apellidos, fecha_nacimiento, genero, celular, correo, antecedentes) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?)";

                    PreparedStatement stmt = conn.prepareStatement(sql);
                    stmt.setString(1, nombre);
                    stmt.setString(2, apellidos);

                    if (fechaNac != null && fechaNac.matches("\\d{4}-\\d{2}-\\d{2}")) {
                        stmt.setDate(3, java.sql.Date.valueOf(fechaNac));
                    } else {
                        stmt.setNull(3, java.sql.Types.DATE);
                    }

                    stmt.setString(4, genero);
                    stmt.setString(5, celular);
                    stmt.setString(6, correo);
                    stmt.setString(7, antecedentes);

                    stmt.executeUpdate();
                    ctx.status(201).json(Map.of("status", "success", "mensaje", "Paciente registrado exitosamente"));
                }
            } catch (SQLException e) {
                e.printStackTrace();
                ctx.status(500).json(Map.of("status", "error", "mensaje", "Error de MySQL: " + e.getMessage()));
            } catch (Exception e) {
                e.printStackTrace();
                ctx.status(500).json(Map.of("status", "error", "mensaje", "Error de Servidor: " + e.getMessage()));
            }
        });

        // -------------------------------------------------------------
        // 12. ENDPOINT: Guardar Notas Clínicas
        // -------------------------------------------------------------
        app.put("/api/pacientes/{id}/notas", ctx -> {
            int idPaciente = Integer.parseInt(ctx.pathParam("id"));
            try {
                Map<String, Object> body = ctx.bodyAsClass(Map.class);
                String notas = body.getOrDefault("notas", "").toString();

                try (Connection conn = Database.getConnection()) {
                    String sql = "UPDATE pacientes SET notas_clinicas = ? WHERE id_paciente = ?";
                    PreparedStatement stmt = conn.prepareStatement(sql);
                    stmt.setString(1, notas);
                    stmt.setInt(2, idPaciente);
                    stmt.executeUpdate();

                    ctx.json(Map.of("status", "success", "mensaje", "Notas actualizadas correctamente"));
                }
            } catch (Exception e) {
                e.printStackTrace();
                ctx.status(500).json(Map.of("status", "error", "mensaje", "Error guardando notas"));
            }
        });

        // -------------------------------------------------------------
        // 13. ENDPOINT: Guardar Tratamiento de Odontograma
        // -------------------------------------------------------------
        app.post("/api/odontograma", ctx -> {
            Map<String, Object> body = ctx.bodyAsClass(Map.class);

            int idPaciente = Integer.parseInt(body.get("id_paciente").toString());
            String piezaNum = body.get("pieza_num").toString();
            String diagnostico = body.get("diagnostico").toString();
            double costo = Double.parseDouble(body.get("costo").toString());

            String sql = "INSERT INTO odontograma (id_paciente, pieza_num, diagnostico, costo) VALUES (?, ?, ?, ?)";

            try (Connection conn = Database.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setInt(1, idPaciente);
                stmt.setString(2, piezaNum);
                stmt.setString(3, diagnostico);
                stmt.setDouble(4, costo);
                stmt.executeUpdate();

                ctx.json(Map.of("mensaje", "Tratamiento registrado correctamente"));
            } catch (SQLException e) {
                e.printStackTrace();
                ctx.status(500).json(Map.of("error", "Error al guardar tratamiento"));
            }
        });

        // -------------------------------------------------------------
        // 14. ENDPOINT: Obtener Historial de Odontograma
        // -------------------------------------------------------------
        app.get("/api/odontograma/{id_paciente}", ctx -> {
            int idPaciente = Integer.parseInt(ctx.pathParam("id_paciente"));
            List<Map<String, Object>> tratamientos = new ArrayList<>();

            String sql = "SELECT * FROM odontograma WHERE id_paciente = ? ORDER BY fecha DESC";

            try (Connection conn = Database.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setInt(1, idPaciente);
                ResultSet rs = stmt.executeQuery();

                while (rs.next()) {
                    Map<String, Object> t = new HashMap<>();
                    t.put("id_registro", rs.getInt("id_registro"));
                    t.put("pieza_num", rs.getString("pieza_num"));
                    t.put("diagnostico", rs.getString("diagnostico"));
                    t.put("costo", rs.getDouble("costo"));
                    t.put("fecha", rs.getString("fecha"));
                    tratamientos.add(t);
                }
                ctx.json(tratamientos);
            } catch (SQLException e) {
                e.printStackTrace();
                ctx.status(500).json(Map.of("error", "Error al consultar historial"));
            }
        });

        // -------------------------------------------------------------
        // 15. RUTAS DE AGENDA Y RADIOGRAFÍAS
        // -------------------------------------------------------------
        app.get("/api/citas/pacientes", CitaController::obtenerPacientes);
        app.get("/api/citas", CitaController::obtenerCitas);
        app.post("/api/citas", CitaController::guardarCita);
        app.post("/api/citas/nuevo-paciente", CitaController::agendarCompleto);

        app.post("/api/radiografias", RadiografiaController::subirRadiografia);
        app.get("/api/radiografias/{id}", RadiografiaController::obtenerRadiografia);

        // -------------------------------------------------------------
// 16. RUTAS DE INVENTARIO
// -------------------------------------------------------------
        app.get("/api/inventario", InventarioController::obtenerInventario);
        app.post("/api/inventario", InventarioController::crearArticulo);
        app.put("/api/inventario/{id}", InventarioController::actualizarArticulo);
        app.delete("/api/inventario/{id}", InventarioController::eliminarArticulo);

        // -------------------------------------------------------------
        // 17. RUTAS DE CAJA Y COBROS
        // -------------------------------------------------------------
        app.post("/api/caja/cobrar", CajaController::procesarCobro);

        // -------------------------------------------------------------
        // ENDPOINT: Guardar Receta Médica
        // -------------------------------------------------------------
        app.post("/api/recetas", ctx -> {
            Map<String, Object> body = ctx.bodyAsClass(Map.class);

            int idPaciente = Integer.parseInt(body.get("id_paciente").toString());
            String diagnostico = (String) body.get("diagnostico");
            String tratamiento = (String) body.get("tratamiento");
            List<Map<String, String>> medicamentos = (List<Map<String, String>>) body.get("medicamentos");

            try (Connection conn = Database.getConnection()) {
                conn.setAutoCommit(false); // Transacción para guardar receta + medicamentos juntos

                // 1. Guardar la Receta principal
                String sqlReceta = "INSERT INTO recetas (id_paciente, fecha, diagnostico, tratamiento) VALUES (?, NOW(), ?, ?)";
                PreparedStatement stmtR = conn.prepareStatement(sqlReceta, Statement.RETURN_GENERATED_KEYS);
                stmtR.setInt(1, idPaciente);
                stmtR.setString(2, diagnostico);
                stmtR.setString(3, tratamiento);
                stmtR.executeUpdate();

                ResultSet rs = stmtR.getGeneratedKeys();
                int idReceta = 0;
                if (rs.next()) idReceta = rs.getInt(1);

                // 2. Guardar cada Medicamento asociado
                String sqlMed = "INSERT INTO receta_medicamentos (id_receta, medicamento, dosis, duracion, via) VALUES (?, ?, ?, ?, ?)";
                PreparedStatement stmtM = conn.prepareStatement(sqlMed);

                for (Map<String, String> med : medicamentos) {
                    stmtM.setInt(1, idReceta);
                    stmtM.setString(2, med.get("medicamento"));
                    stmtM.setString(3, med.get("dosis"));
                    stmtM.setString(4, med.get("duracion"));
                    stmtM.setString(5, med.get("via"));
                    stmtM.addBatch();
                }
                stmtM.executeBatch();

                conn.commit(); // Confirmamos los cambios en BD
                ctx.json(Map.of("status", "success", "mensaje", "Receta guardada correctamente", "id_receta", idReceta));

            } catch (SQLException e) {
                e.printStackTrace();
                ctx.status(500).json(Map.of("status", "error", "mensaje", "Error al guardar en base de datos"));
            }
        });

        // -------------------------------------------------------------
// ENDPOINT ROBUSTO: Obtener las recetas de un paciente
// -------------------------------------------------------------
        app.get("/api/pacientes/{id}/recetas", ctx -> {
            int idPaciente;
            try {
                idPaciente = Integer.parseInt(ctx.pathParam("id"));
            } catch (NumberFormatException e) {
                ctx.status(400).json(Map.of("status", "error", "mensaje", "ID de paciente no válido"));
                return;
            }

            List<Map<String, Object>> listaRecetas = new ArrayList<>();

            try (Connection conn = Database.getConnection()) {
                // Consultamos la tabla principal de recetas
                String sql = "SELECT * FROM recetas WHERE id_paciente = ? ORDER BY fecha DESC";
                PreparedStatement stmt = conn.prepareStatement(sql);
                stmt.setInt(1, idPaciente);
                ResultSet rs = stmt.executeQuery();

                while (rs.next()) {
                    Map<String, Object> receta = new HashMap<>();

                    // Lectura segura de campos
                    try { receta.put("id_receta", rs.getInt("id_receta")); } catch (Exception e) {}
                    try { receta.put("fecha", rs.getString("fecha")); } catch (Exception e) {}
                    try { receta.put("diagnostico", rs.getString("diagnostico")); } catch (Exception e) {}
                    try { receta.put("tratamiento", rs.getString("tratamiento")); } catch (Exception e) {}

                    listaRecetas.add(receta);
                }

                // Enviamos la lista (así esté vacía)
                ctx.json(listaRecetas);

            } catch (SQLException e) {
                System.err.println("ERROR SQL AL CONSULTAR RECETAS:");
                e.printStackTrace();

                // Respondemos con lista vacía y estado 200 para que la Web no muestre pantalla roja
                ctx.status(200).json(new ArrayList<>());
            }
        });
        // -------------------------------------------------------------
        // ENDPOINT: Login de Paciente (Respuesta en formato JSON)
        // -------------------------------------------------------------
        app.post("/api/pacientes/login", ctx -> {
            Map<String, String> body = ctx.bodyAsClass(Map.class);
            String correo = body.get("correo");
            String celular = body.get("celular");

            try (Connection conn = Database.getConnection()) {
                String sql = "SELECT id_paciente, nombre FROM pacientes WHERE correo = ? AND celular = ?";
                PreparedStatement stmt = conn.prepareStatement(sql);
                stmt.setString(1, correo);
                stmt.setString(2, celular);
                ResultSet rs = stmt.executeQuery();

                if (rs.next()) {
                    // ÉXITO: Responder siempre en formato JSON con ctx.json()
                    Map<String, Object> respuesta = new HashMap<>();
                    respuesta.put("status", "success");
                    respuesta.put("id_paciente", rs.getInt("id_paciente"));
                    respuesta.put("nombre", rs.getString("nombre"));
                    respuesta.put("mensaje", "Bienvenido");

                    ctx.json(respuesta); // <-- IMPORTANTE: NO usar ctx.result("Bienvenido")
                } else {
                    // ERROR: Credenciales incorrectas
                    ctx.status(401).json(Map.of("status", "error", "mensaje", "Correo o teléfono incorrectos"));
                }
            } catch (SQLException e) {
                e.printStackTrace();
                ctx.status(500).json(Map.of("status", "error", "mensaje", "Error interno en el servidor"));
            }
        });

        System.out.println("Backend de Dental Guzmán listo en http://localhost:7000");
    }
}