package org.example;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Database {
    // Cambia 'root' y 'tu_contraseña' por las credenciales de tu MySQL local
    private static final String URL = "jdbc:mysql://localhost:3306/dental_guzman?useSSL=false&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASS = "goberto07";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }
}