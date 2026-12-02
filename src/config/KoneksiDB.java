package config;

import java.sql.*;

public class KoneksiDB {
private static final String URL = "jdbc:mysql://localhost:3306/gigshub_db?useSSL=false&serverTimezone=Asia/Jakarta";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
