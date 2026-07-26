package org.example;

import io.javalin.http.Context;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AuthController {

    public static void login(Context ctx) {
        SolicitudLogin req = ctx.bodyAsClass(SolicitudLogin.class);

        // Validar campos vacíos usando los getters
        if (req.getCorreo() == null || req.getPassword() == null || req.getCorreo().isBlank() || req.getPassword().isBlank()) {
            ctx.status(400).json(new RespuestaLogin(false, "El correo y la contraseña son obligatorios", null));
            return;
        }

        String sql = "SELECT rol FROM usuarios WHERE correo = ? AND password = ?";

        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, req.getCorreo().trim());
            stmt.setString(2, req.getPassword());

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String rol = rs.getString("rol");
                    ctx.json(new RespuestaLogin(true, "Bienvenido", rol));
                } else {
                    ctx.status(401).json(new RespuestaLogin(false, "Credenciales incorrectas", null));
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            ctx.status(500).result("Error interno del servidor");
        }
    }
}

class RespuestaLogin {
    public boolean exito;
    public String mensaje;
    public String rol;

    public RespuestaLogin(boolean exito, String mensaje, String rol) {
        this.exito = exito;
        this.mensaje = mensaje;
        this.rol = rol;
    }
}