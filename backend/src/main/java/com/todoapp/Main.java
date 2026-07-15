package com.todoapp;

import com.sun.net.httpserver.HttpServer;
import com.todoapp.config.DatabaseConfig;
import com.todoapp.controller.TodoController;
import com.todoapp.controller.UserController;

import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

/**
 * Application entry point.
 *
 * Starts a plain Java 17 HTTP server (com.sun.net.httpserver.HttpServer,
 * built into the JDK - no Spring Boot, no external web framework) and wires
 * it to the ORM-backed TodoController.
 */
public class Main {

    private static final int PORT = Integer.parseInt(System.getenv().getOrDefault("SERVER_PORT", "8080"));

    public static void main(String[] args) {
        System.out.println("Starting Todo backend (Java 17, plain HttpServer, custom ORM, PostgreSQL)...");

        // Fail fast with a clear message if PostgreSQL isn't reachable.
        DatabaseConfig.initialize();

        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
            server.createContext("/api/todos", new TodoController());
            server.createContext("/api/login", new UserController());
            server.setExecutor(Executors.newFixedThreadPool(10));
            server.start();

            System.out.println("========================================================");
            System.out.println(" Todo backend running at: http://localhost:" + PORT);
            System.out.println(" API base path:           http://localhost:" + PORT + "/api/todos");
            System.out.println("========================================================");
        } catch (Exception e) {
            System.err.println("Failed to start server: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
