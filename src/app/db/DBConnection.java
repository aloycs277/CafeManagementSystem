package app.db;

import java.sql.*;

public class DBConnection {
    private static Connection conn;

    public static Connection getConnection() {
        try {
            if (conn == null || conn.isClosed()) {
                Class.forName("com.mysql.cj.jdbc.Driver");
                conn = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/cafe_management?useSSL=false&serverTimezone=UTC",
                    "root",
                    "" // XAMPP default password is blank
                );
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return conn;
    }
}