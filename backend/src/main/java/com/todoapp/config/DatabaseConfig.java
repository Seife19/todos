package com.todoapp.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;


public class DatabaseConfig {

    private static final String HOST = getEnv("DB_HOST", "localhost");
    private static final String PORT = getEnv("DB_PORT", "5432");
    private static final String DB_NAME = getEnv("DB_NAME", "todoapp");
    private static final String USER = getEnv("DB_USER", "postgres");
    private static final String PASSWORD = getEnv("DB_PASSWORD", "1234");

    private static final String URL = "jdbc:postgresql://" + HOST + ":" + PORT + "/" + DB_NAME;

    static {
        try {
            Class.forName("org.postgresql.Driver"); // Load the PostgreSQL JDBC driver class
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("PostgreSQL JDBC driver not found on classpath", e);
        }
    }

    private DatabaseConfig() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /**
     * Verifies the database is reachable and creates the todos table
     * if it does not already exist (so the app can start from a bare database).
     */
    public static void initialize() {
        String todosDdl = """
                CREATE TABLE IF NOT EXISTS todos (
                    id             BIGSERIAL PRIMARY KEY,
                    title          VARCHAR(255)  NOT NULL,
                    description    TEXT          NOT NULL,
                    completed      BOOLEAN       NOT NULL DEFAULT FALSE,
                    created_date   TIMESTAMP     NOT NULL DEFAULT NOW(),
                    updated_date   TIMESTAMP     NOT NULL DEFAULT NOW()
                )
                """;

        String usersDdl = """
                CREATE TABLE IF NOT EXISTS users (
                    id             BIGSERIAL PRIMARY KEY,
                    name           VARCHAR(255)  NOT NULL,
                    email          VARCHAR(255)  NOT NULL UNIQUE,
                    password       VARCHAR(255)  NOT NULL,
                    created_date   TIMESTAMP     NOT NULL DEFAULT NOW(),
                    updated_date   TIMESTAMP     NOT NULL DEFAULT NOW()
                )
                """;

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(todosDdl);
            stmt.execute(usersDdl);
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_todos_title ON todos (LOWER(title))");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_users_email ON users (LOWER(email))");
            System.out.println("[DatabaseConfig] Connected to PostgreSQL at " + URL);
            System.out.println("[DatabaseConfig] 'todos' and 'users' tables are ready.");
        } catch (SQLException e) {
            System.err.println("========================================================");
            System.err.println(" FAILED TO CONNECT TO POSTGRESQL");
            System.err.println(" URL: " + URL);
            System.err.println(" User: " + USER);
            System.err.println(" Reason: " + e.getMessage());
            System.err.println(" Check that PostgreSQL is running and DB_* env vars are correct.");
            System.err.println("========================================================");
            throw new RuntimeException("Database initialization failed", e);
        }
    }

    private static String getEnv(String key, String fallback) {
        String value = System.getenv(key);
        return (value == null || value.isBlank()) ? fallback : value;
    }
}
