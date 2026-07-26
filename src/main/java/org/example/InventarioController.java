package org.example;

import io.javalin.http.Context;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class InventarioController {

    // 1. LEER: Obtener todos los artículos
    public static void obtenerInventario(Context ctx) {
        List<Map<String, Object>> inventario = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM inventario ORDER BY id_articulo DESC")) {

            while (rs.next()) {
                Map<String, Object> item = new HashMap<>();
                item.put("id_articulo", rs.getInt("id_articulo"));
                item.put("nombre_articulo", rs.getString("nombre_articulo"));
                item.put("categoria", rs.getString("categoria"));
                item.put("stock_actual", rs.getInt("stock_actual"));
                item.put("stock_minimo", rs.getInt("stock_minimo"));
                inventario.add(item);
            }
            ctx.status(200).json(inventario);
        } catch (Exception e) {
            e.printStackTrace();
            ctx.status(500).result("Error: " + e.getMessage());
        }
    }

    // 2. CREAR: Nuevo artículo
    public static void crearArticulo(Context ctx) {
        String nombre = ctx.formParam("nombre");
        String categoria = ctx.formParam("categoria");
        int stockActual = Integer.parseInt(ctx.formParam("stock_actual"));
        int stockMinimo = Integer.parseInt(ctx.formParam("stock_minimo"));

        try (Connection conn = Database.getConnection();
             PreparedStatement pstmt = conn.prepareStatement("INSERT INTO inventario (nombre_articulo, categoria, stock_actual, stock_minimo) VALUES (?, ?, ?, ?)")) {

            pstmt.setString(1, nombre);
            pstmt.setString(2, categoria);
            pstmt.setInt(3, stockActual);
            pstmt.setInt(4, stockMinimo);
            pstmt.executeUpdate();
            ctx.status(201).result("Artículo agregado");
        } catch (Exception e) {
            e.printStackTrace();
            ctx.status(500).result("Error: " + e.getMessage());
        }
    }

    // 3. ACTUALIZAR: Modificar un artículo
    public static void actualizarArticulo(Context ctx) {
        int id = Integer.parseInt(ctx.pathParam("id"));
        String nombre = ctx.formParam("nombre");
        String categoria = ctx.formParam("categoria");
        int stockActual = Integer.parseInt(ctx.formParam("stock_actual"));
        int stockMinimo = Integer.parseInt(ctx.formParam("stock_minimo"));

        try (Connection conn = Database.getConnection();
             PreparedStatement pstmt = conn.prepareStatement("UPDATE inventario SET nombre_articulo=?, categoria=?, stock_actual=?, stock_minimo=? WHERE id_articulo=?")) {

            pstmt.setString(1, nombre);
            pstmt.setString(2, categoria);
            pstmt.setInt(3, stockActual);
            pstmt.setInt(4, stockMinimo);
            pstmt.setInt(5, id);
            pstmt.executeUpdate();
            ctx.status(200).result("Artículo actualizado");
        } catch (Exception e) {
            e.printStackTrace();
            ctx.status(500).result("Error: " + e.getMessage());
        }
    }

    // 4. ELIMINAR: Borrar artículo
    public static void eliminarArticulo(Context ctx) {
        int id = Integer.parseInt(ctx.pathParam("id"));
        try (Connection conn = Database.getConnection();
             PreparedStatement pstmt = conn.prepareStatement("DELETE FROM inventario WHERE id_articulo=?")) {

            pstmt.setInt(1, id);
            pstmt.executeUpdate();
            ctx.status(200).result("Artículo eliminado");
        } catch (Exception e) {
            e.printStackTrace();
            ctx.status(500).result("Error: " + e.getMessage());
        }
    }
}