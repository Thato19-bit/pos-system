package com.example.pos;

import java.sql.Connection;
import java.sql.DriverManager;

public class DatabaseConnection {

    private static final String URL      = "jdbc:mysql://localhost:3306/thato";
    private static final String USERNAME = "root";
    private static final String PASSWORD = "123456";

    public static Connection getConnection() {
        try {
            Connection conn = DriverManager.getConnection(URL, USERNAME, PASSWORD);
            System.out.println("✅ Database connected.");
            return conn;
        } catch (Exception e) {
            System.err.println("❌ DB connection failed: " + e.getMessage());
            return null;
        }
    }
}