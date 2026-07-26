package org.example;

import io.javalin.http.Context;
import io.javalin.http.UploadedFile;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.Map;

public class RadiografiaController {

    public static void subirRadiografia(Context ctx) throws IOException {
        int idPaciente = Integer.parseInt(ctx.formParam("id_paciente"));
        String notas = ctx.formParam("notas");
        String piezas = ctx.formParam("piezas");
        UploadedFile archivo = ctx.uploadedFile("archivo_3d"); // Puede ser imagen o 3D

        if (archivo != null) {
            // 1. Asegurar que la carpeta "uploads" exista para evitar errores
            File carpeta = new File("uploads");
            if (!carpeta.exists()) {
                carpeta.mkdirs();
            }

            // Generar nombre único para no sobreescribir fotos con el mismo nombre
            String nombreArchivo = System.currentTimeMillis() + "_" + archivo.filename();
            String rutaDestino = "uploads/" + nombreArchivo;

            // Guardar físicamente en el disco duro
            Files.write(Paths.get(rutaDestino), archivo.content().readAllBytes());

            // URL pública
            String urlPublica = "http://localhost:7070/" + nombreArchivo;

            try (Connection conn = Database.getConnection()) { // Usamos tu clase Database
                String sql = "INSERT INTO radiografias (id_paciente, ruta_archivo, notas_medico, piezas_afectadas) VALUES (?, ?, ?, ?)";
                PreparedStatement stmt = conn.prepareStatement(sql);
                stmt.setInt(1, idPaciente);
                stmt.setString(2, urlPublica);
                stmt.setString(3, notas);
                stmt.setString(4, piezas);
                stmt.executeUpdate();

                ctx.status(201).result("Radiografía guardada correctamente");
            } catch (Exception e) {
                System.out.println("Error en BD: " + e.getMessage());
                ctx.status(500).result("Error al guardar en BD");
            }
        } else {
            ctx.status(400).result("No se recibió ningún archivo");
        }
    }

    public static void obtenerRadiografia(Context ctx) {
        int idPaciente = Integer.parseInt(ctx.pathParam("id"));
        try (Connection conn = Database.getConnection()) {
            // Obtenemos la más reciente usando ORDER BY
            String sql = "SELECT * FROM radiografias WHERE id_paciente = ? ORDER BY fecha_subida DESC LIMIT 1";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, idPaciente);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                Map datos = new HashMap<>();
                datos.put("ruta_archivo", rs.getString("ruta_archivo"));
                datos.put("notas_medico", rs.getString("notas_medico"));
                datos.put("piezas_afectadas", rs.getString("piezas_afectadas"));
                ctx.json(datos);
            } else {
                ctx.status(404).result("No hay radiografías");
            }
        } catch (Exception e) {
            ctx.status(500).result("Error en BD");
        }
    }
}