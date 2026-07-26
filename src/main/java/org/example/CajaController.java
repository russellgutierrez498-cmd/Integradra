package org.example;

import io.javalin.http.Context;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.UUID;

public class CajaController {

    public static void procesarCobro(Context ctx) {
        String paciente = ctx.formParam("paciente");
        String conceptos = ctx.formParam("conceptos");
        double subtotal = Double.parseDouble(ctx.formParam("subtotal"));
        double totalNeto = Double.parseDouble(ctx.formParam("total_neto"));
        String metodoPago = ctx.formParam("metodo_pago");
        double montoRecibido = Double.parseDouble(ctx.formParam("monto_recibido"));

        // Generar un folio único estilo ticket (Ej. F-8A9B1)
        String folio = "F-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase();

        String sql = "INSERT INTO pagos (folio_ticket, nombre_paciente, conceptos, subtotal, total_neto, metodo_pago, monto_recibido) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        // Conexión usando tu clase Database.java
        try (Connection conn = Database.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, folio);
            pstmt.setString(2, paciente);
            pstmt.setString(3, conceptos);
            pstmt.setDouble(4, subtotal);
            pstmt.setDouble(5, totalNeto);
            pstmt.setString(6, metodoPago);
            pstmt.setDouble(7, montoRecibido);

            pstmt.executeUpdate();

            // Devolvemos el folio generado al HTML para mostrar el ticket
            ctx.status(200).result(folio);

        } catch (Exception e) {
            e.printStackTrace();
            ctx.status(500).result("Error al procesar el pago: " + e.getMessage());
        }
    }
}