package com.todoapp.controller;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.todoapp.dto.LoginRequest;
import com.todoapp.model.User;
import com.todoapp.service.UserService;
import com.todoapp.service.ValidationException;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class UserController implements HttpHandler {

    private final UserService userService = new UserService();
    private final Gson gson = new Gson();

    @Override
    public void handle(HttpExchange exchange) throws IOException {

        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();

        try {
            applyCorsHeaders(exchange);

            if ("OPTIONS".equalsIgnoreCase(method)) {
                sendEmpty(exchange, 204);
                return;
            }

            if (path.equals("/api/login") && method.equals("POST")) {
                handleLogin(exchange);
            } else {
                sendJson(exchange, 404,
                        Map.of("error", "Route not found"));
            }

        } catch (ValidationException e) {
            sendJson(exchange, 400,
                    Map.of("error", e.getMessage()));
        }
    }

    private void handleLogin(HttpExchange exchange) throws IOException {

        LoginRequest request = readBody(exchange);

        User user = userService.login(
                request.getEmail(),
                request.getPassword()
        );

        user.setPassword(null);

        sendJson(exchange, 200, user);
    }

    private void applyCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }

    private void sendEmpty(HttpExchange exchange, int status) throws IOException {
        exchange.sendResponseHeaders(status, -1);
    }

    private LoginRequest readBody(HttpExchange exchange)
            throws IOException {

        try (InputStream is = exchange.getRequestBody()) {

            String body = new String(
                    is.readAllBytes(),
                    StandardCharsets.UTF_8
            );

            return gson.fromJson(
                    body,
                    LoginRequest.class
            );
        }
    }

    private void sendJson(
            HttpExchange exchange,
            int status,
            Object payload
    ) throws IOException {

        String json = gson.toJson(payload);

        byte[] bytes = json.getBytes(
                StandardCharsets.UTF_8
        );

        exchange.getResponseHeaders().set(
                "Content-Type",
                "application/json"
        );

        exchange.sendResponseHeaders(
                status,
                bytes.length
        );

        try (OutputStream os =
                     exchange.getResponseBody()) {

            os.write(bytes);
        }
    }
}