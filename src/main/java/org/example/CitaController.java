package org.example;

import io.javalin.http.Context;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CitaController {

    // --- CLASES DE DATOS (DTOs) INTERNAS PARA EVITAR ERRORES ---
    public static class PacienteSimple {
        public int id_paciente;
        public String nombre;
        public PacienteSimple(int id, String n) { this.id_paciente = id; this.nombre = n; }
    }

    public static class NuevaCitaRequest {
        public int id_paciente;
        public int id_doctor;
        public String fecha;
        public String hora;
        public String motivo;
    }

    public static class CitaResponse {
        public int id_cita;
        public String nombreCompleto;
        public String fecha;
        public String hora;
        public String motivo;
        public String estado;
        public CitaResponse(int id, String n, String f, String h, String m, String e) {
            this.id_cita = id; this.nombreCompleto = n; this.fecha = f; this.hora = h; this.motivo = m; this.estado = e;
        }
    }

    public static class CitaCompletaRequest {
        public String nombre;
        public String apellidos;
        public String celular;
        public String correo;
        public String fecha;
        public String hora;
        public String tratamiento;
    }
    // -----------------------------------------------------------

    public static void obtenerPacientes(Context ctx) {
        List<PacienteSimple> lista = new ArrayList<>();
        try (Connection conn = Database.getConnection()) { // Usando tu clase Database
            String sql = "SELECT id_paciente, nombre FROM pacientes";
            var stmt = conn.createStatement();
            var rs = stmt.executeQuery(sql);

            while (rs.next()) {
                lista.add(new PacienteSimple(rs.getInt("id_paciente"), rs.getString("nombre")));
            }
            ctx.json(lista);
        } catch (SQLException e) {
            ctx.status(500).result("Error interno");
        }
    }

    public static void guardarCita(Context ctx) {
        NuevaCitaRequest cita = ctx.bodyAsClass(NuevaCitaRequest.class);
        try (Connection conn = Database.getConnection()) { // Usando tu clase Database
            String sql = "INSERT INTO citas (id_paciente,id_doctor, fecha, hora, motivo, estado) VALUES (?, ?, ?, ?, ?, 'Pendiente')";
            var stmt = conn.prepareStatement(sql);
            stmt.setInt(1, cita.id_paciente);
            stmt.setInt(2, cita.id_doctor);
            stmt.setString(3, cita.fecha);
            stmt.setString(4, cita.hora);
            stmt.setString(5, cita.motivo);

            stmt.executeUpdate();
            ctx.status(201).result("Cita guardada correctamente");
        } catch (SQLException e) {
            ctx.status(500).result("Error en la BD al guardar");
        }
    }

    public static void obtenerCitas(Context ctx) {
        List<CitaResponse> lista = new ArrayList<>();

        try (Connection conn = Database.getConnection()) { // Usando tu clase Database
            String sql = "SELECT c.id_cita, p.nombre, p.apellidos, c.fecha, c.hora, c.motivo, c.estado " +
                    "FROM citas c " +
                    "JOIN pacientes p ON c.id_paciente = p.id_paciente";

            var stmt = conn.createStatement();
            var rs = stmt.executeQuery(sql);

            while (rs.next()) {
                String nombreCompleto = rs.getString("nombre") + " " + rs.getString("apellidos");

                lista.add(new CitaResponse(
                        rs.getInt("id_cita"),
                        nombreCompleto,
                        rs.getString("fecha"),
                        rs.getString("hora"),
                        rs.getString("motivo"),
                        rs.getString("estado")
                ));
            }
            ctx.json(lista);

        } catch (SQLException e) {
            System.out.println("Error al obtener citas: " + e.getMessage());
            ctx.status(500).result("Error interno del servidor al consultar citas");
        }
    }
    public static void agendarCompleto(Context ctx) {
        CitaCompletaRequest datos = ctx.bodyAsClass(CitaCompletaRequest.class);

        try (Connection conn = Database.getConnection()) {
            conn.setAutoCommit(false); // Transacción: o se guarda todo o no se guarda nada
            try {
                String sqlPaciente = "INSERT INTO pacientes (nombre, apellidos, celular, correo) VALUES (?, ?, ?, ?)";
                var stmtPaciente = conn.prepareStatement(sqlPaciente, java.sql.Statement.RETURN_GENERATED_KEYS);
                stmtPaciente.setString(1, datos.nombre);
                stmtPaciente.setString(2, datos.apellidos);
                stmtPaciente.setString(3, datos.celular);
                stmtPaciente.setString(4, datos.correo);
                stmtPaciente.executeUpdate();

                var rs = stmtPaciente.getGeneratedKeys();
                int idNuevoPaciente = 0;
                if (rs.next()) {
                    idNuevoPaciente = rs.getInt(1);
                } else {
                    throw new SQLException("Error al obtener ID del paciente.");
                }

                String sqlCita = "INSERT INTO citas (id_paciente, id_doctor, fecha, hora, motivo, estado) VALUES (?, ?, ?, ?, ?, 'Pendiente')";
                var stmtCita = conn.prepareStatement(sqlCita);
                stmtCita.setInt(1, idNuevoPaciente);
                stmtCita.setInt(2, 1);
                stmtCita.setString(3, datos.fecha);
                stmtCita.setString(4, datos.hora);
                stmtCita.setString(5, datos.tratamiento);
                stmtCita.executeUpdate();

                conn.commit();
                ctx.status(201).result("Cita y paciente guardados con éxito");
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            ctx.status(500).result("Error interno en la BD");
        }
    }
}